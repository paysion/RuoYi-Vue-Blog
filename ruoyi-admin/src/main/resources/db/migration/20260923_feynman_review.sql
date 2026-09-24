-- 费曼复习时间线表
-- 2026-09-23
-- 执行前提：先执行 20260923_feynman_tables.sql（本表引用 blog_xingce_feynman_card.id）
--
-- 为什么需要这张表：
--   blog_xingce_feynman_card 只有 my_explanation（首次）和 second_explanation（最近一次）两个固定槽位，
--   但它同时有 review_count / last_review_time / next_review_time —— 表示这张卡会被反复复习。
--   两者是矛盾的：第 3 次、第 5 次复习往哪里写？覆盖 second_explanation 的话，
--   就失去「我上次是怎么讲的、这次改进了什么」的对照价值，讲台从工具退化成两格表单。
--   所以每次复习追加一行，形成完整时间线。
--
-- 字段分工（不要混用）：
--   card.my_explanation     = 首次基线复述，写入后不可变，作为长期对照锚点
--   card.second_explanation = 最近一次复述，冗余存，供列表页/今日页展示，避免 join 本表
--   review.*                = 每一次复习的完整快照

CREATE TABLE blog_xingce_feynman_review (
  id               bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '复习记录ID',
  card_id          bigint(20)   NOT NULL                COMMENT '卡片ID（blog_xingce_feynman_card.id）',
  user_id          bigint(20)   NOT NULL                COMMENT '用户ID',
  explanation_html mediumtext   DEFAULT NULL            COMMENT '本次复述内容（HTML）',
  stuck_points     text         DEFAULT NULL            COMMENT '本次卡壳点',
  mastery_level    int(11)      DEFAULT 0               COMMENT '本次自评掌握度（0-5）',
  status           varchar(16)  DEFAULT ''              COMMENT '本次结束时的状态（draft/stuck/mastered/review）',
  review_time      datetime                             COMMENT '复习时间',
  PRIMARY KEY (id),
  KEY idx_card_time (card_id, review_time),
  KEY idx_user (user_id)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COMMENT='费曼卡片复习时间线表';

-- 校验：应返回空结果集
-- SELECT c.id, c.review_count, COUNT(r.id) AS reviews
--   FROM blog_xingce_feynman_card c
--   LEFT JOIN blog_xingce_feynman_review r ON r.card_id = c.id
--  GROUP BY c.id, c.review_count HAVING reviews <> c.review_count;
