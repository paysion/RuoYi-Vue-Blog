-- ----------------------------------------------------------------------------
-- 工作台（行测申论）建表脚本
-- 说明：个人内容管理中枢中的「公考工作台」，独立于 blog_article，全部新建专用表。
--       行测题/材料/卷/卷题关联/做题记录/错题本 6 表 + 申论素材/文章/真题卷 3 表，共 9 表。
-- 约定：无软删除（del_*），删除即物理删除；id 用 bigint 自增。
--       模块已抽为字典表 blog_xingce_module，题目用 module_id 关联（见迁移脚本 20260915）。
-- ----------------------------------------------------------------------------

-- ==================== 行测区 ====================

-- ----------------------------
-- 1、行测题目表
-- 单选与资料分析共用本表：单选 material_id=null；资料分析题挂 material_id（一拖五）。
-- ----------------------------
drop table if exists blog_xingce_question;
create table blog_xingce_question (
  id              bigint(20)     not null auto_increment    comment '题目ID',
  module          varchar(32)    not null                   comment '模块（常识/言语/数量/判断/资料）',
  question_type   varchar(16)    not null default 'single'  comment '题型（single单选 material资料分析）',
  stem            mediumtext                                comment '题干（HTML，可含图片/公式）',
  options         text                                      comment '选项（JSON数组，如 ["A、...","B、..."]）',
  answer          varchar(8)     default ''                 comment '答案（A/B/C/D）',
  analysis        text                                      comment '解析（可选，暂不爬取）',
  material_id     bigint(20)     default null               comment '所属材料ID（资料分析题，单选为空）',
  source          varchar(500)   default ''                 comment '来源卷标题',
  create_time     datetime                                  comment '创建时间',
  update_time     datetime                                  comment '更新时间',
  primary key (id),
  key idx_module (module),
  key idx_material (material_id)
) engine=innodb auto_increment=1 comment = '行测题目表';

-- ----------------------------
-- 2、行测资料分析材料表（一拖五：一道材料下挂多道资料分析题）
-- ----------------------------
drop table if exists blog_xingce_material;
create table blog_xingce_material (
  id              bigint(20)     not null auto_increment    comment '材料ID',
  title           varchar(255)   default ''                 comment '材料标题',
  content         mediumtext                                comment '材料正文（HTML，可含图表图片）',
  create_time     datetime                                  comment '创建时间',
  update_time     datetime                                  comment '更新时间',
  primary key (id)
) engine=innodb auto_increment=1 comment = '行测资料分析材料表';

-- ----------------------------
-- 3、行测真题卷表
-- ----------------------------
drop table if exists blog_xingce_paper;
create table blog_xingce_paper (
  id              bigint(20)     not null auto_increment    comment '卷ID',
  title           varchar(255)   not null                   comment '卷名',
  year            varchar(16)    default ''                 comment '年份',
  source          varchar(255)   default ''                 comment '源站卷ID（去重键）',
  description     varchar(500)   default ''                 comment '卷说明',
  duration        int(11)        default 0                  comment '建议时限（分钟）',
  create_time     datetime                                  comment '创建时间',
  update_time     datetime                                  comment '更新时间',
  primary key (id),
  key idx_source (source)
) engine=innodb auto_increment=1 comment = '行测真题卷表';

-- ----------------------------
-- 4、卷-题关联表
-- ----------------------------
drop table if exists blog_xingce_paper_question;
create table blog_xingce_paper_question (
  id              bigint(20)     not null auto_increment    comment '关联ID',
  paper_id        bigint(20)     not null                   comment '卷ID',
  question_id     bigint(20)     not null                   comment '题目ID',
  seq             int(11)        default 0                  comment '卷内题号（全卷连续）',
  primary key (id),
  key idx_paper (paper_id),
  key idx_question (question_id)
) engine=innodb auto_increment=1 comment = '行测卷-题关联表';

-- ----------------------------
-- 5、做题记录表（统计源，全部统计从本表聚合）
-- ----------------------------
drop table if exists blog_xingce_answer_record;
create table blog_xingce_answer_record (
  id              bigint(20)     not null auto_increment    comment '记录ID',
  question_id     bigint(20)     not null                   comment '题目ID',
  user_id         bigint(20)     default null               comment '用户ID（本期作者本人）',
  user_answer     varchar(8)     default ''                 comment '用户作答（A/B/C/D）',
  is_correct      char(1)        default '0'                comment '是否正确（0错 1对）',
  mode            varchar(16)    default 'practice'         comment '作答模式（practice刷题 paper套卷 daily每日一练 wrong错题重练）',
  paper_id        bigint(20)     default null               comment '套卷ID（套卷模式时）',
  create_time     datetime                                  comment '作答时间',
  primary key (id),
  key idx_question (question_id),
  key idx_user (user_id),
  key idx_create_time (create_time)
) engine=innodb auto_increment=1 comment = '行测做题记录表';

-- ----------------------------
-- 6、错题本表（维护「当前是否在错题本 / 是否已掌握」状态）
-- ----------------------------
drop table if exists blog_xingce_wrong_book;
create table blog_xingce_wrong_book (
  id              bigint(20)     not null auto_increment    comment '错题ID',
  question_id     bigint(20)     not null                   comment '题目ID',
  user_id         bigint(20)     default null               comment '用户ID（本期作者本人）',
  status          char(1)        default '0'                comment '状态（0错题中 1已掌握）',
  wrong_count     int(11)        default 0                  comment '累计错误次数',
  last_wrong_time datetime                                  comment '最近错误时间',
  create_time     datetime                                  comment '创建时间',
  primary key (id),
  unique key uk_question_user (question_id, user_id)
) engine=innodb auto_increment=1 comment = '行测错题本表';

-- ==================== 申论区 ====================

-- ----------------------------
-- 7、申论素材表
-- ----------------------------
drop table if exists blog_shenlun_material;
create table blog_shenlun_material (
  id              bigint(20)     not null auto_increment    comment '素材ID',
  title           varchar(255)   not null                   comment '素材标题',
  content         mediumtext                                comment '素材内容（HTML）',
  tags            varchar(255)   default ''                 comment '标签（逗号分隔）',
  source          varchar(255)   default ''                 comment '来源',
  pub_date        datetime                                  comment '发布日期',
  create_time     datetime                                  comment '创建时间',
  update_time     datetime                                  comment '更新时间',
  primary key (id)
) engine=innodb auto_increment=1 comment = '申论素材表';

-- ----------------------------
-- 8、申论文章表（范文 + 练习稿都存，用 article_type 区分）
-- ----------------------------
drop table if exists blog_shenlun_article;
create table blog_shenlun_article (
  id              bigint(20)     not null auto_increment    comment '文章ID',
  title           varchar(255)   not null                   comment '文章标题',
  content         mediumtext                                comment '文章内容（HTML）',
  article_type    varchar(16)    default 'practice'         comment '类型（fanwen范文 practice练习）',
  status          char(1)        default '0'                comment '状态（0草稿 1完成）',
  word_count      int(11)        default 0                  comment '字数',
  tags            varchar(255)   default ''                 comment '标签（逗号分隔）',
  create_time     datetime                                  comment '创建时间',
  update_time     datetime                                  comment '更新时间',
  primary key (id)
) engine=innodb auto_increment=1 comment = '申论文章表';

-- ----------------------------
-- 8.5、申论真题卷表（往年真题，gkzhenti 整卷 HTML 导入；answer_html 预留）
-- ----------------------------
drop table if exists blog_shenlun_paper;
create table blog_shenlun_paper (
  id              bigint(20)     not null auto_increment    comment '试卷ID',
  title           varchar(255)   not null                   comment '卷名（源站标题）',
  year            varchar(16)    default ''                 comment '年份（从卷名正则提取）',
  province        varchar(32)    default ''                 comment '地区/考试类型（国考、江西…，对应源站 province 参数）',
  source          varchar(64)    not null                   comment '源站卷ID（幂等去重键）',
  content_html    mediumtext                                comment '整卷HTML（材料+问题，图片已本地化）',
  answer_html     mediumtext                                comment '参考答案HTML（预留，暂不抓取）',
  create_time     datetime                                  comment '创建时间',
  primary key (id),
  unique key uk_source (source),
  key idx_province_year (province, year)
) engine=innodb auto_increment=1 comment = '申论真题卷表';
-- ----------------------------------------------------------------------------
-- 费曼学习区（知识点树 / 费曼卡片 / 题目-知识点关联 / 复习时间线）
--
-- 注意：本区**不在本脚本内建表**，改由迁移脚本维护。原因：原 DDL 虽写在本文件里，但从未执行过，
--       且知识点大纲有误（「政治」是独立顶级模块，种子却把它挂在「常识」下且 module 写成 '常识'，
--       导致 160 道政治题的错题无节点可挂）。请按顺序执行：
--         1) db/migration/20260923_feynman_tables.sql   建 3 表 + 知识点大纲种子（含独立「政治」顶级节点）
--         2) db/migration/20260923_feynman_review.sql   建复习时间线表
--
-- 另：本文件是早期快照，`blog_xingce_question.module_id`、`blog_xingce_paper.province`、
--     `blog_shenlun_paper.material_html/question_html`、`blog_shenlun_article/material` 的新列
--     均由更早的迁移脚本补齐。全新部署需按文件名顺序执行 db/migration/ 下的全部脚本，不要只跑本文件。
-- ----------------------------------------------------------------------------
