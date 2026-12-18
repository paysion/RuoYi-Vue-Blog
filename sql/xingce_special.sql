-- 行测专项专题资料库（独立于往年真题与工作台题库）
-- 数据导入：node scripts/import-xingce-special.mjs
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `blog_xingce_special_topic` (
  `id` varchar(64) NOT NULL COMMENT '专题ID（英文 slug）',
  `module_key` varchar(32) NOT NULL COMMENT '模块标识',
  `module_name` varchar(64) NOT NULL COMMENT '模块名称',
  `module_short` varchar(16) NOT NULL DEFAULT '' COMMENT '模块简称',
  `module_description` varchar(255) NOT NULL DEFAULT '' COMMENT '模块说明',
  `accent` varchar(16) NOT NULL DEFAULT '#5f87b9' COMMENT '模块主色',
  `tint` varchar(16) NOT NULL DEFAULT '#eef4fb' COMMENT '模块浅底色',
  `icon` varchar(64) NOT NULL DEFAULT 'ph-files' COMMENT '模块图标',
  `module_sort` int(11) NOT NULL DEFAULT '0' COMMENT '模块顺序',
  `name` varchar(64) NOT NULL COMMENT '专题/题型名称',
  `description` varchar(500) NOT NULL DEFAULT '' COMMENT '专题简介',
  `tags` varchar(255) NOT NULL DEFAULT '' COMMENT '专题标签（竖线分隔）',
  `sort` int(11) NOT NULL DEFAULT '0' COMMENT '专题顺序',
  PRIMARY KEY (`id`),
  KEY `idx_special_topic_order` (`module_sort`,`sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='行测专项专题字典表';

CREATE TABLE IF NOT EXISTS `blog_xingce_special_material` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '材料ID',
  `source_key` varchar(64) NOT NULL COMMENT '导入源唯一键（文件路径+材料序号哈希）',
  `title` varchar(255) NOT NULL DEFAULT '' COMMENT '材料标题',
  `content` mediumtext COMMENT '材料正文（纯文本或 HTML）',
  `paper_title` varchar(255) NOT NULL DEFAULT '' COMMENT '原试卷标题',
  `module_key` varchar(32) NOT NULL DEFAULT '' COMMENT '来源模块标识',
  `material_no` int(11) DEFAULT NULL COMMENT '原文件内材料序号',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_special_material_source` (`source_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='行测专项专题配套材料表';

CREATE TABLE IF NOT EXISTS `blog_xingce_special_question` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '题目主键',
  `topic_id` varchar(64) NOT NULL COMMENT '所属专题ID',
  `topic_name` varchar(64) NOT NULL DEFAULT '' COMMENT '所属专题/题型名称',
  `module_key` varchar(32) NOT NULL DEFAULT '' COMMENT '模块标识',
  `year` varchar(8) NOT NULL DEFAULT '' COMMENT '年份',
  `region` varchar(32) NOT NULL DEFAULT '' COMMENT '地区',
  `paper_title` varchar(255) NOT NULL DEFAULT '' COMMENT '原试卷标题',
  `qid` varchar(32) NOT NULL DEFAULT '' COMMENT '原始 qid（可重复）',
  `question_no` int(11) DEFAULT NULL COMMENT '原题号',
  `question_kind` varchar(16) NOT NULL DEFAULT 'single' COMMENT '题目形态（single单选 multi多选 judge判断）',
  `stem` mediumtext COMMENT '题干（纯文本或 HTML）',
  `options` text COMMENT '选项 JSON 对象',
  `answer` varchar(16) NOT NULL DEFAULT '' COMMENT '答案（保留原始字母）',
  `explanation` mediumtext COMMENT '官方解析（纯文本或 HTML）',
  `material_id` bigint(20) DEFAULT NULL COMMENT '配套材料ID',
  `source_file` varchar(255) NOT NULL DEFAULT '' COMMENT '来源 Markdown 文件',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_special_question_topic` (`topic_id`,`year`,`id`),
  KEY `idx_special_question_year` (`year`),
  KEY `idx_special_question_region` (`region`),
  KEY `idx_special_question_qid` (`qid`),
  KEY `idx_special_question_paper` (`paper_title`(100)),
  KEY `idx_special_question_material` (`material_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='行测专项专题题目表';

INSERT INTO `blog_xingce_special_topic`
(`id`,`module_key`,`module_name`,`module_short`,`module_description`,`accent`,`tint`,`icon`,`module_sort`,`name`,`description`,`tags`,`sort`)
VALUES
('new-thought', 'politics', '政治理论', '政治', '党的创新理论、时政热点与基本原理', '#d78570', '#fbede8', 'ph-flag', '1', '新思想', '党的创新理论、重要论述与政策部署，按主题集中查阅高频表述。', '高频|理论政策', '1'),
('current-affairs', 'politics', '政治理论', '政治', '党的创新理论、时政热点与基本原理', '#d78570', '#fbede8', 'ph-flag', '1', '时事政治', '重要会议、政策文件与年度时事，按时间线归档。', '时政|会议文件', '2'),
('marxism', 'politics', '政治理论', '政治', '党的创新理论、时政热点与基本原理', '#d78570', '#fbede8', 'ph-flag', '1', '马克思主义', '基本原理、唯物辩证法与认识论，理解概念之间的分寸。', '原理|理解型', '3'),
('mao-theory', 'politics', '政治理论', '政治', '党的创新理论、时政热点与基本原理', '#d78570', '#fbede8', 'ph-flag', '1', '毛中特', '毛泽东思想与中国特色社会主义理论体系核心考点。', '基础|体系化', '4'),
('humanities', 'common', '常识判断', '常识', '人文、科技、法律、地理与经济常识', '#78a68a', '#ecf6ef', 'ph-squares-four', '2', '人文常识', '历史文化、文学艺术与传统文化，适合日常积累与查阅。', '积累|文化', '5'),
('science', 'common', '常识判断', '常识', '人文、科技、法律、地理与经济常识', '#78a68a', '#ecf6ef', 'ph-squares-four', '2', '科技常识', '前沿科技、生活科学与物理化学，覆盖高频生活化考点。', '生活|科技', '6'),
('law', 'common', '常识判断', '常识', '人文、科技、法律、地理与经济常识', '#78a68a', '#ecf6ef', 'ph-squares-four', '2', '法律常识', '宪法、民法、行政法与刑法基础，辨析责任与程序。', '案例|高频', '7'),
('geography', 'common', '常识判断', '常识', '人文、科技、法律、地理与经济常识', '#78a68a', '#ecf6ef', 'ph-squares-four', '2', '地理国情', '自然地理、中国地理与国情省情，建立空间与区位意识。', '地理|国情', '8'),
('economy', 'common', '常识判断', '常识', '人文、科技、法律、地理与经济常识', '#78a68a', '#ecf6ef', 'ph-squares-four', '2', '经济常识', '宏观经济、市场经济与金融常识，理解常见经济现象。', '经济|概念', '9'),
('fragment', 'verbal', '言语理解与表达', '言语', '片段阅读、逻辑填空与语句表达', '#698fbf', '#edf3fb', 'ph-book-open-text', '3', '片段阅读', '主旨概括、意图判断与细节理解，按问法归类查阅。', '核心题型|题量高', '10'),
('logic-fill', 'verbal', '言语理解与表达', '言语', '片段阅读、逻辑填空与语句表达', '#698fbf', '#edf3fb', 'ph-book-open-text', '3', '逻辑填空', '语境分析、词义辨析与成语运用，保留原卷与官方解析。', '高频|语境', '11'),
('expression', 'verbal', '言语理解与表达', '言语', '片段阅读、逻辑填空与语句表达', '#698fbf', '#edf3fb', 'ph-book-open-text', '3', '语句表达', '语句排序、衔接与病句辨析，关注行文顺序和语法标志。', '语感|语法', '12'),
('math-operation', 'math', '数量关系', '数量', '工程、行程、利润与排列组合等常考模型', '#c49450', '#fbf3e5', 'ph-target', '4', '数学运算', '工程、行程、利润、排列组合等，按题型建立解题模型。', '模型|方法', '13'),
('logic-judge', 'judgment', '判断推理', '判断', '逻辑、类比、定义与图形推理', '#9b82c4', '#f2edf9', 'ph-sparkles', '5', '逻辑判断', '翻译推理、论证加强与削弱，先梳逻辑再比选项。', '核心题型|高频', '14'),
('analogy', 'judgment', '判断推理', '判断', '逻辑、类比、定义与图形推理', '#9b82c4', '#f2edf9', 'ph-sparkles', '5', '类比推理', '语义、逻辑与经验常识关系，快速锁定最贴近的关系。', '关系|速度', '15'),
('definition', 'judgment', '判断推理', '判断', '逻辑、类比、定义与图形推理', '#9b82c4', '#f2edf9', 'ph-sparkles', '5', '定义判断', '提取定义关键词，逐项比对主体、条件与结果。', '关键词|匹配', '16'),
('figure', 'judgment', '判断推理', '判断', '逻辑、类比、定义与图形推理', '#9b82c4', '#f2edf9', 'ph-sparkles', '5', '图形推理', '位置、样式、数量与空间重构，按图形特征归档。', '图形|规律', '17'),
('comprehensive', 'data', '资料分析', '资料', '材料阅读、增长、比重、平均数与倍数', '#5e999f', '#eaf5f5', 'ph-chart', '6', '综合', '材料定位、综合判断与查找比较，先读题干再回材料。', '材料|综合', '18'),
('growth', 'data', '资料分析', '资料', '材料阅读、增长、比重、平均数与倍数', '#5e999f', '#eaf5f5', 'ph-chart', '6', '增长', '增长率、增长量与基期现期，核心公式集中查阅。', '核心|公式', '19'),
('proportion', 'data', '资料分析', '资料', '材料阅读、增长、比重、平均数与倍数', '#5e999f', '#eaf5f5', 'ph-chart', '6', '比重', '现期比重、基期比重与两期比较，抓住部分与整体。', '高频|比较', '20'),
('average', 'data', '资料分析', '资料', '材料阅读、增长、比重、平均数与倍数', '#5e999f', '#eaf5f5', 'ph-chart', '6', '平均数', '平均数、平均增长量与两期平均数，梳理常考问法。', '公式|比较', '21'),
('multiple', 'data', '资料分析', '资料', '材料阅读、增长、比重、平均数与倍数', '#5e999f', '#eaf5f5', 'ph-chart', '6', '倍数', '现期倍数、基期倍数与多几倍，保留完整材料与解析。', '小专题|倍数', '22')
ON DUPLICATE KEY UPDATE
  `module_key`=VALUES(`module_key`),
  `module_name`=VALUES(`module_name`),
  `module_short`=VALUES(`module_short`),
  `module_description`=VALUES(`module_description`),
  `accent`=VALUES(`accent`),
  `tint`=VALUES(`tint`),
  `icon`=VALUES(`icon`),
  `module_sort`=VALUES(`module_sort`),
  `name`=VALUES(`name`),
  `description`=VALUES(`description`),
  `tags`=VALUES(`tags`),
  `sort`=VALUES(`sort`);
