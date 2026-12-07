-- 第二阶段：文件夹外观。
-- 图标使用 Element UI 图标类名，颜色统一保存为 #RRGGBB。

ALTER TABLE blog_article_folder
  ADD COLUMN icon VARCHAR(32) NOT NULL DEFAULT 'el-icon-folder' COMMENT '文件夹图标' AFTER sort_order,
  ADD COLUMN color VARCHAR(16) NOT NULL DEFAULT '#4a7c74' COMMENT '文件夹颜色' AFTER icon;
