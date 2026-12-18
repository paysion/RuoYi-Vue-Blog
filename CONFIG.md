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

### 1. MySQL

默认连接 `127.0.0.1:3306`，填写数据库名、用户名和密码。首次部署先按 [`sql/README.md`](sql/README.md) 导入数据库，基线文件为 `sql/ruoyi.sql`。

### 2. Redis

默认连接 `127.0.0.1:6379`。若使用密码或非默认地址，请同步修改 Redisson 与 Spring Redis 配置。

### 3. 邮箱

用于注册验证码、密码重置等邮件功能，按你的邮件服务商配置 SMTP 地址、账号、密码和发件人。

### 4. 上传路径

`ruoyi.profile` 默认是 `D:/ruoyi/uploadPath`。

> **图片资源问题**：如果图片显示不了，请先将文件里的 `uploadPath` 资源全部放到 `D:/ruoyi/uploadPath`，或修改 yml 中的 `uploadPath` 到实际目录。

### 5. 服务端口与管理端白名单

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
