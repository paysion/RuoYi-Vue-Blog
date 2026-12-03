-- 博客前后台角色权限收口
-- 2026-12-03
-- 可重复执行。执行后需让 author/editor 重新登录，权限列表才会刷新。
--
-- 权限模型：
--   admin : 系统管理员，拥有全部权限
--   editor: 公共内容编辑，可维护文章、分类、标签及公共题库/试卷/知识点
--   author: 只能维护自己的文章，只读取分类和标签
--   common: 普通用户，无后台菜单

-- ==================== 文章按钮权限 ====================
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2023, '文章查询', 2001, 1, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_article:article:query', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2023) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2024, '文章新增', 2001, 2, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_article:article:add', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2024) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2025, '文章修改', 2001, 3, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_article:article:edit', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2025) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2026, '文章删除', 2001, 4, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_article:article:remove', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2026) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2027, '文章导出', 2001, 5, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_article:article:export', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2027) t);

-- ==================== 分类按钮权限 ====================
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2028, '分类查询', 2009, 1, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_article:category:list', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2028) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2029, '分类详情', 2009, 2, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_article:category:query', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2029) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2030, '分类新增', 2009, 3, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_article:category:add', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2030) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2031, '分类修改', 2009, 4, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_article:category:edit', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2031) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2032, '分类删除', 2009, 5, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_article:category:remove', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2032) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2033, '分类导出', 2009, 6, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_article:category:export', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2033) t);

-- ==================== 标签按钮权限 ====================
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2034, '标签查询', 2008, 1, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_article:tag:list', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2034) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2035, '标签详情', 2008, 2, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_article:tag:query', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2035) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2036, '标签新增', 2008, 3, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_article:tag:add', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2036) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2037, '标签修改', 2008, 4, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_article:tag:edit', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2037) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2038, '标签删除', 2008, 5, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_article:tag:remove', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2038) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2039, '标签导出', 2008, 6, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_article:tag:export', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2039) t);

-- ==================== 评论按钮权限（仅 editor/admin） ====================
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2040, '评论查询', 2002, 1, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_comment:comment:list', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2040) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2041, '评论详情', 2002, 2, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_comment:comment:query', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2041) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2042, '评论新增', 2002, 3, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_comment:comment:add', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2042) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2043, '评论修改', 2002, 4, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_comment:comment:edit', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2043) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2044, '评论删除', 2002, 5, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_comment:comment:remove', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2044) t);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
                      is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 2045, '评论导出', 2002, 6, '', NULL, NULL, '', 1, 0, 'F', '0', '0',
       'blog_comment:comment:export', '#', 'admin', NOW() FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2045) t);

-- ==================== 角色授权 ====================
-- author: 自己的文章可新增/查询/编辑/删除/导出；分类和标签只读。
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
  FROM sys_role r
  JOIN sys_menu m ON m.menu_id IN (2003, 2023, 2024, 2025, 2026, 2027, 2028, 2029, 2034, 2035)
  LEFT JOIN sys_role_menu rm ON rm.role_id = r.role_id AND rm.menu_id = m.menu_id
 WHERE r.role_key = 'author'
   AND rm.role_id IS NULL;

-- editor: 公共内容管理，文章/分类/标签/评论的全部权限。
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
  FROM sys_role r
  JOIN sys_menu m ON m.menu_id BETWEEN 2023 AND 2039
  LEFT JOIN sys_role_menu rm ON rm.role_id = r.role_id AND rm.menu_id = m.menu_id
 WHERE r.role_key = 'editor'
   AND rm.role_id IS NULL;

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
  FROM sys_role r
  JOIN sys_menu m ON m.menu_id BETWEEN 2040 AND 2045
  LEFT JOIN sys_role_menu rm ON rm.role_id = r.role_id AND rm.menu_id = m.menu_id
 WHERE r.role_key = 'editor'
   AND rm.role_id IS NULL;

-- 评论管理是全站数据，不属于作者的个人文章管理范围
DELETE rm
  FROM sys_role_menu rm
  JOIN sys_role r ON r.role_id = rm.role_id
 WHERE r.role_key = 'author'
   AND rm.menu_id = 2002;

-- common 是普通前台用户，不进入后台，也不保留博客后台菜单
DELETE rm
  FROM sys_role_menu rm
  JOIN sys_role r ON r.role_id = rm.role_id
 WHERE r.role_key = 'common'
   AND rm.menu_id BETWEEN 2000 AND 2045;

-- 校验：author 只应看到文章与分类/标签读取按钮，editor 应看到全部内容管理按钮。
SELECT r.role_key, m.menu_id, m.menu_name, m.perms
  FROM sys_role r
  JOIN sys_role_menu rm ON rm.role_id = r.role_id
  JOIN sys_menu m ON m.menu_id = rm.menu_id
 WHERE r.role_key IN ('author', 'editor')
   AND m.menu_id BETWEEN 2023 AND 2045
 ORDER BY r.role_key, m.menu_id;
