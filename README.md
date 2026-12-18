<div align="center">

# 个人博客系统

### 基于 RuoYi-Vue 二次开发的前后端分离博客

![](https://img.shields.io/badge/Spring%20Boot-4.x-brightgreen)
![](https://img.shields.io/badge/Java-17-orange)
![](https://img.shields.io/badge/MySQL-5.7%2B-orange)
![](https://img.shields.io/badge/Redis-6.x-red)
![](https://img.shields.io/badge/Vue-3.5-42b883)
![](https://img.shields.io/badge/Vite-7-646cff)

</div>

---

## 项目简介

本项目基于 RuoYi-Vue 二次开发，保留若依的用户、权限、菜单、日志、代码生成等平台能力，同时将业务拆成独立的博客模块和学习模块。

当前重构目标：

- 后端保持模块化单体，按业务边界拆 Maven 模块，接口与数据库结构不变。
- 持久层统一使用原生 MyBatis + PageHelper，不再引入 MyBatis-Plus。
- 前端拆为管理端、门户端和共享包，使用 Vue 3 + Vite + Element Plus + Pinia。

## 技术栈

| 分类 | 技术 |
| --- | --- |
| 后端 | Java 17、Spring Boot 4.x、MyBatis、PageHelper、Druid、Redis、Redisson |
| 数据库 | MySQL 5.7+ |
| 前端 | Vue 3.5、Vite 7、Vue Router 4、Pinia、Element Plus、Axios |
| 前端工程 | pnpm workspace |
| 鉴权 | JWT、kaptcha |

## 模块结构

### 后端

```text
RuoYi-Vue-Blog/
├── ruoyi-admin/       # 启动类、应用配置、API 文档、若依平台管理控制器
├── ruoyi-blog/        # 博客业务：文章、分类、标签、评论、通知、AI、邮件/密码重置
├── ruoyi-study/       # 学习业务：行测、申论、人民时评、学习工作台
├── ruoyi-framework/   # 安全、Web、数据源、Redisson 等框架能力
├── ruoyi-system/      # 若依系统管理
├── ruoyi-common/      # 通用工具、注解、枚举
├── ruoyi-quartz/      # 定时任务
└── ruoyi-generator/   # 代码生成器
```

模块依赖保持单向：平台模块不依赖 `ruoyi-blog` / `ruoyi-study`，只有可启动的 `ruoyi-admin` 聚合业务模块。

### 前端

```text
frontend/
├── apps/
│   ├── admin/         # 管理端，默认部署在 /admin/，开发端口 8080
│   └── portal/        # 博客门户，默认部署在 /，开发端口 8081
├── packages/
│   └── shared/        # API、HTTP、共享工具和主题样式
├── package.json
├── pnpm-workspace.yaml
└── tsconfig.base.json
```

## 核心功能

| 模块 | 功能 |
| --- | --- |
| 博客管理 | 文章发布/编辑/删除、草稿箱、分类、标签、公开/私有权限 |
| 用户系统 | 邮箱注册、验证码登录、设备锁、个人主页 |
| 评论系统 | 评论、回复、审核、隐藏、点赞 |
| 学习工作台 | 行测刷题、错题本、申论阅读与批注、学习素材 |
| 人民时评 | 订阅源抓取、报纸式阅读、正文标记与批注 |
| AI 助手 | 文章摘要、写作对话、DeepSeek 配置 |

## 快速启动

### 1. 初始化后端

1. 按 [`sql/README.md`](sql/README.md) 的顺序导入 SQL。
2. 配置 `ruoyi-admin/src/main/resources/application.yml` 中的 MySQL、Redis、邮箱和上传路径。
3. 启动 Redis 与 MySQL。
4. 运行 `com.ruoyi.RuoYiApplication`，或在根目录执行：

```powershell
mvn -pl ruoyi-admin -am spring-boot:run
```

默认后端端口为 `8086`。

### 2. 启动前端

```powershell
cd frontend
pnpm install
pnpm dev:admin   # http://localhost:8080/admin/
pnpm dev:portal  # http://localhost:8081/
```

开发环境通过 Vite 代理把 `/dev-api` 转发到 `http://localhost:8086`。

### 3. 构建与检查

```powershell
# 后端
mvn test
mvn -q -DskipTests package

# 前端
cd frontend
pnpm build:admin    # -> frontend/dist/admin
pnpm build:portal   # -> frontend/dist/portal
pnpm typecheck
```

## 部署说明

生产构建结果分别位于 `frontend/dist/portal` 和 `frontend/dist/admin`。发布脚本会把它们组装为：

```text
frontend/          # 门户端，站点根路径 /
frontend/admin/    # 管理端，/admin/
```

完整的发布、数据库迁移和上传文件同步流程见 [`deploy/README.md`](deploy/README.md)。

## 相关文档

- [`CONFIG.md`](CONFIG.md)：本地配置与登录说明
- [`CLAUDE.md`](CLAUDE.md)：仓库开发约定
- [`frontend/README.md`](frontend/README.md)：前端 workspace 说明
- [`deploy/README.md`](deploy/README.md)：部署与运维说明
