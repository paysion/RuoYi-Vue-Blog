-- 行测新增模块字典表，题目表 module 字符串改为 module_id 外键关联
-- 2026-09-15
-- 执行前提：爬虫未在运行；执行后需立即部署新后端+前端（旧代码写入 module 列会报错）

-- 1) 模块字典表
CREATE TABLE blog_xingce_module (
  id   int unsigned NOT NULL AUTO_INCREMENT COMMENT '模块ID',
  name varchar(32)  NOT NULL COMMENT '模块名称（常识/言语/数量/判断/资料/政治）',
  sort int          NOT NULL DEFAULT 0 COMMENT '排序号（工作台模块 chips 显示顺序）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='行测模块字典表';

-- 2) 种子数据（显式指定 id 1~6，保证回填与后续知识点树引用的确定性）
INSERT INTO blog_xingce_module (id, name, sort) VALUES
(1, '常识', 1),
(2, '言语', 2),
(3, '数量', 3),
(4, '判断', 4),
(5, '资料', 5),
(6, '政治', 6);

-- 3) 题目表加列（先可空，便于回填）
ALTER TABLE blog_xingce_question
  ADD COLUMN module_id int unsigned NULL COMMENT '模块ID（blog_xingce_module.id）' AFTER id;

-- 4) 按名称回填存量数据
UPDATE blog_xingce_question q
  JOIN blog_xingce_module m ON m.name = q.module
  SET q.module_id = m.id;

-- 5) 校验（结果必须为 0 再继续）：SELECT COUNT(*) FROM blog_xingce_question WHERE module_id IS NULL;

-- 6) 收紧为 NOT NULL，替换索引
ALTER TABLE blog_xingce_question
  MODIFY COLUMN module_id int unsigned NOT NULL COMMENT '模块ID（blog_xingce_module.id）',
  DROP INDEX idx_module,
  ADD INDEX idx_module_id (module_id);

-- 7) 加外键（模块表为固定字典，外键保证引用完整性）
ALTER TABLE blog_xingce_question
  ADD CONSTRAINT fk_xc_question_module
  FOREIGN KEY (module_id) REFERENCES blog_xingce_module (id);

-- 8) 删除旧字符串列（不保留双写）
ALTER TABLE blog_xingce_question DROP COLUMN module;
