# 配置文件说明

## 环境要求

- JDK 17
- Maven 3.6+
- MySQL 5.7+
- Redis 6.x+
- Node.js 22
- pnpm 11（推荐通过 `corepack enable` 启用）

## 后端配置

配置文件位置：

`ruoyi-admin/src/main/resources/application.yml`

在此文件内搜索 `【填写】`，按提示配置。

本机开发建议使用项目根目录的 `.env` 覆盖环境变量：复制 `.env.example` 为 `.env`（已被 Git 忽略）并填写，IDEA 运行 `RuoYiApplication` 时加载该文件即可。日常本地开发保持 `RUOYI_STORAGE_TYPE=local`；要在本机验证 COS 时再改成 `cos` 并填写 `COS_SECRET_ID` / `COS_SECRET_KEY`。

### 1. MySQL

默认连接 `127.0.0.1:3306`，填写数据库名、用户名和密码。首次部署先按 [`sql/README.md`](sql/README.md) 导入数据库，基线文件为 `sql/ruoyi.sql`。

### 2. Redis

默认连接 `127.0.0.1:6379`。若使用密码或非默认地址，请同步修改 Redisson 与 Spring Redis 配置。

### 3. 邮箱

用于注册验证码、密码重置等邮件功能，按你的邮件服务商配置 SMTP 地址、账号、密码和发件人。

### 4. 上传路径

`ruoyi.profile` 默认是 `D:/ruoyi/uploadPath`，用于保存非图片附件、本地模式图片，以及旧 `/profile/...` 图片。

> **图片资源问题**：如果图片显示不了，请先将文件里的 `uploadPath` 资源全部放到 `D:/ruoyi/uploadPath`，或修改 yml 中的 `uploadPath` 到实际目录。

### 5. 图片存储（本地 / 腾讯云 COS）

博客图片统一通过 `ImageStorageService` 存储，业务数据只保存与域名无关的 `/media/<objectKey>` 路径，实际地址由后端 `/media/**` 临时跳转（302）到当前存储。

- 本地开发默认使用 `local`，图片写入 `ruoyi.profile`。
- 生产环境使用 `cos`，图片写入腾讯云 COS，浏览器上传仍由后端代理，不暴露密钥。
- 以后备案域名下来，只需修改 `COS_PUBLIC_BASE_URL` 并重启，不需要改数据库和文章内容。

常用环境变量（生产环境可写入服务器 `/opt/ruoyi-blog/config/ruoyi.env`）：

| 变量 | 说明 | 默认值 |
| --- | --- | --- |
| `RUOYI_STORAGE_TYPE` | 存储类型：`local` 或 `cos`；生产 profile 默认 `cos` | `local` |
| `RUOYI_STORAGE_MAX_IMAGE_SIZE` | 单张图片最大字节数 | `8388608` |
| `COS_BUCKET` | COS 存储桶 | `pasion-blog-1304846545` |
| `COS_REGION` | COS 地域 | `ap-shanghai` |
| `COS_SECRET_ID` | 腾讯云 SecretId（禁止提交到仓库） | 空 |
| `COS_SECRET_KEY` | 腾讯云 SecretKey（禁止提交到仓库） | 空 |
| `COS_PUBLIC_BASE_URL` | 图片访问域名；以后更换备案域名只改这里 | `https://pasion-blog-1304846545.cos.ap-shanghai.myqcloud.com` |
| `COS_PUBLIC_READ` | 上传时是否设置公共读 ACL | `true` |
| `RUOYI_MEDIA_MIGRATION_ENABLED` | 是否启用旧 `/profile/...` 图片迁移 | `false` |
| `RUOYI_MEDIA_MIGRATION_APPLY` | 迁移是否真正上传并写库；`false` 仅演练 | `false` |

`type=cos` 时如果缺少 `COS_SECRET_ID`、`COS_SECRET_KEY`、`COS_BUCKET`、`COS_REGION` 或 `COS_PUBLIC_BASE_URL`，应用会直接启动失败，不会静默回退本地存储。

#### 旧图片迁移

1. 先备份数据库和 `ruoyi.profile` 对应的本地上传目录。
2. 配置 `RUOYI_STORAGE_TYPE=cos` 及 COS 环境变量，`RUOYI_MEDIA_MIGRATION_ENABLED=true`、`RUOYI_MEDIA_MIGRATION_APPLY=false` 启动一次，查看日志中的可迁移数量、缺失文件和校验失败数量。
3. 确认无误后设置 `RUOYI_MEDIA_MIGRATION_APPLY=true` 再启动一次，把 `/profile/...` 上传为 `legacy/...` 并回写为 `/media/legacy/...`。
4. 迁移结束后关闭 `RUOYI_MEDIA_MIGRATION_ENABLED`。本地原文件不会删除，建议至少保留一个发布周期用于回滚。

迁移只处理数据库字段中的精确 `/profile/...` 引用（含 `http://旧域名/profile/...`），找不到文件或图片校验失败时会保留原引用并记告警，重复执行是幂等的。

### 6. PDF 转 Word（WPS 开放平台）

PDF 转 Word 通过 WPS 异步转换接口实现，源 PDF 的托管方式取决于 `RUOYI_STORAGE_TYPE`：

- `local`：源 PDF 保存在 `ruoyi.profile` 下，通过 `{WPS_CONVERT_PUBLIC_BASE_URL}/open/pdf-convert/source/{token}.pdf` 提供给 WPS 下载，因此该地址必须是 WPS 可访问的公网后端地址。
- `cos`：源 PDF 上传到 `COS_BUCKET` 的 `tool/pdf-convert/source/` 前缀下，后端生成短时签名 GET 地址交给 WPS，任务结束或失败后自动删除源对象。此模式不需要配置 `WPS_CONVERT_PUBLIC_BASE_URL`。

转换结果仍保存在本地 `ruoyi.profile/tool/pdf-convert/result/`，用户下载时走后端权限校验接口，默认保留 7 天。

常用环境变量：

| 变量 | 说明 | 默认值 |
| --- | --- | --- |
| `WPS_CONVERT_ENABLED` | 是否启用 PDF 转 Word 服务 | `true` |
| `WPS_CONVERT_APP_ID` | WPS 开放平台应用 AppId | 空 |
| `WPS_CONVERT_APP_SECRET` | WPS 开放平台应用 AppSecret（禁止提交到仓库） | 空 |
| `WPS_CONVERT_BASE_URL` | WPS API 地址 | `https://solution.wps.cn` |
| `WPS_CONVERT_PUBLIC_BASE_URL` | 仅 `local` 模式使用的本系统公网后端基础地址 | 空（回退 `RUOYI_DOMAIN`） |
| `WPS_CONVERT_TASK_EXPIRE_MINUTES` | WPS 任务过期时间，也是 COS 源文件临时地址有效期 | `60` |
| `WPS_CONVERT_RESULT_RETENTION_DAYS` | 转换结果本地保留天数 | `7` |

### 7. 服务端口与管理端白名单

- 后端默认端口：`8086`
- 管理端白名单位于 yml 末尾：

```yaml
admin:
  allowed-ips: 127.0.0.1,0:0:0:0:0:0:0:1
```

只有白名单内的 IP 可以访问管理端接口。

## 前端配置

前端位于 `frontend/`，使用 pnpm workspace。管理端与门户端分别维护环境变量：

- 管理端：`frontend/apps/admin/.env.*`
- 门户端：`frontend/apps/portal/.env.*`

启动方式：

```powershell
cd frontend
pnpm install
pnpm dev:admin    # http://localhost:8080/admin/
pnpm dev:portal   # http://localhost:8081/
```

开发环境通过 Vite 将 `/dev-api` 代理到 `http://localhost:8086`。

### 常用环境变量

| 变量 | 说明 |
| --- | --- |
| `VITE_APP_TITLE` | 页面标题 |
| `VITE_APP_BASE` | 应用基础路径；管理端 `/admin/`，门户端 `/` |
| `VITE_BASE_API` | 后端 API 前缀；开发 `/dev-api`，生产 `/prod-api` |
| `VITE_API_TARGET` | 开发代理目标，默认 `http://localhost:8086` |
| `VITE_PORT` | Vite 开发端口 |
| `VITE_PORTAL_BASE` | 管理端访问门户端的基础地址 |
| `VITE_ADMIN_BASE` | 门户端访问管理端的基础地址 |

### 生产构建

```powershell
cd frontend
pnpm build:admin    # 输出 frontend/dist/admin
pnpm build:portal   # 输出 frontend/dist/portal
pnpm typecheck
```

部署时门户端挂载到 `/`，管理端挂载到 `/admin/`。Nginx 路由示例见 [`deploy/README.md`](deploy/README.md)。

## 运行与登录说明

配置完成后启动 MySQL、Redis 和后端，再启动对应的前端应用。

- **管理端**（需在 `admin.allowed-ips` 白名单内访问）
  - 地址：`http://localhost:8080/admin/`
  - 账号：`admin`
  - 密码：`admin123`

- **门户端**
  - 地址：`http://localhost:8081/`
  - 博客账号：`shibeis`
  - 密码：`123123`
