# 人民时评正文标记与批注（Phase 2）实现计划

> **面向 AI 代理的工作者：** 必需子技能：使用 superpowers:subagent-driven-development（推荐）或 superpowers:executing-plans 逐任务实现此计划。步骤使用复选框（`- [ ]`）语法来跟踪进度。

**目标：** 给人民时评详情页加「正文标记（加粗/下划线/6 色高亮，字符偏移锚定）」+「侧边栏批注（带语义标签条目，增删改+排序）」，均按 `user_id` 私有持久化。

**架构：** 后端两张表 `blog_people_marker`/`blog_people_annotation`（按 `article_id + user_id` 隔离），各一套若依分层（domain/mapper/XML/service/controller），REST 挂 `/blog/renmin/marker` 与 `/blog/renmin/annotation`，`@PreAuthorize` + `SecurityUtils.getUserId()`。前端选中文字弹浮动工具栏，用 TreeWalker 算字符偏移，渲染时按偏移包 `<span>` 复现；右栏批注走接口 CRUD 替换静态示例。

**技术栈：** Spring Boot 4.0.3 + MyBatis 原生 XML（无 MyBatis-Plus）+ JWT 鉴权；Vue 2.6 + Element UI 2.15 + 原生 DOM Selection/Range。

**规格来源：** `docs/superpowers/specs/2026-08-27-renmin-annotation-design.md`（已批准）。

---

## 关于验证方式的适配说明

本仓库**无单元测试基础设施**（`CLAUDE.md`：「如未实现测试则跳过」，`mvn clean package -DskipTests`）。本计划不套用「先写失败 JUnit」微循环，改用**编译验证 + 接口/DB/浏览器集成验证**，步骤仍保持「操作 + 期望 + commit」粒度。所有命令为可执行实命令。

## 环境备注（重要）

- 命令行 mvn 默认用 JDK 8（系统 `JAVA_HOME=D:/Environment/jdk1.8.0_202`），会报「无效的目标发行版: 17」。后端编译/打包**必须**用 `JAVA_HOME="D:/Environment/jdk-17" PATH="D:/Environment/jdk-17/bin:$PATH" mvn ...`。
- 跑应用用 `"D:/Environment/jdk-17/bin/java" -jar ruoyi-admin/target/ruoyi-admin.jar`（`java -jar` 直接跑会吃到 PATH 里的 JDK 8）。
- 数据库：`localhost:3306/ruoyi`，`root/123456`（见 `application.yml`）。
- 登录获取 token 需数学验证码，答案在 Redis `captcha_codes:{uuid}`（redis-cli 位于 `D:/Environment/Redis-8.8.0-Windows-x64-cygwin-with-Service/redis-cli.exe`，取值 `sed 's/[^0-9-]//g'` 提数字）。

## 文件结构

### 后端（`ruoyi-admin` 下 `com.ruoyi.blog_people_daily`）

| 文件 | 职责 | 动作 |
|---|---|---|
| `sql/ry_blog_ai.sql` | 追加两张表 DDL | 修改 |
| `domain/BlogPeopleMarker.java` | 标记实体 | 创建 |
| `domain/BlogPeopleAnnotation.java` | 批注实体 | 创建 |
| `mapper/BlogPeopleMarkerMapper.java` + `resources/mapper/blog_people_daily/BlogPeopleMarkerMapper.xml` | 标记数据层 | 创建 |
| `mapper/BlogPeopleAnnotationMapper.java` + `resources/mapper/blog_people_daily/BlogPeopleAnnotationMapper.xml` | 批注数据层 | 创建 |
| `service/IBlogPeopleMarkerService.java` + `service/impl/BlogPeopleMarkerServiceImpl.java` | 标记服务 | 创建 |
| `service/IBlogPeopleAnnotationService.java` + `service/impl/BlogPeopleAnnotationServiceImpl.java` | 批注服务 | 创建 |
| `controller/BlogFrontPeopleMarkerController.java` | 标记前台接口 `/blog/renmin/marker` | 创建 |
| `controller/BlogFrontPeopleAnnotationController.java` | 批注前台接口 `/blog/renmin/annotation` | 创建 |

### 前端（`ruoyi-ui/src`）

| 文件 | 职责 | 动作 |
|---|---|---|
| `api/blog_article/renmin.js` | 追加 marker/annotation API | 修改 |
| `utils/textMarker.js` | 选区偏移计算 + 标记包裹（TreeWalker + Range） | 创建 |
| `views/blog_new/views/RenMinArticle.vue` | 浮动工具栏 + 标记渲染 + 批注编辑 | 修改 |

---

## 任务 1：数据库层 — 两张表 DDL

**文件：**
- 修改：`sql/ry_blog_ai.sql`（末尾追加）

- [ ] **步骤 1：追加建表 DDL**

```sql
-- ----------------------------
-- 人民时评正文标记表（Phase 2：按 user 私有的文本标记）
-- ----------------------------
drop table if exists blog_people_marker;
create table blog_people_marker (
  id              bigint(20)     not null auto_increment    comment '主键ID',
  article_id      bigint(20)     not null                   comment '文章ID(关联blog_people_daily.id)',
  user_id         bigint(20)     not null                   comment '用户ID(关联sys_user.user_id)',
  mark_type       varchar(32)    not null                   comment '标记类型(bold/underline/highlight-point/issue/evidence/reason/meaning/quote)',
  start_offset    int            not null                   comment '纯文本字符偏移(含)',
  end_offset      int            not null                   comment '纯文本字符偏移(不含)',
  selected_text   varchar(500)   default ''                 comment '选中文字(校验)',
  create_time     datetime                                  comment '创建时间',
  update_time     datetime                                  comment '更新时间',
  primary key (id),
  key idx_article_user (article_id, user_id)
) engine=innodb auto_increment=1 comment = '人民时评正文标记表';

-- ----------------------------
-- 人民时评批注表（Phase 2：侧边栏带标签批注）
-- ----------------------------
drop table if exists blog_people_annotation;
create table blog_people_annotation (
  id              bigint(20)     not null auto_increment    comment '主键ID',
  article_id      bigint(20)     not null                   comment '文章ID',
  user_id         bigint(20)     not null                   comment '用户ID',
  tag             varchar(32)    not null                   comment '语义标签(point/issue/evidence/reason/meaning/quote)',
  content         varchar(1000)  default ''                 comment '批注内容',
  sort_order      int            default 0                  comment '排序',
  create_time     datetime                                  comment '创建时间',
  update_time     datetime                                  comment '更新时间',
  primary key (id),
  key idx_article_user (article_id, user_id)
) engine=innodb auto_increment=1 comment = '人民时评批注表';
```

- [ ] **步骤 2：导入并验证**

运行（把库名换成你的，即 `application.yml` 里的 `ruoyi`）：
```bash
mysql -uroot -p123456 ruoyi < sql/ry_blog_ai.sql
```
预期：无报错。验证：
```sql
desc blog_people_marker;      -- 9 列，含 idx_article_user
desc blog_people_annotation;  -- 8 列，含 idx_article_user
```

- [ ] **步骤 3：Commit**

```bash
git add sql/ry_blog_ai.sql
git commit -m "feat(blog_people_daily): 新增正文标记表与批注表（Phase2）"
```

---

## 任务 2：标记后端 — domain/mapper/XML/service/controller

**文件：**
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/domain/BlogPeopleMarker.java`
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/mapper/BlogPeopleMarkerMapper.java`
- 创建：`ruoyi-admin/src/main/resources/mapper/blog_people_daily/BlogPeopleMarkerMapper.xml`
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/service/IBlogPeopleMarkerService.java`
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/service/impl/BlogPeopleMarkerServiceImpl.java`
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/controller/BlogFrontPeopleMarkerController.java`

- [ ] **步骤 1：创建 domain `BlogPeopleMarker.java`**

```java
package com.ruoyi.blog_people_daily.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 人民时评正文标记对象 blog_people_marker
 *
 * @author ruoyi
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
public class BlogPeopleMarker extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 文章ID（关联blog_people_daily.id） */
    private Long articleId;

    /** 用户ID（关联sys_user.user_id） */
    private Long userId;

    /** 标记类型（bold/underline/highlight-point/issue/evidence/reason/meaning/quote） */
    private String markType;

    /** 纯文本字符偏移（含） */
    private Integer startOffset;

    /** 纯文本字符偏移（不含） */
    private Integer endOffset;

    /** 选中文字（校验用） */
    private String selectedText;
    // createTime/updateTime 由 BaseEntity 提供
}
```

- [ ] **步骤 2：创建 Mapper 接口 `BlogPeopleMarkerMapper.java`**

```java
package com.ruoyi.blog_people_daily.mapper;

import java.util.List;
import com.ruoyi.blog_people_daily.domain.BlogPeopleMarker;

/**
 * 人民时评正文标记 数据层
 *
 * @author ruoyi
 */
public interface BlogPeopleMarkerMapper
{
    /** 查询某用户对某文章的标记列表（按偏移排序） */
    public List<BlogPeopleMarker> selectMarkerList(Long articleId, Long userId);

    /** 新增标记（自增主键回写 id） */
    public int insertMarker(BlogPeopleMarker marker);

    /** 删除标记（校验归属） */
    public int deleteMarker(Long id, Long userId);
}
```

- [ ] **步骤 3：创建 Mapper XML `BlogPeopleMarkerMapper.xml`**

```xml
<?xml version="1.0" encoding="UTF-8" ?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.ruoyi.blog_people_daily.mapper.BlogPeopleMarkerMapper">

    <resultMap type="BlogPeopleMarker" id="BlogPeopleMarkerResult">
        <result property="id"           column="id"            />
        <result property="articleId"    column="article_id"    />
        <result property="userId"       column="user_id"       />
        <result property="markType"     column="mark_type"     />
        <result property="startOffset"  column="start_offset"  />
        <result property="endOffset"    column="end_offset"    />
        <result property="selectedText" column="selected_text" />
        <result property="createTime"   column="create_time"   />
        <result property="updateTime"   column="update_time"   />
    </resultMap>

    <!-- 查询标记列表（按偏移排序） -->
    <select id="selectMarkerList" resultMap="BlogPeopleMarkerResult">
        select id, article_id, user_id, mark_type, start_offset, end_offset, selected_text, create_time, update_time
        from blog_people_marker
        where article_id = #{articleId} and user_id = #{userId}
        order by start_offset, end_offset
    </select>

    <!-- 新增标记 -->
    <insert id="insertMarker" parameterType="BlogPeopleMarker" useGeneratedKeys="true" keyProperty="id">
        insert into blog_people_marker (article_id, user_id, mark_type, start_offset, end_offset, selected_text, create_time)
        values (#{articleId}, #{userId}, #{markType}, #{startOffset}, #{endOffset}, #{selectedText}, #{createTime})
    </insert>

    <!-- 删除标记（校验归属） -->
    <delete id="deleteMarker">
        delete from blog_people_marker where id = #{id} and user_id = #{userId}
    </delete>

</mapper>
```

- [ ] **步骤 4：创建 Service 接口 + 实现**

```java
package com.ruoyi.blog_people_daily.service;

import java.util.List;
import com.ruoyi.blog_people_daily.domain.BlogPeopleMarker;

/**
 * 人民时评正文标记 服务层
 *
 * @author ruoyi
 */
public interface IBlogPeopleMarkerService
{
    /** 查询某用户对某文章的标记列表 */
    public List<BlogPeopleMarker> selectMarkerList(Long articleId, Long userId);

    /** 新增标记 */
    public int insertMarker(BlogPeopleMarker marker);

    /** 删除标记（校验归属） */
    public int deleteMarker(Long id, Long userId);
}
```

```java
package com.ruoyi.blog_people_daily.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.blog_people_daily.domain.BlogPeopleMarker;
import com.ruoyi.blog_people_daily.mapper.BlogPeopleMarkerMapper;
import com.ruoyi.blog_people_daily.service.IBlogPeopleMarkerService;
import com.ruoyi.common.utils.DateUtils;

/**
 * 人民时评正文标记 服务实现
 *
 * @author ruoyi
 */
@Service
public class BlogPeopleMarkerServiceImpl implements IBlogPeopleMarkerService
{
    @Autowired
    private BlogPeopleMarkerMapper markerMapper;

    /**
     * 查询某用户对某文章的标记列表
     */
    @Override
    public List<BlogPeopleMarker> selectMarkerList(Long articleId, Long userId)
    {
        return markerMapper.selectMarkerList(articleId, userId);
    }

    /**
     * 新增标记
     */
    @Override
    public int insertMarker(BlogPeopleMarker marker)
    {
        marker.setCreateTime(DateUtils.getNowDate());
        return markerMapper.insertMarker(marker);
    }

    /**
     * 删除标记（校验归属）
     */
    @Override
    public int deleteMarker(Long id, Long userId)
    {
        return markerMapper.deleteMarker(id, userId);
    }
}
```

- [ ] **步骤 5：创建 Controller `BlogFrontPeopleMarkerController.java`**

```java
package com.ruoyi.blog_people_daily.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.blog_people_daily.domain.BlogPeopleMarker;
import com.ruoyi.blog_people_daily.service.IBlogPeopleMarkerService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 人民时评正文标记 前台接口（登录可见，按 user 私有）
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/blog/renmin/marker")
public class BlogFrontPeopleMarkerController extends BaseController
{
    @Autowired
    private IBlogPeopleMarkerService markerService;

    /**
     * 获取当前用户对某文章的标记列表
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list/{articleId}")
    public AjaxResult list(@PathVariable Long articleId)
    {
        List<BlogPeopleMarker> list = markerService.selectMarkerList(articleId, SecurityUtils.getUserId());
        return success(list);
    }

    /**
     * 新增标记（返回带 id 的 marker）
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public AjaxResult add(@RequestBody BlogPeopleMarker marker)
    {
        marker.setUserId(SecurityUtils.getUserId());
        markerService.insertMarker(marker);
        return success(marker);
    }

    /**
     * 删除标记（校验归属）
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{id}")
    public AjaxResult delete(@PathVariable Long id)
    {
        return toAjax(markerService.deleteMarker(id, SecurityUtils.getUserId()));
    }
}
```

- [ ] **步骤 6：编译验证**

运行：`JAVA_HOME="D:/Environment/jdk-17" PATH="D:/Environment/jdk-17/bin:$PATH" mvn -pl ruoyi-admin -am compile -q`
预期：BUILD SUCCESS，无报错。

- [ ] **步骤 7：Commit**

```bash
git add ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/domain/BlogPeopleMarker.java \
        ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/mapper/BlogPeopleMarkerMapper.java \
        ruoyi-admin/src/main/resources/mapper/blog_people_daily/BlogPeopleMarkerMapper.xml \
        ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/service/IBlogPeopleMarkerService.java \
        ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/service/impl/BlogPeopleMarkerServiceImpl.java \
        ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/controller/BlogFrontPeopleMarkerController.java
git commit -m "feat(blog_people_daily): 正文标记后端（domain/mapper/xml/service/controller）"
```

---

## 任务 3：批注后端 — domain/mapper/XML/service/controller

**文件：**
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/domain/BlogPeopleAnnotation.java`
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/mapper/BlogPeopleAnnotationMapper.java`
- 创建：`ruoyi-admin/src/main/resources/mapper/blog_people_daily/BlogPeopleAnnotationMapper.xml`
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/service/IBlogPeopleAnnotationService.java`
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/service/impl/BlogPeopleAnnotationServiceImpl.java`
- 创建：`ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/controller/BlogFrontPeopleAnnotationController.java`

- [ ] **步骤 1：创建 domain `BlogPeopleAnnotation.java`**

```java
package com.ruoyi.blog_people_daily.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 人民时评批注对象 blog_people_annotation
 *
 * @author ruoyi
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
public class BlogPeopleAnnotation extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 文章ID（关联blog_people_daily.id） */
    private Long articleId;

    /** 用户ID（关联sys_user.user_id） */
    private Long userId;

    /** 语义标签（point/issue/evidence/reason/meaning/quote） */
    private String tag;

    /** 批注内容 */
    private String content;

    /** 排序 */
    private Integer sortOrder;
    // createTime/updateTime 由 BaseEntity 提供
}
```

- [ ] **步骤 2：创建 Mapper 接口 `BlogPeopleAnnotationMapper.java`**

```java
package com.ruoyi.blog_people_daily.mapper;

import java.util.List;
import com.ruoyi.blog_people_daily.domain.BlogPeopleAnnotation;

/**
 * 人民时评批注 数据层
 *
 * @author ruoyi
 */
public interface BlogPeopleAnnotationMapper
{
    /** 查询某用户对某文章的批注列表（按 sort_order） */
    public List<BlogPeopleAnnotation> selectAnnotationList(Long articleId, Long userId);

    /** 新增批注（自增主键回写 id） */
    public int insertAnnotation(BlogPeopleAnnotation annotation);

    /** 更新批注（校验归属） */
    public int updateAnnotation(BlogPeopleAnnotation annotation);

    /** 删除批注（校验归属） */
    public int deleteAnnotation(Long id, Long userId);
}
```

- [ ] **步骤 3：创建 Mapper XML `BlogPeopleAnnotationMapper.xml`**

```xml
<?xml version="1.0" encoding="UTF-8" ?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.ruoyi.blog_people_daily.mapper.BlogPeopleAnnotationMapper">

    <resultMap type="BlogPeopleAnnotation" id="BlogPeopleAnnotationResult">
        <result property="id"         column="id"          />
        <result property="articleId"  column="article_id"  />
        <result property="userId"     column="user_id"     />
        <result property="tag"        column="tag"         />
        <result property="content"    column="content"     />
        <result property="sortOrder"  column="sort_order"  />
        <result property="createTime" column="create_time" />
        <result property="updateTime" column="update_time" />
    </resultMap>

    <!-- 查询批注列表（按 sort_order） -->
    <select id="selectAnnotationList" resultMap="BlogPeopleAnnotationResult">
        select id, article_id, user_id, tag, content, sort_order, create_time, update_time
        from blog_people_annotation
        where article_id = #{articleId} and user_id = #{userId}
        order by sort_order, id
    </select>

    <!-- 新增批注 -->
    <insert id="insertAnnotation" parameterType="BlogPeopleAnnotation" useGeneratedKeys="true" keyProperty="id">
        insert into blog_people_annotation (article_id, user_id, tag, content, sort_order, create_time)
        values (#{articleId}, #{userId}, #{tag}, #{content}, #{sortOrder}, #{createTime})
    </insert>

    <!-- 更新批注（校验归属） -->
    <update id="updateAnnotation" parameterType="BlogPeopleAnnotation">
        update blog_people_annotation
        <set>
            <if test="tag != null">tag = #{tag},</if>
            <if test="content != null">content = #{content},</if>
            <if test="sortOrder != null">sort_order = #{sortOrder},</if>
            update_time = #{updateTime}
        </set>
        where id = #{id} and user_id = #{userId}
    </update>

    <!-- 删除批注（校验归属） -->
    <delete id="deleteAnnotation">
        delete from blog_people_annotation where id = #{id} and user_id = #{userId}
    </delete>

</mapper>
```

- [ ] **步骤 4：创建 Service 接口 + 实现**

```java
package com.ruoyi.blog_people_daily.service;

import java.util.List;
import com.ruoyi.blog_people_daily.domain.BlogPeopleAnnotation;

/**
 * 人民时评批注 服务层
 *
 * @author ruoyi
 */
public interface IBlogPeopleAnnotationService
{
    /** 查询某用户对某文章的批注列表 */
    public List<BlogPeopleAnnotation> selectAnnotationList(Long articleId, Long userId);

    /** 新增批注 */
    public int insertAnnotation(BlogPeopleAnnotation annotation);

    /** 更新批注（校验归属） */
    public int updateAnnotation(BlogPeopleAnnotation annotation);

    /** 删除批注（校验归属） */
    public int deleteAnnotation(Long id, Long userId);
}
```

```java
package com.ruoyi.blog_people_daily.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.blog_people_daily.domain.BlogPeopleAnnotation;
import com.ruoyi.blog_people_daily.mapper.BlogPeopleAnnotationMapper;
import com.ruoyi.blog_people_daily.service.IBlogPeopleAnnotationService;
import com.ruoyi.common.utils.DateUtils;

/**
 * 人民时评批注 服务实现
 *
 * @author ruoyi
 */
@Service
public class BlogPeopleAnnotationServiceImpl implements IBlogPeopleAnnotationService
{
    @Autowired
    private BlogPeopleAnnotationMapper annotationMapper;

    /**
     * 查询某用户对某文章的批注列表
     */
    @Override
    public List<BlogPeopleAnnotation> selectAnnotationList(Long articleId, Long userId)
    {
        return annotationMapper.selectAnnotationList(articleId, userId);
    }

    /**
     * 新增批注
     */
    @Override
    public int insertAnnotation(BlogPeopleAnnotation annotation)
    {
        annotation.setCreateTime(DateUtils.getNowDate());
        return annotationMapper.insertAnnotation(annotation);
    }

    /**
     * 更新批注（校验归属）
     */
    @Override
    public int updateAnnotation(BlogPeopleAnnotation annotation)
    {
        annotation.setUpdateTime(DateUtils.getNowDate());
        return annotationMapper.updateAnnotation(annotation);
    }

    /**
     * 删除批注（校验归属）
     */
    @Override
    public int deleteAnnotation(Long id, Long userId)
    {
        return annotationMapper.deleteAnnotation(id, userId);
    }
}
```

- [ ] **步骤 5：创建 Controller `BlogFrontPeopleAnnotationController.java`**

```java
package com.ruoyi.blog_people_daily.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.blog_people_daily.domain.BlogPeopleAnnotation;
import com.ruoyi.blog_people_daily.service.IBlogPeopleAnnotationService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 人民时评批注 前台接口（登录可见，按 user 私有）
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/blog/renmin/annotation")
public class BlogFrontPeopleAnnotationController extends BaseController
{
    @Autowired
    private IBlogPeopleAnnotationService annotationService;

    /**
     * 获取当前用户对某文章的批注列表
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list/{articleId}")
    public AjaxResult list(@PathVariable Long articleId)
    {
        List<BlogPeopleAnnotation> list = annotationService.selectAnnotationList(articleId, SecurityUtils.getUserId());
        return success(list);
    }

    /**
     * 新增批注（返回带 id 的 annotation）
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public AjaxResult add(@RequestBody BlogPeopleAnnotation annotation)
    {
        annotation.setUserId(SecurityUtils.getUserId());
        annotationService.insertAnnotation(annotation);
        return success(annotation);
    }

    /**
     * 更新批注（校验归属）
     */
    @PreAuthorize("isAuthenticated()")
    @PutMapping
    public AjaxResult update(@RequestBody BlogPeopleAnnotation annotation)
    {
        annotation.setUserId(SecurityUtils.getUserId());
        return toAjax(annotationService.updateAnnotation(annotation));
    }

    /**
     * 删除批注（校验归属）
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{id}")
    public AjaxResult delete(@PathVariable Long id)
    {
        return toAjax(annotationService.deleteAnnotation(id, SecurityUtils.getUserId()));
    }
}
```

- [ ] **步骤 6：编译验证**

运行：`JAVA_HOME="D:/Environment/jdk-17" PATH="D:/Environment/jdk-17/bin:$PATH" mvn -pl ruoyi-admin -am compile -q`
预期：BUILD SUCCESS。

- [ ] **步骤 7：Commit**

```bash
git add ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/domain/BlogPeopleAnnotation.java \
        ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/mapper/BlogPeopleAnnotationMapper.java \
        ruoyi-admin/src/main/resources/mapper/blog_people_daily/BlogPeopleAnnotationMapper.xml \
        ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/service/IBlogPeopleAnnotationService.java \
        ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/service/impl/BlogPeopleAnnotationServiceImpl.java \
        ruoyi-admin/src/main/java/com/ruoyi/blog_people_daily/controller/BlogFrontPeopleAnnotationController.java
git commit -m "feat(blog_people_daily): 批注后端（domain/mapper/xml/service/controller）"
```

---

## 任务 4：前端 API + 文本标记工具

**文件：**
- 修改：`ruoyi-ui/src/api/blog_article/renmin.js`（追加 marker/annotation 函数）
- 创建：`ruoyi-ui/src/utils/textMarker.js`（选区偏移计算 + 标记包裹）

- [ ] **步骤 1：`renmin.js` 追加 API 函数**

```js
// ===== 正文标记 =====
export function listMarkers(articleId) {
  return request({ url: '/blog/renmin/marker/list/' + articleId, method: 'get' })
}
export function addMarker(data) {
  return request({ url: '/blog/renmin/marker', method: 'post', data })
}
export function delMarker(id) {
  return request({ url: '/blog/renmin/marker/' + id, method: 'delete' })
}

// ===== 批注 =====
export function listAnnotations(articleId) {
  return request({ url: '/blog/renmin/annotation/list/' + articleId, method: 'get' })
}
export function addAnnotation(data) {
  return request({ url: '/blog/renmin/annotation', method: 'post', data })
}
export function updateAnnotation(data) {
  return request({ url: '/blog/renmin/annotation', method: 'put', data })
}
export function delAnnotation(id) {
  return request({ url: '/blog/renmin/annotation/' + id, method: 'delete' })
}
```

- [ ] **步骤 2：创建 `utils/textMarker.js`**

```js
// 正文标记工具：字符偏移计算 + 标记包裹

// 计算 DOM Range 在容器纯文本中的 [start, end) 偏移
export function getSelectionOffsets(container, range) {
  const pre = document.createRange()
  pre.selectNodeContents(container)
  pre.setEnd(range.startContainer, range.startOffset)
  const start = pre.toString().length
  pre.selectNodeContents(container)
  pre.setEnd(range.endContainer, range.endOffset)
  const end = pre.toString().length
  if (start === end) return null
  return { start, end, text: container.textContent.slice(start, end) }
}

// 把标记列表按偏移包裹成 span
export function applyMarkers(container, markers) {
  if (!markers || !markers.length) return
  // 从后往前包裹，避免前面插入节点后偏移漂移
  const sorted = [...markers].sort((a, b) => b.startOffset - a.startOffset)
  for (const m of sorted) {
    wrapRange(container, m.startOffset, m.endOffset, markerClassName(m.markType))
  }
}

function markerClassName(markType) {
  if (markType === 'bold') return 'marker-bold'
  if (markType === 'underline') return 'marker-underline'
  return markType // highlight-point / highlight-issue / ... 直接作为类名
}

// 把 [start, end) 偏移包成一个 span
function wrapRange(container, start, end, className) {
  const s = locateOffset(container, start)
  const e = locateOffset(container, end)
  if (!s || !e) return
  const range = document.createRange()
  range.setStart(s.node, s.offset)
  range.setEnd(e.node, e.offset)
  const span = document.createElement('span')
  span.className = className
  try {
    range.surroundContents(span)
  } catch (err) {
    // 跨段落选区不支持 surround，跳过（正文为扁平 <p>，正常不会触发）
    console.warn('标记包裹失败（跨段落选区不支持）', err)
  }
}

// 定位全局字符偏移到文本节点
function locateOffset(container, globalOffset) {
  const walker = document.createTreeWalker(container, NodeFilter.SHOW_TEXT)
  let node
  let offset = 0
  while ((node = walker.nextNode())) {
    const len = node.nodeValue.length
    if (globalOffset <= offset + len) {
      return { node, offset: globalOffset - offset }
    }
    offset += len
  }
  return null
}
```

- [ ] **步骤 3：构建验证**

运行：`cd ruoyi-ui && npm run build:prod`
预期：EXIT=0，无报错（本任务新增 API + util，尚未被引用，仅验证语法）。

- [ ] **步骤 4：Commit**

```bash
git add ruoyi-ui/src/api/blog_article/renmin.js ruoyi-ui/src/utils/textMarker.js
git commit -m "feat(renmin): 标记/批注 API + 文本标记工具（偏移计算/包裹）"
```

---

## 任务 5：正文标记交互（RenMinArticle.vue 左栏）

**文件：**
- 修改：`ruoyi-ui/src/views/blog_new/views/RenMinArticle.vue`

- [ ] **步骤 1：改 import 与 data**

`<script>` 顶部 import 追加：
```js
import { listMarkers, addMarker, delMarker, listAnnotations, addAnnotation, updateAnnotation, delAnnotation } from '@/api/blog_article/renmin'
import { getSelectionOffsets, applyMarkers } from '@/utils/textMarker'
```

`data()` 里：
- 把写死的 `annotations: {...}` 静态对象**替换**为 `annotations: []`（接口数据，任务 6 用）。
- 追加：
```js
markers: [],
toolbar: { show: false, x: 0, y: 0, start: null, end: null, text: '' },
```

- [ ] **步骤 2：模板 — 正文元素加 ref + mouseup，加浮动工具栏**

左栏正文 `<article>` 改为：
```html
<article class="article-content" ref="articleContent" v-html="sanitizedContent" @mouseup="handleSelection"></article>
```

在 `<div class="renmin-article-page">` 内（任意位置，绝对定位）追加浮动工具栏：
```html
<div v-if="toolbar.show" class="mark-toolbar" :style="{ left: toolbar.x + 'px', top: toolbar.y + 'px' }">
  <button class="tb-btn" title="加粗" @mousedown.prevent @click="applyMark('bold')"><b>B</b></button>
  <button class="tb-btn" title="下划线" @mousedown.prevent @click="applyMark('underline')"><u>U</u></button>
  <span v-for="c in legend" :key="c.cls" class="tb-color" :style="{ background: c.bg }"
        :title="c.label" @mousedown.prevent @click="applyMark('highlight-' + c.cls)"></span>
  <button class="tb-btn tb-clear" title="清除标记" @mousedown.prevent @click="clearMarks">清除</button>
</div>
```

- [ ] **步骤 3：methods — 选区检测 + 标记 + 渲染**

```js
// 选中文字 → 弹出工具栏
handleSelection() {
  const sel = window.getSelection()
  const container = this.$refs.articleContent
  if (!sel || sel.isCollapsed || !container || !container.contains(sel.anchorNode)) {
    this.toolbar.show = false
    return
  }
  const range = sel.getRangeAt(0)
  const off = getSelectionOffsets(container, range)
  if (!off) { this.toolbar.show = false; return }
  const rect = range.getBoundingClientRect()
  this.toolbar = { show: true, x: rect.left + rect.width / 2, y: rect.top, start: off.start, end: off.end, text: off.text }
},

// 应用一个标记
async applyMark(markType) {
  const off = this.toolbar
  if (!off || off.start == null) return
  const data = { articleId: this.article.id, markType, startOffset: off.start, endOffset: off.end, selectedText: off.text }
  try {
    const res = await addMarker(data)
    if (res.code === 200 || res.code === 0) {
      this.markers.push(res.data)
      this.toolbar.show = false
      await this.renderMarkers()
    }
  } catch (e) { console.error('添加标记失败', e) }
},

// 清除选区范围内的所有标记
async clearMarks() {
  const off = this.toolbar
  if (!off || off.start == null) return
  const toDelete = this.markers.filter(m => m.startOffset < off.end && m.endOffset > off.start)
  for (const m of toDelete) {
    try { await delMarker(m.id) } catch (e) { console.error('删除标记失败', e) }
  }
  this.markers = this.markers.filter(m => !toDelete.includes(m))
  this.toolbar.show = false
  await this.renderMarkers()
},

// 把 markers 渲染到正文（nextTick 后）
async renderMarkers() {
  await this.$nextTick()
  const container = this.$refs.articleContent
  if (container) applyMarkers(container, this.markers)
},
```

在 `load()` 成功拿到 `this.article` 后，追加加载标记并渲染（在 `this.article = res.data || {}` 之后）：
```js
this.loadMarkers()
```

新增 `loadMarkers()`：
```js
async loadMarkers() {
  try {
    const res = await listMarkers(this.article.id)
    this.markers = (res.data || res.rows || []).filter(Boolean)
    await this.renderMarkers()
  } catch (e) { this.markers = [] }
},
```

- [ ] **步骤 4：CSS — 标记样式 + 浮动工具栏**

`<style>` 追加：
```scss
/* 标记渲染样式 */
.article-content ::v-deep .marker-bold { font-weight: 700; }
.article-content ::v-deep .marker-underline { text-decoration: underline; }

/* 浮动工具栏 */
.mark-toolbar { position: fixed; transform: translate(-50%, -130%); display: flex; align-items: center; gap: 4px;
  background: #fff; border: 1px solid #e0d8c8; border-radius: 6px; box-shadow: 0 4px 16px rgba(0,0,0,.12);
  padding: 6px 8px; z-index: 1000; }
.tb-btn { border: none; background: transparent; cursor: pointer; font-size: 14px; padding: 4px 8px; border-radius: 4px; color: #333; }
.tb-btn:hover { background: #f0e9d6; }
.tb-color { width: 16px; height: 16px; border-radius: 3px; cursor: pointer; display: inline-block; border: 1px solid rgba(0,0,0,.08); }
.tb-clear { color: #b91c1c; font-size: 12px; }
```

- [ ] **步骤 5：构建验证**

运行：`cd ruoyi-ui && npm run build:prod`
预期：EXIT=0。

- [ ] **步骤 6：Commit**

```bash
git add ruoyi-ui/src/views/blog_new/views/RenMinArticle.vue
git commit -m "feat(renmin): 正文标记交互（选区工具栏+偏移标记+渲染）"
```

---

## 任务 6：批注交互（RenMinArticle.vue 右栏）

**文件：**
- 修改：`ruoyi-ui/src/views/blog_new/views/RenMinArticle.vue`

> 本任务把右栏「结构化批注（静态示例）」替换为「带标签条目（接口数据 + 增删改 + 排序）」。

- [ ] **步骤 1：模板 — 替换右栏 `<aside class="annotation-col">` 内容**

删除现有的 `# 中心论点` / `# 分论点①` / `# 总结升华` 静态块，改为：

```html
<aside class="annotation-col">
  <!-- 图例 -->
  <div class="legend">
    <span v-for="l in legend" :key="l.cls" class="legend-pill" :style="{ background: l.bg, color: l.color }">{{ l.label }}</span>
  </div>

  <!-- 添加批注 -->
  <el-button class="annot-add" size="small" icon="el-icon-plus" @click="openAdd">添加批注</el-button>

  <!-- 批注条目列表 -->
  <div v-for="(a, i) in annotations" :key="a.id" class="annot-item">
    <div class="annot-item-head">
      <span class="annot-tag" :style="tagStyle(a.tag)">{{ tagLabel(a.tag) }}</span>
      <span class="annot-ops">
        <i class="el-icon-top" title="上移" @click="move(i, -1)"></i>
        <i class="el-icon-bottom" title="下移" @click="move(i, 1)"></i>
        <i class="el-icon-edit" title="编辑" @click="openEdit(a)"></i>
        <i class="el-icon-delete" title="删除" @click="remove(a)"></i>
      </span>
    </div>
    <div class="annot-content">{{ a.content }}</div>
  </div>
  <el-empty v-if="annotations.length === 0" description="暂无批注" :image-size="60" />

  <!-- 添加/编辑弹窗 -->
  <el-dialog :visible.sync="dialogVisible" :title="form.id ? '编辑批注' : '添加批注'" width="420px" append-to-body>
    <el-form label-width="52px">
      <el-form-item label="标签">
        <el-radio-group v-model="form.tag">
          <el-radio v-for="c in legend" :key="c.cls" :label="c.cls">
            <span class="tag-pill" :style="{ background: c.bg, color: c.color }">{{ c.label }}</span>
          </el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="内容">
        <el-input type="textarea" v-model="form.content" :rows="4" placeholder="输入批注内容" />
      </el-form-item>
    </el-form>
    <span slot="footer">
      <el-button size="small" @click="dialogVisible = false">取消</el-button>
      <el-button size="small" type="primary" @click="saveAnnotation">保存</el-button>
    </span>
  </el-dialog>
</aside>
```

- [ ] **步骤 2：data — 替换静态 annotations，加表单状态**

`data()` 里把静态 `annotations: {...}` 对象**替换**为：
```js
annotations: [],
dialogVisible: false,
form: { id: null, articleId: null, tag: 'point', content: '', sortOrder: 0 },
```

- [ ] **步骤 3：methods — 批注 CRUD + 排序 + 标签映射**

```js
// 加载批注
async loadAnnotations() {
  try {
    const res = await listAnnotations(this.article.id)
    this.annotations = (res.data || res.rows || []).filter(Boolean)
  } catch (e) { this.annotations = [] }
},

// 标签映射
tagLabel(cls) { const c = this.legend.find(l => l.cls === cls); return c ? c.label : cls },
tagStyle(cls) { const c = this.legend.find(l => l.cls === cls); return c ? { background: c.bg, color: c.color } : {} },

// 打开添加
openAdd() {
  this.form = { id: null, articleId: this.article.id, tag: 'point', content: '', sortOrder: this.annotations.length }
  this.dialogVisible = true
},

// 打开编辑
openEdit(a) {
  this.form = { id: a.id, articleId: a.articleId, tag: a.tag, content: a.content, sortOrder: a.sortOrder }
  this.dialogVisible = true
},

// 保存（新增或更新）
async saveAnnotation() {
  const f = this.form
  if (!f.content || !f.content.trim()) { this.$message.warning('内容不能为空'); return }
  try {
    if (f.id) {
      await updateAnnotation({ id: f.id, tag: f.tag, content: f.content, sortOrder: f.sortOrder })
    } else {
      await addAnnotation({ articleId: f.articleId, tag: f.tag, content: f.content, sortOrder: f.sortOrder })
    }
    this.dialogVisible = false
    await this.loadAnnotations()
  } catch (e) { console.error('保存批注失败', e) }
},

// 删除
async remove(a) {
  try {
    await delAnnotation(a.id)
    await this.loadAnnotations()
  } catch (e) { console.error('删除批注失败', e) }
},

// 上移/下移（交换 sortOrder）
async move(index, dir) {
  const target = index + dir
  if (target < 0 || target >= this.annotations.length) return
  const a = this.annotations[index]
  const b = this.annotations[target]
  const temp = a.sortOrder
  a.sortOrder = b.sortOrder
  b.sortOrder = temp
  this.annotations.splice(index, 1)
  this.annotations.splice(target, 0, a)
  try {
    await updateAnnotation({ id: a.id, sortOrder: a.sortOrder })
    await updateAnnotation({ id: b.id, sortOrder: b.sortOrder })
  } catch (e) { console.error('排序失败', e) }
},
```

在 `load()` 成功拿到 `this.article` 后，除了 `this.loadMarkers()`（任务 5 已加），再追加：
```js
this.loadAnnotations()
```

- [ ] **步骤 4：CSS — 批注条目样式**

`<style>` 追加（`tag-pill`、`annot-item` 等）：
```scss
.annot-add { width: 100%; margin-bottom: 12px; }
.annot-item { padding: 12px 0; border-bottom: 1px dashed #e5e7eb; }
.annot-item-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 6px; }
.annot-tag { font-size: 12px; padding: 2px 10px; border-radius: 12px; }
.annot-ops i { font-size: 14px; color: #9aa3b2; cursor: pointer; margin-left: 8px; }
.annot-ops i:hover { color: #8a5a00; }
.annot-content { font-size: 13px; line-height: 1.7; color: #333; }
.tag-pill { font-size: 12px; padding: 2px 8px; border-radius: 12px; }
```

> 现有的 `.legend` / `.legend-pill` 样式已存在，保留不动。

- [ ] **步骤 5：构建验证**

运行：`cd ruoyi-ui && npm run build:prod`
预期：EXIT=0。

- [ ] **步骤 6：Commit**

```bash
git add ruoyi-ui/src/views/blog_new/views/RenMinArticle.vue
git commit -m "feat(renmin): 批注交互（带标签条目 增删改+排序）"
```

---

## 任务 7：端到端验证

**文件：** 无（验证 + 收尾）

- [ ] **步骤 1：打包后端 + 构建前端**

```bash
JAVA_HOME="D:/Environment/jdk-17" PATH="D:/Environment/jdk-17/bin:$PATH" mvn -pl ruoyi-admin -am package -DskipTests -q
cd ruoyi-ui && npm run build:prod
```
预期：后端 BUILD SUCCESS，前端 DONE。

- [ ] **步骤 2：启动应用 + 登录拿 token**

```bash
"D:/Environment/jdk-17/bin/java" -jar ruoyi-admin/target/ruoyi-admin.jar > /tmp/app.log 2>&1 &
# 等待 8086 起来后：
RCLI="D:/Environment/Redis-8.8.0-Windows-x64-cygwin-with-Service/redis-cli.exe"
RESP=$(curl -sS "http://127.0.0.1:8086/captchaImage")
UUID=$(echo "$RESP" | sed -n 's/.*"uuid":"\([^"]*\)".*/\1/p')
ANS=$("$RCLI" GET "captcha_codes:$UUID" | sed 's/[^0-9-]//g')
TOKEN=$(curl -sS -X POST "http://127.0.0.1:8086/login" -H "Content-Type: application/json" \
  -d "{\"username\":\"admin\",\"password\":\"admin123\",\"code\":\"$ANS\",\"uuid\":\"$UUID\"}" | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')
echo "$TOKEN" > /tmp/token.txt
```

- [ ] **步骤 3：接口验证（marker + annotation）**

```bash
TOKEN=$(cat /tmp/token.txt)
# 标记：新增 → 列表 → 删除
curl -sS -X POST "http://127.0.0.1:8086/blog/renmin/marker" -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"articleId":1,"markType":"highlight-point","startOffset":0,"endOffset":10,"selectedText":"测试"}'
curl -sS "http://127.0.0.1:8086/blog/renmin/marker/list/1" -H "Authorization: Bearer $TOKEN"
# 批注：新增 → 列表 → 更新 → 删除
curl -sS -X POST "http://127.0.0.1:8086/blog/renmin/annotation" -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"articleId":1,"tag":"point","content":"这是中心论点","sortOrder":0}'
curl -sS "http://127.0.0.1:8086/blog/renmin/annotation/list/1" -H "Authorization: Bearer $TOKEN"
```
预期：marker 新增返回带 id，list 返回刚插入的记录；annotation 同理。

- [ ] **步骤 4：隔离 + 权限验证**

```bash
# 未登录访问 → code 401
curl -sS "http://127.0.0.1:8086/blog/renmin/marker/list/1" | head -c 120
```
预期：`{"msg":"...认证失败...","code":401}`。
（用另一账号登录后 `list` 应查不到 admin 的记录 —— 在浏览器手测时验证）

- [ ] **步骤 5：浏览器手测（标记复现 + 批注持久）**

登录后访问 `/cloud-smoke/renmin/1`：
- 选中一段文字 → 浮动工具栏 → 点高亮/加粗/下划线 → 文字被标记 → 刷新页面 → 标记仍在（偏移复现）。
- 选中已标记文字 → 「清除」→ 标记消失。
- 右栏「添加批注」→ 选标签 + 输入 → 保存 → 列表出现 → 编辑/上移下移/删除 → 刷新持久。

- [ ] **步骤 6：停应用 + 收尾**

```bash
# 停掉后台 java 进程
```

---

## 自检（规格覆盖度 / 占位符 / 类型一致性）

**1. 规格覆盖度对照：**
| 规格（§） | 覆盖任务 |
|---|---|
| §4 两张表 blog_people_marker/annotation | 任务 1 |
| §5 标记后端（domain/mapper/xml/service/controller） | 任务 2 |
| §5 批注后端 | 任务 3 |
| §6 API（renmin.js）+ 正文标记交互 | 任务 4 + 5 |
| §6 批注交互（替换静态示例） | 任务 6 |
| §6 字符偏移锚定（TreeWalker + Range） | 任务 4（textMarker.js）+ 5 |
| §7 数据流（进入页并行加载 / 标记流 / 批注流） | 任务 5 + 6 |
| §8 错误处理（未登录双层 / 偏移越界跳过 / 归属校验 where user_id） | 任务 2/3（SQL）+ 5（renderMarkers 容错） |
| §9 测试/验证 | 任务 7 |

**遗漏：** 无。§10 为复用点参考，非待实现需求。

**2. 占位符扫描：** 无「待定/TODO/后续实现」；每个代码步骤含可运行代码块。

**3. 类型一致性：**
- `mark_type` 取值 bold/underline/highlight-*（任务 4 `markerClassName` 映射）与任务 1 DDL 注释、任务 5 工具栏（`applyMark('highlight-' + c.cls)`）一致。
- `tag` 取值 point/issue/...（任务 6 表单 `:label="c.cls"`）与 legend.cls、任务 1 DDL 一致。
- Mapper 方法 `selectMarkerList(articleId, userId)` / `insertMarker` / `deleteMarker(id, userId)` 在接口、XML、Service、Controller 签名一致；annotation 同理。
- 前端 API 名 `listMarkers/addMarker/delMarker`、`listAnnotations/addAnnotation/updateAnnotation/delAnnotation` 与任务 5/6 调用一致。
- `textMarker.js` 导出的 `getSelectionOffsets` / `applyMarkers` 与任务 5 import 一致。

---

## 执行交接

计划已完成并保存到 `docs/superpowers/plans/2026-08-27-renmin-annotation.md`。两种执行方式：

**1. 子代理驱动（推荐）** — 每个任务调度新子代理 + 两阶段审查
**2. 内联执行** — 当前会话用 executing-plans 逐任务执行

> 注：本环境子代理工具此前多次报 `glm-5.2` 模型路由错误（sonnet/fable 均解析到已宕机的 glm-5.2），若继续失败将改为内联执行。选哪种方式？



