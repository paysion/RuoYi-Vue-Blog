-- 博客文章补充摘要（只写 summary 列，绝不触碰 content）
-- 2026-09-23
-- 执行前提：无。可重复执行（UPDATE 天然幂等）。
-- 背景：blog_article 的 ids 3~14 共 12 行 summary 为空串，导致前台列表卡片全部显示「暂无摘要」。
-- 说明：每条 UPDATE 都同时用 id 和 title 做条件，万一 id 漂移只会 0 行受影响，不会写错文章。
--      摘要文本统一使用全角引号“ ”，不含 ASCII 单引号，因此无需转义。

START TRANSACTION;

-- id 3  新时代如何看待奉献精神？（随笔）
UPDATE blog_article
   SET summary = '从“社会价值观需与经济基础匹配”切入，指出只讲奉献、不谈回报会异化为道德绑架乃至 PUA，主张以制度保障让奉献者不被透支——有偿的奉献才是可持续的善良。'
 WHERE id = 3 AND title = '新时代如何看待奉献精神？';

-- id 4  资料分析导读（行测·资料分析）
UPDATE blog_article
   SET summary = '资料分析模块总览：题量与 80% 正确率目标、题型特点、“图→表→综合→文”的做题顺序，以及大神做题的三个共同点——极少动笔、善用秒杀技巧、看到题就能反应出考点。'
 WHERE id = 4 AND title = '资料分析导读';

-- id 5  前言（行测·资料分析；正文与 id 4 相同，摘要按标题区分）
UPDATE blog_article
   SET summary = '资料分析开篇定位：它是行测里最有希望拿满分、也最容易提分的模块；20 分钟与 35 分钟完成之间的时间差会直接决定总分高低，因此值得优先攻克。'
 WHERE id = 5 AND title = '前言';

-- id 6  基础概念（行测·资料分析）
UPDATE blog_article
   SET summary = '资料分析基础概念速查：五年计划时间节点、基期量与现期量、增长量与增长率、同比与环比、名义与实际增长率，以及人口、顺差逆差、GDP/GNP、三大产业等常考定义和公式。'
 WHERE id = 6 AND title = '基础概念';

-- id 7  常见题型（行测·资料分析）
UPDATE blog_article
   SET summary = '以“两期比重”为代表讲解高频题型：给出比重变化量的推导过程与速算结论，配一道国考例题，强调看到题目应当立刻反应出公式，而不是现场重新推导。'
 WHERE id = 7 AND title = '常见题型';

-- id 8  结构阅读法（行测·资料分析）
UPDATE blog_article
   SET summary = '结构阅读法：先粗读抓框架、再读题干提取关键信息、最后回材料定位数据；分别给出文字型（多段/孤段）与图表型材料的读法，并教如何预测题目在文中的位置以缩小查找范围。'
 WHERE id = 8 AND title = '结构阅读法';

-- id 9  速算技巧（行测·资料分析）
UPDATE blog_article
   SET summary = '速算技巧汇编：常用分数与百分比的转化表、重点讲解截位直除法（按选项差距决定截两位还是三位）、三位数减法的“21/12”分段法，以及加减乘除的拆分法。'
 WHERE id = 9 AND title = '速算技巧';

-- id 10  判断推理导读（行测·判断推理；正文是占位符，摘要按标题推断）
UPDATE blog_article
   SET summary = '判断推理模块的导读页，用于梳理该模块的整体框架与学习路径。（正文待补充）'
 WHERE id = 10 AND title = '判断推理导读';

-- id 11  申论写作技巧（申论·写作技巧；索引页）
UPDATE blog_article
   SET summary = '申论写作技巧索引页：汇总实用写作方法，目前收录老夫子的“要素忽悠法”，其余技巧陆续补充。'
 WHERE id = 11 AND title = '申论写作技巧';

-- id 12  要素忽悠法（申论·写作技巧）
UPDATE blog_article
   SET summary = '用“重要性＋成绩＋问题＋影响＋原因＋做法＋意义”七要素组织议论段，作者称之为“要素忽悠法”。文中给出钙片广告式的示例段，并以人民日报《人工智能，看趋势也看需求》逐句拆解它在开头与主体段中的用法。'
 WHERE id = 12 AND title = '要素忽悠法';

-- id 13  2020-2025国考（申论·往年真题）
UPDATE blog_article
   SET summary = '2024 年国家公考《申论》（副省级）真题：要求围绕“用积极的态度挖掘旧事物价值，让它们焕发生机”自拟题目作文，并附“旧物的故事”特展相关给定材料。'
 WHERE id = 13 AND title = '2020-2025国考';

-- id 14  README（申论·往年真题；正文是占位符，摘要按标题推断）
UPDATE blog_article
   SET summary = '申论真题库的说明页，用于存放申论历年真题。（正文待补充）'
 WHERE id = 14 AND title = 'README';

-- 提交前校验：下面这条必须返回 0 行，返回 0 行再 COMMIT
SELECT id, title, CHAR_LENGTH(summary) AS len
  FROM blog_article
 WHERE id BETWEEN 3 AND 14
   AND (summary IS NULL OR summary = '');

COMMIT;

-- 提交后复查：ids 3~14 的 len 应全部大于 0，且都远小于 500
SELECT id, title, CHAR_LENGTH(summary) AS len
  FROM blog_article
 WHERE id BETWEEN 3 AND 14
 ORDER BY id;
