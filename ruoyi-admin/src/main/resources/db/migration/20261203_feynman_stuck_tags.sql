-- 将卡壳标签与自由补充说明拆开，避免标签文本混入学习记录正文。
ALTER TABLE blog_xingce_feynman_card
  ADD COLUMN stuck_tags varchar(512) DEFAULT NULL COMMENT '结构化卡壳标签（JSON数组）' AFTER stuck_points;

ALTER TABLE blog_xingce_feynman_review
  ADD COLUMN stuck_tags varchar(512) DEFAULT NULL COMMENT '本次结构化卡壳标签（JSON数组）' AFTER stuck_points;
