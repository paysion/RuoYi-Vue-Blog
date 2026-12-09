-- 行测工作台素材卡
-- 与 blog_xingce_material（资料分析题附属阅读材料）区分。
CREATE TABLE IF NOT EXISTS `blog_xingce_material_card` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '素材卡ID',
  `title` varchar(255) NOT NULL COMMENT '标题',
  `summary` varchar(500) DEFAULT '' COMMENT '一句话说明',
  `card_type` varchar(16) NOT NULL DEFAULT 'text' COMMENT '卡片类型（text文字卡 table表格卡）',
  `content` mediumtext COMMENT '文字卡正文（Markdown，可含 LaTeX）',
  `content_json` longtext COMMENT '表格卡JSON（columns + rows）',
  `module_id` int(10) unsigned DEFAULT NULL COMMENT '行测模块ID（blog_xingce_module.id）',
  `tags` varchar(255) DEFAULT '' COMMENT '标签（逗号分隔）',
  `source` varchar(255) DEFAULT '' COMMENT '来源',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `review_count` int(11) NOT NULL DEFAULT '0' COMMENT '累计复习次数',
  `last_review_time` datetime DEFAULT NULL COMMENT '最近复习时间',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_module` (`module_id`),
  KEY `idx_user_update` (`user_id`,`update_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='行测工作台素材卡表';
