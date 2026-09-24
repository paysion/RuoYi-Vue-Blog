-- 新增后台「草稿箱」菜单：与「文章管理」并列，由独立的 path('draft') 区分路由
-- 2026-09-23
-- 执行前提：无；可重复执行（按 menu_id 幂等）。
-- ⚠️ 执行后必须**退出重新登录**（前端路由是登录时一次性拉取的，硬刷新不生效）侧边栏才会出现该菜单。
-- 说明：
--   1) path 必须独立为 'draft'，不能复用 'article' —— RuoYi 路由名由 capitalize(path) 生成，
--      两个菜单同 path 会产生同名路由（vue-router 警告），且侧边栏两项会同时高亮、tagsView 也会撞。
--   2) component 必须指向 **blog_article/article/draft**（薄包装，往里传 status="1"），
--      不能指向 blog_article/article/index —— 那会渲染不带 props 的列表组件，
--      status 落到默认值 '0'，于是草稿箱里显示的是**已发布**文章。

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2003, '草稿箱', 2000, 3, 'draft', 'blog_article/article/draft', NULL, '',
       1, 0, 'C', '0', '0', '', 'documentation', 'admin', NOW()
  FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2003) t);

-- order_num=3 会让草稿箱排在「评论管理(2)」之后。若想紧贴「文章管理」，需把评论管理及其后的
-- order_num 依次 +1，那会改动既有行，本次不做 —— 你去 系统管理 → 菜单管理 里拖一下顺序即可。

-- 可选：让 author(role_id=3) 也看到草稿箱。admin(user_id=1) 走 isAdmin 分支本就全见，无需授权。
-- INSERT INTO sys_role_menu (role_id, menu_id)
-- SELECT 3, 2003 FROM DUAL
--  WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM sys_role_menu WHERE role_id = 3 AND menu_id = 2003) t);

-- 校验：component 必须等于 'blog_article/article/draft'（若为 .../index 则草稿箱会显示已发布文章）
SELECT menu_id, menu_name, parent_id, order_num, path, component, menu_type, visible,
       CASE WHEN component = 'blog_article/article/draft' THEN 'OK' ELSE '错误：应为 blog_article/article/draft' END AS check_result
  FROM sys_menu WHERE menu_id = 2003;
