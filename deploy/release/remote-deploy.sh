#!/usr/bin/env bash
set -Eeuo pipefail

# 这些默认值与 release.env 保持一致。
# 本地脚本调用时会传入实际配置。
APP_DIR="/opt/ruoyi-blog"
RELEASE_ID=""
SERVICE_NAME="ruoyi-blog"
SERVICE_USER="ubuntu"
SERVICE_GROUP="ubuntu"
HEALTH_URL="http://127.0.0.1:8086/captchaImage"
HEALTH_EXPECTED_CODE=200
HEALTH_RETRIES=45
HEALTH_INTERVAL_SECONDS=2
KEEP_BACKUPS=5
ARCHIVE=""

usage() {
    cat <<'EOF'
用法：
  sudo bash remote-deploy.sh \
    --archive /tmp/ruoyi-blog.tar.gz \
    --release-id 20261216-120000-a1b2c3d \
    [--app-dir /opt/ruoyi-blog] \
    [--service ruoyi-blog] \
    [--service-user ubuntu] \
    [--service-group ubuntu] \
    [--health-url http://127.0.0.1:8086/captchaImage] \
    [--health-expected-code 200] \
    [--health-retries 45] \
    [--health-interval 2] \
    [--keep-backups 5]
EOF
}

die() {
    echo "错误：$*" >&2
    return 1
}

# 解析本地脚本传入的参数。
while [[ $# -gt 0 ]]; do
    case "$1" in
        --archive)
            ARCHIVE="${2:-}"
            shift 2
            ;;
        --release-id)
            RELEASE_ID="${2:-}"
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
        --keep-backups)
            KEEP_BACKUPS="${2:-}"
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

[[ "${EUID}" -eq 0 ]] ||
    die "请使用 root 运行，或者为当前用户配置免密 sudo。"
[[ -n "${ARCHIVE}" && -f "${ARCHIVE}" ]] ||
    die "没有找到发布包：${ARCHIVE}"
[[ "${RELEASE_ID}" =~ ^[0-9A-Za-z._-]+$ ]] ||
    die "发布版本号格式不正确：${RELEASE_ID}"
[[ "${APP_DIR}" = /* ]] ||
    die "应用目录 APP_DIR 必须是绝对路径。"
[[ "${HEALTH_RETRIES}" =~ ^[0-9]+$ ]] ||
    die "健康检查重试次数必须是数字。"
[[ "${HEALTH_EXPECTED_CODE}" =~ ^[0-9]+$ ]] ||
    die "健康检查期望状态码必须是数字。"
[[ "${HEALTH_INTERVAL_SECONDS}" =~ ^[0-9]+$ ]] ||
    die "健康检查间隔必须是数字。"
[[ "${KEEP_BACKUPS}" =~ ^[0-9]+$ ]] ||
    die "备份保留数量必须是数字。"

# 检查部署所需的 Linux 命令是否存在。
for command_name in curl find getent install sort systemctl tail tar; do
    command -v "${command_name}" >/dev/null 2>&1 ||
        die "服务器缺少命令：${command_name}"
done

# 检查服务用户、用户组和 systemd 服务是否正确。
id "${SERVICE_USER}" >/dev/null 2>&1 ||
    die "服务用户不存在：${SERVICE_USER}"
getent group "${SERVICE_GROUP}" >/dev/null 2>&1 ||
    die "服务用户组不存在：${SERVICE_GROUP}"
systemctl cat "${SERVICE_NAME}" >/dev/null 2>&1 ||
    die "systemd 服务不存在：${SERVICE_NAME}"

# 创建目录。config 和 uploads 只确保存在，本脚本不会覆盖它们。
mkdir -p \
    "${APP_DIR}" \
    "${APP_DIR}/app" \
    "${APP_DIR}/config" \
    "${APP_DIR}/uploads" \
    "${APP_DIR}/backups"

stage_dir="$(mktemp -d "${APP_DIR}/.staging.XXXXXX")"
backup_dir="${APP_DIR}/backups/${RELEASE_ID}"
mkdir -p "${backup_dir}"

# 无论成功还是失败，都清理临时解压目录。
cleanup_stage() {
    rm -rf "${stage_dir}"
}
trap cleanup_stage EXIT

echo "正在解压发布包：${ARCHIVE}"
tar -xzf "${ARCHIVE}" -C "${stage_dir}"

[[ -s "${stage_dir}/app/ruoyi-admin.jar" ]] ||
    die "发布包中缺少 app/ruoyi-admin.jar"
[[ -s "${stage_dir}/frontend/index.html" ]] ||
    die "发布包中缺少门户端 frontend/index.html"
[[ -s "${stage_dir}/frontend/admin/index.html" ]] ||
    die "发布包中缺少管理端 frontend/admin/index.html"

# 记录替换前的状态，健康检查失败时用于回滚。
had_app=0
had_frontend=0
rollback_available=0

if [[ -e "${APP_DIR}/app" || -L "${APP_DIR}/app" ]]; then
    had_app=1
fi
if [[ -e "${APP_DIR}/frontend" || -L "${APP_DIR}/frontend" ]]; then
    had_frontend=1
fi
if [[ "${had_app}" -eq 1 || "${had_frontend}" -eq 1 ]]; then
    rollback_available=1
fi

# 如果新版本启动失败，恢复旧 JAR、旧前端并重启服务。
rollback() {
    (( rollback_available == 1 )) || return 0

    echo "发布失败，正在回滚版本：${RELEASE_ID}" >&2
    set +e

    if [[ "${had_app}" -eq 1 && -e "${backup_dir}/app.old" ]]; then
        rm -rf "${APP_DIR}/app"
        mv "${backup_dir}/app.old" "${APP_DIR}/app"
    elif [[ "${had_app}" -eq 0 ]]; then
        rm -rf "${APP_DIR}/app"
    fi

    if [[ "${had_frontend}" -eq 1 && -e "${backup_dir}/frontend.old" ]]; then
        rm -rf "${APP_DIR}/frontend"
        mv "${backup_dir}/frontend.old" "${APP_DIR}/frontend"
    elif [[ "${had_frontend}" -eq 0 ]]; then
        rm -rf "${APP_DIR}/frontend"
    fi

    systemctl restart "${SERVICE_NAME}" || true
}

# 任何命令异常退出时，都进入回滚流程。
on_error() {
    local exit_code=$?
    trap - ERR
    set +e
    rollback
    journalctl -u "${SERVICE_NAME}" -n 60 --no-pager 2>/dev/null || true
    exit "${exit_code}"
}
trap on_error ERR

# 先把旧版本移动到备份目录，再放入新版本。
# config 和 uploads 不在替换范围内。
if [[ "${had_app}" -eq 1 ]]; then
    mv "${APP_DIR}/app" "${backup_dir}/app.old"
fi
if [[ "${had_frontend}" -eq 1 ]]; then
    mv "${APP_DIR}/frontend" "${backup_dir}/frontend.old"
fi

mkdir -p "${APP_DIR}/app"
install -o "${SERVICE_USER}" -g "${SERVICE_GROUP}" -m 0644 \
    "${stage_dir}/app/ruoyi-admin.jar" \
    "${APP_DIR}/app/ruoyi-admin.jar"

mv "${stage_dir}/frontend" "${APP_DIR}/frontend"
find "${APP_DIR}/frontend" -type d -exec chmod 755 {} +
find "${APP_DIR}/frontend" -type f -exec chmod 644 {} +
chown -R "${SERVICE_USER}:${SERVICE_GROUP}" \
    "${APP_DIR}/app" \
    "${APP_DIR}/frontend"

# 重启服务后，循环访问健康检查地址，确认后端和新前端确实可用。
echo "正在重启服务：${SERVICE_NAME}"
systemctl restart "${SERVICE_NAME}"

health_ok=0
echo "正在检查服务状态：${HEALTH_URL}"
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
    die "健康检查重试 ${HEALTH_RETRIES} 次后仍然失败。最后响应：${health_body:-<空>}"
    exit 1
fi

trap - ERR
echo "版本 ${RELEASE_ID} 健康检查通过：${health_body}"

# 只保留最近的若干份备份，避免服务器磁盘被旧版本占满。
if [[ "${KEEP_BACKUPS}" -ge 0 ]]; then
    find "${APP_DIR}/backups" -mindepth 1 -maxdepth 1 -type d -printf '%f\n' |
        sort -r |
        tail -n "+$((KEEP_BACKUPS + 1))" |
        while IFS= read -r old_release; do
            rm -rf "${APP_DIR}/backups/${old_release}"
        done
fi

rm -f "${ARCHIVE}"
echo "发布完成，应用目录：${APP_DIR}"
