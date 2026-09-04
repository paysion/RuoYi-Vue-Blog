-- ----------------------------
-- 博客管理模块 - 菜单数据
-- ----------------------------
-- 一级菜单：博客管理 (parent_id = 0)
insert into sys_menu values('2000', '博客管理', '0', '5', 'blog',          null, '', '', 1, 0, 'M', '0', '0', '',        'blog',    'admin', sysdate(), '', null, '博客管理目录');

-- 二级菜单：文章管理 (parent_id = 2000)
insert into sys_menu values('2001', '文章管理', '2000', '1', 'blog_article/article', 'blog_article/article/index', '', '', 1, 0, 'C', '0', '0', 'blog_article:article:list',   'documentation', 'admin', sysdate(), '', null, '文章管理菜单');
insert into sys_menu values('2002', '评论管理', '2000', '2', 'blog_comment/comment', 'blog_comment/comment/index', '', '', 1, 0, 'C', '0', '0', 'blog_comment:comment:list',   'chat',          'admin', sysdate(), '', null, '评论管理菜单');

-- 二级菜单：积分管理 (parent_id = 2000)
insert into sys_menu values('2003', '积分账户', '2000', '3', 'ai_user_account/account', 'ai_user_account/account/index', '', '', 1, 0, 'C', '0', '0', 'ai_user_account:account:list', 'user',          'admin', sysdate(), '', null, '积分账户菜单');
insert into sys_menu values('2004', '积分商品', '2000', '4', 'ai_points_product/product', 'ai_points_product/product/index', '', '', 1, 0, 'C', '0', '0', 'ai_points_product:product:list', 'shopping',     'admin', sysdate(), '', null, '积分商品菜单');
insert into sys_menu values('2005', '购买记录', '2000', '5', 'ai_user_purchase/purchase', 'ai_user_purchase/purchase/index', '', '', 1, 0, 'C', '0', '0', 'ai_user_purchase:purchase:list', 'shopping',     'admin', sysdate(), '', null, '购买记录菜单');

-- 二级菜单：充值管理 (parent_id = 2000)
insert into sys_menu values('2006', '充值订单', '2000', '6', 'ai_recharge_order/order', 'ai_recharge_order/order/index', '', '', 1, 0, 'C', '0', '0', 'ai_recharge_order:order:list',   'money',        'admin', sysdate(), '', null, '充值订单菜单');
insert into sys_menu values('2007', '充值套餐', '2000', '7', 'ai_recharge_package/package', 'ai_recharge_package/package/index', '', '', 1, 0, 'C', '0', '0', 'ai_recharge_package:package:list', 'list',         'admin', sysdate(), '', null, '充值套餐菜单');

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

-- 积分账户按钮 (parent_id = 2003)
insert into sys_menu values('2018', '账户查询', '2003', '1', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_user_account:account:query',  '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2019', '账户新增', '2003', '2', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_user_account:account:add',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2020', '账户修改', '2003', '3', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_user_account:account:edit',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2021', '账户删除', '2003', '4', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_user_account:account:remove', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2022', '账户导出', '2003', '5', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_user_account:account:export', '#', 'admin', sysdate(), '', null, '');

-- 积分商品按钮 (parent_id = 2004)
insert into sys_menu values('2023', '商品查询', '2004', '1', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_points_product:product:query',  '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2024', '商品新增', '2004', '2', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_points_product:product:add',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2025', '商品修改', '2004', '3', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_points_product:product:edit',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2026', '商品删除', '2004', '4', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_points_product:product:remove', '#', 'admin', sysdate(), '', null, '');

-- 购买记录按钮 (parent_id = 2005)
insert into sys_menu values('2027', '记录查询', '2005', '1', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_user_purchase:purchase:query',  '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2028', '记录新增', '2005', '2', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_user_purchase:purchase:add',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2029', '记录修改', '2005', '3', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_user_purchase:purchase:edit',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2030', '记录删除', '2005', '4', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_user_purchase:purchase:remove', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2031', '记录导出', '2005', '5', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_user_purchase:purchase:export', '#', 'admin', sysdate(), '', null, '');

-- 充值订单按钮 (parent_id = 2006)
insert into sys_menu values('2032', '订单查询', '2006', '1', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_recharge_order:order:query',  '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2033', '订单新增', '2006', '2', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_recharge_order:order:add',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2034', '订单修改', '2006', '3', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_recharge_order:order:edit',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2035', '订单删除', '2006', '4', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_recharge_order:order:remove', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2036', '订单导出', '2006', '5', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_recharge_order:order:export', '#', 'admin', sysdate(), '', null, '');

-- 充值套餐按钮 (parent_id = 2007)
insert into sys_menu values('2037', '套餐查询', '2007', '1', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_recharge_package:package:query',  '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2038', '套餐新增', '2007', '2', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_recharge_package:package:add',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2039', '套餐修改', '2007', '3', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_recharge_package:package:edit',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2040', '套餐删除', '2007', '4', '', '', '', '', 1, 0, 'F', '0', '0', 'ai_recharge_package:package:remove', '#', 'admin', sysdate(), '', null, '');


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
-- 3、用户积分账户表
-- ----------------------------
drop table if exists ai_user_account;
create table ai_user_account (
  account_id        bigint(20)      not null auto_increment    comment '账户ID',
  user_id           bigint(20)      not null                   comment '用户ID',
  balance           bigint(20)      default 10                 comment '积分余额',
  total_earned      bigint(20)      default 0                  comment '累计获得积分',
  total_spent       bigint(20)      default 0                  comment '累计消费积分',
  version           bigint(20)      default 0                  comment '乐观锁版本号',
  create_time       datetime                                   comment '创建时间',
  update_time       datetime                                   comment '更新时间',
  primary key (account_id),
  unique key idx_user_id (user_id)
) engine=innodb auto_increment=1 comment = '用户积分账户表';

-- ----------------------------
-- 4、积分商品表
-- ----------------------------
drop table if exists ai_points_product;
create table ai_points_product (
  product_id        bigint(20)      not null auto_increment    comment '商品ID',
  product_name      varchar(100)    not null                   comment '商品名称',
  product_type      varchar(32)     default ''                 comment '商品类型(personality_custom/chat_feature)',
  price             bigint(20)      not null                   comment '积分价格',
  duration_days     bigint(20)      default 0                  comment '有效天数（0表示永久）',
  description       varchar(500)    default ''                 comment '商品描述',
  status            char(1)         default '0'                comment '商品状态（0正常 1禁用）',
  create_time       datetime                                   comment '创建时间',
  primary key (product_id)
) engine=innodb auto_increment=1 comment = '积分商品表';

-- ----------------------------
-- 5、用户购买记录表
-- ----------------------------
drop table if exists ai_user_purchase;
create table ai_user_purchase (
  purchase_id       bigint(20)      not null auto_increment    comment '购买记录ID',
  user_id           bigint(20)      not null                   comment '用户ID',
  product_id        bigint(20)      not null                   comment '商品ID',
  points_cost       bigint(20)      not null                   comment '消费积分',
  expire_time       datetime        default null               comment '到期时间（NULL表示永久）',
  status            char(1)         default '1'                comment '状态（0已失效 1有效）',
  create_time       datetime                                   comment '创建时间',
  primary key (purchase_id)
) engine=innodb auto_increment=1 comment = '用户购买记录表';

-- ----------------------------
-- 6、充值订单表
-- ----------------------------
drop table if exists ai_recharge_order;
create table ai_recharge_order (
  order_id          bigint(20)      not null auto_increment    comment '订单ID',
  order_no          varchar(64)     not null                   comment '订单编号',
  user_id           bigint(20)      not null                   comment '用户ID',
  amount            bigint(20)      not null                   comment '充值金额（单位：分）',
  points            bigint(20)      not null                   comment '获得积分',
  status            varchar(16)     default 'pending'          comment '订单状态(pending/success/failed)',
  pay_time          datetime        default null               comment '支付时间',
  create_time       datetime                                   comment '创建时间',
  primary key (order_id),
  unique key idx_order_no (order_no)
) engine=innodb auto_increment=1 comment = '充值订单表';

-- ----------------------------
-- 7、充值套餐表
-- ----------------------------
drop table if exists ai_recharge_package;
create table ai_recharge_package (
  package_id        bigint(20)      not null auto_increment    comment '套餐ID',
  package_name      varchar(100)    not null                   comment '套餐名称',
  price             decimal(10,2)   not null                   comment '价格（元）',
  base_points       bigint(20)      not null                   comment '基础积分',
  bonus_points      bigint(20)      default 0                  comment '赠送积分',
  total_points      bigint(20)      not null                   comment '总积分',
  discount_label    varchar(32)     default ''                 comment '折扣标签',
  is_recommend      int(1)          default 0                  comment '是否推荐（0否 1是）',
  sort_order        bigint(20)      default 0                  comment '排序号',
  status            int(1)          default 0                  comment '状态（0上架 1下架）',
  create_time       datetime                                   comment '创建时间',
  update_time       datetime                                   comment '更新时间',
  primary key (package_id)
) engine=innodb auto_increment=1 comment = '充值套餐表';

-- ----------------------------
-- 8、AI性格表
-- ----------------------------
drop table if exists ai_personality;
create table ai_personality (
  personality_id    bigint(20)      not null auto_increment    comment '性格ID',
  user_id           bigint(20)      not null                   comment '用户ID',
  name              varchar(100)    not null                   comment '性格名称',
  content           varchar(200)    default ''                 comment '性格描述',
  greeting          varchar(200)    default ''                 comment '问候语',
  is_active         char(1)         default '0'                comment '是否激活（0否 1是）',
  status            char(1)         default '0'                comment '状态（0正常 1已删除）',
  create_time       datetime                                   comment '创建时间',
  update_time       datetime                                   comment '更新时间',
  primary key (personality_id)
) engine=innodb auto_increment=1 comment = 'AI性格表';

-- ----------------------------
-- 9、AI聊天会话表
-- ----------------------------
drop table if exists ai_chat_session;
create table ai_chat_session (
  session_id        bigint(20)      not null auto_increment    comment '会话ID',
  user_id           bigint(20)      not null                   comment '用户ID',
  personality_id    bigint(20)      default null               comment 'AI性格ID',
  session_name      varchar(100)    default ''                 comment '会话名称',
  status            char(1)         default '0'                comment '状态（0正常 1已删除）',
  create_time       datetime                                   comment '创建时间',
  update_time       datetime                                   comment '更新时间',
  primary key (session_id)
) engine=innodb auto_increment=1 comment = 'AI聊天会话表';

-- ----------------------------
-- 10、AI聊天消息表
-- ----------------------------
drop table if exists ai_chat_message;
create table ai_chat_message (
  message_id        bigint(20)      not null auto_increment    comment '消息ID',
  session_id        bigint(20)      not null                   comment '会话ID',
  user_id           bigint(20)      not null                   comment '用户ID',
  role              varchar(16)     not null                   comment '角色(user/assistant)',
  content           text                                       comment '消息内容',
  tokens            int(11)         default 0                  comment '消耗token数',
  create_time       datetime                                   comment '创建时间',
  primary key (message_id)
) engine=innodb auto_increment=1 comment = 'AI聊天消息表';

-- ----------------------------
-- 11、API接口文档表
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
-- ----------------------------
insert into sys_role_menu values ('1', '2000');
insert into sys_role_menu values ('1', '2001');
insert into sys_role_menu values ('1', '2002');
insert into sys_role_menu values ('1', '2003');
insert into sys_role_menu values ('1', '2004');
insert into sys_role_menu values ('1', '2005');
insert into sys_role_menu values ('1', '2006');
insert into sys_role_menu values ('1', '2007');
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
insert into sys_role_menu values ('1', '2018');
insert into sys_role_menu values ('1', '2019');
insert into sys_role_menu values ('1', '2020');
insert into sys_role_menu values ('1', '2021');
insert into sys_role_menu values ('1', '2022');
insert into sys_role_menu values ('1', '2023');
insert into sys_role_menu values ('1', '2024');
insert into sys_role_menu values ('1', '2025');
insert into sys_role_menu values ('1', '2026');
insert into sys_role_menu values ('1', '2027');
insert into sys_role_menu values ('1', '2028');
insert into sys_role_menu values ('1', '2029');
insert into sys_role_menu values ('1', '2030');
insert into sys_role_menu values ('1', '2031');
insert into sys_role_menu values ('1', '2032');
insert into sys_role_menu values ('1', '2033');
insert into sys_role_menu values ('1', '2034');
insert into sys_role_menu values ('1', '2035');
insert into sys_role_menu values ('1', '2036');
insert into sys_role_menu values ('1', '2037');
insert into sys_role_menu values ('1', '2038');
insert into sys_role_menu values ('1', '2039');
insert into sys_role_menu values ('1', '2040');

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
