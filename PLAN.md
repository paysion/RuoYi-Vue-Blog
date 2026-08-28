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



## TODO
- [ ] 文章摘要接入AI，如果摘要为空，则自动生成摘要，摘要采用卡片的样式，类似掘金的文章摘要样式，打字机的效果。
- [ ] 添加文章置顶功能（进行中，计划见下方「博客文章置顶功能」章节）

---

# 博客文章「置顶」功能实现计划

> 起草日期：2026-07-31
> 设计决策：开关式置顶（仅 `is_top` 字段，不引入权重），多篇置顶按创建时间倒序

## Context（背景与目标）

博客文章模块目前文章列表固定按 `create_time DESC` 排序，无法把重要文章固定在列表顶部。本计划为 `blog_article` 增加开关式置顶：作者可把某篇文章标记为置顶，前台与后台列表中置顶文章优先展示，置顶文章之间按创建时间倒序排列。

## 执行步骤

### 1. 数据库：新增 `is_top` 字段
在 `sql/ry_blog_ai.sql` 的 `blog_article` 建表语句中加入字段；同时提供增量 ALTER 语句（注释形式，供已建库环境执行）。

```sql
-- 建表语句内追加
is_top char(1) default '0' comment '是否置顶（0否 1是）',

-- 已有库的增量语句
ALTER TABLE blog_article ADD COLUMN is_top char(1) DEFAULT '0' COMMENT '是否置顶（0否 1是）' AFTER status;
```

### 2. 后端实体与持久层
**文件**：`ruoyi-admin/src/main/java/com/ruoyi/blog_article/`
- `domain/BlogArticle.java` —— 新增 `private String isTop;`（与 `status` 同为 `char(1)` 风格）。
- `mapper/BlogArticleMapper.xml`：
  - `resultMap` 加 `<result property="isTop" column="is_top"/>`
  - `selectBlogArticleVo` SQL 片段加 `is_top` 列
  - `insertBlogArticle` / `updateBlogArticle` 动态 SQL 加 `is_top` 分支
  - **排序调整**（关键）：
    - `selectArticlePage`（前台分页）：`ORDER BY a.is_top DESC, a.create_time DESC`
    - `selectUserArticles`（我的文章）：`ORDER BY a.is_top DESC, a.create_time DESC`
    - `selectBlogArticleList`（后台/导出）：当前无 ORDER BY，加上 `ORDER BY is_top DESC, create_time DESC`
- `mapper/BlogArticleMapper.java` —— 新增 `int updateTop(@Param("id") Long id, @Param("isTop") String isTop);`，XML 中加对应单字段更新语句。

### 3. 后端 Service / Controller
**文件**：`blog_article/service/IBlogArticleService.java`、`service/impl/BlogArticleServiceImpl.java`、`controller/BlogArticleController.java`
- `IBlogArticleService` 加 `boolean toggleTop(Long id, String isTop);`（命名与 `toggleLike` 一致）。
- `BlogArticleServiceImpl`：
  - 实现该方法，内部调用 `updateTop` mapper。
  - `saveArticle` 中初始化 `article.setIsTop("0")`（防止前端传值越权置顶，与 `viewCount/likeCount` 初始化思路一致）。
- `BlogArticleController` 新增接口（参考 `like` 方法风格）：

```java
/**
 * 切换文章置顶状态
 * @param id 文章ID
 * @param isTop 是否置顶（0否 1是）
 * @return AjaxResult
 */
@PutMapping("/toggleTop/{id}")
@PreAuthorize("isAuthenticated()")
public AjaxResult toggleTop(@PathVariable Long id,
                            @RequestParam(defaultValue = "0") String isTop) {
    boolean result = blogArticleService.toggleTop(id, isTop);
    return result ? AjaxResult.success("操作成功") : AjaxResult.error("操作失败");
}
```
> 需复用 `update` 接口中的作者身份校验（`exist.getUserId().equals(userId)`），避免置顶他人文章。

### 4. 前端 API 封装
**文件**：`ruoyi-ui/src/api/blog_article/article.js`（管理端）
```javascript
// 切换文章置顶状态
export function toggleArticleTop(id, isTop) {
  return request({
    url: '/blog/article/toggleTop/' + id,
    method: 'put',
    params: { isTop }
  })
}
```
前台 `ruoyi-ui/src/views/blog/api/article.js` 复用 `listArticle` 即可，无需新增接口。

### 5. 管理端列表与操作
**文件**：`ruoyi-ui/src/views/blog_article/article/index.vue`
- 表格新增「置顶」列（在「状态」列附近）：用 `el-switch` 或 `el-tag` 展示 `scope.row.isTop`，`'1'` 高亮。
- 操作列新增「置顶/取消置顶」按钮（参考现有「修改/删除」按钮风格，`el-icon-top` / `el-icon-bottom`），点击调用 `toggleArticleTop(id, isTop === '1' ? '0' : '1')` 后刷新列表。
- `reset()` 表单重置方法中加 `isTop: '0'`。
- 新增/编辑表单不放置顶开关——置顶通过列表操作按钮触发，符合「发布后的运营动作」直觉。

### 6. 前台展示
**文件**：`ruoyi-ui/src/views/blog_new/views/CloudSmokeHome.vue`
- 文章卡片标题旁加置顶角标：`v-if="article.isTop === '1'"` 显示「置顶」`el-tag`（与水彩风一致的 pastel 红色）。
- 列表已由后端排序保证置顶在前，前端无需额外排序。
- `ruoyi-ui/src/views/blog_new/components/ArticleListItem.vue` 同步加置顶角标（可选，保持一致）。

## 涉及文件清单

后端：
- `sql/ry_blog_ai.sql`
- `ruoyi-admin/src/main/java/com/ruoyi/blog_article/domain/BlogArticle.java`
- `ruoyi-admin/src/main/java/com/ruoyi/blog_article/mapper/BlogArticleMapper.java`
- `ruoyi-admin/src/main/resources/mapper/blog_article/BlogArticleMapper.xml`
- `ruoyi-admin/src/main/java/com/ruoyi/blog_article/service/IBlogArticleService.java`
- `ruoyi-admin/src/main/java/com/ruoyi/blog_article/service/impl/BlogArticleServiceImpl.java`
- `ruoyi-admin/src/main/java/com/ruoyi/blog_article/controller/BlogArticleController.java`

前端：
- `ruoyi-ui/src/api/blog_article/article.js`
- `ruoyi-ui/src/views/blog_article/article/index.vue`
- `ruoyi-ui/src/views/blog_new/views/CloudSmokeHome.vue`
- `ruoyi-ui/src/views/blog_new/components/ArticleListItem.vue`（可选）

## 风险与注意点

1. **`saveArticle` 初始化 `isTop='0'`**：防止前端通过 `/save` 直接把新文章置顶，必须由作者发布后通过 `/toggleTop` 显式操作。
2. **作者校验**：`toggleTop` 复用 `update` 的作者身份校验，避免置顶他人文章。
3. **回归普通文章 CRUD**：`is_top` 加入 `selectBlogArticleVo` 与 insert/update 动态 SQL 后，确认现有新增/编辑/导出不受影响（导出 Excel 会多一列 `isTop`，可用 `@Excel` 注解决定是否导出）。
4. **已有数据**：新字段默认 `'0'`，存量文章不置顶，无需数据迁移。
5. **不引入 `del_fla`**：遵循 CLAUDE.md 约定，本功能与软删除无关。

## 验证方式（端到端）

1. 执行 ALTER 语句给 `blog_article` 加 `is_top` 字段。
2. 后端启动：`mvn -pl ruoyi-admin -am spring-boot:run`。
3. 前端启动：`cd ruoyi-ui && npm run dev`。
4. 管理端（`blog_article/article`）：选一篇文章点「置顶」→ 列表置顶列状态变化 → 该文章在列表中上浮。
5. 前台（`CloudSmokeHome`）：置顶文章出现在列表第一篇并带「置顶」角标；再置顶另一篇，两篇按创建时间倒序排在最前。
6. 取消置顶 → 文章回到按时间正常排序位置。
7. 用 `admin` 账号尝试置顶他人文章 → 应返回「无权操作」。
8. 用 MySQL 工具抽查：`SELECT id, title, is_top FROM blog_article ORDER BY is_top DESC, create_time DESC LIMIT 10;` 确认排序与字段值。
