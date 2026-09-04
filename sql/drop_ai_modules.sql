-- ============================================================================
-- 迁移脚本：删除 AI 遗留功能（聊天 + 积分商城/充值 + 一键跑路）
-- 适用对象：已导入旧版 ry_blog_ai.sql 的存量库，删除 AI 相关表与菜单。
-- 由用户按需手动执行；执行前建议备份（ALTER/DDL 不可回滚）。
-- ============================================================================

use ruoyi;   -- 若数据库名不同，替换为实际库名

-- 1) 删除 AI 相关表（8 张：聊天 + 积分/充值）
DROP TABLE IF EXISTS ai_user_account,
    ai_points_product,
    ai_user_purchase,
    ai_recharge_order,
    ai_recharge_package,
    ai_personality,
    ai_chat_session,
    ai_chat_message;

-- 2) 删除 AI 相关管理端菜单（含其按钮）
--    按 perms 前缀 'ai_%' 删除，避免按裸 menu_id 区间误删：
--    菜单 2020/2021/2022 同时被「订阅源管理」(blog_people_daily:source:*) 复用，
--    perms 不匹配 ai_%，故不会被误删。
DELETE FROM sys_menu WHERE perms LIKE 'ai_%';

-- 3) 清理孤儿 role_menu 关联（引用了已删除菜单的记录）
DELETE FROM sys_role_menu
WHERE menu_id NOT IN (SELECT menu_id FROM sys_menu);