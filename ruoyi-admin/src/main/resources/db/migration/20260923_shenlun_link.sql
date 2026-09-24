-- 申论写作与素材卡：补 paper_id / question_no / user_id / 复习字段
-- 2026-09-23
-- 执行前提：无（均为加列，且新列可空/有默认值）
--
-- 背景：两张表原本是「公共内容表」，没有 paper_id / user_id。
--   1) 缺 paper_id / question_no ⇒ 无法回答「这篇稿是写哪套卷的哪道题」，真题精读 → 写作的链路断掉
--   2) 缺 user_id             ⇒ 工作台是私人空间，公共表多人用会串数据
--   3) 素材卡缺 review_count / last_review_time ⇒ 进不了「今日」页做抽卡复习

-- ----------------------------------------------------------------------------
-- 1) 申论文章：支持「某套卷的某道题」的作答稿，并做用户隔离
-- ----------------------------------------------------------------------------
ALTER TABLE blog_shenlun_article
  ADD COLUMN paper_id    bigint(20)  NULL COMMENT '关联申论真题卷ID（blog_shenlun_paper.id，自拟题时为空）' AFTER article_type,
  ADD COLUMN question_no varchar(16) NULL COMMENT '题号（如 3，对应作答要求第几题，自拟题时为空）'      AFTER paper_id,
  ADD COLUMN user_id     bigint(20)  NULL COMMENT '用户ID（NULL=存量公共数据）'                        AFTER question_no,
  ADD KEY idx_user (user_id),
  ADD KEY idx_paper (paper_id, question_no);

-- article_type 扩一个取值：复盘笔记复用同一张表（复盘笔记本身就是一篇「文章」，不必新建表）
ALTER TABLE blog_shenlun_article
  MODIFY COLUMN article_type varchar(16) DEFAULT 'practice'
  COMMENT '类型（fanwen范文 practice练习 review复盘笔记）';

-- ----------------------------------------------------------------------------
-- 2) 申论素材：用户隔离 + 溯源 + 复习调度（与 feynman_card 字段对齐，便于一起进「今日」）
-- ----------------------------------------------------------------------------
ALTER TABLE blog_shenlun_material
  ADD COLUMN user_id          bigint(20) NULL COMMENT '用户ID（NULL=存量公共数据）'  AFTER source,
  ADD COLUMN paper_id         bigint(20) NULL COMMENT '来源申论卷ID（从精读沉淀时带上）' AFTER user_id,
  ADD COLUMN review_count     int(11)    NOT NULL DEFAULT 0 COMMENT '累计复习次数'      AFTER paper_id,
  ADD COLUMN last_review_time datetime   NULL COMMENT '最近复习时间'                  AFTER review_count,
  ADD KEY idx_user (user_id),
  ADD KEY idx_paper (paper_id);

-- 校验：两表新列应存在且可空（paper_id / question_no / user_id / review_count / last_review_time）
-- SHOW COLUMNS FROM blog_shenlun_article;
-- SHOW COLUMNS FROM blog_shenlun_material;
