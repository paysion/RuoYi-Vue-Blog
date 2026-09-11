-- ----------------------------------------------------------------------------
-- 申论·往年真题 滚动升级脚本（2026-09-11）
-- 1. 新建申论真题卷表 blog_shenlun_paper（整卷 HTML 存储，gkzhenti 爬虫导入）
-- 2. 标记/批注表增加 module 维度（renmin 人民时评 / shenlun_paper 申论真题），
--    使申论真题阅读页的划线标记与批注复用人民时评的存储；
--    module 默认 'renmin'，存量数据自动归属人民时评，行为不变。
-- 说明：本脚本只动申论真题相关结构，不清任何用户数据；可重复执行前请确认。
-- ----------------------------------------------------------------------------

-- ----------------------------
-- 1、申论真题卷表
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

-- ----------------------------
-- 2、标记表增加 module 维度
-- ----------------------------
alter table blog_people_marker
  add column module varchar(32) default 'renmin' not null comment '所属模块（renmin人民时评 shenlun_paper申论真题）' after user_id;

alter table blog_people_marker
  drop index idx_article_user,
  add index idx_module_article_user (module, article_id, user_id);

-- ----------------------------
-- 3、批注表增加 module 维度
-- ----------------------------
alter table blog_people_annotation
  add column module varchar(32) default 'renmin' not null comment '所属模块（renmin人民时评 shenlun_paper申论真题）' after user_id;

alter table blog_people_annotation
  drop index idx_article_user,
  add index idx_module_article_user (module, article_id, user_id);
