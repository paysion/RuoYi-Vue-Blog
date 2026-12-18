# 前端 Workspace

前端使用 pnpm workspace 管理，管理端与门户端分离，但共享 API、HTTP 客户端、工具和主题样式。

## 目录

```text
apps/
├── admin/             # 管理端应用：Vue 3 + Vite + Element Plus + Pinia
└── portal/            # 博客门户：Vue 3 + Vite + Element Plus + Pinia
packages/
└── shared/            # 两端共享的 API 封装、请求层、工具和样式
```

## 常用命令

在 `frontend/` 目录执行：

```powershell
pnpm install
pnpm dev:admin       # http://localhost:8080/admin/
pnpm dev:portal      # http://localhost:8081/
pnpm build:admin     # 输出到 frontend/dist/admin
pnpm build:portal    # 输出到 frontend/dist/portal
pnpm typecheck
```

## 环境变量

### 管理端 `apps/admin/.env.*`

| 变量 | 说明 |
| --- | --- |
| `VITE_APP_TITLE` | 页面标题 |
| `VITE_APP_BASE` | 管理端部署路径，默认 `/admin/` |
| `VITE_BASE_API` | 后端 API 前缀 |
| `VITE_API_TARGET` | 开发代理目标 |
| `VITE_PORT` | 开发端口 |
| `VITE_PORTAL_BASE` | 门户端地址；开发环境为 `http://localhost:8081/`，生产默认 `/` |

### 门户端 `apps/portal/.env.*`

| 变量 | 说明 |
| --- | --- |
| `VITE_APP_TITLE` | 页面标题 |
| `VITE_APP_BASE` | 门户部署路径，默认 `/` |
| `VITE_BASE_API` | 后端 API 前缀 |
| `VITE_API_TARGET` | 开发代理目标 |
| `VITE_PORT` | 开发端口 |
| `VITE_ADMIN_BASE` | 管理端地址；开发环境为 `http://localhost:8080/admin/`，生产默认 `/admin/` |

跨应用链接统一使用 `src/utils/appUrls.ts`，不要直接在页面里硬编码 `/admin/` 或站点域名。

## 代码生成器约定

后端代码生成器只提供 Vue 3 + Element Plus 的 JavaScript 和 TypeScript 模板。生成后的前端文件按以下位置放置：

- `vue/views/{module}/{business}/index.vue` → `apps/admin/src/views/{module}/{business}/index.vue`
- `vue/api/{module}/{business}.js|ts` → `packages/shared/src/api/{module}/{business}.js|ts`
- `vue/types/api/{module}/{business}.ts` → `apps/admin/src/types/api/{module}/{business}.ts`

生成模板已经使用 `@shared/api`、`@shared/http/request` 和管理端提供的 `proxy.useDict`、基础类型及常用 Element Plus 图标，不需要再安装 Vuex、自动导入插件或旧版树选择组件。
## 相关约定

- 通用 API、请求层和工具放到 `packages/shared`，不要复制到两个应用里。
- 管理端使用 `@/stores/compat` 兼容旧 `$store` / `mapGetters` 写法，新代码优先直接使用 Pinia store。
- 门户端和管理端共用同一个后端和 JWT；仅角色为 `common` / `ROLE_DEFAULT` 的用户访问管理端时会自动跳回门户。
