-- 行测真题卷新增地区字段（前台按地区筛选；爬虫入库回填）
-- 2026-09-14

ALTER TABLE blog_xingce_paper
  ADD COLUMN province varchar(32) NULL COMMENT '地区（国考/江西）' AFTER duration;