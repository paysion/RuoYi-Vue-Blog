# 人民日报时评阅读与批注 — 设计规格

> 范围：**Phase 1 — 抓取与存储 + 报纸式阅读页**。Phase 2（批注 + 正文加粗/下划线/高亮）为后续独立规格。
>
> 日期：2026-08-27 ｜ 模块：`blog_people_daily`（后端 `com.ruoyi.blog_people_daily`，前端 `views/blog_new/views/RenMin*`）

## 1. 背景与目标

CLAUDE.md「TODO」记录："接入半月谈和人民日报的最新文章，定时抓取最新数据供阅读"；「存在的问题」记录登录跳转已处理。本规格落地其中的"人民日报时评"部分：每日自动抓取人民日报时评文章，以报纸式版面呈现，并为 Phase 2 的批注/标记预留正文结构与侧边栏。

目标：每天自动有"人民时评"可读，登录用户在 `/cloud-smoke/renmin` 读到报纸式列表与正文。

## 2. 范围与非目标

**范围内（Phase 1）**
- 后端定时抓取 RSSHub RSS → 解析 → 去重 → 入库。
- 前台只读：报纸式列表页 + 正文页。
- 登录可见（common+ 角色）。

**非目标（YAGNI，Phase 1 不做）**
- 批注、正文加粗/下划线/高亮（→ Phase 2 独立规格）。
- admin 端增删改文章（抓取内容只读；需要时后续再加）。
- 抓取 people.com.cn 网页正文（RSSHub feed 已含正文，不脆性抓页面）。
- 半月谈等其他来源（本规格仅人民日报时评；来源 URL 可配置，便于后续扩展）。

## 3. 关键决策（已与用户确认）

| 维度 | 决策 | 理由 |
|---|---|---|
| 来源 | RSSHub（RSS XML） | 比抓网页稳定，解析简单，feed 通常含正文；URL 可指向自建/公共实例 |
| 数据归属 | 独立表 `blog_people_daily` | 抓取只读内容与原创博客文章流分开，报纸式页面自成一套 |
| 访问权限 | 登录可见（common+） | 全文转载官方媒体有版权顾虑，登录态降低曝光；契合 Phase 2 按用户存批注 |
| 页面布局 | 方案 B | 列表头版多栏网格（报纸感）+ 正文单栏报纸排版 + 右侧 sticky 批注栏（Phase 2 预留）；单栏正文让 Phase 2 选区/高亮最可控 |

## 4. 架构

```
Quartz 每日(08:00) → PeopleDailyFetcher(GET people.rss.url)
   → Rome 解析 RSS item(title / content:encoded / link / pubDate / description)
   → 按 source_url 去重 → insertIfAbsent → blog_people_daily
   → sys_job_log 记录

登录用户(common+)
   → /cloud-smoke/renmin        列表页（刊头 + 头版多栏网格，分页）
   → /cloud-smoke/renmin/:id    正文页（刊头 + 单栏报纸排版正文 + 右侧批注栏占位）
未登录访问 → permission.js 跳登录页（renmin 不进白名单）
```

## 5. 数据模型 — 新表 `blog_people_daily`

| 列 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键自增 |
| title | varchar(255) | 标题 |
| content | longtext | 正文 HTML（RSSHub `content:encoded`，渲染前 DOMPurify） |
| summary | varchar(500) | 摘要（取 `description`，无则截断正文） |
| source_url | varchar(500) | 原文链接，**唯一索引（去重键）** |
| source | varchar(64) | 来源，默认 `人民日报` |
| author | varchar(128) | 作者/栏目 |
| publish_time | datetime | 原文发布时间（RSS `pubDate`） |
| fetch_time | datetime | 抓取入库时间 |
| status | char(1) | `0` 正常 / `1` 隐藏 |
| view_count | bigint | 阅读数（预留，详情 +1） |
| create_time | datetime | |
| update_time | datetime | |

DDL 放 `sql/ry_blog_ai.sql` 末尾追加（或单独 `sql/blog_people_daily.sql`）。`source_url` 加 `UNIQUE KEY uk_source_url (source_url)`。

## 6. 后端组件（`ruoyi-admin` 下 `com.ruoyi.blog_people_daily`）

遵循若依分层（参考 `blog_article` / 部门管理风格）：`controller / domain / mapper / service / service.impl`，Mapper 用 XML。

- **`PeopleDailyTask`**（`com.ruoyi.blog_people_daily.task.PeopleDailyTask`，`@Component("peopleDailyTask")`）
  - 放 `ruoyi-admin` 模块的 `com.ruoyi.blog_people_daily.task` 包（与 Fetcher/Service 同模块，避免 `ruoyi-quartz → ruoyi-admin` 循环依赖）。
  - 在 `ruoyi-common` 的 `Constants.JOB_WHITELIST_STR` 追加 `"com.ruoyi.blog_people_daily"`，以通过 invokeTarget 白名单（`ScheduleUtils.whiteList` 校验包名前缀）。
  - 无参 `public void fetch()`，供 sys_job `invokeTarget = peopleDailyTask.fetch` 调用。
  - 内部调 `PeopleDailyFetcher.fetchAndStore()`；异常不抛断，记日志。
- **`PeopleDailyFetcher`**（`com.ruoyi.blog_people_daily.service`，`@Component`）
  - 注入 `PeopleProperties`（`@ConfigurationProperties(prefix="people")`）取 url/超时。
  - 用 `RestTemplate`（`SimpleClientHttpRequestFactory` 设 connect/read 超时，参考 `PythonChatClient.createRestTemplate`）GET `people.rss.url`。
  - 用 **Rome**（新增依赖 `rome` + `rome-modules`）解析 RSS，遍历 item 取 title/link/pubDate/description/content:encoded。
  - 每条 → `IBlogPeopleDailyService.insertIfAbsent(dto)`。
- **`BlogPeopleDaily`** domain（实体，表 `blog_people_daily`，extends `BaseEntity`）。
- **`BlogPeopleDailyMapper`** + `mapper/blog_people_daily/BlogPeopleDailyMapper.xml`：`selectList(query)`、`selectById(id)`、`insertIfAbsent(article)`（先 `selectCount by source_url`，0 才 insert，唯一索引兜底）、`incrViewCount(id)`。
- **`IBlogPeopleDailyService` / `BlogPeopleDailyServiceImpl`**：对应方法，规范注释。
- **`BlogFrontPeopleDailyController`**（前台只读，`@RestController @RequestMapping("/blog/renmin")`，命名对齐 `BlogFrontCommentController`）
  - `GET /list`（分页列表，按 publish_time 倒序，返回 AjaxResult）。
  - `GET /{id}`（详情，view_count+1）。
  - 不做 admin 增删改。

## 7. 前端组件（`ruoyi-ui/src/views/blog_new/`）

- **路由**（`views/blog_new/router/index.js`，`/cloud-smoke` children 追加两条）：
  ```js
  { path: 'renmin', name: 'RenMinList',
    component: () => import('@/views/blog_new/views/RenMinList.vue'),
    meta: { title: '人民时评', roles: ['common'] } },
  { path: 'renmin/:id', name: 'RenMinArticle', hidden: true,
    component: () => import('@/views/blog_new/views/RenMinArticle.vue'),
    meta: { title: '人民时评', roles: ['common'] } },
  ```
  无需改 `permission.js` 白名单（登录可见 = 不进白名单；未登录由 guard 跳登录）。
- **API**（`src/api/blog_article/renmin.js`）：`listRenmin(query)` → `GET /blog/renmin/list`；`getRenmin(id)` → `GET /blog/renmin/{id}`。
- **`RenMinList.vue`**：刊头（`人民日报·人民时评 ｜ 日期·期号`，双线分隔）+ 头版多栏网格（lead 大文章 + 若干小文章，CSS grid），按 publish_time 倒序分页（pageSize 10）。骨架参考 `GongKao.vue` 列表区。
- **`RenMinArticle.vue`**：刊头 + 标题/作者/发布时间 + **单栏正文**（`Georgia, serif`、首字下沉 `::first-letter`、段落间细分隔线，`v-html="DOMPurify.sanitize(content)"`）+ 右侧 sticky 栏（Phase 1 占位"今日时评/相关阅读"，Phase 2 接批注）。骨架参考 `GongKao.vue` 三栏 sticky。
- 新增依赖 `dompurify`（`npm i dompurify`）；RSSHub 给的是 HTML，**不经 `marked`**，直接 sanitize + `v-html`，再用 CSS 做报纸排版。

## 8. 配置（`application.yml`）

```yaml
people:
  rss:
    url: https://rsshub.app/people/comment  # RSSHub 人民日报评论路由；实现时按 RSSHub 文档确认确切路由，可改为自建实例域名
    # url: https://plink.anyfeeder.com/people-daily 人民日报的rss订阅源，其中05版是时评
    connect-timeout: 5000
    read-timeout: 15000
    source: 人民日报
```

- 新增 `PeopleProperties`（`@Component @ConfigurationProperties(prefix="people")`），参考 `AiConfigProperties`。
- sys_job 记录：`invokeTarget=peopleDailyTask.fetch`，`cron=0 0 8 * * ?`（每日 08:00），`status='0'`（正常）。可用 admin「定时任务」配，或 seed SQL。

## 9. 依赖新增

- 后端 `ruoyi-admin/pom.xml`（或 `ruoyi-common`）：`rome` + `rome-modules`（RSS 解析；当前无任何 RSS 依赖）。
- 前端 `package.json`：`dompurify`。
- HTTP：复用 `RestTemplate`（`PythonChatClient` 模式）或 `HttpUtils.sendGet`（无超时配置，优选 RestTemplate）。

## 10. 数据流

**抓取流**：Quartz 触发 → `PeopleDailyTask.fetch()` → `Fetcher.fetchAndStore()` GET RSS → Rome 解析 → 逐条 `insertIfAbsent`(by source_url) → 异常记 sys_job_log。

**阅读流**：登录用户访问 `/cloud-smoke/renmin` → `BlogPeopleDailyController.list` → `RenMinList`；点文章 → `/renmin/:id` → `controller.detail` → `RenMinArticle`（view_count+1）。

## 11. 错误处理

- fetch 超时/网络失败：记 sys_job_log 失败状态，不中断、不回滚已抓数据，下次定时重试。
- 单 item 解析失败：跳过该 item，日志记录 source_url 与异常。
- 去重：查询预检 + `source_url` 唯一索引兜底（并发安全）。
- 前台：列表为空显示空态；正文不存在显示"文章不存在"提示。
- 正文安全：DOMPurify 清洗 RSSHub HTML，防 XSS。

## 12. 测试 / 验证

- 后端：admin「定时任务」对 `peopleDailyTask.fetch` 点"执行一次" → 查 `blog_people_daily` 新增、`sys_job_log` 成功；连续执行两次验证幂等（不重复插入）。
- 前端：common 用户登录访问 `/cloud-smoke/renmin`（列表头版式）与 `:id`（正文报纸排版、首字下沉、DOMPurify 生效）；admin 同样可访问。
- 权限：未登录直接访问 `/cloud-smoke/renmin` → 跳登录页（验证非白名单）。
- RSSHub URL：实现时先用真实路由 GET 一次确认 feed 含 `content:encoded` 正文。

## 13. 关键复用点（file:line）

- Quartz 机制：`ruoyi-quartz/.../util/JobInvokeUtil.java`（invokeTarget 反射调用）、`task/RyTask.java`（任务 bean 模板）、`Constants.java:166`（白名单）、`SysJobServiceImpl` `@PostConstruct` 重载 sys_job。
- HTTP：`ai_chat/service/python/PythonChatClient.java:87`（RestTemplate + 超时）；`ruoyi-common/.../http/HttpUtils.java:41`（sendGet）。
- 配置：`ai_chat/domain/AiConfigProperties.java`（@ConfigurationProperties 模板）；`application.yml` ai.* 段。
- 前端骨架：`views/blog_new/views/GongKao.vue`（三栏 sticky，`:417/:495`）、`views/blog_new/index.vue`（CloudSmokeLayout）、`views/blog_new/router/index.js:27`（children 追加位置）、`router/index.js:4,194`（blogNewRouter 已注册）。
- 评论域参考（Phase 2 批注会复用此模式）：`blog_comment/domain/BlogFrontComment.java`、`api/blog_comment/frontComment.js`。
- 渲染现状：`utils/markdown.js`（marked + `==highlight==`；本规格 people_daily 不用 marked，用 dompurify+HTML）。
