-- ----------------------------------------------------------------------------
-- 工作台（行测申论）建表脚本
-- 说明：个人内容管理中枢中的「公考工作台」，独立于 blog_article，全部新建专用表。
--       行测题/卷/错题/记录 6 表 + 申论素材/文章 2 表，共 8 表。
-- 约定：无软删除（del_*），删除即物理删除；id 用 bigint 自增；模块用固定五大枚举
--       （常识/言语/数量/判断/资料）存于字段，不建模块表。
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
-- ==================== 费曼学习区（P0）====================
-- 说明：费曼学习法落地为「学习卡片」，承载一个知识点的完整学习状态。
--       知识点树复用 blog_category 的 parent_id/ancestors 组树模式；
--       题目-知识点多对多用于错题反哺（答错 → 知识点 → 提醒建卡/重做）。
-- 约定：沿用工作台既有约定——无软删除，删除即物理删除；id 用 bigint 自增；
--       user_id 范围隔离（公共大纲 user_id=null，个人扩展带 user_id）。
-- ----------------------------------------------------------------------------

-- ----------------------------
-- 9、知识点树表（模块 → 题型 → 知识点三级，可扩展个人节点）
-- ----------------------------
drop table if exists blog_xingce_knowledge_point;
create table blog_xingce_knowledge_point (
  id              bigint(20)     not null auto_increment    comment '知识点ID',
  parent_id       bigint(20)     default 0                  comment '父节点ID（根节点为0）',
  ancestors       varchar(255)   default ''                 comment '祖级列表（如 0,1,11）',
  name            varchar(128)   not null                   comment '节点名称',
  module          varchar(32)    default ''                 comment '所属模块（常识/言语/数量/判断/资料，叶子节点继承）',
  question_type   varchar(64)    default ''                 comment '题型描述（如 片段阅读/逻辑填空）',
  description     varchar(500)   default ''                 comment '节点说明',
  sort            int(11)        default 0                  comment '显示排序',
  status          char(1)        default '0'                comment '状态（0正常 1停用）',
  user_id         bigint(20)     default null               comment '用户ID（null=公共大纲，否则=个人扩展节点）',
  create_time     datetime                                  comment '创建时间',
  update_time     datetime                                  comment '更新时间',
  primary key (id),
  key idx_parent (parent_id),
  key idx_module (module),
  key idx_user (user_id)
) engine=innodb auto_increment=1000 comment = '行测知识点树表';

-- ----------------------------
-- 10、费曼卡片表（核心表，一个知识点一人一卡，迭代更新）
-- ----------------------------
drop table if exists blog_xingce_feynman_card;
create table blog_xingce_feynman_card (
  id                  bigint(20)     not null auto_increment    comment '卡片ID',
  knowledge_point_id  bigint(20)     not null                   comment '知识点ID',
  user_id             bigint(20)     not null                   comment '用户ID',
  title               varchar(255)   default ''                 comment '卡片标题（默认取知识点名）',
  my_explanation      mediumtext     default null               comment '第一次复述（HTML，用自己的话讲给新手）',
  stuck_points        text           default null               comment '卡壳点记录（哪里讲不顺/用了术语糊弄/逻辑断了）',
  second_explanation  mediumtext     default null               comment '二次复述（补漏后重讲，可空）',
  status              varchar(16)    default 'draft'            comment '状态（draft复述中/stuck卡壳/mastered已掌握/review需复习）',
  mastery_level       int(11)        default 0                  comment '自评掌握度（0-5，5=能流畅讲清）',
  source              varchar(16)    default 'manual'          comment '建卡来源（manual主动/wrongbook错题触发）',
  source_question_id  bigint(20)     default null               comment '触发建卡的错题ID（source=wrongbook时）',
  review_count        int(11)        default 0                  comment '累计复习次数',
  last_review_time    datetime       default null               comment '最近复习时间',
  next_review_time    datetime       default null               comment '下次复习时间（按掌握度算间隔）',
  create_time         datetime                                  comment '创建时间',
  update_time         datetime                                  comment '更新时间',
  primary key (id),
  unique key uk_kp_user (knowledge_point_id, user_id),
  key idx_user (user_id),
  key idx_status (status),
  key idx_next_review (next_review_time)
) engine=innodb auto_increment=1 comment = '费曼学习卡片表';

-- ----------------------------
-- 11、题目-知识点关联表（多对多，错题反哺与考点查看用）
-- ----------------------------
drop table if exists blog_xingce_question_kp;
create table blog_xingce_question_kp (
  id                  bigint(20)     not null auto_increment    comment '关联ID',
  question_id         bigint(20)     not null                   comment '题目ID',
  knowledge_point_id  bigint(20)     not null                   comment '知识点ID',
  primary key (id),
  unique key uk_question_kp (question_id, knowledge_point_id),
  key idx_kp (knowledge_point_id)
) engine=innodb auto_increment=1 comment = '行测题目-知识点关联表';

-- ----------------------------
-- 知识点大纲种子数据（公共大纲，user_id=null）
-- 三级结构：模块 → 题型 → 知识点；ancestors 遵循 0 + 父祖级路径
-- ----------------------------

-- 第一级：五大模块
insert into blog_xingce_knowledge_point (id, parent_id, ancestors, name, module, sort, user_id, create_time, update_time) values
(1,  0, '0',        '言语理解与表达', '言语', 1, null, now(), now()),
(2,  0, '0',        '数量关系',       '数量', 2, null, now(), now()),
(3,  0, '0',        '判断推理',       '判断', 3, null, now(), now()),
(4,  0, '0',        '资料分析',       '资料', 4, null, now(), now()),
(5,  0, '0',        '常识判断',       '常识', 5, null, now(), now());

-- 第二级：题型
insert into blog_xingce_knowledge_point (id, parent_id, ancestors, name, module, question_type, sort, user_id, create_time, update_time) values
-- 言语
(11, 1, '0,1', '片段阅读',   '言语', '片段阅读', 1, null, now(), now()),
(12, 1, '0,1', '逻辑填空',   '言语', '逻辑填空', 2, null, now(), now()),
(13, 1, '0,1', '语句表达',   '言语', '语句表达', 3, null, now(), now()),
-- 数量
(21, 2, '0,2', '数学运算',   '数量', '数学运算', 1, null, now(), now()),
(22, 2, '0,2', '数字推理',   '数量', '数字推理', 2, null, now(), now()),
-- 判断
(31, 3, '0,3', '图形推理',   '判断', '图形推理', 1, null, now(), now()),
(32, 3, '0,3', '定义判断',   '判断', '定义判断', 2, null, now(), now()),
(33, 3, '0,3', '类比推理',   '判断', '类比推理', 3, null, now(), now()),
(34, 3, '0,3', '逻辑判断',   '判断', '逻辑判断', 4, null, now(), now()),
-- 资料
(41, 4, '0,4', '综合材料分析','资料', '综合材料分析', 1, null, now(), now()),
-- 常识
(51, 5, '0,5', '政治',       '常识', '政治', 1, null, now(), now()),
(52, 5, '0,5', '法律',       '常识', '法律', 2, null, now(), now()),
(53, 5, '0,5', '经济',       '常识', '经济', 3, null, now(), now()),
(54, 5, '0,5', '人文',       '常识', '人文', 4, null, now(), now()),
(55, 5, '0,5', '科技',       '常识', '科技', 5, null, now(), now()),
(56, 5, '0,5', '地理',       '常识', '地理', 6, null, now(), now());

-- 第三级：知识点（叶子节点）
insert into blog_xingce_knowledge_point (id, parent_id, ancestors, name, module, question_type, sort, user_id, create_time, update_time) values
-- 片段阅读(11)
(111, 11, '0,1,11', '主旨概括',   '言语', '片段阅读', 1, null, now(), now()),
(112, 11, '0,1,11', '意图判断',   '言语', '片段阅读', 2, null, now(), now()),
(113, 11, '0,1,11', '细节理解',   '言语', '片段阅读', 3, null, now(), now()),
(114, 11, '0,1,11', '标题选择',   '言语', '片段阅读', 4, null, now(), now()),
(115, 11, '0,1,11', '词句理解',   '言语', '片段阅读', 5, null, now(), now()),
-- 逻辑填空(12)
(121, 12, '0,1,12', '实词辨析',   '言语', '逻辑填空', 1, null, now(), now()),
(122, 12, '0,1,12', '成语辨析',   '言语', '逻辑填空', 2, null, now(), now()),
(123, 12, '0,1,12', '虚词辨析',   '言语', '逻辑填空', 3, null, now(), now()),
-- 语句表达(13)
(131, 13, '0,1,13', '语句排序',   '言语', '语句表达', 1, null, now(), now()),
(132, 13, '0,1,13', '语句填充',   '言语', '语句表达', 2, null, now(), now()),
(133, 13, '0,1,13', '下文推断',   '言语', '语句表达', 3, null, now(), now()),
-- 数学运算(21)
(211, 21, '0,2,21', '行程问题',   '数量', '数学运算', 1, null, now(), now()),
(212, 21, '0,2,21', '工程问题',   '数量', '数学运算', 2, null, now(), now()),
(213, 21, '0,2,21', '利润问题',   '数量', '数学运算', 3, null, now(), now()),
(214, 21, '0,2,21', '排列组合',   '数量', '数学运算', 4, null, now(), now()),
(215, 21, '0,2,21', '概率问题',   '数量', '数学运算', 5, null, now(), now()),
(216, 21, '0,2,21', '几何问题',   '数量', '数学运算', 6, null, now(), now()),
(217, 21, '0,2,21', '容斥原理',   '数量', '数学运算', 7, null, now(), now()),
(218, 21, '0,2,21', '极值问题',   '数量', '数学运算', 8, null, now(), now()),
-- 数字推理(22)
(221, 22, '0,2,22', '多级数列',   '数量', '数字推理', 1, null, now(), now()),
(222, 22, '0,2,22', '递推数列',   '数量', '数字推理', 2, null, now(), now()),
(223, 22, '0,2,22', '幂次数列',   '数量', '数字推理', 3, null, now(), now()),
(224, 22, '0,2,22', '分数数列',   '数量', '数字推理', 4, null, now(), now()),
-- 图形推理(31)
(311, 31, '0,3,31', '位置规律',   '判断', '图形推理', 1, null, now(), now()),
(312, 31, '0,3,31', '样式规律',   '判断', '图形推理', 2, null, now(), now()),
(313, 31, '0,3,31', '数量规律',   '判断', '图形推理', 3, null, now(), now()),
(314, 31, '0,3,31', '空间重构',   '判断', '图形推理', 4, null, now(), now()),
(315, 31, '0,3,31', '截面图',     '判断', '图形推理', 5, null, now(), now()),
(316, 31, '0,3,31', '三视图',     '判断', '图形推理', 6, null, now(), now()),
-- 定义判断(32)
(321, 32, '0,3,32', '单定义判断', '判断', '定义判断', 1, null, now(), now()),
(322, 32, '0,3,32', '多定义判断', '判断', '定义判断', 2, null, now(), now()),
-- 类比推理(33)
(331, 33, '0,3,33', '语义关系',   '判断', '类比推理', 1, null, now(), now()),
(332, 33, '0,3,33', '逻辑关系',   '判断', '类比推理', 2, null, now(), now()),
(333, 33, '0,3,33', '语法关系',   '判断', '类比推理', 3, null, now(), now()),
-- 逻辑判断(34)
(341, 34, '0,3,34', '翻译推理',   '判断', '逻辑判断', 1, null, now(), now()),
(342, 34, '0,3,34', '分析推理',   '判断', '逻辑判断', 2, null, now(), now()),
(343, 34, '0,3,34', '削弱加强',   '判断', '逻辑判断', 3, null, now(), now()),
(344, 34, '0,3,34', '日常结论',   '判断', '逻辑判断', 4, null, now(), now()),
(345, 34, '0,3,34', '前提假设',   '判断', '逻辑判断', 5, null, now(), now()),
-- 资料分析(41)
(411, 41, '0,4,41', '增长率',     '资料', '综合材料分析', 1, null, now(), now()),
(412, 41, '0,4,41', '比重',       '资料', '综合材料分析', 2, null, now(), now()),
(413, 41, '0,4,41', '倍数',       '资料', '综合材料分析', 3, null, now(), now()),
(414, 41, '0,4,41', '平均数',     '资料', '综合材料分析', 4, null, now(), now()),
(415, 41, '0,4,41', '综合分析',   '资料', '综合材料分析', 5, null, now(), now()),
-- 常识(51-56)
(511, 51, '0,5,51', '政治理论',   '常识', '政治', 1, null, now(), now()),
(512, 51, '0,5,51', '时事政治',   '常识', '政治', 2, null, now(), now()),
(521, 52, '0,5,52', '宪法',       '常识', '法律', 1, null, now(), now()),
(522, 52, '0,5,52', '民法',       '常识', '法律', 2, null, now(), now()),
(523, 52, '0,5,52', '刑法',       '常识', '法律', 3, null, now(), now()),
(524, 52, '0,5,52', '行政法',     '常识', '法律', 4, null, now(), now()),
(531, 53, '0,5,53', '宏观经济',   '常识', '经济', 1, null, now(), now()),
(532, 53, '0,5,53', '微观经济',   '常识', '经济', 2, null, now(), now()),
(541, 54, '0,5,54', '历史常识',   '常识', '人文', 1, null, now(), now()),
(542, 54, '0,5,54', '文学常识',   '常识', '人文', 2, null, now(), now()),
(543, 54, '0,5,54', '文化常识',   '常识', '人文', 3, null, now(), now()),
(551, 55, '0,5,55', '科技史',     '常识', '科技', 1, null, now(), now()),
(552, 55, '0,5,55', '物理化学',   '常识', '科技', 2, null, now(), now()),
(553, 55, '0,5,55', '生物医学',   '常识', '科技', 3, null, now(), now()),
(561, 56, '0,5,56', '中国地理',   '常识', '地理', 1, null, now(), now()),
(562, 56, '0,5,56', '世界地理',   '常识', '地理', 2, null, now(), now());