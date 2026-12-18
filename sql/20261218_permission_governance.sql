-- 权限治理迁移（幂等）
-- 目标：
-- 1. 为后端实际使用的权限标识补齐 sys_menu 数据；
-- 2. 作者角色移除 AI 配置权限，仅增加公共知识点维护权限；
-- 3. 编辑角色补齐订阅源、学习内容维护和文章全局管理权限；
-- 4. 业务权限仍只通过 permission 标识判断，不依赖角色名硬编码。
-- 注意：执行后建议让在线用户重新登录，或按下线流程清理 login_tokens:* 会话。

SET NAMES utf8mb4;
START TRANSACTION;

INSERT IGNORE INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
 is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES
(2100, '学习管理', 0, 8, 'study', NULL, '', '', 1, 0, 'M', '1', '0', '', '#', 'admin', NOW(), '学习工作台权限分组，不在后台侧栏显示'),
(2101, '行测试卷新增', 2100, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'study:xingce:paper:add', '#', 'admin', NOW(), '行测试卷新增权限'),
(2102, '行测试卷修改', 2100, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'study:xingce:paper:edit', '#', 'admin', NOW(), '行测试卷修改权限'),
(2103, '行测试卷删除', 2100, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'study:xingce:paper:remove', '#', 'admin', NOW(), '行测试卷删除权限'),
(2104, '行测材料新增', 2100, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'study:xingce:material:add', '#', 'admin', NOW(), '行测材料新增权限'),
(2105, '行测材料修改', 2100, 5, '', NULL, '', '', 1, 0, 'F', '0', '0', 'study:xingce:material:edit', '#', 'admin', NOW(), '行测材料修改权限'),
(2106, '行测材料删除', 2100, 6, '', NULL, '', '', 1, 0, 'F', '0', '0', 'study:xingce:material:remove', '#', 'admin', NOW(), '行测材料删除权限'),
(2107, '行测题目新增', 2100, 7, '', NULL, '', '', 1, 0, 'F', '0', '0', 'study:xingce:question:add', '#', 'admin', NOW(), '行测题目新增权限'),
(2108, '行测题目修改', 2100, 8, '', NULL, '', '', 1, 0, 'F', '0', '0', 'study:xingce:question:edit', '#', 'admin', NOW(), '行测题目修改权限'),
(2109, '行测题目删除', 2100, 9, '', NULL, '', '', 1, 0, 'F', '0', '0', 'study:xingce:question:remove', '#', 'admin', NOW(), '行测题目删除权限'),
(2110, '公共知识点维护', 2100, 10, '', NULL, '', '', 1, 0, 'F', '0', '0', 'study:xingce:knowledge:public:manage', '#', 'admin', NOW(), '维护公共知识点大纲'),
(2111, '行测内容爬取', 2100, 11, '', NULL, '', '', 1, 0, 'F', '0', '0', 'study:xingce:spider:crawl', '#', 'admin', NOW(), '触发行测内容爬取'),
(2112, '申论内容爬取', 2100, 12, '', NULL, '', '', 1, 0, 'F', '0', '0', 'study:shenlun:spider:crawl', '#', 'admin', NOW(), '触发申论内容爬取'),
(2113, '申论内容重清洗', 2100, 13, '', NULL, '', '', 1, 0, 'F', '0', '0', 'study:shenlun:spider:reclean', '#', 'admin', NOW(), '触发申论内容重清洗'),
(2114, '文章全局管理', 2001, 6, '', NULL, '', '', 1, 0, 'F', '0', '0', 'blog_article:article:manage:all', '#', 'admin', NOW(), '查看、编辑、删除和导出全部用户文章'),
(2115, '封禁邮件测试', 2000, 12, '', NULL, '', '', 1, 0, 'F', '0', '0', 'blog:mail:test', '#', 'admin', NOW(), '发送封禁通知测试邮件'),
(2116, 'API接口文档', 0, 7, 'api-doc', 'apiDoc/doc/index', '', '', 1, 0, 'C', '0', '0', 'apiDoc:doc:query', 'documentation', 'admin', NOW(), 'API接口文档菜单'),
(2117, 'API文档查询', 2116, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'apiDoc:doc:query', '#', 'admin', NOW(), '查询API接口文档'),
(2118, 'API文档新增', 2116, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'apiDoc:doc:add', '#', 'admin', NOW(), '新增API接口文档'),
(2119, 'API文档修改', 2116, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'apiDoc:doc:edit', '#', 'admin', NOW(), '修改API接口文档'),
(2120, 'API文档删除', 2116, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'apiDoc:doc:remove', '#', 'admin', NOW(), '删除API接口文档'),
(2121, 'API文档导出', 2116, 5, '', NULL, '', '', 1, 0, 'F', '0', '0', 'apiDoc:doc:export', '#', 'admin', NOW(), '导出API接口文档'),
(2122, '生成建表', 116, 7, '', NULL, '', '', 1, 0, 'F', '0', '0', 'tool:gen:createTable', '#', 'admin', NOW(), '通过代码生成模块创建数据库表');

-- AI 配置只应由明确授予配置权限的账号管理，不随作者/编辑基线角色下发。
DELETE rm
FROM sys_role_menu rm
INNER JOIN sys_role r ON r.role_id = rm.role_id
WHERE r.role_key IN ('author', 'editor')
  AND rm.menu_id IN (2046, 2047, 2048);

-- 作者：保留文章创作能力，允许维护公共知识点大纲，但不授予文章全局管理。
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
INNER JOIN sys_menu m ON m.menu_id IN (2100, 2110)
WHERE r.role_key = 'author'
  AND r.del_flag = '0';

-- 编辑：补齐订阅源、学习内容维护、公共知识点及文章全局管理权限。
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
INNER JOIN sys_menu m ON m.menu_id IN (
    2020, 2021, 2022,
    2100, 2101, 2102, 2103, 2104, 2105, 2106, 2107, 2108, 2109, 2110, 2111, 2112, 2113,
    2114
)
WHERE r.role_key = 'editor'
  AND r.del_flag = '0';

COMMIT;
