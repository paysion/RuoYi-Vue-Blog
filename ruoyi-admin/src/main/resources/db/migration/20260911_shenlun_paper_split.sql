-- 申论真题整卷清洗：新增「给定材料」「作答要求」切分字段（爬虫入库时服务端清洗填充，content_html 原文保留）
-- 2026-09-11

ALTER TABLE blog_shenlun_paper
  ADD COLUMN material_html mediumtext NULL AFTER content_html,
  ADD COLUMN question_html mediumtext NULL AFTER material_html;
