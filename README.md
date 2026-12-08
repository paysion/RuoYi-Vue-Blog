<div align="center">

# 📝 个人博客系统

### 基于 RuoYi-Vue 框架二次开发

![](https://img.shields.io/badge/Spring%20Boot-4.x-brightgreen)
![](https://img.shields.io/badge/Redis-6.x-red)
![](https://img.shields.io/badge/MySQL-5.7+-orange)
![](https://img.shields.io/badge/Vue-2.x-4fc08d)

</div>

---

## 📖 项目简介

本项目基于 **RuoYi-Vue** 进行二次开发，新增**博客管理**、**评论**、**人民时评阅读**等模块，实现完整业务闭环。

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
| 人民时评 | 人民日报/时评定时抓取、报纸式阅读、正文标记与批注 |
| 邮件服务 | 验证码发送、Thymeleaf模板、异步发送 |

---

## ✨ 核心功能亮点

| 模块 | 亮点技术 |
|------|---------|
| 📝 博客管理 | 私有/公开权限 + 多表联查优化 |
| 💬 评论系统 | N+1查询优化 + 雪花ID转String |
| 📰 人民时评 | 多源定时抓取 + 报纸式阅读 + 正文标记/批注 |
| 📧 邮件服务 | 异步发送 + 模板引擎 |

---

## 🏗️ 技术栈

| 分类 | 技术                                     |
|------|----------------------------------------|
| 后端框架 | Spring Boot 4.x、MyBatis、Redis、Redisson |
| 数据库 | MySQL 5.7+                             |
| 前端 | Vue 2.x、Element UI、Axios               |

---

## 📁 项目结构

```text
ruoyi-admin/src/main/java/com.ruoyi/
├── blog_article/          # 博客文章模块
├── blog_comment/          # 评论模块
├── blog_people_daily/     # 人民时评阅读模块
├── config/                # 配置类（MyBatis、Redisson）
├── utils/                 # 工具类
└── controller/service/mapper/domain   # 若依标准分层
```

---

## 🔧 核心技术实现

### 1. MyBatis

移除了mybatis-plus的全局配置，使用独立的MyBatis配置类，避免与若依原有配置冲突。

---

## 🧠 遇到的问题 & 解决

| 问题 | 解决方案 |
|------|---------|
| 评论N+1查询 | 连表查询 + 内存组装 |

---

## 🚀 快速启动

```bash
# 1. 按 sql/README.md 的顺序导入 SQL
# 2. 配置 application.yml（MySQL、Redis）
# 3. 启动Redis，SQL
# 4. 运行 RuoYiApplication.java
```