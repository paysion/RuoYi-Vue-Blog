-- 行测做题记录：补 (user_id, create_time) 复合索引
-- 2026-09-23
-- 执行前提：无（加索引，不锁表结构语义）
--
-- 背景：现有 idx_user(user_id) 与 idx_create_time(create_time) 是两个独立索引，MySQL 每次查询只能用其一。
--   「今日」页的统计与「最近 N 天记录」都是 where user_id = ? and create_time >= ?，
--   走单列索引要先按 user_id 捞出全部历史再过滤时间，随做题量增长会退化为全表扫描。
--   复合索引 (user_id, create_time) 可同时覆盖这两个条件。

ALTER TABLE blog_xingce_answer_record
  ADD KEY idx_user_create (user_id, create_time);

-- 校验：应能看到 idx_user_create
-- SHOW INDEX FROM blog_xingce_answer_record;
