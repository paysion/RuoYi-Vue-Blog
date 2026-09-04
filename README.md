<div align="center">

# 📝 AI个人博客系统

### 基于 RuoYi-Vue 框架二次开发

![](https://img.shields.io/badge/Spring%20Boot-2.x-brightgreen)
![](https://img.shields.io/badge/MyBatis--Plus-3.x-blue)
![](https://img.shields.io/badge/Redis-6.x-red)
![](https://img.shields.io/badge/MySQL-5.7+-orange)
![](https://img.shields.io/badge/Vue-2.x-4fc08d)
![](https://img.shields.io/badge/Ollama-Qwen2.5-purple)

</div>

---

## 📖 项目简介

本项目基于 **RuoYi-Vue** 进行二次开发，新增**博客管理**、**AI智能聊天**、**积分商城**等模块，实现完整业务闭环。

> ⚠️ AI功能需本地安装Ollama并拉取Qwen2.5模型:并部署该项目
> https://github.com/Cappuccinoasdfas/ai-service

---

## 📚 关于若依框架

- 官方文档：https://doc.ruoyi.vip/
- GitHub：https://github.com/yangzongzhuan/RuoYi

**若依提供的基础能力：**

| 模块 | 功能 |
|------|------|
| 系统管理 | 用户、角色、菜单、部门、岗位 |
| 系统监控 | 在线用户、定时任务、数据监控 |
| 系统工具 | 代码生成器、表单构建 |
| 日志管理 | 操作日志、登录日志 |

**我的二次开发：**

| 模块 | 功能 |
|------|------|
| 博客管理 | 文章发布/编辑/删除、草稿箱、公开/私有权限 |
| 用户系统 | 邮箱注册、验证码登录、设备锁、个人主页 |
| 评论系统 | 评论/回复/删除、N+1查询优化 |
| AI聊天 | 多轮对话、SSE流式输出、性格定制、上下文记忆 |
| 积分商城 | 积分账户、商品购买、充值订单、乐观锁防并发 |
| 邮件服务 | 验证码发送、Thymeleaf模板、异步发送 |

---

## ✨ 核心功能亮点

| 模块 | 亮点技术 |
|------|---------|
| 📝 博客管理 | 私有/公开权限 + 多表联查优化 |
| 💬 评论系统 | N+1查询优化 + 雪花ID转String |
| 🤖 AI聊天 | SSE打字机效果 + Redis缓存上下文 |
| 🎁 积分商城 | 乐观锁 + 分布式锁 + 事务编排 |
| 📧 邮件服务 | 异步发送 + 模板引擎 |

---

## 🏗️ 技术栈

| 分类 | 技术                                     |
|------|----------------------------------------|
| 后端框架 | Spring Boot 4.x、MyBatis、Redis、Redisson |
| 数据库 | MySQL 5.7+                             |
| AI服务 | Ollama + Qwen2.5（本地部署）                 |
| 前端 | Vue 2.x、Element UI、Axios               |

---

## 📁 项目结构

```text
ruoyi-admin/src/main/java/com.ruoyi/
├── blog_article/          # 博客文章模块
├── blog_comment/          # 评论模块
├── blog_aiservices/       # AI服务模块
├── ai_*/                  # 积分/充值/账户模块
├── config/                # 配置类（MyBatis、Redisson）
├── utils/                 # 工具类
└── controller/service/mapper/domain   # 若依标准分层
```

---

## 🔧 核心技术实现

### 1. MyBatis

移除了mybatis-plus的全局配置，使用独立的MyBatis配置类，避免与若依原有配置冲突。


### 2. Redisson 分布式锁

**场景：** 购买商品防重复提交

```java
RLock lock = redissonClient.getLock("purchase:user:" + userId);
lock.tryLock(3, 30, TimeUnit.SECONDS);
```

**看门狗机制：** `tryLock(3,30,unit)` 禁用看门狗，30秒到期释放；`lock()` 启用看门狗，自动续期。

### 3. 事务编排层

**重构：** 将 `@Transactional` 从Controller移到独立的TransactionService，统一编排多Service调用，避免事务不完整。

### 4. 安全防护（五道防线）

| 防线 | 措施 |
|------|------|
| ① | 前端只传ID，定价权在数据库 |
| ② | 原子SQL：`UPDATE SET balance = balance - ? WHERE balance >= ?` |
| ③ | 分布式锁防重复提交 |
| ④ | `@Transactional` 异常回滚 |
| ⑤ | 乐观锁 version 字段 |

---

## 🧠 遇到的问题 & 解决

| 问题 | 解决方案 |
|------|---------|
| 积分并发超扣 | 乐观锁 + 分布式锁 + 事务编排 |
| AI流式响应卡顿 | SSE替代WebSocket，打字机效果 |
| 评论N+1查询 | 连表查询 + 内存组装 |

---

## 🚀 快速启动

```bash
# 1. 导入SQL文件
# 2. 配置 application.yml（MySQL、Redis）
# 3. 启动Redis，SQL
# 4. 运行 RuoYiApplication.java
```
## 待开发

### 1. 爬虫技术引入
待开发

### 2. 充值系统引入
待开发

### 3. AI性格文件修改
当前仅支持后端修改，后续功能待定

## TODO

- [ ] 文章摘要接入AI，如果摘要为空，则自动生成摘要，摘要采用卡片的样式，类似掘金的文章摘要样式，打字机的效果。
- [x] CloudSmokeHome页面，主页文章添加分页组件（pageSize=5，支持切换页大小与跳页，已接入 listArticle 接口的 total 字段）
- [ ] 归档页面添加文章数据看板功能，总体分为三个部分，第一部分总览：统计文章总数、分类总数、标签总数；第二部分统计图：分类统计的饼图和标签统计的柱状图；第三部分文章列表：按年份统计文章的数量和字数
- [x] 接入人民日报的最新文章，定时抓取最新数据供阅读（人民时评 Phase 1+2 已落地：抓取 + 报纸式阅读页 + 正文标记/批注；数据源 `people.rss.url`）
- [ ] 人民时评支持按日期拉取历史文章（数据源 `people.rss.url` 是固定 RSS 只能拉最新一批 → 需先解决历史数据源；当前「立即抓取」按钮仅今天可用）
- [ ] 接入半月谈的最新文章，定时抓取最新数据供阅读
- [ ] 开发资料分析的心算训练组件
- [ ] 添加文章置顶功能

## 存在的问题

- [x] 登录问题要怎么解决呢？目前还是手动调整路由的方式来跳转到主页blog_new
- [ ] rss订阅源是否要自己去部署一个rsshub实例呢，还是使用现成的rss订阅服务，例如https://plink.anyfeeder.com/，但是这也存在订阅不到自己想要模块的问题。以人民日报为例，这个订阅的是整版的人民日报，但是我想要的只是其中的时评板块，然而时评板块并非固定，版号是会变化的。当然，自己部署rsshub实例也解决不了这个问题。
