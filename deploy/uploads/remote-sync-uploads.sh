#!/usr/bin/env bash
set -Eeuo pipefail
umask 022

APP_DIR="/opt/ruoyi-blog"
UPLOAD_DIR="/opt/ruoyi-blog/uploads"
SERVICE_NAME="ruoyi-blog"
SERVICE_USER="ubuntu"
SERVICE_GROUP="ubuntu"
HEALTH_URL="http://127.0.0.1:8086/captchaImage"
HEALTH_EXPECTED_CODE=200
HEALTH_RETRIES=45
HEALTH_INTERVAL_SECONDS=2
ARCHIVE=""
SYNC_ID=""

usage() {
    cat <<'EOF'
用法：
  sudo bash remote-sync-uploads.sh \
    --archive /tmp/uploads.tar.gz \
    --sync-id 20261216-120000-a1b2c3d4 \
    [--app-dir /opt/ruoyi-blog] \
    [--upload-dir /opt/ruoyi-blog/uploads] \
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
        --archive)
            ARCHIVE="${2:-}"
            shift 2
            ;;
        --sync-id)
            SYNC_ID="${2:-}"
            shift 2
            ;;
        --app-dir)
            APP_DIR="${2:-}"
            shift 2
            ;;
        --upload-dir)
            UPLOAD_DIR="${2:-}"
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

[[ "${EUID}" -eq 0 ]] || die "上传同步脚本必须使用 root 或 sudo 执行。"
[[ -n "${ARCHIVE}" && -s "${ARCHIVE}" ]] || die "上传压缩包不存在或为空：${ARCHIVE}"
[[ "${SYNC_ID}" =~ ^[0-9A-Za-z._-]+$ ]] || die "同步编号格式不正确。"
[[ "${APP_DIR}" = /* && "${UPLOAD_DIR}" = /* ]] || die "目录必须是绝对路径。"
[[ "${UPLOAD_DIR}" == "${APP_DIR}/"* ]] || die "上传目录必须位于应用目录内。"
[[ "${HEALTH_EXPECTED_CODE}" =~ ^[0-9]+$ ]] || die "健康检查期望状态码必须是数字。"
[[ "${HEALTH_RETRIES}" =~ ^[0-9]+$ ]] || die "健康检查重试次数必须是数字。"
[[ "${HEALTH_INTERVAL_SECONDS}" =~ ^[0-9]+$ ]] || die "健康检查间隔必须是数字。"

for command_name in curl gzip systemctl tar; do
    command -v "${command_name}" >/dev/null 2>&1 ||
        die "服务器缺少命令：${command_name}"
done
id "${SERVICE_USER}" >/dev/null 2>&1 ||
    die "服务用户不存在：${SERVICE_USER}"
getent group "${SERVICE_GROUP}" >/dev/null 2>&1 ||
    die "服务用户组不存在：${SERVICE_GROUP}"

mkdir -p "${UPLOAD_DIR}"
BACKUP_ROOT="${APP_DIR}/backups/uploads"
mkdir -p "${BACKUP_ROOT}"
chmod 700 "${BACKUP_ROOT}"
BACKUP_FILE="${BACKUP_ROOT}/uploads-before-sync-${SYNC_ID}.tar.gz"

echo "正在备份远程上传目录：${BACKUP_FILE}"
tar -czf "${BACKUP_FILE}" -C "${UPLOAD_DIR}" .
[[ -s "${BACKUP_FILE}" ]] || die "远程上传目录备份为空。"

echo "正在同步上传文件"
tar --no-same-owner -xzf "${ARCHIVE}" -C "${UPLOAD_DIR}"
chown -R "${SERVICE_USER}:${SERVICE_GROUP}" "${UPLOAD_DIR}"
find "${UPLOAD_DIR}" -type d -exec chmod 755 {} +
find "${UPLOAD_DIR}" -type f -exec chmod 644 {} +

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
[[ "${health_ok}" -eq 1 ]] || die "上传同步后健康检查失败：${health_body:-<空>}"

FILE_COUNT="$(find "${UPLOAD_DIR}" -type f | wc -l)"
rm -f "${ARCHIVE}"

echo "上传文件同步成功。"
echo "同步编号：${SYNC_ID}"
echo "远程文件数量：${FILE_COUNT}"
echo "回滚备份：${BACKUP_FILE}"
echo "健康检查：${health_body}"
