# 人民时评（人民日报）抓取与报纸式阅读页 实现计划

> **面向 AI 代理的工作者：** 必需子技能：使用 superpowers:subagent-driven-development（推荐）或 superpowers:executing-plans 逐任务实现此计划。步骤使用复选框（`- [ ]`）语法来跟踪进度。

**目标：** 每日自动抓取人民日报时评（RSSHub RSS）入库 `blog_people_daily`，登录用户在 `/cloud-smoke/renmin` 读到报纸式列表与正文，并为 Phase 2 批注/正文标记预留单栏正文结构 + 右侧 sticky 栏。

**架构：** Quartz 每日 08:00 触发 `peopleDailyTask.fetch()` → `PeopleDailyFetcher` 用 RestTemplate GET RSSHub RSS → Rome 解析 → 按 `source_url` 去重 `insertIfAbsent` 入库；前台 `BlogFrontPeopleDailyController`（`/blog/renmin`，登录态）提供 list/detail 只读接口；前端 `RenMinList.vue`（头版多栏网格 + 分页）与 `RenMinArticle.vue`（单栏报纸排版 + DOMPurify 清洗 + 右侧 sticky 占位）。

**技术栈：** Spring Boot 4.0.3 + MyBatis 原生 XML（无 MyBatis-Plus）+ Quartz（数据库调度）+ Rome 1.18.0（RSS）+ RestTemplate；Vue 2.6 + Element UI 2.15 + DOMPurify 2.4.1。

**规格来源：** `docs/superpowers/specs/2026-08-27-renmin-commentary-design.md`（已批准，Phase 1）。

---

## 关于验证方式的适配说明

本仓库**无单元测试基础设施**（`CLAUDE.md`：「如未实现测试则跳过」，`mvn clean package -DskipTests`），因此本计划不套用「先写失败 JUnit → 实现」的 TDD 微循环，而是采用**编译验证 + 集成验证**（启动应用 / 点「执行一次」/ curl 端点 / 查 DB 行 / 浏览器手测）作为每个任务的验证回路，步骤仍保持「一个操作 + 期望结果 + commit」的粒度。所有验证命令均为可执行实命令，不含占位符。

## 范围检查

规格仅覆盖 Phase 1 单一子系统（抓取 + 存储 + 报纸式只读阅读页），无需拆分为多个独立计划。Phase 2（批注 + 正文加粗/下划线/高亮）规格另行编写，本计划只在正文结构与右侧栏为其「预留」（单栏正文 + sticky aside 占位），不实现任何批注/标记逻辑。

## 文件结构

### 后端（`ruoyi-admin` 模块下 `com.ruoyi.blog_people_daily`，遵循若依分层）

| 文件 | 职责 | 动作 |
|---|---|---|
| `sql/ry_blog_ai.sql` | 追加 `blog_people_daily` 建表 + `sys_job` 种子行 | 修改（追加） |
| `pom.xml`（根） | 新增 `rome.version` 属性 + `rome`/`rome-modules` 依赖管理 | 修改 |
| `ruoyi-admin/pom.xml` | 引入 `rome` + `rome-modules` 依赖 | 修改 |
| `ruoyi-admin/src/main/resources/application.yml` | 新增顶层 `people:` 配置块 | 修改 |
| `ruoyi-common/.../constant/Constants.java` | `JOB_WHITELIST_STR` 追加 `com.ruoyi.blog_people_daily` | 修改 |
| `.../blog_people_daily/domain/BlogPeopleDaily.java` | 实体（extends BaseEntity），表 `blog_people_daily` | 创建 |
| `.../blog_people_daily/domain/PeopleProperties.java` | `@ConfigurationProperties(prefix="people")` | 创建 |
| `.../blog_people_daily/mapper/BlogPeopleDailyMapper.java` | 数据层接口 | 创建 |
| `ruoyi-admin/src/main/resources/mapper/blog_people_daily/BlogPeopleDailyMapper.xml` | resultMap / select / insert / update | 创建 |
| `.../blog_people_daily/service/IBlogPeopleDailyService.java` | 服务接口 | 创建 |
| `.../blog_people_daily/service/impl/BlogPeopleDailyServiceImpl.java` | 服务实现（含 `insertIfAbsent` 去重） | 创建 |
| `.../blog_people_daily/service/PeopleDailyFetcher.java` | RestTemplate + Rome 抓取解析 | 创建 |
| `.../blog_people_daily/task/PeopleDailyTask.java` | Quartz 调用入口 `@Component("peopleDailyTask")` | 创建 |
| `.../blog_people_daily/controller/BlogFrontPeopleDailyController.java` | 前台只读 `/blog/renmin` | 创建 |

### 前端（`ruoyi-ui/src/views/blog_new/`）

| 文件 | 职责 | 动作 |
|---|---|---|
| `ruoyi-ui/package.json` | 新增 `dompurify` | 修改 |
| `ruoyi-ui/src/api/blog_article/renmin.js` | `listRenmin` / `getRenmin` API | 创建 |
| `ruoyi-ui/src/views/blog_new/router/index.js` | `/cloud-smoke` children 追加 `renmin` + `renmin/:id` | 修改 |
| `ruoyi-ui/src/views/blog_new/index.vue` | 导航栏加入「人民时评」入口 | 修改 |
| `ruoyi-ui/src/views/blog_new/views/RenMinList.vue` | 报纸式列表页 | 创建 |
| `ruoyi-ui/src/views/blog_new/views/RenMinArticle.vue` | 单栏报纸正文 + 右侧 sticky 占位 | 创建 |

> Mapper XML 落在 `resources/mapper/blog_people_daily/`，被 `application.yml` 的 `mapperLocations: classpath*:mapper/**/*Mapper.xml` 自动扫描，无需改 YAML。`people:` 块结构镜像现有 `ai:` 块。

---

## 任务 1：数据库层 — `blog_people_daily` 表 + `sys_job` 种子

**文件：**
- 修改：`sql/ry_blog_ai.sql`（末尾追加）

- [ ] **步骤 1：在 `sql/ry_blog_ai.sql` 末尾追加建表 + 种子**

```sql
-- ----------------------------
-- 人民日报时评文章表（Phase 1：抓取只读内容，独立于 blog_article）
-- ----------------------------
drop table if exists blog_people_daily;
create table blog_people_daily (
  id              bigint(20)     not null auto_increment    comment '主键ID',
  title           varchar(255)   not null                   comment '文章标题',
  content         longtext                                   comment '正文HTML（RSSHub content:encoded，渲染前 DOMPurify 清洗）',
  summary         varchar(500)   default ''                 comment '摘要（取 description，无则截断正文）',
  source_url      varchar(500)   not null                   comment '原文链接（去重键，唯一索引）',
  source          varchar(64)    default '人民日报'         comment '来源',
  author          varchar(128)   default ''                 comment '作者/栏目',
  publish_time    datetime                                   comment '原文发布时间（RSS pubDate）',
  fetch_time      datetime                                   comment '抓取入库时间',
  status          char(1)        default '0'                 comment '状态（0正常 1隐藏）',
  view_count      bigint(20)     default 0                  comment '阅读数',
  create_time     datetime                                   comment '创建时间',
  update_time     datetime                                   comment '更新时间',
  primary key (id),
  unique key uk_source_url (source_url)
) engine=innodb auto_increment=1 comment = '人民日报时评文章表';

-- ----------------------------
-- 定时任务：人民时评每日抓取（invoke_target=peopleDailyTask.fetch，每日 08:00）
-- 列序对齐 sys_job：job_id,job_name,job_group,invoke_target,cron_expression,misfire_policy,concurrent,status,create_by,create_time,update_by,update_time,remark
-- ----------------------------
insert into sys_job values(4, '人民时评每日抓取', 'DEFAULT', 'peopleDailyTask.fetch', '0 0 8 * * ?', '3', '1', '0', 'admin', sysdate(), '', null, '人民时评RSSHub抓取');
```

> `status='0'`（正常，启动后即生效）；`misfire_policy='3'`（放弃错失）；`concurrent='1'`（禁止并发）。`job_id=4`：现有种子用 1/2/3，`auto_increment=100`，4 未占用。`job_name` 进入复合主键 `(job_id,job_name,job_group)`，保持唯一。

- [ ] **步骤 2：导入 SQL 并验证**

运行（把 `<db>` 换成你的库名，即 `application-druid.yml` 里的库名）：
```bash
mysql -u root -p <db> < sql/ry_blog_ai.sql
# 或在 SQL 客户端里手动执行上面新增的两段
```
预期：无报错。验证：
```sql
desc blog_people_daily;          -- 应列出 13 列，含 uk_source_url
select job_id, invoke_target, cron_expression, status
  from sys_job where invoke_target = 'peopleDailyTask.fetch';
-- 应返回 1 行：job_id=4, cron='0 0 8 * * ?', status='0'
```

- [ ] **步骤 3：Commit**

```bash
git add sql/ry_blog_ai.sql
git commit -m "feat(blog_people_daily): 新增 blog_people_daily 表与 sys_job 抓取任务种子"
```

---

## 任务 2：持久层与 Service — domain / Mapper / XML / Service

**文件：**
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/domain/BlogPeopleDaily.java`
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/mapper/BlogPeopleDailyMapper.java`
- 创建：`ruoyi-admin/src/main/resources/mapper/blog_people_daily/BlogPeopleDailyMapper.xml`
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/service/IBlogPeopleDailyService.java`
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/service/impl/BlogPeopleDailyServiceImpl.java`

- [ ] **步骤 1：创建实体 `BlogPeopleDaily.java`**

```java
package com.ruoyi.blog_people_daily.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 人民日报时评文章对象 blog_people_daily
 *
 * @author ruoyi
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
public class BlogPeopleDaily extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 文章标题 */
    private String title;

    /** 正文HTML（RSSHub content:encoded，渲染前 DOMPurify 清洗） */
    private String content;

    /** 摘要 */
    private String summary;

    /** 原文链接（去重键） */
    private String sourceUrl;

    /** 来源 */
    private String source;

    /** 作者/栏目 */
    private String author;

    /** 原文发布时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date publishTime;

    /** 抓取入库时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date fetchTime;

    /** 状态（0正常 1隐藏） */
    private String status;

    /** 阅读数 */
    private Long viewCount;
    // createTime / updateTime / createBy / updateBy 由 BaseEntity 提供，不再重复声明
}
```

- [ ] **步骤 2：创建 Mapper 接口 `BlogPeopleDailyMapper.java`**

```java
package com.ruoyi.blog_people_daily.mapper;

import java.util.List;
import com.ruoyi.blog_people_daily.domain.BlogPeopleDaily;

/**
 * 人民日报时评 数据层
 *
 * @author ruoyi
 */
public interface BlogPeopleDailyMapper
{
    /** 查询人民日报时评列表（按 publish_time 倒序） */
    public List<BlogPeopleDaily> selectBlogPeopleDailyList(BlogPeopleDaily query);

    /** 按ID查询人民日报时评 */
    public BlogPeopleDaily selectBlogPeopleDailyById(Long id);

    /** 按 source_url 统计（去重预检） */
    public int selectCountBySourceUrl(String sourceUrl);

    /** 新增人民日报时评（自增主键回写 id） */
    public int insertBlogPeopleDaily(BlogPeopleDaily article);

    /** 阅读数 +1 */
    public int incrViewCount(Long id);
}
```

- [ ] **步骤 3：创建 Mapper XML `BlogPeopleDailyMapper.xml`**

```xml
<?xml version="1.0" encoding="UTF-8" ?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.ruoyi.blog_people_daily.mapper.BlogPeopleDailyMapper">

    <resultMap type="BlogPeopleDaily" id="BlogPeopleDailyResult">
        <result property="id"          column="id"           />
        <result property="title"       column="title"        />
        <result property="content"     column="content"      />
        <result property="summary"     column="summary"      />
        <result property="sourceUrl"   column="source_url"   />
        <result property="source"      column="source"       />
        <result property="author"      column="author"        />
        <result property="publishTime" column="publish_time" />
        <result property="fetchTime"   column="fetch_time"   />
        <result property="status"      column="status"       />
        <result property="viewCount"   column="view_count"   />
        <result property="createTime"  column="create_time" />
        <result property="updateTime"  column="update_time" />
    </resultMap>

    <sql id="selectBlogPeopleDailyVo">
        select id, title, content, summary, source_url, source, author, publish_time, fetch_time, status, view_count, create_time, update_time
        from blog_people_daily
    </sql>

    <!-- 查询列表（按 publish_time 倒序） -->
    <select id="selectBlogPeopleDailyList" parameterType="BlogPeopleDaily" resultMap="BlogPeopleDailyResult">
        <include refid="selectBlogPeopleDailyVo"/>
        <where>
            <if test="status != null and status != ''"> and status = #{status}</if>
            <if test="title != null and title != ''"> and title like concat('%', #{title}, '%')</if>
            <if test="sourceUrl != null and sourceUrl != ''"> and source_url = #{sourceUrl}</if>
        </where>
        order by publish_time desc
    </select>

    <!-- 按ID查询 -->
    <select id="selectBlogPeopleDailyById" parameterType="Long" resultMap="BlogPeopleDailyResult">
        <include refid="selectBlogPeopleDailyVo"/>
        where id = #{id}
    </select>

    <!-- 按 source_url 统计（去重预检） -->
    <select id="selectCountBySourceUrl" parameterType="String" resultType="int">
        select count(1) from blog_people_daily where source_url = #{sourceUrl}
    </select>

    <!-- 新增 -->
    <insert id="insertBlogPeopleDaily" parameterType="BlogPeopleDaily" useGeneratedKeys="true" keyProperty="id">
        insert into blog_people_daily
        <trim prefix="(" suffix=")" suffixOverrides=",">
            <if test="title != null">title,</if>
            <if test="content != null">content,</if>
            <if test="summary != null">summary,</if>
            <if test="sourceUrl != null">source_url,</if>
            <if test="source != null">source,</if>
            <if test="author != null">author,</if>
            <if test="publishTime != null">publish_time,</if>
            <if test="fetchTime != null">fetch_time,</if>
            <if test="status != null">status,</if>
            <if test="viewCount != null">view_count,</if>
            <if test="createTime != null">create_time,</if>
            <if test="updateTime != null">update_time,</if>
        </trim>
        <trim prefix="values (" suffix=")" suffixOverrides=",">
            <if test="title != null">#{title},</if>
            <if test="content != null">#{content},</if>
            <if test="summary != null">#{summary},</if>
            <if test="sourceUrl != null">#{sourceUrl},</if>
            <if test="source != null">#{source},</if>
            <if test="author != null">#{author},</if>
            <if test="publishTime != null">#{publishTime},</if>
            <if test="fetchTime != null">#{fetchTime},</if>
            <if test="status != null">#{status},</if>
            <if test="viewCount != null">#{viewCount},</if>
            <if test="createTime != null">#{createTime},</if>
            <if test="updateTime != null">#{updateTime},</if>
        </trim>
    </insert>

    <!-- 阅读数 +1 -->
    <update id="incrViewCount" parameterType="Long">
        update blog_people_daily set view_count = view_count + 1 where id = #{id}
    </update>

</mapper>
```

- [ ] **步骤 4：创建 Service 接口 `IBlogPeopleDailyService.java`**

```java
package com.ruoyi.blog_people_daily.service;

import java.util.List;
import com.ruoyi.blog_people_daily.domain.BlogPeopleDaily;

/**
 * 人民日报时评 服务层
 *
 * @author ruoyi
 */
public interface IBlogPeopleDailyService
{
    /** 查询人民日报时评列表 */
    public List<BlogPeopleDaily> selectBlogPeopleDailyList(BlogPeopleDaily query);

    /** 按ID查询人民日报时评（含阅读数+1） */
    public BlogPeopleDaily selectBlogPeopleDailyById(Long id);

    /** 按 source_url 去重新增：已存在返回0，不存在则入库返回1 */
    public int insertIfAbsent(BlogPeopleDaily article);
}
```

- [ ] **步骤 5：创建 Service 实现 `BlogPeopleDailyServiceImpl.java`**

```java
package com.ruoyi.blog_people_daily.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.blog_people_daily.domain.BlogPeopleDaily;
import com.ruoyi.blog_people_daily.mapper.BlogPeopleDailyMapper;
import com.ruoyi.blog_people_daily.service.IBlogPeopleDailyService;
import com.ruoyi.common.utils.DateUtils;

/**
 * 人民日报时评 服务实现
 *
 * @author ruoyi
 */
@Service
public class BlogPeopleDailyServiceImpl implements IBlogPeopleDailyService
{
    @Autowired
    private BlogPeopleDailyMapper blogPeopleDailyMapper;

    /**
     * 查询人民日报时评列表
     */
    @Override
    public List<BlogPeopleDaily> selectBlogPeopleDailyList(BlogPeopleDaily query)
    {
        return blogPeopleDailyMapper.selectBlogPeopleDailyList(query);
    }

    /**
     * 按ID查询人民日报时评（阅读数+1）
     */
    @Override
    public BlogPeopleDaily selectBlogPeopleDailyById(Long id)
    {
        blogPeopleDailyMapper.incrViewCount(id);
        return blogPeopleDailyMapper.selectBlogPeopleDailyById(id);
    }

    /**
     * 按 source_url 去重新增：预检 + 唯一索引兜底
     */
    @Override
    public int insertIfAbsent(BlogPeopleDaily article)
    {
        if (blogPeopleDailyMapper.selectCountBySourceUrl(article.getSourceUrl()) > 0)
        {
            return 0;
        }
        article.setFetchTime(DateUtils.getNowDate());
        article.setCreateTime(DateUtils.getNowDate());
        return blogPeopleDailyMapper.insertBlogPeopleDaily(article);
    }
}
```

- [ ] **步骤 6：编译验证**

运行：`mvn -pl ruoyi-admin -am compile -q`
预期：BUILD SUCCESS，无报错。

- [ ] **步骤 7：Commit**

```bash
git add ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/domain/BlogPeopleDaily.java \
        ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/mapper/BlogPeopleDailyMapper.java \
        ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/service/IBlogPeopleDailyService.java \
        ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/service/impl/BlogPeopleDailyServiceImpl.java \
        ruoyi-admin/src/main/resources/mapper/blog_people_daily/BlogPeopleDailyMapper.xml
git commit -m "feat(blog_people_daily): 持久层与Service（domain/mapper/xml/service，含insertIfAbsent去重）"
```

---

## 任务 3：抓取管线 — 依赖 / 配置 / Fetcher（RestTemplate + Rome）

**文件：**
- 修改：`pom.xml`（根，`<properties>` + `<dependencyManagement>`）
- 修改：`ruoyi-admin/pom.xml`（`<dependencies>`）
- 修改：`ruoyi-admin/src/main/resources/application.yml`（新增 `people:` 块）
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/domain/PeopleProperties.java`
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/service/PeopleDailyFetcher.java`

- [ ] **步骤 1：根 `pom.xml` 加版本属性 + 依赖管理**

`<properties>`（约 15-34 行，在 `springdoc.version` 后）追加：
```xml
        <rome.version>1.18.0</rome.version>
```

`<dependencyManagement>/<dependencies>`（约 37-173 行，在 `</dependencies>` 前）追加：
```xml
            <!-- RSS 解析（人民时评抓取） -->
            <dependency>
                <groupId>com.rometools</groupId>
                <artifactId>rome</artifactId>
                <version>${rome.version}</version>
            </dependency>
            <dependency>
                <groupId>com.rometools</groupId>
                <artifactId>rome-modules</artifactId>
                <version>${rome.version}</version>
            </dependency>
```

- [ ] **步骤 2：`ruoyi-admin/pom.xml` 引入依赖**

在 `<dependencies>`（约 112 行 `</dependencies>` 前，redisson 之后）追加：
```xml
        <!-- RSS 解析（人民时评抓取：rome + content:encoded 模块） -->
        <dependency>
            <groupId>com.rometools</groupId>
            <artifactId>rome</artifactId>
        </dependency>
        <dependency>
            <groupId>com.rometools</groupId>
            <artifactId>rome-modules</artifactId>
        </dependency>
```

- [ ] **步骤 3：`application.yml` 加 `people:` 块**

在 `ai:` 块之后（约 179 行后）追加，结构镜像 `ai.python`：
```yaml

# ==================== 人民时评抓取配置 ====================
people:
  rss:
    # 【填写】RSSHub 人民时评路由地址；按 RSSHub 文档确认确切路由，可改为自建实例域名
    url: https://rsshub.app/people/comment
    connect-timeout: 5000
    read-timeout: 15000
    source: 人民日报
```

- [ ] **步骤 4：创建 `PeopleProperties.java`**（镜像 `AiConfigProperties`）

```java
package com.ruoyi.blog_people_daily.domain;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 人民时评抓取配置属性
 * 对应 application.yml 中的 people 配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "people")
public class PeopleProperties
{
    private Rss rss = new Rss();

    @Data
    public static class Rss
    {
        /** RSSHub RSS 地址 */
        private String url = "https://rsshub.app/people/comment";
        /** 连接超时（毫秒） */
        private int connectTimeout = 5000;
        /** 读取超时（毫秒） */
        private int readTimeout = 15000;
        /** 来源名 */
        private String source = "人民日报";
    }
}
```

- [ ] **步骤 5：创建 `PeopleDailyFetcher.java`**

```java
package com.ruoyi.blog_people_daily.service;

import java.io.StringReader;
import java.util.Date;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import com.rometools.rome.feed.module.Module;
import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.modules.content.ContentModule;
import com.ruoyi.blog_people_daily.domain.BlogPeopleDaily;
import com.ruoyi.blog_people_daily.domain.PeopleProperties;

/**
 * 人民时评 RSS 抓取与解析
 *
 * @author ruoyi
 */
@Component
public class PeopleDailyFetcher
{
    private static final Logger log = LoggerFactory.getLogger(PeopleDailyFetcher.class);

    private final PeopleProperties peopleProperties;
    private final IBlogPeopleDailyService peopleDailyService;

    public PeopleDailyFetcher(PeopleProperties peopleProperties,
                              IBlogPeopleDailyService peopleDailyService)
    {
        this.peopleProperties = peopleProperties;
        this.peopleDailyService = peopleDailyService;
    }

    /**
     * 构建 RestTemplate（参考 PythonChatClient.createRestTemplate，带连接/读取超时）
     */
    private RestTemplate createRestTemplate()
    {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(peopleProperties.getRss().getConnectTimeout());
        factory.setReadTimeout(peopleProperties.getRss().getReadTimeout());
        return new RestTemplate(factory);
    }

    /**
     * 抓取并入库
     * @return 本次新增条数
     */
    public int fetchAndStore()
    {
        String url = peopleProperties.getRss().getUrl();
        log.info("[人民时评] 开始抓取: {}", url);
        String xml;
        try
        {
            xml = createRestTemplate().getForObject(url, String.class);
        }
        catch (Exception e)
        {
            log.error("[人民时评] 抓取失败（网络/超时），下次定时重试: {}", e.getMessage());
            return 0;
        }
        if (xml == null || xml.isEmpty())
        {
            log.warn("[人民时评] RSS 内容为空");
            return 0;
        }

        int inserted = 0;
        try
        {
            SyndFeedInput input = new SyndFeedInput();
            SyndFeed feed = input.build(new StringReader(xml));
            List<SyndEntry> entries = feed.getEntries();
            String source = peopleProperties.getRss().getSource();
            for (SyndEntry e : entries)
            {
                try
                {
                    String link = e.getLink();
                    if (link == null || link.isEmpty())
                    {
                        continue;
                    }
                    BlogPeopleDaily article = new BlogPeopleDaily();
                    article.setTitle(e.getTitle());
                    article.setSourceUrl(link);
                    article.setSource(source);
                    article.setAuthor(e.getAuthor());
                    article.setPublishTime(e.getPublishedDate());
                    String content = readContentEncoded(e);
                    article.setContent(content);
                    article.setSummary(buildSummary(e, content));
                    article.setStatus("0");
                    article.setViewCount(0L);
                    inserted += peopleDailyService.insertIfAbsent(article);
                }
                catch (Exception itemEx)
                {
                    log.error("[人民时评] 单条解析失败 link={} : {}", e.getLink(), itemEx.getMessage());
                }
            }
            log.info("[人民时评] 抓取完成，新增 {} 条", inserted);
        }
        catch (Exception parseEx)
        {
            log.error("[人民时评] RSS 解析失败: {}", parseEx.getMessage());
        }
        return inserted;
    }

    /** 读取 content:encoded（rome-modules ContentModule），回退到 description */
    @SuppressWarnings("unchecked")
    private String readContentEncoded(SyndEntry e)
    {
        Module module = e.getModule(ContentModule.URI);
        if (module instanceof ContentModule)
        {
            List<String> contents = ((ContentModule) module).getContents();
            if (contents != null && !contents.isEmpty())
            {
                return String.join("", contents);
            }
        }
        if (e.getDescription() != null && e.getDescription().getValue() != null)
        {
            return e.getDescription().getValue();
        }
        return "";
    }

    /** 摘要：取 description，无则截断正文纯文本到 200 字 */
    private String buildSummary(SyndEntry e, String content)
    {
        String desc = (e.getDescription() != null) ? e.getDescription().getValue() : null;
        if (desc != null && !desc.isEmpty())
        {
            return desc.length() > 200 ? desc.substring(0, 200) : desc;
        }
        String text = content == null ? "" : content.replaceAll("<[^>]+>", "").trim();
        return text.length() > 200 ? text.substring(0, 200) : text;
    }
}
```

> 构造器注入 `IBlogPeopleDailyService`（接口在任务 2 已建）。`readContentEncoded` 用 `rome-modules` 的 `ContentModule` 解析 RSS 2.0 `content:encoded`，取不到则回退到 `description`。抓取/解析失败一律 catch + log，不抛断，符合规格 §11。

- [ ] **步骤 6：编译验证**

运行：`mvn -pl ruoyi-admin -am compile -q`
预期：BUILD SUCCESS（rome 已被 aliyun nexus 镜像解析；若拉不到，见下方排错）。

> 排错：若 rome 拉取失败，确认根 `pom.xml` 的 `<mirrors>`（aliun nexus 代理 Maven Central），或临时 `mvn -pl ruoyi-admin -am dependency:tree | grep rome` 看是否解析。

- [ ] **步骤 7：Commit**

```bash
git add pom.xml ruoyi-admin/pom.xml \
        ruoyi-admin/src/main/resources/application.yml \
        ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/domain/PeopleProperties.java \
        ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/service/PeopleDailyFetcher.java
git commit -m "feat(blog_people_daily): 抓取管线（rome依赖/PeopleProperties配置/RestTemplate+Rome解析入库）"
```

---

## 任务 4：Quartz 触发 — Constants 白名单 + PeopleDailyTask

**文件：**
- 修改：`ruoyi-common/src/main/java/com/ruoyi/common/constant/Constants.java`（`JOB_WHITELIST_STR`）
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/task/PeopleDailyTask.java`

- [ ] **步骤 1：`Constants.JOB_WHITELIST_STR` 追加包前缀**

`Constants.java` 约第 166 行：
```java
// 原
public static final String[] JOB_WHITELIST_STR = { "com.ruoyi.quartz.task" };
// 改为
public static final String[] JOB_WHITELIST_STR = { "com.ruoyi.quartz.task", "com.ruoyi.blog_people_daily" };
```

> `ScheduleUtils.whiteList`（`ruoyi-quartz/.../util/ScheduleUtils.java`）用 `StringUtils.startsWithAny(invokeTarget, JOB_WHITELIST_STR)` 校验包前缀。任务 bean 必须在 `com.ruoyi.blog_people_daily.*` 包下。

- [ ] **步骤 2：创建 `PeopleDailyTask.java`**（模板 `RyTask`，但放 ruoyi-admin 内避免循环依赖）

```java
package com.ruoyi.blog_people_daily.task;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.ruoyi.blog_people_daily.service.PeopleDailyFetcher;

/**
 * 人民时评定时抓取任务
 * invokeTarget = peopleDailyTask.fetch（见 sys_job 种子）
 *
 * @author ruoyi
 */
@Component("peopleDailyTask")
public class PeopleDailyTask
{
    private static final Logger log = LoggerFactory.getLogger(PeopleDailyTask.class);

    @Autowired
    private PeopleDailyFetcher peopleDailyFetcher;

    /**
     * 无参入口：Quartz 每日 08:00 调用
     */
    public void fetch()
    {
        try
        {
            int inserted = peopleDailyFetcher.fetchAndStore();
            log.info("[人民时评] 定时任务完成，新增 {} 条", inserted);
        }
        catch (Exception e)
        {
            // 异常不抛断，记日志由 sys_job_log 兜底
            log.error("[人民时评] 定时任务异常: {}", e.getMessage(), e);
        }
    }
}
```

> bean 名 `peopleDailyTask` 对应 `sys_job.invoke_target = peopleDailyTask.fetch`。放 `ruoyi-admin` 的 `com.ruoyi.blog_people_daily.task` 包（**不**放 `ruoyi-quartz` 的 `com.ruoyi.quartz.task`，否则 `ruoyi-quartz → ruoyi-admin` 循环依赖）。

- [ ] **步骤 3：编译验证**

运行：`mvn -pl ruoyi-admin -am compile -q`
预期：BUILD SUCCESS。

- [ ] **步骤 4：启动应用 + 「执行一次」验证（抓取管线端到端）**

启动后端（IDE 运行 `RuoYiApplication` 或 `mvn -pl ruoyi-admin -am spring-boot:run`）。用 admin 登录后台 → 「系统监控 → 定时任务」→ 找到 `人民时评每日抓取`（invokeTarget=`peopleDailyTask.fetch`）→ 点「执行一次」。

预期：
- 「定时任务」列表该任务「最近执行结果」显示成功 / `sys_job_log` 新增一条成功日志。
- 抓取入库验证：
```sql
select id, title, source_url, publish_time, view_count
  from blog_people_daily order by id desc limit 5;
-- 应有若干行（取决于 RSSHub feed 当日内容）
```
- 若 RSSHub 公共实例 `https://rsshub.app/people/comment` 无内容或返回错误，日志会出现 `[人民时评] 抓取失败` 或 `RSS 解析失败`；改用自建 RSSHub 实例或可用的人民日报评论路由再执行一次（修改 `application.yml` 的 `people.rss.url`，无需重启即可热更——但 Quartz 任务读的是 PeopleProperties bean，改 YAML 需重启；首次联调时可直接在 `application.yml` 改 url 后重启）。

- [ ] **步骤 5：幂等验证**

再次点「执行一次」。预期：`select count(*) from blog_people_daily` 行数不变（`insertIfAbsent` 按 `source_url` 去重 + 唯一索引兜底）。

- [ ] **步骤 6：Commit**

```bash
git add ruoyi-common/src/main/java/com/ruoyi/common/constant/Constants.java \
        ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/task/PeopleDailyTask.java
git commit -m "feat(blog_people_daily): Quartz触发（Constants白名单追加+peopleDailyTask任务bean）"
```

---

## 任务 5：前台只读接口 — `BlogFrontPeopleDailyController`

**文件：**
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/controller/BlogFrontPeopleDailyController.java`

- [ ] **步骤 1：创建控制器**（命名对齐 `BlogFrontCommentController`，登录态：`@PreAuthorize("isAuthenticated()")`）

```java
package com.ruoyi.blog_people_daily.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.ruoyi.blog_people_daily.domain.BlogPeopleDaily;
import com.ruoyi.blog_people_daily.service.IBlogPeopleDailyService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;

/**
 * 人民日报时评 前台只读接口
 * 登录可见（common+ 角色），未登录由 SecurityConfig 默认 authenticated() 拦截
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/blog/renmin")
public class BlogFrontPeopleDailyController extends BaseController
{
    @Autowired
    private IBlogPeopleDailyService peopleDailyService;

    /**
     * 时评列表（按 publish_time 倒序，分页）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "10") Integer pageSize,
                           BlogPeopleDaily query)
    {
        PageHelper.startPage(pageNum, pageSize);
        List<BlogPeopleDaily> list = peopleDailyService.selectBlogPeopleDailyList(query);
        PageInfo<BlogPeopleDaily> page = new PageInfo<>(list);
        return AjaxResult.success()
                .put("rows", page.getList())
                .put("total", page.getTotal());
    }

    /**
     * 时评详情（阅读数 +1）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public AjaxResult detail(@PathVariable Long id)
    {
        BlogPeopleDaily article = peopleDailyService.selectBlogPeopleDailyById(id);
        if (article == null)
        {
            return AjaxResult.error("文章不存在");
        }
        return AjaxResult.success(article);
    }
}
```

> 前端 `listRenmin` 读 `res.rows` / `res.total`，`getRenmin` 读 `res.data`（AjaxResult.success(article) 把 article 放在 `data` 键）。`@PreAuthorize("isAuthenticated()")` 对齐 `BlogFrontCommentController.getChildren` 的登录态写法；不加 `@Anonymous`（区别于评论列表的免登录）。

- [ ] **步骤 2：编译验证**

运行：`mvn -pl ruoyi-admin -am compile -q`
预期：BUILD SUCCESS。

- [ ] **步骤 3：启动应用 + 接口验证**

启动后端。先登录拿 token（admin 或 common）：
```bash
# 登录（端口 8086，按 application.yml 的 admin.allowed-ips 要求需本机访问）
curl -X POST -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123","code":"<验证码>","uuid":"<uuid>"}' \
  http://localhost:8086/login
# 用返回的 token 验证：
curl -H "Authorization: Bearer <token>" \
  "http://localhost:8086/blog/renmin/list?pageNum=1&pageSize=10"
curl -H "Authorization: Bearer <token>" \
  http://localhost:8086/blog/renmin/1
# 无 token 应被拒：
curl -i http://localhost:8086/blog/renmin/list
```
预期：带 token 的 list 返回 `{"code":200,"rows":[...],"total":N}`；detail 返回 `{"code":200,"data":{...}}` 且再次请求同一 id 时 `data.viewCount` 递增；无 token 返回 401。

> 若任务 4 尚未抓到数据，list 的 `rows` 可能为空（合法空态），detail 用 id=1 可能「文章不存在」——这是正常的，等抓取成功后再验证详情。

- [ ] **步骤 4：Commit**

```bash
git add ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/controller/BlogFrontPeopleDailyController.java
git commit -m "feat(blog_people_daily): 前台只读接口（/blog/renmin list+detail，登录可见）"
```

---

## 任务 6：前端骨架 — 依赖 / API / 路由 / 导航入口

**文件：**
- 修改：`ruoyi-ui/package.json`
- 创建：`ruoyi-ui/src/api/blog_article/renmin.js`
- 修改：`ruoyi-ui/src/views/blog_new/router/index.js`
- 修改：`ruoyi-ui/src/views/blog_new/index.vue`

- [ ] **步骤 1：安装 dompurify**

```bash
cd ruoyi-ui
npm i dompurify@2.4.1 --save
```
预期：`package.json` 的 `dependencies` 出现 `"dompurify": "2.4.1"`（与现有 marked/markdown-it 同区，不破坏 webpack 4 兼容——DOMPurify 2.x 提供 UMD/CJS 构建）。

- [ ] **步骤 2：创建 API `renmin.js`**（模板：`src/api/blog_article/article.js` 的 `listArticle`/`getArticle`）

```js
import request from '@/utils/request'

// 查询人民时评列表
export function listRenmin(query) {
  return request({
    url: '/blog/renmin/list',
    method: 'get',
    params: query
  })
}

// 查询人民时评详情
export function getRenmin(id) {
  return request({
    url: '/blog/renmin/' + id,
    method: 'get'
  })
}
```

- [ ] **步骤 3：路由追加 `renmin` + `renmin/:id` 子路由**

`ruoyi-ui/src/views/blog_new/router/index.js` 的 `/cloud-smoke` `children` 数组（在 `article/:id` 子路由之后、`children` 闭合 `]` 之前）追加两条，风格镜像 `home` / `article/:id`：

```js
      {
        path: 'renmin',
        name: 'RenMinList',
        component: () => import('@/views/blog_new/views/RenMinList.vue'),
        meta: { title: '人民时评', roles: ['common'] }
      },
      {
        path: 'renmin/:id',
        name: 'RenMinArticle',
        hidden: true,
        component: () => import('@/views/blog_new/views/RenMinArticle.vue'),
        meta: { title: '人民时评', roles: ['common'] }
      },
```

> `roles: ['common']` 与同级路由一致，admin 默认也可访问（RuoYi 角色放行规则）。`renmin/:id` 设 `hidden: true`，不在导航里出现独立项。

- [ ] **步骤 4：导航栏加入「人民时评」入口**

`ruoyi-ui/src/views/blog_new/index.vue` 的 `<nav class="nav-center">` 内（`归档` 那个 `.nav-item` 之后）追加：
```html
          <div class="nav-item" @click="handleRenminClick"><i class="el-icon-document"></i> 人民时评</div>
```
并在 `methods` 中（`handleGongkaoClick` 旁）追加：
```js
    handleRenminClick() {
      this.$router.push('/cloud-smoke/renmin')
    },
```

> 不改 `isArticlePage` 计算属性：`RenMinArticle` 显示导航栏，正文单栏 + 右侧 sticky 的 `top: 84px` 正好让出导航高度（与 `GongKao` 一致）。

- [ ] **步骤 5：验证前端构建**

运行：`cd ruoyi-ui && npm run dev`
预期：编译无错（控制台无 `Failed to resolve component` / 路由解析错误）。浏览器（登录 common 或 admin）访问 `http://localhost/cloud-smoke/renmin` → 路由命中 `RenMinList.vue`（此时页面内容待任务 7 补全，组件存在即算通过；若组件文件未建则编译报错——任务 6 与 7 可合并执行，或先在任务 6 步骤里建空壳 `RenMinList.vue` 仅 `export default { name: 'RenMinList' }` 占位，任务 7 再填实）。

- [ ] **步骤 6：Commit**

```bash
git add ruoyi-ui/package.json ruoyi-ui/package-lock.json \
        ruoyi-ui/src/api/blog_article/renmin.js \
        ruoyi-ui/src/views/blog_new/router/index.js \
        ruoyi-ui/src/views/blog_new/index.vue
git commit -m "feat(renmin): 前端骨架（dompurify依赖/renmin.js API/路由/导航入口）"
```

---

## 任务 7：报纸式列表页 — `RenMinList.vue`

**文件：**
- 创建：`ruoyi-ui/src/views/blog_new/views/RenMinList.vue`

- [ ] **步骤 1：创建列表页组件**

```vue
<template>
  <div class="renmin-list-page">
    <!-- 刊头 -->
    <header class="renmin-masthead">
      <div class="masthead-inner">
        <h1 class="masthead-title">人民日报·人民时评</h1>
        <div class="masthead-rule top"></div>
        <div class="masthead-meta">
          <span>{{ today }}</span>
          <span>第 {{ total }} 篇</span>
          <span>来源：人民日报</span>
        </div>
        <div class="masthead-rule bottom"></div>
      </div>
    </header>

    <!-- 头版多栏网格 -->
    <main class="renmin-main">
      <div v-loading="loading" class="renmin-grid">
        <article v-for="(item, idx) in articleList" :key="item.id"
                 class="renmin-card" :class="{ lead: idx === 0 }"
                 @click="goArticle(item.id)">
          <div class="card-meta">
            <span class="card-source">{{ item.source }}</span>
            <span class="card-date">{{ formatDate(item.publishTime) }}</span>
            <span v-if="item.author" class="card-author">{{ item.author }}</span>
          </div>
          <h2 class="card-title">{{ item.title }}</h2>
          <p class="card-summary">{{ item.summary || '暂无摘要' }}</p>
          <div class="card-footer"><span class="read-link">阅读全文 <i class="el-icon-arrow-right"></i></span></div>
        </article>
        <el-empty v-if="!loading && articleList.length === 0" description="暂无时评文章，等待每日抓取" />
      </div>

      <!-- 分页（模板：CloudSmokeHome 的 el-pagination） -->
      <div class="renmin-pager" v-if="total > 0">
        <el-pagination
          background
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
          :current-page="queryParams.pageNum"
          :page-size="queryParams.pageSize"
          :page-sizes="[10, 20, 50]"
          layout="total, prev, pager, next, jumper"
          :total="total">
        </el-pagination>
      </div>
    </main>
  </div>
</template>

<script>
import { listRenmin } from '@/api/blog_article/renmin'

export default {
  name: 'RenMinList',
  data() {
    return {
      articleList: [],
      loading: false,
      total: 0,
      queryParams: { pageNum: 1, pageSize: 10 }
    }
  },
  computed: {
    today() {
      const d = new Date()
      return `${d.getFullYear()}.${String(d.getMonth() + 1).padStart(2, '0')}.${String(d.getDate()).padStart(2, '0')}`
    }
  },
  created() {
    this.getList()
  },
  methods: {
    async getList() {
      this.loading = true
      try {
        const res = await listRenmin({ pageNum: this.queryParams.pageNum, pageSize: this.queryParams.pageSize })
        if (res.code === 200 || res.code === 0) {
          this.articleList = res.rows || []
          this.total = res.total || 0
        }
      } catch (e) {
        console.error('加载人民时评列表失败:', e)
        this.articleList = []
      } finally {
        this.loading = false
      }
    },
    handleSizeChange(size) {
      this.queryParams.pageSize = size
      this.queryParams.pageNum = 1
      this.getList()
    },
    handleCurrentChange(page) {
      this.queryParams.pageNum = page
      this.getList()
    },
    goArticle(id) {
      this.$router.push(`/cloud-smoke/renmin/${id}`)
    },
    formatDate(t) {
      if (!t) return ''
      return String(t).replace('T', ' ').slice(0, 10)
    }
  }
}
</script>

<style lang="scss" scoped>
.renmin-list-page { max-width: 1200px; margin: 0 auto; padding: 24px 16px 60px; }

/* 刊头：双线分隔的报纸 masthead */
.renmin-masthead { text-align: center; margin-bottom: 28px; font-family: Georgia, 'Songti SC', serif; }
.masthead-title { font-size: 34px; font-weight: 800; letter-spacing: 4px; margin: 0 0 6px; }
.masthead-meta { display: flex; justify-content: center; gap: 18px; font-size: 13px; color: #6b7280; padding: 6px 0; }
.masthead-rule { border-top: 3px double #333; }
.masthead-rule.bottom { border-top: 1px solid #999; margin-top: 2px; }

/* 头版多栏网格：首篇 lead 跨 2 列 */
.renmin-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 18px 22px; }
.renmin-card { cursor: pointer; padding: 14px 0; border-bottom: 1px solid #e5e5e5; transition: background .2s; }
.renmin-card:hover { background: #faf8f3; }
.renmin-card.lead { grid-column: span 2; border-bottom: 2px solid #333; }
.card-meta { display: flex; gap: 12px; font-size: 12px; color: #9a8f6f; margin-bottom: 6px; }
.card-title { font-family: Georgia, 'Songti SC', serif; font-size: 18px; font-weight: 700; line-height: 1.4; margin: 0 0 8px; color: #1a1a1a; }
.renmin-card.lead .card-title { font-size: 26px; }
.card-summary { font-size: 14px; color: #555; line-height: 1.7; margin: 0 0 8px;
  display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }
.card-footer { font-size: 13px; color: #b45309; }
.renmin-pager { margin-top: 32px; text-align: center; }

@media (max-width: 768px) {
  .renmin-grid { grid-template-columns: 1fr; }
  .renmin-card.lead { grid-column: span 1; }
}
</style>
```

- [ ] **步骤 2：验证（列表渲染 + 分页 + 空态）**

`npm run dev` 下，登录 common（或 admin）→ 访问 `/cloud-smoke/renmin`。
预期：刊头双线分隔；首篇 lead 跨 2 列、其余 3 栏网格；切换页大小/跳页触发 `getList`；无数据时显示「暂无时评文章，等待每日抓取」。若后端尚未抓到数据，列表为空属正常。

- [ ] **步骤 3：Commit**

```bash
git add ruoyi-ui/src/views/blog_new/views/RenMinList.vue
git commit -m "feat(renmin): 报纸式列表页（刊头头版多栏网格+分页+空态）"
```

---

## 任务 8：报纸式正文页 — `RenMinArticle.vue`（单栏 + DOMPurify + 右侧 sticky 占位）

**文件：**
- 创建：`ruoyi-ui/src/views/blog_new/views/RenMinArticle.vue`

- [ ] **步骤 1：创建正文页组件**

```vue
<template>
  <div class="renmin-article-page">
    <div class="article-wrapper">
      <!-- 刊头 -->
      <header class="renmin-masthead">
        <h1 class="masthead-title">人民日报·人民时评</h1>
        <div class="masthead-rule"></div>
        <div class="masthead-meta">
          <span>{{ formatDate(article.publishTime) }}</span>
          <span>来源：{{ article.source }}</span>
        </div>
      </header>

      <!-- 单栏正文（DOMPurify 清洗 RSSHub HTML，不经 marked） -->
      <main v-loading="loading" class="article-main">
        <div v-if="article.id" class="article-body">
          <h2 class="article-title">{{ article.title }}</h2>
          <div class="article-byline">
            <span v-if="article.author">{{ article.author }}</span>
            <span>{{ formatDate(article.publishTime) }}</span>
            <span><i class="el-icon-view"></i> {{ article.viewCount || 0 }}</span>
          </div>
          <!-- 关键：DOMPurify.sanitize 清洗后 v-html，防 XSS -->
          <article class="article-content" v-html="sanitizedContent"></article>
        </div>
        <el-empty v-if="!loading && !article.id" description="文章不存在" />
      </main>

      <!-- 右侧 sticky 栏：Phase 1 占位，Phase 2 接批注 -->
      <aside class="article-aside">
        <div class="aside-card">
          <h3 class="aside-title"><i class="el-icon-document"></i> 今日时评</h3>
          <p class="aside-hint">侧边批注栏（Phase 2 接入按用户批注/高亮）</p>
        </div>
        <div class="aside-card">
          <h3 class="aside-title"><i class="el-icon-reading"></i> 相关阅读</h3>
          <ul class="aside-list">
            <li v-for="r in related" :key="r.id" @click="$router.push(`/cloud-smoke/renmin/${r.id}`)">{{ r.title }}</li>
          </ul>
        </div>
      </aside>
    </div>
  </div>
</template>

<script>
import DOMPurify from 'dompurify'
import { getRenmin, listRenmin } from '@/api/blog_article/renmin'

export default {
  name: 'RenMinArticle',
  data() {
    return {
      article: {},
      related: [],
      loading: false
    }
  },
  computed: {
    sanitizedContent() {
      // RSSHub 给的是 HTML，不经 marked，直接 sanitize + v-html
      const html = this.article.content || ''
      return DOMPurify.sanitize(html, { USE_PROFILES: { html: true } })
    }
  },
  watch: {
    $route() { this.load() }
  },
  created() {
    this.load()
  },
  methods: {
    async load() {
      const id = this.$route.params.id
      if (!id) return
      this.loading = true
      try {
        const res = await getRenmin(id)
        if (res.code === 200 || res.code === 0) {
          this.article = res.data || {}
          this.loadRelated()
        } else {
          this.article = {}
        }
      } catch (e) {
        console.error('加载人民时评详情失败:', e)
        this.article = {}
      } finally {
        this.loading = false
      }
    },
    async loadRelated() {
      try {
        const res = await listRenmin({ pageNum: 1, pageSize: 5 })
        this.related = (res.rows || []).filter(r => r.id !== this.article.id).slice(0, 4)
      } catch (e) { this.related = [] }
    },
    formatDate(t) {
      if (!t) return ''
      return String(t).replace('T', ' ').slice(0, 10)
    }
  }
}
</script>

<style lang="scss" scoped>
.renmin-article-page { max-width: 1200px; margin: 0 auto; padding: 24px 16px 60px; }

/* 双栏：单栏正文 + 右侧 sticky（模板：GongKao 的 .content-wrapper sticky 食谱） */
.article-wrapper { display: flex; gap: 32px; }
.article-main { flex: 1; min-width: 0; }
.article-aside { width: 260px; flex-shrink: 0; align-self: flex-start; position: sticky; top: 84px; }

/* 刊头 */
.renmin-masthead { text-align: center; margin-bottom: 24px; font-family: Georgia, 'Songti SC', serif; }
.masthead-title { font-size: 28px; font-weight: 800; letter-spacing: 3px; margin: 0 0 6px; }
.masthead-rule { border-top: 3px double #333; }
.masthead-meta { display: flex; justify-content: center; gap: 16px; font-size: 12px; color: #6b7280; padding-top: 6px; }

/* 单栏报纸排版：衬线 + 首字下沉 + 段落分隔线 */
.article-title { font-family: Georgia, 'Songti SC', serif; font-size: 30px; font-weight: 800; line-height: 1.35; margin: 0 0 12px; }
.article-byline { display: flex; gap: 16px; font-size: 13px; color: #888; padding-bottom: 12px; border-bottom: 1px solid #ddd; margin-bottom: 20px; }
.article-content { font-family: Georgia, 'Songti SC', serif; font-size: 17px; line-height: 1.95; color: #222; }
.article-content ::v-deep p { margin: 0 0 18px; padding-bottom: 12px; border-bottom: 1px solid #f0e9d6; }
.article-content ::v-deep p:first-of-type::first-letter { font-size: 3.2em; font-weight: 700; float: left; line-height: 0.8; padding: 6px 8px 0 0; }
.article-content ::v-deep img { max-width: 100%; height: auto; }
.article-content ::v-deep a { color: #b45309; }

/* 右侧栏 */
.aside-card { border: 1px solid #e2e6ee; border-radius: 8px; padding: 14px; margin-bottom: 16px; background: #fff; }
.aside-title { font-size: 14px; margin: 0 0 8px; color: #1a56db; }
.aside-hint { font-size: 12px; color: #9aa3b2; margin: 0; }
.aside-list { list-style: none; padding: 0; margin: 0; }
.aside-list li { font-size: 13px; color: #4b5563; padding: 6px 0; cursor: pointer; border-bottom: 1px dashed #eee; }
.aside-list li:hover { color: #b45309; }

@media (max-width: 768px) {
  .article-wrapper { flex-direction: column; }
  .article-aside { width: 100%; position: static; }
}
</style>
```

> 右侧 sticky 栏为 Phase 2 批注/高亮预留：`top: 84px` 与 `GongKao` 一致让出导航栏高度。正文单栏保证 Phase 2 文本选区/高亮锚定最可控。DOMPurify 在 `computed` 里清洗 `article.content`，`v-html="sanitizedContent"`。

- [ ] **步骤 2：验证（正文排版 + 清洗 + 右侧栏 + 阅读数）**

`npm run dev` 下，从列表页点任意时评 → 跳 `/cloud-smoke/renmin/:id`。
预期：刊头；标题/作者/时间/阅读数；正文衬线、首段首字下沉、段落间细虚线；右侧 sticky「今日时评 / 相关阅读」栏随正文滚动而固定；改 id 再进同一篇 → `viewCount` +1。
安全验证：在浏览器控制台 `document.querySelector('.article-content').innerHTML` 确认无 `<script>` 标签残留（DOMPurify 已剥离）。

- [ ] **步骤 3：Commit**

```bash
git add ruoyi-ui/src/views/blog_new/views/RenMinArticle.vue
git commit -m "feat(renmin): 报纸式正文页（单栏排版+首字下沉+DOMPurify清洗+右侧sticky占位）"
```

---

## 任务 9：端到端验证与权限收尾

**文件：**
- 修改：`CLAUDE.md`（TODO 勾选）— 仅文档收尾，可选

- [ ] **步骤 1：全链路端到端**

后端 + 前端均启动（后端 8086，前端 80 代理）。用 admin 后台「定时任务」对 `peopleDailyTask.fetch` 点一次「执行一次」确保有数据。

- common 用户登录 → 落到 `/cloud-smoke`（任务 1 已修）→ 导航点「人民时评」→ 列表页多栏头版 → 点文章 → 正文报纸排版 → 返回翻页。
- admin 登录同样可访问 `/cloud-smoke/renmin`（`roles:['common']` 对 admin 放行）。

- [ ] **步骤 2：权限验证（未登录拦截）**

退出登录，浏览器直接访问 `http://localhost/cloud-smoke/renmin`。
预期：跳转登录页（`renmin` 不在 `permission.js` 的 `whiteList`，前端守卫拦截）；后端 `GET /blog/renmin/list` 无 token 返回 401。

- [ ] **步骤 3：幂等与失败容忍复查**

后台「执行一次」再点一次 → `blog_people_daily` 行数不变（去重生效）。若 RSSHub 路由临时不可用，后台「定时任务」最近执行结果应显示失败但**不影响**已有数据与前端阅读（规格 §11）。

- [ ] **步骤 4：文档收尾（可选）**

`CLAUDE.md`「TODO」中「接入半月谈和人民日报的最新文章，定时抓取最新数据供阅读」一项标注人民日报部分已落地（半月谈仍待办）。例如：
```markdown
- [~] 接入半月谈和人民日报的最新文章，定时抓取最新数据供阅读（人民日报时评 Phase1 已落地，半月谈待办）
```

- [ ] **步骤 5：Commit（如有文档改动）**

```bash
git add CLAUDE.md
git commit -m "docs: 人民时评 Phase1 落地，更新 TODO"
```

---

## 自检（规格覆盖度 / 占位符 / 类型一致性）

**1. 规格覆盖度对照：**
| 规格（§） | 覆盖任务 |
|---|---|
| §4 架构（Quartz→Fetcher→Rome→去重入库；前端列表/正文） | 任务 3/4（后端流水线）+ 任务 6/7/8（前端） |
| §5 数据模型 `blog_people_daily` 13 列 + uk_source_url | 任务 1（DDL）+ 任务 2（resultMap/insert） |
| §6 后端组件 PeopleDailyTask/Fetcher/domain/mapper/service/Controller | 任务 1-5 |
| §6 Constants 白名单 + sys_job 种子 | 任务 1（种子）+ 任务 4（白名单） |
| §7 前端 路由/API/RenMinList/RenMinArticle + dompurify | 任务 6/7/8 |
| §7 不改 permission.js 白名单（renmin 登录可见） | 任务 9 步骤 2 验证（确认不改 whiteList） |
| §8 配置 people.rss.* + PeopleProperties | 任务 3 |
| §9 依赖 rome/rome-modules（后端）+ dompurify（前端） | 任务 3（rome）+ 任务 6（dompurify） |
| §10 数据流（抓取流/阅读流） | 任务 4（抓取验证）+ 任务 5/7/8（阅读流） |
| §11 错误处理（抓取失败不中断/单条跳过/去重兜底/空态/不存在提示/DOMPurify） | 任务 3（fetch catch）+ 任务 2（insertIfAbsent）+ 任务 7（空态）+ 任务 8（不存在/清洗） |
| §12 测试（执行一次+幂等/登录访问/未登录拦截/真实路由确认） | 任务 4 步骤 4-5 + 任务 9 |

**遗漏：** 无。规格 §13 为复用点参考（file:line），非待实现需求。

**2. 占位符扫描：** 无「待定/TODO/后续实现」字样。`application.yml` 的 `# 【填写】` 是项目既有占位约定（非计划缺陷），指向实现者按 RSSHub 文档填真实路由。所有代码步骤含可运行代码块。

**3. 类型一致性：**
- `IBlogPeopleDailyService` 方法 `selectBlogPeopleDailyList` / `selectBlogPeopleDailyById` / `insertIfAbsent` — 任务 2 定义、任务 3 Fetcher 调 `insertIfAbsent`、任务 5 Controller 调 `selectBlogPeopleDailyList`/`selectBlogPeopleDailyById`，签名一致。
- `BlogPeopleDailyMapper` 方法 `selectBlogPeopleDailyList`/`selectBlogPeopleDailyById`/`selectCountBySourceUrl`/`insertBlogPeopleDaily`/`incrViewCount` — 任务 2 接口与 XML 一一对应；`Service` 调 `incrViewCount`（XML `update id="incrViewCount"`）一致。
- bean 名 `peopleDailyTask`（任务 4 `@Component("peopleDailyTask")`）= `sys_job.invoke_target='peopleDailyTask.fetch'`（任务 1 种子）一致。
- 前端 API `listRenmin`/`getRenmin`（任务 6）= 列表页/正文页调用名（任务 7/8）一致；URL `/blog/renmin/list`、`/blog/renmin/{id}` 与 Controller（任务 5）一致。
- 路由 `renmin` / `renmin/:id` / 组件 `RenMinList` / `RenMinArticle`（任务 6）与文件名（任务 7/8）一致。

---

## 执行交接

计划已完成并保存到 `docs/superpowers/plans/2026-08-27-renmin-commentary.md`。两种执行方式：

**1. 子代理驱动（推荐）** — 每个任务调度一个新的子代理，任务间进行审查，快速迭代

**2. 内联执行** — 在当前会话中使用 executing-plans 执行任务，批量执行并设有检查点

选哪种方式？

- 若选子代理驱动：必需子技能 `superpowers:subagent-driven-development`，每个任务一个新子代理 + 两阶段审查。
- 若选内联执行：必需子技能 `superpowers:executing-plans`，批量执行并设检查点供审查。



