-- 费曼学习区：知识点树 + 费曼卡片 + 题目-知识点关联
-- 2026-09-23
-- 执行前提：无（三张表均为新建，不与存量表冲突）；执行后需部署配套后端，否则讲台/今日接口无表可用
--
-- 背景：本脚本的 DDL 原先只写在 sql/ry_blog_workbench.sql 里，从未执行过，线上库中三张表均不存在。
--       本次正式落库，并修正三处问题（见下方各节注释）。

-- ----------------------------------------------------------------------------
-- 1) 知识点树表（模块 → 题型 → 知识点 三级，可扩展个人节点）
--    组树方式复用 blog_category 的 parent_id / ancestors 约定
-- ----------------------------------------------------------------------------
CREATE TABLE blog_xingce_knowledge_point (
  id            bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '知识点ID',
  parent_id     bigint(20)   DEFAULT 0                COMMENT '父节点ID（根节点为0）',
  ancestors     varchar(255) DEFAULT ''               COMMENT '祖级列表（如 0,1,11）',
  name          varchar(128) NOT NULL                 COMMENT '节点名称',
  module        varchar(32)  DEFAULT ''               COMMENT '所属模块（常识/言语/数量/判断/资料/政治，叶子节点继承）',
  question_type varchar(64)  DEFAULT ''               COMMENT '题型描述（如 片段阅读/逻辑填空）',
  description   varchar(500) DEFAULT ''               COMMENT '节点说明',
  sort          int(11)      DEFAULT 0                COMMENT '显示排序',
  status        char(1)      DEFAULT '0'              COMMENT '状态（0正常 1停用）',
  user_id       bigint(20)   DEFAULT NULL             COMMENT '用户ID（NULL=公共大纲，否则=个人扩展节点）',
  create_time   datetime                              COMMENT '创建时间',
  update_time   datetime                              COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_parent (parent_id),
  KEY idx_module (module),
  KEY idx_user (user_id)
) ENGINE=InnoDB AUTO_INCREMENT=1000 DEFAULT CHARSET=utf8mb4 COMMENT='行测知识点树表';

-- ----------------------------------------------------------------------------
-- 2) 费曼卡片表（核心表，一个知识点一人一卡，迭代更新）
--
-- 修正①：source_question_id 的原注释写作「触发建卡的错题ID」，语义错误。
--        错题本（blog_xingce_wrong_book）没有稳定 ID——同一道题重复答错是 upsert 同一行，
--        且删错题/标已掌握都会影响该行的生命周期。这里存的必须是 **题目ID**（question_id）。
--        照原注释实现会把 wrong_book.id 写进来，产生一串「看起来对、实际错乱」的关联数据。
-- 修正②：补 idx_source_question —— 今日页的「待讲错的题」要
--        left join blog_xingce_feynman_card on source_question_id = wrong_book.question_id，
--        原索引只有 idx_user / idx_status / idx_next_review，该 join 走不上索引。
-- ----------------------------------------------------------------------------
CREATE TABLE blog_xingce_feynman_card (
  id                  bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '卡片ID',
  knowledge_point_id  bigint(20)   NOT NULL                COMMENT '知识点ID',
  user_id             bigint(20)   NOT NULL                COMMENT '用户ID',
  title               varchar(255) DEFAULT ''              COMMENT '卡片标题（默认取知识点名）',
  my_explanation      mediumtext   DEFAULT NULL            COMMENT '首次复述（HTML，用自己的话讲给新手）。写入后作为不可变基线，复习不改它',
  stuck_points        text         DEFAULT NULL            COMMENT '卡壳点记录（哪里讲不顺/用了术语糊弄/逻辑断了）',
  second_explanation  mediumtext   DEFAULT NULL            COMMENT '最近一次复述（冗余存，列表与今日页展示用，避免 join 复习表）。完整历史见 blog_xingce_feynman_review',
  status              varchar(16)  DEFAULT 'draft'         COMMENT '状态（draft复述中/stuck卡壳/mastered已掌握/review需复习）',
  mastery_level       int(11)      DEFAULT 0               COMMENT '自评掌握度（0-5，5=能流畅讲清）',
  source              varchar(16)  DEFAULT 'manual'        COMMENT '建卡来源（manual主动/wrongbook错题触发）',
  source_question_id  bigint(20)   DEFAULT NULL            COMMENT '触发建卡的题目ID（blog_xingce_question.id，非错题本行ID）',
  review_count        int(11)      DEFAULT 0               COMMENT '累计复习次数',
  last_review_time    datetime     DEFAULT NULL            COMMENT '最近复习时间',
  next_review_time    datetime     DEFAULT NULL            COMMENT '下次复习时间（由掌握度+状态在服务端计算；NULL=不进到期队列）',
  create_time         datetime                             COMMENT '创建时间',
  update_time         datetime                             COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_kp_user (knowledge_point_id, user_id),
  KEY idx_user (user_id),
  KEY idx_status (status),
  KEY idx_next_review (next_review_time),
  KEY idx_source_question (source_question_id)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COMMENT='费曼学习卡片表';

-- ----------------------------------------------------------------------------
-- 3) 题目-知识点关联表（多对多，错题反哺与考点查看用）
--    刻意不加 user_id：「这题考的是行程问题」是客观事实，不是个人观点，共享正确。
-- ----------------------------------------------------------------------------
CREATE TABLE blog_xingce_question_kp (
  id                  bigint(20) NOT NULL AUTO_INCREMENT COMMENT '关联ID',
  question_id         bigint(20) NOT NULL                COMMENT '题目ID',
  knowledge_point_id  bigint(20) NOT NULL                COMMENT '知识点ID',
  PRIMARY KEY (id),
  UNIQUE KEY uk_question_kp (question_id, knowledge_point_id),
  KEY idx_kp (knowledge_point_id)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COMMENT='行测题目-知识点关联表';

-- ----------------------------------------------------------------------------
-- 4) 知识点大纲种子数据（公共大纲，user_id=NULL）
--    三级结构：模块 → 题型 → 知识点
--
-- 修正③：原种子把「政治」挂在「常识判断」下，而它的 module 字段写的是 '常识'。
--        但 blog_xingce_module 里「政治」是**独立的顶级模块**（id=6，160 道题），
--        讲台按题目模块预筛知识树时 module='政治' 匹配不到任何节点
--        ⇒ 160 道政治题的错题永远无法建卡。
--        这里把「政治」提升为独立顶级节点（id=6），module 置为 '政治'，并补全其叶子节点。
--        常识模块保留 法律/经济/人文/科技/地理 五个题型（原 id 51 让空不用，避免额外改号）。
-- ----------------------------------------------------------------------------

-- 第一级：六大模块（与 blog_xingce_module 的 6 个模块一一对应）
INSERT INTO blog_xingce_knowledge_point (id, parent_id, ancestors, name, module, sort, user_id, create_time, update_time) VALUES
(1, 0, '0', '言语理解与表达', '言语', 1, NULL, NOW(), NOW()),
(2, 0, '0', '数量关系',       '数量', 2, NULL, NOW(), NOW()),
(3, 0, '0', '判断推理',       '判断', 3, NULL, NOW(), NOW()),
(4, 0, '0', '资料分析',       '资料', 4, NULL, NOW(), NOW()),
(5, 0, '0', '常识判断',       '常识', 5, NULL, NOW(), NOW()),
(6, 0, '0', '政治',           '政治', 6, NULL, NOW(), NOW());

-- 第二级：题型
INSERT INTO blog_xingce_knowledge_point (id, parent_id, ancestors, name, module, question_type, sort, user_id, create_time, update_time) VALUES
-- 言语(1)
(11, 1, '0,1', '片段阅读', '言语', '片段阅读', 1, NULL, NOW(), NOW()),
(12, 1, '0,1', '逻辑填空', '言语', '逻辑填空', 2, NULL, NOW(), NOW()),
(13, 1, '0,1', '语句表达', '言语', '语句表达', 3, NULL, NOW(), NOW()),
-- 数量(2)
(21, 2, '0,2', '数学运算', '数量', '数学运算', 1, NULL, NOW(), NOW()),
(22, 2, '0,2', '数字推理', '数量', '数字推理', 2, NULL, NOW(), NOW()),
-- 判断(3)
(31, 3, '0,3', '图形推理', '判断', '图形推理', 1, NULL, NOW(), NOW()),
(32, 3, '0,3', '定义判断', '判断', '定义判断', 2, NULL, NOW(), NOW()),
(33, 3, '0,3', '类比推理', '判断', '类比推理', 3, NULL, NOW(), NOW()),
(34, 3, '0,3', '逻辑判断', '判断', '逻辑判断', 4, NULL, NOW(), NOW()),
-- 资料(4)
(41, 4, '0,4', '综合材料分析', '资料', '综合材料分析', 1, NULL, NOW(), NOW()),
-- 常识(5)
(52, 5, '0,5', '法律', '常识', '法律', 1, NULL, NOW(), NOW()),
(53, 5, '0,5', '经济', '常识', '经济', 2, NULL, NOW(), NOW()),
(54, 5, '0,5', '人文', '常识', '人文', 3, NULL, NOW(), NOW()),
(55, 5, '0,5', '科技', '常识', '科技', 4, NULL, NOW(), NOW()),
(56, 5, '0,5', '地理', '常识', '地理', 5, NULL, NOW(), NOW()),
-- 政治(6)
(61, 6, '0,6', '政治理论', '政治', '政治理论', 1, NULL, NOW(), NOW()),
(62, 6, '0,6', '时事政治', '政治', '时事政治', 2, NULL, NOW(), NOW());

-- 第三级：知识点（叶子节点，只有叶子可以建卡）
INSERT INTO blog_xingce_knowledge_point (id, parent_id, ancestors, name, module, question_type, sort, user_id, create_time, update_time) VALUES
-- 片段阅读(11)
(111, 11, '0,1,11', '主旨概括', '言语', '片段阅读', 1, NULL, NOW(), NOW()),
(112, 11, '0,1,11', '意图判断', '言语', '片段阅读', 2, NULL, NOW(), NOW()),
(113, 11, '0,1,11', '细节理解', '言语', '片段阅读', 3, NULL, NOW(), NOW()),
(114, 11, '0,1,11', '标题选择', '言语', '片段阅读', 4, NULL, NOW(), NOW()),
(115, 11, '0,1,11', '词句理解', '言语', '片段阅读', 5, NULL, NOW(), NOW()),
-- 逻辑填空(12)
(121, 12, '0,1,12', '实词辨析', '言语', '逻辑填空', 1, NULL, NOW(), NOW()),
(122, 12, '0,1,12', '成语辨析', '言语', '逻辑填空', 2, NULL, NOW(), NOW()),
(123, 12, '0,1,12', '虚词辨析', '言语', '逻辑填空', 3, NULL, NOW(), NOW()),
-- 语句表达(13)
(131, 13, '0,1,13', '语句排序', '言语', '语句表达', 1, NULL, NOW(), NOW()),
(132, 13, '0,1,13', '语句填充', '言语', '语句表达', 2, NULL, NOW(), NOW()),
(133, 13, '0,1,13', '下文推断', '言语', '语句表达', 3, NULL, NOW(), NOW()),
-- 数学运算(21)
(211, 21, '0,2,21', '行程问题', '数量', '数学运算', 1, NULL, NOW(), NOW()),
(212, 21, '0,2,21', '工程问题', '数量', '数学运算', 2, NULL, NOW(), NOW()),
(213, 21, '0,2,21', '利润问题', '数量', '数学运算', 3, NULL, NOW(), NOW()),
(214, 21, '0,2,21', '排列组合', '数量', '数学运算', 4, NULL, NOW(), NOW()),
(215, 21, '0,2,21', '概率问题', '数量', '数学运算', 5, NULL, NOW(), NOW()),
(216, 21, '0,2,21', '几何问题', '数量', '数学运算', 6, NULL, NOW(), NOW()),
(217, 21, '0,2,21', '容斥原理', '数量', '数学运算', 7, NULL, NOW(), NOW()),
(218, 21, '0,2,21', '极值问题', '数量', '数学运算', 8, NULL, NOW(), NOW()),
-- 数字推理(22)
(221, 22, '0,2,22', '多级数列', '数量', '数字推理', 1, NULL, NOW(), NOW()),
(222, 22, '0,2,22', '递推数列', '数量', '数字推理', 2, NULL, NOW(), NOW()),
(223, 22, '0,2,22', '幂次数列', '数量', '数字推理', 3, NULL, NOW(), NOW()),
(224, 22, '0,2,22', '分数数列', '数量', '数字推理', 4, NULL, NOW(), NOW()),
-- 图形推理(31)
(311, 31, '0,3,31', '位置规律', '判断', '图形推理', 1, NULL, NOW(), NOW()),
(312, 31, '0,3,31', '样式规律', '判断', '图形推理', 2, NULL, NOW(), NOW()),
(313, 31, '0,3,31', '数量规律', '判断', '图形推理', 3, NULL, NOW(), NOW()),
(314, 31, '0,3,31', '空间重构', '判断', '图形推理', 4, NULL, NOW(), NOW()),
(315, 31, '0,3,31', '截面图',   '判断', '图形推理', 5, NULL, NOW(), NOW()),
(316, 31, '0,3,31', '三视图',   '判断', '图形推理', 6, NULL, NOW(), NOW()),
-- 定义判断(32)
(321, 32, '0,3,32', '单定义判断', '判断', '定义判断', 1, NULL, NOW(), NOW()),
(322, 32, '0,3,32', '多定义判断', '判断', '定义判断', 2, NULL, NOW(), NOW()),
-- 类比推理(33)
(331, 33, '0,3,33', '语义关系', '判断', '类比推理', 1, NULL, NOW(), NOW()),
(332, 33, '0,3,33', '逻辑关系', '判断', '类比推理', 2, NULL, NOW(), NOW()),
(333, 33, '0,3,33', '语法关系', '判断', '类比推理', 3, NULL, NOW(), NOW()),
-- 逻辑判断(34)
(341, 34, '0,3,34', '翻译推理', '判断', '逻辑判断', 1, NULL, NOW(), NOW()),
(342, 34, '0,3,34', '分析推理', '判断', '逻辑判断', 2, NULL, NOW(), NOW()),
(343, 34, '0,3,34', '削弱加强', '判断', '逻辑判断', 3, NULL, NOW(), NOW()),
(344, 34, '0,3,34', '日常结论', '判断', '逻辑判断', 4, NULL, NOW(), NOW()),
(345, 34, '0,3,34', '前提假设', '判断', '逻辑判断', 5, NULL, NOW(), NOW()),
-- 综合材料分析(41)
(411, 41, '0,4,41', '增长率',   '资料', '综合材料分析', 1, NULL, NOW(), NOW()),
(412, 41, '0,4,41', '比重',     '资料', '综合材料分析', 2, NULL, NOW(), NOW()),
(413, 41, '0,4,41', '倍数',     '资料', '综合材料分析', 3, NULL, NOW(), NOW()),
(414, 41, '0,4,41', '平均数',   '资料', '综合材料分析', 4, NULL, NOW(), NOW()),
(415, 41, '0,4,41', '综合分析', '资料', '综合材料分析', 5, NULL, NOW(), NOW()),
-- 法律(52)
(521, 52, '0,5,52', '宪法',   '常识', '法律', 1, NULL, NOW(), NOW()),
(522, 52, '0,5,52', '民法',   '常识', '法律', 2, NULL, NOW(), NOW()),
(523, 52, '0,5,52', '刑法',   '常识', '法律', 3, NULL, NOW(), NOW()),
(524, 52, '0,5,52', '行政法', '常识', '法律', 4, NULL, NOW(), NOW()),
-- 经济(53)
(531, 53, '0,5,53', '宏观经济', '常识', '经济', 1, NULL, NOW(), NOW()),
(532, 53, '0,5,53', '微观经济', '常识', '经济', 2, NULL, NOW(), NOW()),
-- 人文(54)
(541, 54, '0,5,54', '历史常识', '常识', '人文', 1, NULL, NOW(), NOW()),
(542, 54, '0,5,54', '文学常识', '常识', '人文', 2, NULL, NOW(), NOW()),
(543, 54, '0,5,54', '文化常识', '常识', '人文', 3, NULL, NOW(), NOW()),
-- 科技(55)
(551, 55, '0,5,55', '科技史',   '常识', '科技', 1, NULL, NOW(), NOW()),
(552, 55, '0,5,55', '物理化学', '常识', '科技', 2, NULL, NOW(), NOW()),
(553, 55, '0,5,55', '生物医学', '常识', '科技', 3, NULL, NOW(), NOW()),
-- 地理(56)
(561, 56, '0,5,56', '中国地理', '常识', '地理', 1, NULL, NOW(), NOW()),
(562, 56, '0,5,56', '世界地理', '常识', '地理', 2, NULL, NOW(), NOW()),
-- 政治理论(61)
(611, 61, '0,6,61', '马克思主义基本原理',         '政治', '政治理论', 1, NULL, NOW(), NOW()),
(612, 61, '0,6,61', '毛泽东思想与中特理论体系',   '政治', '政治理论', 2, NULL, NOW(), NOW()),
(613, 61, '0,6,61', '党史党建',                   '政治', '政治理论', 3, NULL, NOW(), NOW()),
-- 时事政治(62)
(621, 62, '0,6,62', '重要会议与文件', '政治', '时事政治', 1, NULL, NOW(), NOW()),
(622, 62, '0,6,62', '时事热点',       '政治', '时事政治', 2, NULL, NOW(), NOW());

-- ----------------------------------------------------------------------------
-- 5) 校验（应分别为 6 / 17 / 63 / 5）
--    SELECT COUNT(*) FROM blog_xingce_knowledge_point WHERE parent_id = 0;                                 -- 顶级模块数 = 6
--    SELECT COUNT(*) FROM blog_xingce_knowledge_point WHERE ancestors LIKE '0,%' AND ancestors NOT LIKE '0,%,%';  -- 二级题型数 = 17
--    SELECT COUNT(*) FROM blog_xingce_knowledge_point WHERE id >= 100;                                     -- 叶子数 = 63
--    SELECT COUNT(*) FROM blog_xingce_knowledge_point WHERE module = '政治' AND id >= 100;                  -- 政治叶子 = 5
--    合计 6 + 17 + 63 = 86 行
-- ----------------------------------------------------------------------------
