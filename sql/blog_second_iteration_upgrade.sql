-- 第二版迭代：模块权重评分、评论点赞关系、站内通知、套卷时限
-- 兼容 MySQL 5.7，脚本可重复执行。

CREATE TABLE IF NOT EXISTS `blog_comment_like` (
  `comment_id` bigint NOT NULL COMMENT '评论ID',
  `user_id` bigint NOT NULL COMMENT '点赞用户ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  PRIMARY KEY (`comment_id`, `user_id`),
  KEY `idx_blog_comment_like_user_time` (`user_id`, `create_time`),
  CONSTRAINT `fk_blog_comment_like_comment`
    FOREIGN KEY (`comment_id`) REFERENCES `blog_comment` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_blog_comment_like_user`
    FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论点赞关系';

CREATE TABLE IF NOT EXISTS `blog_user_notification` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '通知ID',
  `recipient_id` bigint NOT NULL COMMENT '接收用户ID',
  `actor_id` bigint NOT NULL COMMENT '触发用户ID',
  `type` varchar(32) NOT NULL COMMENT '通知类型',
  `source_type` varchar(32) NOT NULL COMMENT '来源类型',
  `source_id` varchar(64) DEFAULT NULL COMMENT '来源ID',
  `article_id` bigint DEFAULT NULL COMMENT '关联文章ID',
  `comment_id` varchar(32) DEFAULT NULL COMMENT '关联评论ID',
  `content` varchar(500) NOT NULL COMMENT '通知文案',
  `is_read` char(1) NOT NULL DEFAULT '0' COMMENT '0未读 1已读',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_blog_user_notification_recipient_read_time` (`recipient_id`, `is_read`, `create_time`),
  KEY `idx_blog_user_notification_article` (`article_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内消息通知';

SET @score_weight_exists := (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'blog_xingce_module'
    AND COLUMN_NAME = 'score_weight'
);
SET @score_weight_sql := IF(
  @score_weight_exists = 0,
  'ALTER TABLE `blog_xingce_module` ADD COLUMN `score_weight` int NOT NULL DEFAULT 10 COMMENT ''模块相对权重'' AFTER `sort`',
  'SELECT 1'
);
PREPARE score_weight_stmt FROM @score_weight_sql;
EXECUTE score_weight_stmt;
DEALLOCATE PREPARE score_weight_stmt;

-- 只在本次真正新增字段时初始化预设权重，避免重复执行覆盖后续人工调整。
SET @score_weight_added := (@score_weight_exists = 0);

UPDATE `blog_xingce_module`
SET `score_weight` = CASE `name`
  WHEN '常识' THEN 10
  WHEN '言语' THEN 25
  WHEN '数量' THEN 15
  WHEN '判断' THEN 25
  WHEN '资料' THEN 20
  WHEN '政治' THEN 5
  ELSE 10
END
WHERE @score_weight_added = 1;

-- 同一用户对同一来源的同类通知只保留一条，避免取消点赞后重新点赞反复刷通知。
DELETE duplicate_notification
FROM `blog_user_notification` duplicate_notification
INNER JOIN `blog_user_notification` kept_notification
  ON kept_notification.`recipient_id` = duplicate_notification.`recipient_id`
 AND kept_notification.`actor_id` = duplicate_notification.`actor_id`
 AND kept_notification.`type` = duplicate_notification.`type`
 AND kept_notification.`source_type` = duplicate_notification.`source_type`
 AND kept_notification.`source_id` <=> duplicate_notification.`source_id`
 AND kept_notification.`id` < duplicate_notification.`id`;

SET @notification_event_index_exists := (
  SELECT COUNT(*)
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'blog_user_notification'
    AND INDEX_NAME = 'uk_blog_user_notification_event'
);
SET @notification_event_index_sql := IF(
  @notification_event_index_exists = 0,
  'ALTER TABLE `blog_user_notification` ADD UNIQUE KEY `uk_blog_user_notification_event` (`recipient_id`, `actor_id`, `type`, `source_type`, `source_id`)',
  'SELECT 1'
);
PREPARE notification_event_index_stmt FROM @notification_event_index_sql;
EXECUTE notification_event_index_stmt;
DEALLOCATE PREPARE notification_event_index_stmt;

UPDATE `blog_xingce_paper`
SET `duration` = 120
WHERE `duration` IS NULL OR `duration` <= 0;

-- 以关系表为唯一真值，修正历史缓存点赞数。
UPDATE `blog_comment` c
SET c.`like_count` = (
  SELECT COUNT(1)
  FROM `blog_comment_like` cl
  WHERE cl.`comment_id` = c.`id`
);
