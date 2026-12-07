-- 工作台作者私有文章文件夹。
-- 现有文章保持 folder_id = NULL，统一显示在“未归档”，不按公开分类自动映射。

CREATE TABLE IF NOT EXISTS blog_article_folder (
  id          BIGINT(20)   NOT NULL AUTO_INCREMENT COMMENT '文件夹ID',
  user_id     BIGINT(20)   NOT NULL COMMENT '作者用户ID',
  parent_id   BIGINT(20)   NOT NULL DEFAULT 0 COMMENT '父文件夹ID，0为根目录',
  ancestors   VARCHAR(500) NOT NULL DEFAULT '0' COMMENT '祖先路径',
  name        VARCHAR(50)  NOT NULL COMMENT '文件夹名称',
  sort_order  INT(11)      NOT NULL DEFAULT 0 COMMENT '排序',
  create_time DATETIME     DEFAULT NULL COMMENT '创建时间',
  update_time DATETIME     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_article_folder_user_parent_name (user_id, parent_id, name),
  KEY idx_article_folder_user_parent_sort (user_id, parent_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作台文章文件夹';

ALTER TABLE blog_article
  ADD COLUMN folder_id BIGINT(20) DEFAULT NULL COMMENT '私有文件夹ID，NULL为未归档' AFTER category_id,
  ADD KEY idx_blog_article_user_folder (user_id, folder_id, status, create_time);
