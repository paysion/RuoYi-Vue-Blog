# CLAUDE.md

本文件为 Claude Code (claude.ai/code) 在该仓库中工作时提供指引。

## 项目概述

基于 **RuoYi-Vue**（v3.9.2）二次开发的个人博客系统。当前开发主线是**博客文章模块**（含分类、标签、前台展示与评论），另有人民时评（人民日报/时评）阅读相关功能。

## 技术栈（实际来自 pom.xml）

- 后端：Java 17、Spring Boot 4.0.3、MyBatis（原生 XML）、Druid、Redis、Redisson
- 数据库：MySQL 5.7+
- 前端：Vue 2.6、Element UI 2.15、vue-cli-service 4
- 鉴权：JWT（`jjwt`），验证码使用 kaptcha

**注意:** 本机的默认jdk是1.8，但是项目使用的是jdk 17，jdk 17路径: D:\Environment\jdk-17。

## 项目约束

- 本仓库的注释与标识符大部分为中文。请与周围风格保持一致 —— 编辑既有文件时不要把代码/注释切换为英文。
- 所有自定义业务代码都放在 `ruoyi-admin/src/main/java/com/ruoyi/` 下，**不要**放到 `ruoyi-system`。业务包遵循若依的 `controller / service / service.impl / mapper / domain` 分层：

## 常用命令

### 后端（项目根目录）

```bash
# 全量打包（如未实现测试则跳过）
mvn clean package -DskipTests

# 运行 admin（可启动的 Spring Boot 模块）
mvn -pl ruoyi-admin -am spring-boot:run

# 或在 IDE 中直接运行 RuoYiApplication.java，主类：
#   com.ruoyi.RuoYiApplication
```

可启动的 boot 模块为 `ruoyi-admin`，其余模块（`ruoyi-framework`、`ruoyi-system`、`ruoyi-common`、`ruoyi-quartz`、`ruoyi-generator`）均为被其依赖的库模块。

### 前端（`ruoyi-ui/`）

```bash
cd ruoyi-ui
npm install
npm run dev          # 开发服务器，端口 80，将 VUE_APP_BASE_API 代理到 http://localhost:8086
npm run build:prod   # 生产环境构建 -> dist/
npm run build:stage  # 预发环境构建
```

### 数据库

- 先导入 `sql/ry_20260321.sql`（若依基础表结构），再导入 `sql/ry_blog_ai.sql`（博客相关表）。`sql/quartz.sql` 用于 quartz 调度器。
- 配置文件：`ruoyi-admin/src/main/resources/application.yml` —— 搜索 `【填写】` 标记定位必填项（数据库 url/用户名/密码、Redis、邮箱、上传路径）。
- 默认管理员账号：`admin / admin123`。
- 管理端接口通过 `application.yml` 末尾的 `admin.allowed-ips` 做 IP 白名单限制，只有白名单内的 IP 能访问管理端。

## 架构

### 模块布局（Maven 多模块）

```
ruoyi (parent pom)
├── ruoyi-admin       # Boot 应用，所有业务模块均位于此模块的 com.ruoyi.* 下
├── ruoyi-framework   # 安全、Web 配置、数据源、拦截器
├── ruoyi-system       # 若依自带系统管理
├── ruoyi-common       # 通用工具、注解、枚举
├── ruoyi-quartz       # 定时任务
└── ruoyi-generator    # 代码生成器
```

### 前端结构

```
ruoyi-ui/src/
├── views/
│   ├── blog_article/        # 管理端文章/分类/标签管理
│   ├── blog_new/            # 博客前台（BlogHome、BlogArticle、GongKao）
│   ├── blog/                # 旧版博客视图
│   └── system/, monitor/, tool/  # 若依默认视图
└── api/
    └── blog_comment/, blog_article/   # axios 封装，每个业务一个目录
```

前端开发服务器将 `VUE_APP_BASE_API` 代理到 `http://localhost:8086`（后端端口）。

### 文件上传路径

`application.yml` 中的 `ruoyi.profile`（默认 `D:/ruoyi/uploadPath`）控制上传图片的落盘位置。若图片显示不出来，先确认路径存在且资源处理器已映射。CONFIG.md 提到：要让种子 SQL 正常工作，uploadPath 资源需放到 `D:/ruoyi/uploadPath`。

## 约定

- 你是一个资深 Java 架构师。请基于 RuoYi 框架的技术栈进行开发，后端严格使用 Spring Boot 4.0 + MyBatis，前端严格使用 vue 2.6。注意版本，不要使用其他替代框架。
- 请参考以下 RuoYi 系统的‘部门管理’模块代码风格，为我生成‘博客文章’模块的代码。 【要求】：Controller 层必须返回 Ajax 对象，Service 层方法命名需与示例保持一致，方法请规范注释，xml文件方法也要注释。
Controller层
```java
/**
 * 部门信息
 * 
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/dept")
public class SysDeptController extends BaseController {
    @Autowired
    private ISysDeptService deptService;

    /**
     * 获取部门列表
     */
    @PreAuthorize("@ss.hasPermi('system:dept:list')")
    @GetMapping("/list")
    public AjaxResult list(SysDept dept) {
        List<SysDept> depts = deptService.selectDeptList(dept);
        return success(depts);
    }
}
```
Service层
```java
/**
 * 部门管理 服务层
 * 
 * @author ruoyi
 */
public interface ISysDeptService {
    /**
     * 查询部门管理数据
     *
     * @param dept 部门信息
     * @return 部门信息集合
     */
    public List<SysDept> selectDeptList(SysDept dept);
}
```

```java
/**
 * 部门管理 服务实现
 * 
 * @author ruoyi
 */
@Service
public class SysDeptServiceImpl implements ISysDeptService {
    @Autowired
    private SysDeptMapper deptMapper;

    /**
     * 查询部门管理数据
     *
     * @param dept 部门信息
     * @return 部门信息集合
     */
    @Override
    @DataScope(deptAlias = "d")
    public List<SysDept> selectDeptList(SysDept dept) {
        return deptMapper.selectDeptList(dept);
    }
}
```
mapper层，mapper尽量使用xml方式，避免使用@select注解
```java
/**
 * 部门管理 数据层
 * 
 * @author ruoyi
 */
public interface SysDeptMapper {
    /**
     * 查询部门管理数据
     *
     * @param dept 部门信息
     * @return 部门信息集合
     */
    public List<SysDept> selectDeptList(SysDept dept);
}
```
```xml
	<select id="selectDeptList" parameterType="SysDept" resultMap="SysDeptResult">
        <include refid="selectDeptVo"/>
        where d.del_flag = '0'
		<if test="deptId != null and deptId != 0">
			AND dept_id = #{deptId}
		</if>
        <if test="parentId != null and parentId != 0">
			AND parent_id = #{parentId}
		</if>
		<if test="deptName != null and deptName != ''">
			AND dept_name like concat('%', #{deptName}, '%')
		</if>
		<if test="status != null and status != ''">
			AND status = #{status}
		</if>
		<!-- 数据范围过滤 -->
		${params.dataScope}
		order by d.parent_id, d.order_num
    </select>
```




## 上手时优先阅读的文件

- `README.md` —— 功能概览与设计思路（注意其中 SB 版本是错的）
- `ruoyi-admin/src/main/resources/application.yml` —— 所有运行期配置（数据库、Redis、邮件、IP 白名单）
- `ruoyi-admin/src/main/java/com/ruoyi/blog_article/` —— 博客文章模块（当前主线，开发前先通读此目录）
- `ruoyi-admin/src/main/java/com/ruoyi/blog_comment/` —— 评论模块（与文章强相关）
- `ruoyi-ui/src/views/blog_article/` 与 `ruoyi-ui/src/views/blog_new/` —— 博客管理端与前台视图


## 开发流程（默认阶段，可按条件跳过）
### 1. 需求梳理
- 输出：功能点清单 + 验收标准（写在对话里，不要落库）
- 跳过条件：用户已给出明确接口规格 / 纯 bugfix

### 2. 设计
- 数据库：调用 MySQL MCP 查现有表结构 → 设计新表/字段 → 输出 DDL
- 接口：列出 path、method、入参、出参、错误码
- 原型：仅当"涉及新页面且用户未给设计稿"时，调用墨刀 MCP 画线框图
- 跳过条件：纯后端逻辑 / 数据层改动

### 3. 实现
- 顺序：DDL 迁移脚本 → 实体/Mapper → Service → Controller → 前端
- 每个 Controller 方法配单元测试或集成测试
- DDL 单独放 src/main/resources/db/migration/，不要直接改库

### 4. 验证
- mvn test 通过
- 涉及接口的跑一遍 curl/HTTP 验证
- 把变更点和需手动操作的步骤总结给用户

## MCP 工具使用
- MySQL MCP：设计阶段查表结构、跑 EXPLAIN 验证索引；不要用它直接改生产库
- gh cli：用于搜索/发现 GitHub 开源项目，只有当需要搜索的时候。

## 禁止事项
- 不要在不了解现有表结构时凭空写 SQL
- `blog_article` 的 `del_fla` 字段已在提交 `ac33456` 中移除 —— 不要再通过 `del_fla` 重新引入软删除。
- mybatis-plus已经被移除，使用mybatis原生xml方式进行数据库操作。