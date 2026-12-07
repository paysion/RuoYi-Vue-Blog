-- ----------------------------
-- 博客管理模块 - 菜单数据
-- ----------------------------
-- 一级菜单：博客管理 (parent_id = 0)
insert into sys_menu values('2000', '博客管理', '0', '5', 'blog',          null, '', '', 1, 0, 'M', '0', '0', '',        'blog',    'admin', sysdate(), '', null, '博客管理目录');

-- 二级菜单：文章管理 (parent_id = 2000)
insert into sys_menu values('2001', '文章管理', '2000', '1', 'blog_article/article', 'blog_article/article/index', '', '', 1, 0, 'C', '0', '0', 'blog_article:article:list',   'documentation', 'admin', sysdate(), '', null, '文章管理菜单');
insert into sys_menu values('2002', '评论管理', '2000', '2', 'blog_comment/comment', 'blog_comment/comment/index', '', '', 1, 0, 'C', '0', '0', 'blog_comment:comment:list',   'chat',          'admin', sysdate(), '', null, '评论管理菜单');

-- 文章管理按钮 (parent_id = 2001)
insert into sys_menu values('2008', '文章查询', '2001', '1', '', '', '', '', 1, 0, 'F', '0', '0', 'blog_article:article:query',  '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2009', '文章新增', '2001', '2', '', '', '', '', 1, 0, 'F', '0', '0', 'blog_article:article:add',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2010', '文章修改', '2001', '3', '', '', '', '', 1, 0, 'F', '0', '0', 'blog_article:article:edit',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2011', '文章删除', '2001', '4', '', '', '', '', 1, 0, 'F', '0', '0', 'blog_article:article:remove', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2012', '文章导出', '2001', '5', '', '', '', '', 1, 0, 'F', '0', '0', 'blog_article:article:export', '#', 'admin', sysdate(), '', null, '');

-- 评论管理按钮 (parent_id = 2002)
insert into sys_menu values('2013', '评论查询', '2002', '1', '', '', '', '', 1, 0, 'F', '0', '0', 'blog_comment:comment:query',  '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2014', '评论新增', '2002', '2', '', '', '', '', 1, 0, 'F', '0', '0', 'blog_comment:comment:add',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2015', '评论修改', '2002', '3', '', '', '', '', 1, 0, 'F', '0', '0', 'blog_comment:comment:edit',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2016', '评论删除', '2002', '4', '', '', '', '', 1, 0, 'F', '0', '0', 'blog_comment:comment:remove', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2017', '评论导出', '2002', '5', '', '', '', '', 1, 0, 'F', '0', '0', 'blog_comment:comment:export', '#', 'admin', sysdate(), '', null, '');


-- ----------------------------
-- 1、博客文章表
-- ----------------------------
drop table if exists blog_article;
create table blog_article (
  id                bigint(20)      not null auto_increment    comment '文章ID',
  title             varchar(200)    not null                   comment '文章标题',
  summary           varchar(500)    default ''                 comment '文章摘要',
  content           longtext                                   comment '文章内容',
  cover             varchar(500)    default ''                 comment '封面图片URL',
  category          varchar(32)     default ''                 comment '分类标识(frontend/backend/life)',
  category_name     varchar(64)     default ''                 comment '分类名称',
  view_count        bigint(20)      default 0                  comment '浏览次数',
  like_count        bigint(20)      default 0                  comment '点赞次数',
  comment_count     bigint(20)      default 0                  comment '评论次数',
  user_id           bigint(20)      default null               comment '作者用户ID',
  status            char(1)         default '0'                comment '文章状态（0已发布 1草稿）',
  del_flag          char(1)         default '0'                comment '删除标志（0代表存在 2代表删除）',
  create_time       datetime                                   comment '创建时间',
  update_time       datetime                                   comment '更新时间',
  primary key (id)
) engine=innodb auto_increment=1 comment = '博客文章表';

-- ----------------------------
-- 2、博客评论表
-- ----------------------------
drop table if exists blog_comment;
create table blog_comment (
  id                bigint(20)      not null auto_increment    comment '评论ID',
  article_id        bigint(20)      not null                   comment '文章ID',
  user_id           bigint(20)      not null                   comment '评论用户ID',
  parent_id         bigint(20)      default 0                  comment '父评论ID（0表示顶级评论）',
  reply_to_user_id  bigint(20)      default null               comment '回复目标用户ID',
  content           varchar(2000)   not null                   comment '评论内容',
  like_count        bigint(20)      default 0                  comment '点赞次数',
  status            char(1)         default '0'                comment '评论状态（0正常 1隐藏 2删除）',
  create_time       datetime                                   comment '创建时间',
  update_time       datetime                                   comment '更新时间',
  primary key (id)
) engine=innodb auto_increment=1 comment = '博客评论表';

-- ----------------------------
-- 3、API接口文档表
-- ----------------------------
drop table if exists sys_api_doc;
create table sys_api_doc (
  id                bigint(20)      not null auto_increment    comment '文档ID',
  module_name       varchar(64)     default ''                 comment '模块名称',
  api_name          varchar(128)    default ''                 comment '接口名称',
  request_url       varchar(256)    default ''                 comment '请求URL',
  request_method    varchar(16)     default ''                 comment '请求方式(GET/POST/PUT/DELETE)',
  request_params    text                                       comment '请求参数JSON',
  response_example  text                                       comment '响应示例JSON',
  sort_order        int(11)         default 0                  comment '排序号',
  status            char(1)         default '0'                comment '状态（0正常 1停用）',
  remark            varchar(500)    default ''                 comment '备注',
  create_by         varchar(64)     default ''                 comment '创建者',
  create_time       datetime                                   comment '创建时间',
  update_by         varchar(64)     default ''                 comment '更新者',
  update_time       datetime                                   comment '更新时间',
  del_flag          char(1)         default '0'                comment '删除标志（0代表存在 2代表删除）',
  primary key (id)
) engine=innodb auto_increment=1 comment = 'API接口文档表';

-- ----------------------------
-- 管理员角色关联博客菜单（角色ID=1 为 admin 角色）
-- 注：2020/2021/2022 被「订阅源管理」复用（菜单定义见 upgrade_source_subscription.sql），此处保留管理员关联
-- ----------------------------
insert into sys_role_menu values ('1', '2000');
insert into sys_role_menu values ('1', '2001');
insert into sys_role_menu values ('1', '2002');
insert into sys_role_menu values ('1', '2008');
insert into sys_role_menu values ('1', '2009');
insert into sys_role_menu values ('1', '2010');
insert into sys_role_menu values ('1', '2011');
insert into sys_role_menu values ('1', '2012');
insert into sys_role_menu values ('1', '2013');
insert into sys_role_menu values ('1', '2014');
insert into sys_role_menu values ('1', '2015');
insert into sys_role_menu values ('1', '2016');
insert into sys_role_menu values ('1', '2017');
insert into sys_role_menu values ('1', '2020');
insert into sys_role_menu values ('1', '2021');
insert into sys_role_menu values ('1', '2022');

-- ----------------------------
-- AI 写作助手配置及后台菜单
-- ----------------------------
drop table if exists blog_ai_config;
create table blog_ai_config (
  id                           bigint(20)   not null                   comment '配置ID（固定为1）',
  enabled                      char(1)      not null default '0'       comment '启用状态（0启用 1停用）',
  api_key                      varchar(500) not null default ''        comment 'DeepSeek API Key',
  base_url                     varchar(500) not null default 'https://api.deepseek.com' comment 'API基础地址',
  model                        varchar(100) not null default 'deepseek-chat' comment '模型名称',
  connect_timeout              int(11)      not null default 10000     comment '连接超时（毫秒）',
  read_timeout                 int(11)      not null default 60000     comment '请求超时（毫秒）',
  max_context_chars            int(11)      not null default 30000     comment '最大上下文字符数',
  max_history_messages         int(11)      not null default 6         comment '最大历史消息数',
  summary_max_tokens           int(11)      not null default 1000      comment '摘要最大token数',
  chat_max_tokens              int(11)      not null default 4096      comment '问答最大token数',
  summary_requests_per_minute  int(11)      not null default 60        comment '摘要每分钟请求上限',
  chat_requests_per_minute     int(11)      not null default 60        comment '问答每分钟请求上限',
  create_by                    varchar(64)  default ''                 comment '创建者',
  create_time                  datetime     default null               comment '创建时间',
  update_by                    varchar(64)  default ''                 comment '更新者',
  update_time                  datetime     default null               comment '更新时间',
  primary key (id)
) engine=innodb default charset=utf8mb4 comment='AI写作助手配置';

insert into blog_ai_config (
  id, enabled, api_key, base_url, model,
  connect_timeout, read_timeout, max_context_chars, max_history_messages,
  summary_max_tokens, chat_max_tokens, summary_requests_per_minute, chat_requests_per_minute,
  create_by, create_time
) values (
  1, '0', '', 'https://api.deepseek.com', 'deepseek-chat',
  10000, 60000, 30000, 6,
  1000, 4096, 60, 60,
  'admin', sysdate()
);

insert into sys_menu values('2046', 'AI 助手设置', '2000', '11', 'ai-config', 'blog_ai/config/index', '', '', 1, 0, 'C', '0', '0', 'blog_ai:config:query', 'form', 'admin', sysdate(), '', null, '管理 DeepSeek API Key 与写作助手参数');
insert into sys_menu values('2047', 'AI助手配置查询', '2046', '1', '', '', '', '', 1, 0, 'F', '0', '0', 'blog_ai:config:query', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2048', 'AI助手配置修改', '2046', '2', '', '', '', '', 1, 0, 'F', '0', '0', 'blog_ai:config:edit', '#', 'admin', sysdate(), '', null, '');
insert into sys_role_menu values ('1', '2046');
insert into sys_role_menu values ('1', '2047');
insert into sys_role_menu values ('1', '2048');
insert into sys_role_menu values ('3', '2046');
insert into sys_role_menu values ('3', '2047');
insert into sys_role_menu values ('3', '2048');

-- ----------------------------
-- 人民日报时评文章表（Phase 1：抓取只读内容，独立于 blog_article）
-- ----------------------------
drop table if exists blog_people_daily;
create table blog_people_daily (
  id              bigint(20)     not null auto_increment    comment '主键ID',
  title           varchar(255)   not null                   comment '文章标题',
  content         longtext                                   comment '正文HTML（官方栏目页提取，渲染前 DOMPurify 清洗）',
  summary         varchar(500)   default ''                 comment '摘要（无则截断正文）',
  source_url      varchar(500)   not null                   comment '原文链接（去重键，唯一索引）',
  source          varchar(64)    default '人民日报'         comment '来源',
  `column`        varchar(64)    default '评论'             comment '栏目（评论/人民时评…）',
  author          varchar(128)   default ''                 comment '作者',
  publish_time    datetime                                   comment '原文发布时间',
  fetch_time      datetime                                   comment '抓取入库时间',
  status          char(1)        default '0'                 comment '状态（0正常 1隐藏）',
  archived        char(1)        default '0'                 comment '归档标记（0未归档 1已归档）',
  view_count      bigint(20)     default 0                  comment '阅读数',
  create_time     datetime                                   comment '创建时间',
  update_time     datetime                                   comment '更新时间',
  primary key (id),
  unique key uk_source_url (source_url),
  key idx_archived_publish (archived, publish_time)
) engine=innodb auto_increment=1 comment = '官媒时评文章表';

-- 存量库迁移（已运行的老库手动执行，新库直接导入上方建表语句即可）：
-- alter table blog_people_daily
--   add column archived char(1) not null default '0' comment '归档标记（0未归档 1已归档）' after status,
--   add key idx_archived_publish (archived, publish_time);
-- alter table blog_people_daily
--   add column `column` varchar(64) default '评论' comment '栏目（评论/人民时评…）' after source;

-- ----------------------------
-- 定时任务：人民时评每日抓取（invoke_target=peopleDailyTask.fetch，每日 09:30）
-- 列序对齐 sys_job：job_id,job_name,job_group,invoke_target,cron_expression,misfire_policy,concurrent,status,create_by,create_time,update_by,update_time,remark
-- ----------------------------
insert into sys_job values(4, '官媒时评每日抓取', 'DEFAULT', 'peopleDailyTask.fetch', '0 30 9 * * ?', '3', '1', '0', 'admin', sysdate(), '', null, '官媒时评多源抓取（人民/半月谈）');

-- 定时任务：人民时评过期清理（invoke_target=peopleDailyTask.purge，每月1号 03:00，删除超过一年且未归档的文章）
insert into sys_job values(5, '人民时评过期清理', 'DEFAULT', 'peopleDailyTask.purge', '0 0 3 1 * ?', '3', '1', '0', 'admin', sysdate(), '', null, '清理超过一年且未归档的时评文章（归档文章永久保留）');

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
