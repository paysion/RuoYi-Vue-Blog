-- Markdown 卡片语法使用指南
-- 2026-12-04
-- 可重复执行：文章、标签和关联关系均按唯一标识补录。

INSERT INTO blog_tag (name, code, article_count, sort, status, create_time)
SELECT 'Markdown', 'markdown', 0, 5, '0', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT code FROM blog_tag WHERE code = 'markdown') t);

INSERT INTO blog_tag (name, code, article_count, sort, status, create_time)
SELECT '使用指南', 'guide', 0, 6, '0', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT code FROM blog_tag WHERE code = 'guide') t);

SET @callout_article_title = '卡片语法使用指南';
SET @callout_article_summary = '介绍博客中的 question、answer、tip、warning、note、example 六种 Markdown 卡片，以及标题、折叠答案和正文混排的写法。';
SET @callout_article_content = '# 卡片语法使用指南

卡片用于把题目、答案、提示和注意事项从普通正文中单独强调出来。当前支持 `question`、`answer`、`tip`、`warning`、`note`、`example` 六种类型，卡片内部仍然可以正常使用标题、列表、链接、图片、代码和 LaTeX 公式。

## 基本语法

卡片以 `::: 类型` 开始，以单独一行的 `:::` 结束：

    ::: tip
    这里是提示内容。
    :::

起始标记和结束标记都必须单独占一行。结束标记前面最多允许三个空格，卡片正文则按普通 Markdown 解析。

## 自定义标题

类型后面可以直接写标题：

    ::: tip 记忆技巧
    先判断增长量，再选择速算方法。
    :::

实际效果：

::: tip 记忆技巧
先判断增长量，再选择速算方法。
:::

## 六种卡片类型

### 题目 question

适合放题干、材料和选项，使用橙色强调：

::: question 2024 年资料分析示例
某地区 2023 年粮食产量为 1200 万吨，比上年增长 8%。求 2022 年粮食产量。

A. 1000 万吨  
B. 1080 万吨  
C. 1111 万吨  
D. 1296 万吨
:::

### 答案与解析 answer

答案卡片默认折叠，点击标题即可展开。适合先做题、再核对答案的阅读场景：

::: answer 查看答案与解析
答案：C

设 2022 年产量为 $x$，则：

$$x(1+8\\%)=1200$$

$$x=\\frac{1200}{1.08}\\approx1111$$

因此选择 C。
:::

### 提示 tip

用于补充方法、经验和容易忽略的技巧：

::: tip
资料分析中看到“比上年增长”，通常应先判断题目求的是基期、现期还是增长量，再决定使用哪个公式。
:::

### 注意 warning

用于强调易错点、限制条件或操作风险：

::: warning
增长率、比重和平均数都可能出现百分数。列式前先确认单位，避免把百分点和百分比混用。
:::

### 说明 note

用于补充背景、定义或与主线相关但不必抢占注意力的信息：

::: note
同名用户和同名标签不是唯一标识。数据表和接口实际使用 `id` 关联。
:::

### 示例 example

用于展示例题、案例或一段可以直接模仿的写法：

::: example 截位直除
计算 $\\frac{4382}{1.17}$ 时，可以先把分母截位为 117，再根据选项差距决定保留两位还是三位有效数字。
:::

## 正文混排

卡片内部可以继续使用 Markdown：

::: question 综合示例
### 已知条件

- 现期量：1200
- 增长率：8%

### 计算

$$基期量=\\frac{现期量}{1+增长率}$$

> 公式中的增长率需要写成小数或百分数，但分子分母的单位必须一致。
:::

## 使用建议

- 题目和答案分开写，答案使用 `answer` 卡片，阅读时更利于主动思考。
- 提示使用 `tip`，易错点使用 `warning`，背景信息使用 `note`。
- 一篇文章里的卡片不宜过多，优先突出真正需要停顿和区分的内容。
- 当前版本不支持卡片嵌套，请把每个卡片作为独立的正文块使用。

::: note 编辑器入口
文章编辑器的工具栏中有“插入卡片”按钮。选择类型后会插入对应语法和占位内容，直接替换占位文字即可。
:::';

INSERT INTO blog_article (
  title, summary, content, cover, category_id,
  view_count, like_count, comment_count, user_id, status,
  create_time, update_time
)
SELECT
  @callout_article_title,
  @callout_article_summary,
  @callout_article_content,
  NULL,
  (SELECT id FROM blog_category WHERE code = 'tech' LIMIT 1),
  0, 0, 0, 3, '0',
  NOW(), NOW()
FROM DUAL
 WHERE NOT EXISTS (
   SELECT 1
     FROM (SELECT id FROM blog_article
            WHERE title = @callout_article_title AND user_id = 3) t
 );

UPDATE blog_article
   SET summary = @callout_article_summary,
       content = @callout_article_content,
       category_id = (SELECT id FROM blog_category WHERE code = 'tech' LIMIT 1),
       update_time = NOW()
 WHERE title = @callout_article_title
   AND user_id = 3;

INSERT INTO article_tag_relation (article_id, tag_id)
SELECT a.id, t.id
  FROM blog_article a
  JOIN blog_tag t ON t.code = 'markdown'
 WHERE a.title = '卡片语法使用指南'
   AND a.user_id = 3
   AND NOT EXISTS (
     SELECT 1
       FROM article_tag_relation atr
      WHERE atr.article_id = a.id AND atr.tag_id = t.id
   );

INSERT INTO article_tag_relation (article_id, tag_id)
SELECT a.id, t.id
  FROM blog_article a
  JOIN blog_tag t ON t.code = 'guide'
 WHERE a.title = '卡片语法使用指南'
   AND a.user_id = 3
   AND NOT EXISTS (
     SELECT 1
       FROM article_tag_relation atr
      WHERE atr.article_id = a.id AND atr.tag_id = t.id
   );
