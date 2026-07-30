# 行测模块开发计划

> 起草日期：2026-07-29
> 最近更新：2026-07-29（重规划阶段 0）
> 当前主线：`ruoyi-ui/src/views/blog_new/views/GongKao.vue` 行测模块
> 架构前提：**复用 `blog_article`**，不新建题库主表

## 现状盘点（截至 2026-07-29）

`GongKao.vue` 已具备：
- 分类侧边栏（`CategorySidebar` 组件，按路由 `:type` 拉分类树）
- 文章列表（紧凑文字列表，分页）—— 2026-07-29 由论坛卡片改为紧凑列表
- 文章详情（Markdown 渲染、上一篇/下一篇）
- 评论（匿名昵称输入、列表、右侧最新评论侧栏）
- 提交 `954f59a` 是论坛卡片版；本次阶段 0 在其基础上微调

## 阶段 0：文章展示样式微调（2026-07-29 新增，先做）

用户跑通分类树 + 文章数据后，对当前展示样式不满意。原"架构决策"顺延为阶段 1，**本阶段只动前端样式**，不动表结构、不动后端、不动 API。

**保留前提**：水彩治愈风 / pastel 配色 / 毛玻璃质感整体保留，只做"微调"。

**用户明确的三个问题**：
1. 三栏布局比例不协调 → 保留三栏，改比例（左 240→200、右 320→280）
2. 列表卡片太重 → 改为紧凑文字列表（掘金/HackerNews 风）
3. 两侧栏配色突兀 → 与中间主区/页面背景色系统一

**改动范围**（仅前端）：
- `ruoyi-ui/src/views/blog_new/views/GongKao.vue` —— 主要改动
- `ruoyi-ui/src/views/blog_new/components/CategorySidebar.vue` —— 配色由父级 `::v-deep` 注入，组件本身不动
- 新增 `ruoyi-ui/src/views/blog_new/components/ArticleListItem.vue` —— 抽出紧凑列表项

**具体方案**：
1. **三栏比例**：左栏 200px、右栏 280px，sticky 保留，移动端断点不变
2. **紧凑文字列表**：去掉头像、去掉大块毛玻璃卡片背景，改为透明背景 + 下分隔线；保留字段：标题、一行摘要、作者、时间、浏览量、评论数（去掉点赞）；hover 整行淡色高亮；抽出 `ArticleListItem.vue` 子组件
3. **配色统一**：抽 `.glass-panel` 共享类，三栏（侧栏 / 模块标题 / 详情 / 评论卡片）统一 `rgba(255,253,250,0.62)` + `blur(20px)` + 同一边框/阴影；hover 与选中态统一用 `rgba(168,200,232,0.12)`；评论头像渐变收敛为单色婴儿蓝；分类树选中态渐变收敛在选项内部不外溢

**不在范围**：详情页 markdown 排版、表结构扩展、评论登录化、做题模式。

**验证**：`cd ruoyi-ui && npm run dev` → 进入 GongKao 页面，检查三栏比例 / 紧凑列表 / 三栏配色一致性 / hover 高亮 / 响应式断点 / 详情页与评论未误伤。

---

## 阶段 1：架构决策（原阶段 0，先定，后续不再变）

**做题模式挂在 `blog_article` 上**——方案 B：

- `blog_article` 表加扩展字段：
  - `article_type`（`article` / `question`）
  - `question_type`（`single` / `multiple` / `judge`）
  - `question_options`（JSON）
  - `question_answer`（JSON）
  - `question_analysis`（text）
- 普通文章这些字段为 null；行测题目填结构化数据，正文 `content` 仍存题干 Markdown。
- 新增表：
  - `blog_user_answer`（user_id、article_id、selected、is_correct、submit_time、time_cost）—— 错题本/统计依赖
  - `blog_article_like`（user_id、article_id、create_time）
  - `blog_user_favorite`（user_id、article_id、create_time）
  - `blog_comment_like`（user_id、comment_id、create_time）
- 计数策略：点赞/收藏计数用 `count(*)` 或 Redis 缓存，**不**在 `blog_article` 加冗余字段（避免并发更新）。

> 暂不动表的退化方案 A（Markdown `:::question` 代码块）仅做展示可以，但做题统计、错题本无法实现，**不推荐**。

---

## 阶段 2：前台评论登录化（最小依赖，先做）

| 改动 | 涉及文件 |
|---|---|
| `BlogFrontComment` 增加 `userId` 字段，`user_name` 改为冗余 | `blog_comment/domain/BlogFrontComment.java`、`BlogCommentFrontMapper.xml` |
| 提交评论从 SecurityContext 取当前用户，去掉前端 `userName` | `BlogFrontCommentServiceImpl.java`、`BlogFrontCommentController.java` |
| 二级回复：`parentId` 已有，补 `replyToUserId`/`replyToUserName`，列表树形组装 | service + XML |
| 评论点赞：新建 `blog_comment_like` 表 + 接口 | 新增 controller/service |
| 删除自己评论：接口加 `@PreAuthorize`，校验 `userId` 匹配 | service |
| 前端去掉昵称输入框，从 `$store.state.user` 取昵称/头像；评论项加回复、点赞、删除按钮 | `GongKao.vue`、`frontComment.js` |

**产品决策点**：未登录用户是否可看评论？（默认：可看不可评）

---

## 阶段 3：文章交互完善

- **浏览量自增**：`getArticle(id)` 内 `UPDATE ... SET view_count = view_count + 1`；Redis 标记 `view:{ip}:{articleId}` 5 分钟去重。→ `BlogArticleServiceImpl`
- **点赞**：`POST /blog/front/article/like/{id}`，写 `blog_article_like`，Redis Set 判重。→ 新增 `BlogArticleLikeController`（前台）
- **收藏**：新增 `blog_user_favorite` + 接口；详情页加收藏按钮，个人中心展示收藏列表。
- **标签筛选 & 搜索**：`listArticle` 加 `tagId`、`keyword`（搜 title + summary + content）参数；XML `<if>` 拼条件。→ `BlogArticleMapper.xml`
- **目录锚点**：`GongKao.vue` 详情页解析 `marked` 输出的 `h2/h3` 生成右侧目录，点击 `scrollIntoView`。

---

## 阶段 4：内容管理与后台打磨

- **题目批量导入**：管理端 `ruoyi-ui/src/views/blog_article/article/` 加"导入题目"按钮，支持 Markdown 文件（一篇一题，front-matter 写题型/答案/解析）。后端用 `velocity` 或正则解析。→ 新增 `BlogArticleImportController`
- **编辑器优化**：Quill 保留为富文本模式；新增 Markdown 模式切换，题目类型自动切到 Markdown + 结构化字段表单。
- **分类树管理**：`BlogCategoryController` 补"批量调整文章分类"接口。
- **题目预览**：管理端列表对 `article_type='question'` 加"预览做题"按钮，弹窗复用前台做题组件。

---

## 阶段 5：行测做题模式（依赖阶段 1）

- **做题组件**：新建 `ruoyi-ui/src/views/blog_new/components/QuestionPlayer.vue`，支持单选/多选/判断、答题卡、计时、提交、对错判定、解析展示。`GongKao.vue` 在 `goArticle` 后判断 `article_type`，是题目则替换详情区为 `QuestionPlayer`。
- **提交与判分**：`POST /blog/front/question/submit`，按 `question_answer` 判分，写 `blog_user_answer`。判分逻辑放 service 层 + 单元测试覆盖。
- **错题本**：`GET /blog/front/question/wrong-list`，按 `is_correct=0` 拉取，前台新增错题本页面（`/cloud-smoke/wrong-book`）。
- **做题统计**：`GET /blog/front/question/stats` 返回总做题数、正确率、近 7 日趋势。
- **防作弊**：选项顺序前端打乱 + 提交时还原；解析在提交后才返回。

**判分规则待定**（多选漏选/多选错选是否给部分分）——动手前必须确认，否则改判分逻辑会动到历史数据。

---

## 推进节奏

- **阶段 0 独立发版**：仅前端样式微调，先让展示体验过关。
- **阶段 1 + 2 一次发版**：动表 + 评论登录化一起做，先拉齐评论体验。
- **阶段 3 独立发版**：前端改动多，单独验证。
- **阶段 4 + 5 一次发版**：做题模式依赖题目录入，管理端不准备好前端跑不通完整流程。

## 风险点

1. **`blog_article` 表扩展字段**牵动管理端编辑表单、列表查询、`MigrateArticleDTO`，需回归普通文章 CRUD。
2. **评论登录化**让未登录用户无法评论——确认产品是否接受。
3. **判分规则**未定就开工，后面改逻辑会污染历史数据。
4. **做题记录表**数据量会随用户增长膨胀，提前规划索引（`user_id + submit_time`）。

## 进度勾选

- [x] 阶段 0：文章展示样式微调（2026-07-29 完成，待用户验收）
- [ ] 阶段 1：表结构扩展 + 新表创建（SQL 迁移脚本）
- [ ] 阶段 2：前台评论登录化
- [ ] 阶段 3：文章交互完善
- [ ] 阶段 4：内容管理与后台打磨
- [ ] 阶段 5：行测做题模式
