# 人民时评正文标记与批注 — 设计规格（Phase 2）

> 范围：**Phase 2 — 正文标记（加粗/下划线/高亮）+ 侧边栏批注**。Phase 1（抓取 + 报纸式阅读页）已完成。
>
> 日期：2026-08-27 ｜ 模块：`blog_people_daily`（后端 `com.ruoyi.blog_people_daily`，前端 `views/blog_new/views/RenMinArticle.vue`）

## 1. 背景与目标

Phase 1 已落地人民时评的抓取与报纸式阅读页。Phase 2 落地原始需求的另一半：登录用户在阅读页上对**正文文本片段**做加粗/下划线/高亮标记，并在**右侧栏写结构化批注**，均按用户私有持久化，下次打开仍可见。

目标：阅读页从「只读报纸」升级为「可标注的阅读笔记」，标记与批注按 `article_id + user_id` 隔离，符合申论/时评精读场景。

## 2. 范围与非目标

**范围内（Phase 2）**
- 正文标记：选中文字 → 加粗 / 下划线 / 高亮（6 色语义），持久化，重渲染时按偏移复现。
- 侧边栏批注：带语义标签（6 色）的自由条目，增删改 + 排序，持久化。
- 个人私有：所有数据按 `user_id` 隔离，仅登录用户可见自己的。

**非目标（YAGNI，Phase 2 不做）**
- 标记与批注的显式关联（高亮片段 ↔ 批注条目链接）。
- 协同/共享标注、导出笔记、批注点赞/评论。
- admin 端管理标注（纯用户私有数据，无管理视图）。
- 跨文章/跨用户的统计看板。

## 3. 关键决策（已与用户确认）

| 维度 | 决策 | 理由 |
|---|---|---|
| 数据归属 | 个人私有（按 `user_id` 隔离） | 阅读笔记定位，契合 Phase 1 登录门控 |
| 批注结构 | 带标签条目（自由添加，非强制模板） | 灵活 + 保留语义分类，对齐已有图例/高亮色体系 |
| 标记范围 | 高亮（6 色语义）+ 加粗 + 下划线 | 完整实现原始需求 |
| 标记锚定 | 字符偏移（纯文本 [起,止)） | 正文抓取后固定不变，偏移简单可靠 |

## 4. 数据模型 — 两张新表

**`blog_people_marker`（正文标记）**

| 列 | 类型 | 说明 |
|---|---|---|
| id | bigint 自增 | 主键 |
| article_id | bigint | 关联 blog_people_daily.id |
| user_id | bigint | 关联 sys_user.user_id |
| mark_type | varchar(32) | bold / underline / highlight-point / highlight-issue / highlight-evidence / highlight-reason / highlight-meaning / highlight-quote |
| start_offset | int | 清洗后纯文本字符偏移（含） |
| end_offset | int | 偏移（不含） |
| selected_text | varchar(500) | 选中文字（校验用） |
| create_time / update_time | datetime | |

索引 `idx_article_user (article_id, user_id)`。

**`blog_people_annotation`（侧边栏批注）**

| 列 | 类型 | 说明 |
|---|---|---|
| id | bigint 自增 | 主键 |
| article_id | bigint | 关联 |
| user_id | bigint | 关联 |
| tag | varchar(32) | point / issue / evidence / reason / meaning / quote |
| content | varchar(1000) | 批注内容 |
| sort_order | int | 排序 |
| create_time / update_time | datetime | |

索引 `idx_article_user (article_id, user_id)`。

DDL 追加到 `sql/ry_blog_ai.sql` 末尾。`mark_type` / `tag` 取值与前端图例 6 类一致（point=蓝 / issue=紫 / evidence=黄 / reason=灰 / meaning=灰蓝 / quote=棕），加粗 `bold`、下划线 `underline` 为独立标记类型。

## 5. 后端组件（`ruoyi-admin` 下 `com.ruoyi.blog_people_daily`）

沿用若依分层（参考 `blog_comment` 模块），每套 domain/mapper(+XML)/service/impl/controller。

- **`BlogPeopleMarker` / `BlogPeopleAnnotation`** domain：extends BaseEntity，字段如上。`markType`/`tag` 用 String。
- **`BlogPeopleMarkerMapper` + XML**：`selectMarkerList(articleId, userId)`、`insertMarker`、`deleteMarker(id, userId)`。
- **`BlogPeopleAnnotationMapper` + XML**：`selectAnnotationList(articleId, userId)`（按 sort_order）、`insertAnnotation`、`updateAnnotation`、`deleteAnnotation(id, userId)`。
- **`IBlogPeopleMarkerService` / `BlogPeopleMarkerServiceImpl`**、**`IBlogPeopleAnnotationService` / `BlogPeopleAnnotationServiceImpl`**：对应方法，规范注释。
- **`BlogFrontPeopleMarkerController`**（`@RestController @RequestMapping("/blog/renmin/marker")`）：
  - `GET /list/{articleId}` → 当前用户标记列表（`SecurityUtils.getUserId()`）。
  - `POST` → 新增标记（articleId, markType, startOffset, endOffset, selectedText）。
  - `DELETE /{id}` → 删除（校验 user_id 归属）。
- **`BlogFrontPeopleAnnotationController`**（`/blog/renmin/annotation`）：
  - `GET /list/{articleId}` → 当前用户批注列表。
  - `POST` → 新增（tag, content）。
  - `PUT` → 更新（tag, content, sort_order）。
  - `DELETE /{id}` → 删除（校验归属）。

所有接口 `@PreAuthorize("isAuthenticated()")`；user_id 一律从 `SecurityUtils.getUserId()` 取，**不信任前端传入的 user_id**。

## 6. 前端组件（`ruoyi-ui/src/views/blog_new/views/RenMinArticle.vue` + API）

### API（`src/api/blog_article/renmin.js` 追加）
- `listMarkers(articleId)` / `addMarker(data)` / `delMarker(id)`
- `listAnnotations(articleId)` / `addAnnotation(data)` / `updateAnnotation(data)` / `delAnnotation(id)`

### 正文标记交互（左栏）
- 鼠标选中 `.article-content` 内文字 → 选区上方弹**浮动工具栏**：`B` 加粗、`U` 下划线、6 个高亮色块、已有标记时加「清除」。
- 偏移计算：`window.getSelection().getRangeAt(0)` + 遍历文本节点累计字符数，得 `startOffset/endOffset`（相对 `cleanContent` 后的纯文本）。
- 保存：`POST /blog/renmin/marker`，成功后本地 state 更新 + 重渲染。
- 标记应用：遍历 `.article-content` 文本节点，按偏移把 `[start, end)` 包成 `<span>`（bold→`font-weight:700`；underline→`text-decoration:underline`；highlight-*→复用已预置 `.highlight-*` 类）。可叠加（同一段文字可同时加粗+高亮），按偏移分层包裹。
- 取消：选中已标记文字 → 工具栏「清除」→ `DELETE` 该范围所有 marker。

### 批注交互（右栏）
- 顶部保留 6 色图例，下加「＋ 添加批注」按钮 → 弹小表单（选标签 + 输入内容）→ 保存。
- 批注列表从后端加载（当前用户，按 `sort_order`），每条卡片 = 标签胶囊 + 内容 + 编辑/删除/上移/下移。
- 替换当前 `RenMinArticle.vue` 里写死的 `annotations` 静态数据为接口数据。

### 复用
- 图例 6 色值、`.highlight-*` 高亮类已在 `RenMinArticle.vue` 预置，直接复用。
- `cleanContent`（去前导日期 div/ozoom/&nbsp;）沿用，偏移即相对其输出文本。
- `DOMPurify` 清洗仍保留（标记包裹发生在清洗后，避免被清洗掉）。

## 7. 数据流

**标记流**：选中文字 → 算偏移 → `POST /blog/renmin/marker` → 入库 → 本地重渲染 span。

**批注流**：`GET /blog/renmin/annotation/list/{articleId}` → 渲染右栏；增删改/排序 → 对应接口 → 本地更新。

**进入详情页**：并行请求文章详情 + `marker/list` + `annotation/list`，然后渲染正文（清洗 → 应用标记 span）+ 右栏批注。

## 8. 错误处理

- 未登录：前端守卫（renmin 不进白名单）+ 后端 `@PreAuthorize` 双层拦截。
- 偏移越界（正文变动）：渲染时若 `[start,end)` 超出文本长度、或该段文字与 `selected_text` 不一致，跳过该标记，不崩溃。
- 重复标记：前端按 (mark_type, start, end) 去重，避免同一范围同类型重复添加。
- 归属校验：delete/update 用 `where id=#{id} and user_id=#{userId}`，防止越权操作他人标注。

## 9. 测试 / 验证

- 后端：登录用户 POST marker/annotation → 查 DB 落库；GET 只返回 `user_id = 当前用户` 的记录（隔离验证）；另一用户登录看不到前者数据。
- 前端：选中文字 → 高亮/加粗/下划线 → 刷新页面 → 标记仍在（偏移复现）；选中已标记文字 → 清除 → 刷新后消失。
- 批注：增删改 + 上移下移 → 刷新持久；排序正确。
- 权限：未登录直接调 `/blog/renmin/marker/list/1` → 返回 code 401。

## 10. 关键复用点（file:line）

- 当前用户：`ruoyi-common/.../utils/SecurityUtils.java:27`（`getUserId()`）。
- 前台鉴权 + 取用户模式：`blog_comment/controller/BlogFrontCommentController.java:97`（`delete` 里 `SecurityUtils.getUserId()`）。
- API 封装：`api/blog_comment/frontComment.js`（request 模板）。
- 页面：`views/blog_new/views/RenMinArticle.vue`（`cleanContent`、`sanitizedContent`、`.highlight-*` 类、图例 legend）。
- 表/分层参考：`blog_people_daily` 全套（Phase 1 已建）。
