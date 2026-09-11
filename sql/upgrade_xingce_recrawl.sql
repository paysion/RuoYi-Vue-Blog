-- ============================================================================
-- 滚动升级脚本：清空行测题库，供爬虫重新导入
-- 背景：GkzhentiSpider.mapModule 的子串匹配顺序有 bug —— 源站「资料分析」小节的
--       subtitle 是「六、资料分析。……进行分析、比较、计算和判断处理。」整段，
--       说明文字里的「判断」二字触发了靠前的判断/推理分支，导致 60 道资料分析题
--       被错标成 module='判断'、question_type='single'（全库 module='资料' 为 0 条）。
--       爬虫已改为「只取第一个『。』之前的小节名」再做匹配。
--
-- 爬虫按 paper.source（源站卷 ID）幂等去重，库里已有这 3 卷会直接 skip，
-- 因此必须清空后再重爬，否则修复不会作用到已有数据。
--
-- 执行后请删除图片目录再触发重爬（爬虫会重新下载并覆盖）：
--   D:/ruoyi/uploadPath/blog_xingce/{1720413487647,1746428262335,1775360736151}
--   curl -X POST "http://localhost:8086/blog/workbench/xingce/spider/crawl?cls=行测&province=江西&years=3"
-- ============================================================================

use ruoyi;   -- 若数据库名不同，替换为实际库名

-- 1) 按依赖顺序清空 4 张爬虫产物表（paper_question 有指向卷/题的外键语义，先删）
DELETE FROM blog_xingce_paper_question;
DELETE FROM blog_xingce_question;
DELETE FROM blog_xingce_material;
DELETE FROM blog_xingce_paper;

-- 注意：blog_xingce_answer_record / blog_xingce_wrong_book 是用户作答数据，不要清。

-- 2) 校验清空结果（4 张表应全为 0）
SELECT 'paper_question' AS tbl, COUNT(*) AS cnt FROM blog_xingce_paper_question
UNION ALL SELECT 'question',   COUNT(*) FROM blog_xingce_question
UNION ALL SELECT 'material',   COUNT(*) FROM blog_xingce_material
UNION ALL SELECT 'paper',      COUNT(*) FROM blog_xingce_paper;

-- 3) 重爬完成后，用下面这条校验模块分布（期望 6 行，资料/material 为 60）
-- SELECT module, question_type, COUNT(*) c
--   FROM blog_xingce_question GROUP BY module, question_type ORDER BY MIN(id);
