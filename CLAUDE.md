# CLAUDE.md

本文件为 Claude Code (claude.ai/code) 在该仓库中工作时提供指引。

## 项目概述

基于 **RuoYi-Vue**（v3.9.2）二次开发的个人博客系统。当前开发主线是**博客文章模块**（含分类、标签、前台展示与评论）。仓库中虽包含 AI 聊天、积分商城、充值等模块的代码，但**目前不在维护范围内**——除非用户明确要求，否则不要主动改动这些模块。

## 技术栈（实际来自 pom.xml）

- 后端：Java 17、Spring Boot 4.0.3、MyBatis（原生 XML，**未使用 MyBatis-Plus**）、Druid、Redis、Redisson
- 数据库：MySQL 5.7+
- 前端：Vue 2.6、Element UI 2.15、vue-cli-service 4
- AI：外部 Python 服务（默认 `http://127.0.0.1:5000/chat/stream`），仓库：https://github.com/Cappuccinoasdfas/ai-service —— **暂不维护**
- 鉴权：JWT（`jjwt`），验证码使用 kaptcha

**注意:** 本机的默认jdk是1.8，但是项目使用的是jdk 17，jdk 17路径: D:\Environment\jdk-17。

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

- 先导入 `sql/ry_20260321.sql`（若依基础表结构），再导入 `sql/ry_blog_ai.sql`（博客 + AI + 积分相关表）。`sql/quartz.sql` 用于 quartz 调度器。
- 配置文件：`ruoyi-admin/src/main/resources/application.yml` —— 搜索 `【填写】` 标记定位必填项（数据库 url/用户名/密码、Redis、邮箱、AI 服务地址、上传路径）。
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

所有自定义业务代码都放在 `ruoyi-admin/src/main/java/com/ruoyi/` 下，**不要**放到 `ruoyi-system`。业务包遵循若依的 `controller / service / service.impl / mapper / domain` 分层：

**当前主线（博客文章）：**
- `blog_article/` —— 博客文章（CRUD、草稿、公开/私有），子模块 `controller / domain / mapper / service`。前端管理端在 `ruoyi-ui/src/views/blog_article/`（`article/`、`category/`、`tag/` 三个子目录），前台展示在 `ruoyi-ui/src/views/blog_new/`（`CloudSmokeHome.vue`、`CloudSmokeArticle.vue`、`GongKao.vue`）。API 封装：`ruoyi-ui/src/api/blog_article/`。
- `blog_comment/` —— 评论，含 `BlogCommentController`（管理端）和 `BlogFrontCommentController`（前台）。Mapper XML 位于 `resources/mapper/blog_comment/`（注意：`application.yml` 中还额外配置了 `blog_comment/*Mapper.xml` 这个位置）。API 封装：`ruoyi-ui/src/api/blog_comment/`（`comment.js` 管理端、`frontComment.js` 前台）。

**既有但暂不维护（不要主动改动）：**
- `blog_aiservices/controller/RunAwayController.java` —— AI 流式入口（SSE）
- `ai_chat/` —— 聊天会话、消息、人设
- `ai_points_product/`、`ai_recharge_order/`、`ai_recharge_package/`、`ai_user_account/`、`ai_user_purchase/` —— 积分商城与充值

**基础设施：**
- `config/RedissonConfig.java` —— Redisson 分布式锁 Bean
- `utils/` —— `SnowflakeIdGenerator`、`BlogUrlUtils`、`XssUtils`
- `web/` —— 若依原生 Web 层（controller/core）

### MyBatis

`application.yml` 排除了 `MybatisAutoConfiguration`，并使用自定义的 `MyBatisConfig`（搜索 `@MapperScan(basePackages = "com.ruoyi.**.mapper", sqlSessionFactoryRef = "sqlSessionFactory")`）。约定：
- **多表 join / 复杂查询** → 使用原生 MyBatis + XML，位于 `resources/mapper/**/*Mapper.xml`

新增模块时，XML 放到 `resources/mapper/<module>/` 下，并确保匹配 `mapperLocations` 模式（`classpath*:mapper/**/*Mapper.xml`）。

### 积分/充值的并发模式 —— 暂不维护

积分商城采用分层防御（完整表格见 README）：
1. 前端只传 ID，价格以数据库为准。
2. 原子 SQL：`UPDATE SET balance = balance - ? WHERE balance >= ?`
3. 按用户加 Redisson 分布式锁 —— 优先使用 `tryLock(waitTime, leaseTime, unit)` 以禁用看门狗并限定租期；仅在希望自动续期时使用 `lock()`。
4. `@Transactional` 加在专门的 **TransactionService** 上（**不要**加在 Controller 上）—— 多 Service 编排必须放在独立的事务 Bean 中，否则自调用会导致事务失效。
5. 通过 `version` 字段做乐观锁。

> 这套模式仅用于 `ai_*` 积分/充值模块，博客文章开发通常用不到。若未来博客模块需要并发控制（如点赞、限流），可参考此分层思路。

### AI 聊天（SSE）—— 暂不维护

AI 请求会被代理到 Python 服务（`ai.python.url`）。SSE 超时为 `ai.sse.timeout`（默认 120000ms）。人设与聊天历史缓存在 Redis 中，TTL 由 `ai.cache.*` 控制。**当前不在维护范围内**，除非用户明确要求，不要改动 `RunAwayController` / AI service 层。

### 前端结构

```
ruoyi-ui/src/
├── views/
│   ├── blog_article/        # 管理端文章/分类/标签管理
│   ├── blog_new/            # 博客前台（CloudSmokeHome、CloudSmokeArticle、GongKao）
│   ├── blog/                # 旧版博客视图
│   ├── ai_*/                # 聊天 / 积分 / 充值的管理端视图
│   └── system/, monitor/, tool/  # 若依默认视图
└── api/
    └── blog_comment/, blog_article/, ai_*/   # axios 封装，每个业务一个目录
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

- 本仓库的注释与标识符大部分为中文。请与周围风格保持一致 —— 编辑既有文件时不要把代码/注释切换为英文。
- 异步：`@EnableAsync` 在 `RuoYiApplication` 上。邮件发送是异步的 —— 不要在请求线程中阻塞等待。
- mybatis-plus已经被移除，使用mybatis原生xml方式进行数据库操作。
- `blog_article` 的 `del_fla` 字段已在提交 `ac33456` 中移除 —— 不要再通过 `del_fla` 重新引入软删除。

## 上手时优先阅读的文件

- `README.md` —— 功能概览与设计思路（注意其中 SB 版本是错的）
- `CONFIG.md` —— 必填配置项与登录账号
- `PLAN.md` —— 设计文档与开发计划
- `ruoyi-admin/src/main/resources/application.yml` —— 所有运行期配置（数据库、Redis、邮件、AI、IP 白名单）
- `ruoyi-admin/src/main/java/com/ruoyi/blog_article/` —— 博客文章模块（当前主线，开发前先通读此目录）
- `ruoyi-admin/src/main/java/com/ruoyi/blog_comment/` —— 评论模块（与文章强相关）
- `ruoyi-ui/src/views/blog_article/` 与 `ruoyi-ui/src/views/blog_new/` —— 博客管理端与前台视图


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