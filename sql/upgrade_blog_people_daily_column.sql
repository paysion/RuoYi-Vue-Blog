-- ============================================================================
-- 滚动升级脚本：blog_people_daily 新增 column（栏目）列
-- 背景：多源抓取管道（人民时评/半月谈）需要区分来源栏目，提供按栏目聚合能力。
-- `column` 为 MySQL 保留字，须用反引号包裹。
-- 幂等：先判断列是否存在，已存在则跳过。
-- ============================================================================

use ruoyi;   -- 若数据库名不同，替换为实际库名

-- 1) 新增栏目列（不存在才加）
SET @col_exists := (SELECT COUNT(*) FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'blog_people_daily'
                      AND COLUMN_NAME = 'column');
SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE blog_people_daily ADD COLUMN `column` varchar(50) NULL COMMENT ''栏目（评论/人民时评…）''',
               'SELECT ''column already exists''');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2) 历史数据回填：既有人民日报的文章归属「评论」栏目
UPDATE blog_people_daily SET `column` = '评论' WHERE `source` =  '人民日报' AND (`column` IS NULL OR `column` = '');

-- 3) 校验结果
SELECT source, `column`, COUNT(*) AS cnt FROM blog_people_daily GROUP BY source, `column`;