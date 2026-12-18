# 权限模型与整改约定

本文档记录当前项目的权限边界、角色基线、会话失效策略以及后续新增权限时的维护规则。

## 1. 总体原则

- **角色只作为权限集合**：业务代码不得通过 `admin`、`editor`、`author` 等角色名判断功能权限。
- **权限标识是唯一功能授权依据**：后端使用 `@PreAuthorize("@ss.hasPermi('xxx')")` 或 `SecurityUtils.hasPermi("xxx")`，前端使用 `checkPermi`、`v-hasPermi`。
- **用户 ID 1 是系统管理员兜底**：`SysPermissionService` 为 `user_id = 1` 注入 `*:*:*`。`admin` 角色本身不等价于超级管理员权限，也不要在业务代码里依赖它。
- **匿名接口必须显式声明**：公开接口使用 `@Anonymous`，不再通过全局 `/blog/**` 放行。
- **个人数据必须有所有权校验**：个人资源按 `user_id` 比对，NULL 所有者不能默认放行。公共知识点等共享资源必须在设计上明确为公共数据，并使用独立维护权限。

## 2. 接口权限分层

| 类型 | 适用场景 | 识别方式 |
| --- | --- | --- |
| 公开匿名接口 | 文章列表/详情、分类树、公开评论、公开试卷、验证码等 | 方法或控制器显式 `@Anonymous` |
| 登录后个人接口 | 我的文章、点赞收藏、错题本、个人笔记、个人知识点 | `@PreAuthorize("isAuthenticated()")` + 本人数据校验 |
| 功能权限接口 | 后台管理、内容维护、爬取、导出、配置修改 | `@PreAuthorize("@ss.hasPermi('模块:资源:动作')")` |
| 行级补充判断 | 同一接口中区分“本人可操作”与“全局可操作” | 权限标识 + `Objects.equals(record.getUserId(), currentUserId)` |

### 公开接口

- 公开业务接口必须一个一个标注 `@Anonymous`，不能依赖路径通配放行。
- `SecurityConfig` 不再全局开放 `/blog/**`、`/druid/**` 和 Swagger 路径。
- Druid 监控页和 Swagger 默认关闭，本地排障时通过环境变量显式开启。
- 邮箱测试发送、API 文档查询、代码生成建表等高风险操作禁止匿名访问。

## 3. 权限匹配语义

后端 `SecurityUtils.hasPermi` / `PermissionService.hasPermi` 与前端 `checkPermi` / `v-hasPermi` 统一支持：

1. `*:*:*`：全部权限；
2. `PatternMatchUtils.simpleMatch` 风格的 `*` 通配，例如 `blog_article:*`；
3. 精确匹配；
4. 权限字符串前后空白会被忽略。

前端共享匹配实现位于 `frontend/packages/shared/src/utils/permission.js`，不要在页面中另写 `permissions.includes(...)`。新增权限仍应优先使用精确标识，避免使用过宽通配符。

## 4. 所有权与数据权限边界

- **业务所有权**：博客文章、申论笔记、错题等用户私有数据，用 `user_id` 判断本人是否有权读写；非本人且没有全局权限时必须拒绝。
- **NULL 所有者**：除明确设计的公共资源外，`user_id IS NULL` 不能视为“人人可改”。相应判断统一使用 `Objects.equals(record.getUserId(), currentUserId)`。
- **公共知识点**：`xingce_knowledge_point.user_id IS NULL` 表示公共大纲。修改公共节点要求 `study:xingce:knowledge:public:manage`；个人节点仍允许本人或 `user_id = 1` 维护。
- **部门 DataScope**：若依的 `@DataScope` 用于系统管理中的部门数据范围，不与业务模块的个人所有权混用。

## 5. 角色基线

迁移脚本：`sql/20261218_permission_governance.sql`。授权按 `role_key` 关联，避免在其他环境硬编码角色 ID。

| 角色 | 基线权限 | 明确不授予 |
| --- | --- | --- |
| `admin`（通常仅 `user_id = 1`） | 通过系统管理员兜底获得 `*:*:*` | 不依赖角色名做业务判断 |
| `common` | 登录、个人学习与博客互动 | 后台管理与内容维护权限 |
| `author` | 本人文章查询/新增/修改/删除/导出、公共知识点维护 | 文章全局管理、AI 配置、他人内容管理 |
| `editor` | 全部文章管理、评论管理、订阅源、学习内容与爬取、公共知识点维护 | AI 配置、API 文档、代码生成建表、封禁邮件测试 |

其中：

- `blog_article:article:manage:all`：查看、编辑、删除、导出全部用户文章。
- `blog_comment:comment:remove`：管理并删除任意评论；本人评论仍可删除自己的评论。
- `study:xingce:knowledge:public:manage`：维护公共知识点大纲。
- `blog:mail:test`、`apiDoc:doc:*`、`tool:gen:createTable`：仅通过菜单授权给明确需要的管理角色，默认不进入 `author` / `editor` 基线。

## 6. 会话失效策略

权限在登录时加载到 Redis 的 `login_tokens:*` 会话中，修改后必须失效旧会话：

- 用户被修改、删除、重置密码、停用、重新分配角色：失效该用户全部会话。
- 角色权限、数据范围、状态变化，或角色用户增删：失效受影响的用户会话。
- 菜单权限标识被修改：失效全部用户会话。
- 用户通过个人中心修改密码：失效该用户的其他会话，保留当前会话。
- 邮箱验证码重置密码：失效该用户全部会话。

SQL 迁移直接修改权限表时不会自动触发 Java 会话失效。执行迁移后应让在线用户重新登录，或按运维流程清理 `login_tokens:*` 会话。

## 7. 新增或调整权限的流程

1. 在控制器的权限标识中确定 `模块:资源:动作`，例如 `study:xingce:question:edit`。
2. 在 `sys_menu` 增加对应菜单或按钮节点，父节点应归属对应目录/页面。
3. 新增幂等 SQL 迁移文件（`sql/YYYYMMDD_*.sql`），同时同步 `sql/ruoyi.sql`。
4. 按角色基线使用 `role_key` 授权，不硬编码角色 ID。
5. 前端同步使用 `checkPermi` / `v-hasPermi`，不要写 `checkRole` 或 `roles.includes(...)`。
6. 执行一致性检查：

```bash
python scripts/check-permission-consistency.py
```

脚本会检查：

- 后端使用的权限标识是否全部存在于 `sys_menu` 定义中；
- Java 业务模块是否残留 `@ss.hasRole` / `SecurityUtils.hasRole`；
- 前端业务视图中是否残留 `checkRole` / `v-hasRole`；
- 菜单中存在但后端暂未扫描到的权限作为警告列出，便于确认是否只供前端或框架使用。

## 8. 当前菜单同步清单

迁移新增了 `2100`-`2122` 菜单/按钮节点，覆盖：

- 行测试卷、材料、题目增删改；
- 公共知识点维护；
- 行测/申论爬取与申论重清洗；
- 文章全局管理；
- 封禁邮件测试；
- API 接口文档菜单及 CRUD/导出；
- 代码生成建表权限。
