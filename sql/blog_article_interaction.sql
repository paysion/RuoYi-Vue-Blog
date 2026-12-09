-- 文章点赞与收藏关系
-- 第一版互动功能依赖这两张表。脚本可重复执行。

CREATE TABLE IF NOT EXISTS `blog_article_like` (
  `article_id` bigint NOT NULL COMMENT '文章ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  PRIMARY KEY (`article_id`, `user_id`),
  KEY `idx_blog_article_like_user_time` (`user_id`, `create_time`),
  CONSTRAINT `fk_blog_article_like_article`
    FOREIGN KEY (`article_id`) REFERENCES `blog_article` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_blog_article_like_user`
    FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文章点赞关系';

CREATE TABLE IF NOT EXISTS `blog_article_favorite` (
  `article_id` bigint NOT NULL COMMENT '文章ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  PRIMARY KEY (`article_id`, `user_id`),
  KEY `idx_blog_article_favorite_user_time` (`user_id`, `create_time`),
  CONSTRAINT `fk_blog_article_favorite_article`
    FOREIGN KEY (`article_id`) REFERENCES `blog_article` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_blog_article_favorite_user`
    FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文章收藏关系';
