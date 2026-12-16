#!/usr/bin/env bash
set -Eeuo pipefail
umask 077

APP_DIR="/opt/ruoyi-blog"
SERVICE_NAME="ruoyi-blog"
SERVICE_USER="ubuntu"
SERVICE_GROUP="ubuntu"
HEALTH_URL="http://127.0.0.1:8086/captchaImage"
HEALTH_EXPECTED_CODE=200
HEALTH_RETRIES=45
HEALTH_INTERVAL_SECONDS=2
DUMP_FILE=""
COUNTS_FILE=""
EXPECTED_TABLE_COUNT=""
MIGRATION_ID=""

usage() {
    cat <<'EOF'
用法：
  sudo bash remote-migrate-db.sh \
    --dump /tmp/ruoyi-local.sql \
    --counts /tmp/ruoyi-counts.tsv \
    --expected-table-count 51 \
    --migration-id 20261216-120000-a1b2c3d4 \
    [--app-dir /opt/ruoyi-blog] \
    [--service ruoyi-blog] \
    [--service-user ubuntu] \
    [--service-group ubuntu] \
    [--health-url http://127.0.0.1:8086/captchaImage] \
    [--health-expected-code 200] \
    [--health-retries 45] \
    [--health-interval 2]
EOF
}

die() {
    echo "错误：$*" >&2
    return 1
}

while [[ $# -gt 0 ]]; do
    case "$1" in
        --dump)
            DUMP_FILE="${2:-}"
            shift 2
            ;;
        --counts)
            COUNTS_FILE="${2:-}"
            shift 2
            ;;
        --expected-table-count)
            EXPECTED_TABLE_COUNT="${2:-}"
            shift 2
            ;;
        --migration-id)
            MIGRATION_ID="${2:-}"
            shift 2
            ;;
        --app-dir)
            APP_DIR="${2:-}"
            shift 2
            ;;
        --service)
            SERVICE_NAME="${2:-}"
            shift 2
            ;;
        --service-user)
            SERVICE_USER="${2:-}"
            shift 2
            ;;
        --service-group)
            SERVICE_GROUP="${2:-}"
            shift 2
            ;;
        --health-url)
            HEALTH_URL="${2:-}"
            shift 2
            ;;
        --health-expected-code)
            HEALTH_EXPECTED_CODE="${2:-}"
            shift 2
            ;;
        --health-retries)
            HEALTH_RETRIES="${2:-}"
            shift 2
            ;;
        --health-interval)
            HEALTH_INTERVAL_SECONDS="${2:-}"
            shift 2
            ;;
        -h|--help)
            usage
            exit 0
            ;;
        *)
            die "未知参数：$1"
            exit 1
            ;;
    esac
done

[[ "${EUID}" -eq 0 ]] || die "远程迁移脚本必须使用 root 或 sudo 执行。"
[[ -n "${DUMP_FILE}" && -s "${DUMP_FILE}" ]] || die "数据库 dump 不存在或为空：${DUMP_FILE}"
[[ -n "${COUNTS_FILE}" && -s "${COUNTS_FILE}" ]] || die "表行数文件不存在或为空：${COUNTS_FILE}"
[[ "${EXPECTED_TABLE_COUNT}" =~ ^[1-9][0-9]*$ ]] || die "期望表数量不正确。"
[[ "${MIGRATION_ID}" =~ ^[0-9A-Za-z._-]+$ ]] || die "迁移编号格式不正确。"
[[ "${APP_DIR}" = /* ]] || die "APP_DIR 必须是绝对路径。"
[[ "${HEALTH_EXPECTED_CODE}" =~ ^[0-9]+$ ]] || die "健康检查期望状态码必须是数字。"
[[ "${HEALTH_RETRIES}" =~ ^[0-9]+$ ]] || die "健康检查重试次数必须是数字。"
[[ "${HEALTH_INTERVAL_SECONDS}" =~ ^[0-9]+$ ]] || die "健康检查间隔必须是数字。"

for command_name in curl gzip mysql mysqldump sort systemctl; do
    command -v "${command_name}" >/dev/null 2>&1 ||
        die "服务器缺少命令：${command_name}"
done

ENV_FILE="${APP_DIR}/config/ruoyi.env"
[[ -r "${ENV_FILE}" ]] || die "远程数据库配置不存在：${ENV_FILE}"
systemctl cat "${SERVICE_NAME}" >/dev/null 2>&1 ||
    die "systemd 服务不存在：${SERVICE_NAME}"
id "${SERVICE_USER}" >/dev/null 2>&1 ||
    die "服务用户不存在：${SERVICE_USER}"
getent group "${SERVICE_GROUP}" >/dev/null 2>&1 ||
    die "服务用户组不存在：${SERVICE_GROUP}"

value() {
    awk -F= -v key="$1" '$1 == key { sub(/^[^=]*=/, ""); print; exit }' "${ENV_FILE}"
}

DB_URL="$(value DB_URL)"
DB_USERNAME="$(value DB_USERNAME)"
DB_PASSWORD="$(value DB_PASSWORD)"
[[ -n "${DB_URL}" && -n "${DB_USERNAME}" ]] ||
    die "远程数据库配置不完整。"

rest="${DB_URL#jdbc:mysql://}"
host_port="${rest%%/*}"
rest="${rest#*/}"
DB_NAME="${rest%%\?*}"
DB_HOST="${host_port%%:*}"
DB_PORT="${host_port#*:}"
if [[ "${DB_PORT}" == "${host_port}" ]]; then
    DB_PORT=3306
fi

export MYSQL_PWD="${DB_PASSWORD}"
mysql_base=(mysql --protocol=TCP --host="${DB_HOST}" --port="${DB_PORT}" --user="${DB_USERNAME}")

EXPECTED_TABLES="$(awk -F '\t' 'NF >= 2 && $1 ~ /^[A-Za-z0-9_]+$/ && $2 ~ /^[0-9]+$/ {print $1}' "${COUNTS_FILE}" | sort)"
EXPECTED_ROWS="$(printf '%s\n' "${EXPECTED_TABLES}" | sed '/^$/d' | wc -l)"
[[ "${EXPECTED_ROWS}" -eq "${EXPECTED_TABLE_COUNT}" ]] ||
    die "行数文件中的表数量与参数不一致。"

BACKUP_ROOT="${APP_DIR}/backups/db"
mkdir -p "${BACKUP_ROOT}"
chmod 700 "${BACKUP_ROOT}"
BACKUP_FILE="${BACKUP_ROOT}/ruoyi-before-migration-${MIGRATION_ID}.sql.gz"

echo "正在备份远程数据库：${BACKUP_FILE}"
mysqldump \
    --protocol=TCP \
    --host="${DB_HOST}" \
    --port="${DB_PORT}" \
    --user="${DB_USERNAME}" \
    --single-transaction \
    --quick \
    --lock-tables=false \
    --hex-blob \
    --default-character-set=utf8mb4 \
    --no-tablespaces \
    --set-gtid-purged=OFF \
    "${DB_NAME}" | gzip -c > "${BACKUP_FILE}"
gzip -t "${BACKUP_FILE}"
[[ -s "${BACKUP_FILE}" ]] || die "远程数据库备份为空。"

service_stopped=0
restore_backup() {
    trap - ERR
    set +e
    echo "正在恢复远程数据库备份：${BACKUP_FILE}" >&2
    systemctl stop "${SERVICE_NAME}" >/dev/null 2>&1 || true
    gzip -dc "${BACKUP_FILE}" | "${mysql_base[@]}" "${DB_NAME}"
    systemctl start "${SERVICE_NAME}" >/dev/null 2>&1 || true
    exit 1
}

echo "正在停止服务：${SERVICE_NAME}"
systemctl stop "${SERVICE_NAME}"
service_stopped=1
trap restore_backup ERR

echo "正在导入本地数据库：${DUMP_FILE}"
"${mysql_base[@]}" "${DB_NAME}" < "${DUMP_FILE}"

ACTUAL_TABLES="$("${mysql_base[@]}" "${DB_NAME}" -N -e \
    "SELECT TABLE_NAME FROM information_schema.tables WHERE table_schema=DATABASE() AND table_type='BASE TABLE' ORDER BY TABLE_NAME")"
if [[ "${ACTUAL_TABLES}" != "${EXPECTED_TABLES}" ]]; then
    echo "迁移后表清单与本地不一致。" >&2
    diff -u <(printf '%s\n' "${EXPECTED_TABLES}") <(printf '%s\n' "${ACTUAL_TABLES}") >&2 || true
    restore_backup
fi

echo "正在校验 ${EXPECTED_TABLE_COUNT} 张表的精确行数"
while IFS=$'\t' read -r table_name expected_count; do
    [[ "${table_name}" =~ ^[A-Za-z0-9_]+$ ]] || die "表名格式不正确：${table_name}"
    [[ "${expected_count}" =~ ^[0-9]+$ ]] || die "表行数格式不正确：${table_name}"
    actual_count="$("${mysql_base[@]}" "${DB_NAME}" -N -e "SELECT COUNT(*) FROM \`${table_name}\`")"
    if [[ "${actual_count}" != "${expected_count}" ]]; then
        echo "表 ${table_name} 行数不一致：本地 ${expected_count}，远程 ${actual_count}" >&2
        restore_backup
    fi
done < "${COUNTS_FILE}"

echo "正在启动服务：${SERVICE_NAME}"
systemctl start "${SERVICE_NAME}"

health_ok=0
health_body=""
for (( attempt = 1; attempt <= HEALTH_RETRIES; attempt++ )); do
    if systemctl is-active --quiet "${SERVICE_NAME}"; then
        health_body="$(curl -fsS --max-time 5 "${HEALTH_URL}" 2>/dev/null || true)"
        if [[ -n "${health_body}" ]] &&
            [[ "${health_body}" =~ \"code\"[[:space:]]*:[[:space:]]*${HEALTH_EXPECTED_CODE}([^0-9]|$) ]]; then
            health_ok=1
            break
        fi
    fi
    sleep "${HEALTH_INTERVAL_SECONDS}"
done

if [[ "${health_ok}" -ne 1 ]]; then
    echo "迁移后健康检查失败。最后响应：${health_body:-<空>}" >&2
    journalctl -u "${SERVICE_NAME}" -n 80 --no-pager >&2 || true
    restore_backup
fi

trap - ERR
rm -f "${DUMP_FILE}" "${COUNTS_FILE}"

echo "数据库迁移成功。"
echo "迁移编号：${MIGRATION_ID}"
echo "表数量：${EXPECTED_TABLE_COUNT}"
echo "回滚备份：${BACKUP_FILE}"
echo "健康检查：${health_body}"
