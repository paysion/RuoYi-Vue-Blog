# CLAUDE.md

本文件为在该仓库中工作的 AI 编码助手提供项目背景和开发约束。

## 项目概述

本项目基于 **RuoYi-Vue v3.9.2** 二次开发的个人博客与学习系统。平台能力（用户、角色、菜单、权限、日志、代码生成等）继续沿用若依；业务代码已拆分为独立的博客模块和学习模块，接口路径与数据库基线保持兼容。

## 技术栈

### 后端

- Java 17、Spring Boot 4.0.3
- 原生 MyBatis + PageHelper（不使用 MyBatis-Plus）
- Druid、Redis、Redisson
- MySQL 5.7+
- JWT、kaptcha
- Maven 多模块

### 前端

- Vue 3.5、Vite 7
- Vue Router 4、Pinia、Element Plus
- Axios
- pnpm workspace
- 管理端与门户端两个独立应用，共享 API、HTTP、工具和主题样式

本机默认 JDK 可能是 1.8，但本项目要求 JDK 17；本机常见路径为 `D:\Environment\jdk-17`。

## 项目约束

- 注释和面向用户的文案以中文为主，修改既有文件时保持周围风格，不要把注释切换为英文。
- 后端持久层必须使用原生 MyBatis XML，不要重新引入 MyBatis-Plus，也不要优先使用 `@Select` 等注解 SQL。
- 平台模块不得反向依赖业务模块：`ruoyi-framework`、`ruoyi-system`、`ruoyi-common`、`ruoyi-quartz`、`ruoyi-generator` 不能依赖 `ruoyi-blog` 或 `ruoyi-study`。
- 业务模块遵循 `controller / service / service.impl / mapper / domain` 分层；Controller 返回 `AjaxResult`、`TableDataInfo` 等若依既有响应结构。
- 数据库初始化与最新基线统一使用 `sql/ruoyi.sql`，新环境直接导入；不要在不了解表结构的情况下凭空写迁移 SQL。
- `blog_article` 的 `del_fla` 字段已移除，不要重新引入这个拼写错误或旧软删除逻辑。
- 博客图片统一走 `com.ruoyi.common.storage.ImageStorageService`，本地与 COS 实现放在 `ruoyi-framework`；业务模块不要直接依赖腾讯云 COS SDK。
- 数据库和文章正文中的图片只保存 `/media/<objectKey>`（必要时 URL 编码），不要写入 COS 临时域名；访问域名由 `ruoyi.storage.cos.public-base-url` 决定。
- 前端通用 API、请求层、工具和主题样式放在 `frontend/packages/shared`，不要复制到两个应用中。
- 跨管理端、门户端的链接统一通过各自 `src/utils/appUrls.ts` 生成，不要硬编码域名或管理端前缀。
- 前端新代码直接使用 Pinia；管理端为兼容旧代码保留 `@/stores/compat.ts`，不要继续扩散兼容层依赖。
- 代码生成器只保留 Vue 3 + Element Plus（JavaScript / TypeScript）模板，不新增或恢复 Vue 2 / Element UI 模板。

## 常用命令

### 后端（项目根目录）

```powershell
# 全量测试
mvn test

# 全量打包（跳过测试）
mvn -DskipTests package

# 启动 admin
mvn -pl ruoyi-admin -am spring-boot:run
```

也可以直接在 IDE 中运行主类 `com.ruoyi.RuoYiApplication`。默认后端端口为 `8086`。

### 前端（项目根目录下的 frontend/）

```powershell
cd frontend
pnpm install

pnpm dev:admin       # 管理端：http://localhost:8080/admin/
pnpm dev:portal      # 门户端：http://localhost:8081/

pnpm build:admin     # 输出到 frontend/dist/admin
pnpm build:portal    # 输出到 frontend/dist/portal
pnpm typecheck
```

开发代理统一把 `VITE_BASE_API`（默认 `/dev-api`）转发到 `http://localhost:8086`。

### 数据库与运行配置

- 初始化脚本及说明：`sql/ruoyi.sql`、`sql/README.md`
- 后端配置：`ruoyi-admin/src/main/resources/application.yml`，搜索 `【填写】` 定位必填项
- 上传路径：`ruoyi.profile`，默认 `D:/ruoyi/uploadPath`
- 图片存储：`ruoyi.storage.type`（`local` / `cos`），COS 使用 `COS_*` 环境变量；旧图片迁移使用 `RUOYI_MEDIA_MIGRATION_ENABLED` / `RUOYI_MEDIA_MIGRATION_APPLY`
- 图片公共路径：`/media/<objectKey>`，后端 `/media/**` 302 到当前存储；`/profile/**` 仅保留旧本地资源
- 默认管理员：`admin / admin123`
- 管理端 IP 白名单：`application.yml` 末尾的 `admin.allowed-ips`

## 模块结构

### 后端

```text
ruoyi (父 POM)
├── ruoyi-admin        # 启动类、应用配置、API 文档、若依平台管理控制器
├── ruoyi-blog         # 博客业务：article、comment、notification、ai、common
├── ruoyi-study        # 学习业务：people、shenlun、xingce、common
├── ruoyi-framework    # 安全、Web、数据源、Redisson、图片存储实现（local / COS）等框架能力
├── ruoyi-system       # 若依系统管理
├── ruoyi-common       # 通用工具、注解、枚举
├── ruoyi-quartz       # 定时任务
└── ruoyi-generator    # 代码生成器
```

只有 `ruoyi-admin` 是可启动的聚合模块。业务代码修改应放到对应业务 Maven 模块，不要再把博客/学习业务堆进 `ruoyi-admin`。

### 前端

```text
frontend/
├── apps/
│   ├── admin/         # 管理端：Vue 3 + Vite + Element Plus + Pinia，基础路径 /admin/
│   └── portal/        # 博客与学习门户：基础路径 /
├── packages/
│   └── shared/        # API、HTTP、共享工具、Markdown 样式等
├── package.json
├── pnpm-workspace.yaml
└── tsconfig.base.json
```

- 管理端动态菜单组件根路径是 `apps/admin/src/views/`；数据库菜单 `component` 需要与此目录对应。
- 门户端路由与视图都在 `apps/portal/src/`，不要重新混入管理端页面。
- 旧版 Vue 2 前端目录已废弃并移除，不要再恢复或向其中添加代码。

## 开发与验证

1. 先确认改动属于博客、学习还是平台层，并放到正确模块。
2. 涉及接口时同步检查权限标识、请求路径、响应结构和前端 API 封装。
3. 涉及表结构时先核对 `sql/ruoyi.sql` 和现有实体/Mapper，再给出迁移方案。
4. 后端至少执行 `mvn test` 与 `mvn -DskipTests package`。
5. 前端至少执行 `pnpm build:admin`、`pnpm build:portal`、`pnpm typecheck`。
6. 涉及登录、动态菜单、上传、跨应用跳转、编辑器或 WebSocket 等运行时行为时，需要连接真实 MySQL + Redis 做启动联调。

## 优先阅读文件

- `README.md`：项目概览、快速启动
- `CONFIG.md`：本地环境与配置
- `deploy/README.md`：发布与 Nginx 路由约定
- `ruoyi-admin/src/main/resources/application.yml`：后端运行配置
- `ruoyi-blog/src/main/java/com/ruoyi/blog/`：博客业务
- `ruoyi-study/src/main/java/com/ruoyi/study/`：学习业务
- `frontend/README.md`：前端 workspace 与环境变量
