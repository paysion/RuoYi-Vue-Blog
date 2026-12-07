-- ============================================================================
-- AI 写作助手后台配置
-- 适用：已初始化过若依及博客模块的存量数据库
-- ============================================================================

use ruoyi;

CREATE TABLE IF NOT EXISTS blog_ai_config (
    id                             bigint(20)   NOT NULL COMMENT '配置ID（固定为1）',
    enabled                        char(1)      NOT NULL DEFAULT '0' COMMENT '启用状态（0启用 1停用）',
    api_key                        varchar(500) NOT NULL DEFAULT '' COMMENT 'DeepSeek API Key',
    base_url                       varchar(500) NOT NULL DEFAULT 'https://api.deepseek.com' COMMENT 'API基础地址',
    model                          varchar(100) NOT NULL DEFAULT 'deepseek-chat' COMMENT '模型名称',
    connect_timeout                int(11)      NOT NULL DEFAULT 10000 COMMENT '连接超时（毫秒）',
    read_timeout                   int(11)      NOT NULL DEFAULT 60000 COMMENT '请求超时（毫秒）',
    max_context_chars              int(11)      NOT NULL DEFAULT 30000 COMMENT '最大上下文字符数',
    max_history_messages           int(11)      NOT NULL DEFAULT 6 COMMENT '最大历史消息数',
    summary_max_tokens             int(11)      NOT NULL DEFAULT 1000 COMMENT '摘要最大token数',
    chat_max_tokens                int(11)      NOT NULL DEFAULT 4096 COMMENT '问答最大token数',
    summary_requests_per_minute    int(11)      NOT NULL DEFAULT 60 COMMENT '摘要每分钟请求上限',
    chat_requests_per_minute       int(11)      NOT NULL DEFAULT 60 COMMENT '问答每分钟请求上限',
    create_by                      varchar(64)  DEFAULT '' COMMENT '创建者',
    create_time                    datetime     DEFAULT NULL COMMENT '创建时间',
    update_by                      varchar(64)  DEFAULT '' COMMENT '更新者',
    update_time                    datetime     DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI写作助手配置';

INSERT IGNORE INTO blog_ai_config (
    id, enabled, api_key, base_url, model,
    connect_timeout, read_timeout, max_context_chars, max_history_messages,
    summary_max_tokens, chat_max_tokens, summary_requests_per_minute, chat_requests_per_minute,
    create_by, create_time
) VALUES (
    1, '0', '', 'https://api.deepseek.com', 'deepseek-chat',
    10000, 60000, 30000, 6,
    1000, 4096, 60, 60,
    'admin', sysdate()
);

-- 推理模型会先消耗 reasoning token。旧默认值可能在生成最终回答前耗尽额度。
UPDATE blog_ai_config SET summary_max_tokens = 1000 WHERE id = 1 AND summary_max_tokens = 400;
UPDATE blog_ai_config SET chat_max_tokens = 4096 WHERE id = 1 AND chat_max_tokens = 1400;
UPDATE blog_ai_config SET summary_requests_per_minute = 60 WHERE id = 1 AND summary_requests_per_minute = 5;
UPDATE blog_ai_config SET chat_requests_per_minute = 60 WHERE id = 1 AND chat_requests_per_minute = 10;

-- 博客管理目录下新增“AI 助手设置”菜单及按钮权限
INSERT IGNORE INTO sys_menu (
    menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
    is_frame, is_cache, menu_type, visible, status, perms, icon,
    create_by, create_time, update_by, update_time, remark
) VALUES
    (2046, 'AI 助手设置', 2000, 11, 'ai-config', 'blog_ai/config/index', '', '',
     1, 0, 'C', '0', '0', 'blog_ai:config:query', 'form',
     'admin', sysdate(), '', NULL, '管理 DeepSeek API Key 与写作助手参数'),
    (2047, 'AI助手配置查询', 2046, 1, '', '', '', '',
     1, 0, 'F', '0', '0', 'blog_ai:config:query', '#',
     'admin', sysdate(), '', NULL, ''),
    (2048, 'AI助手配置修改', 2046, 2, '', '', '', '',
     1, 0, 'F', '0', '0', 'blog_ai:config:edit', '#',
     'admin', sysdate(), '', NULL, '');

INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
    (1, 2046),
    (1, 2047),
    (1, 2048),
    (3, 2046),
    (3, 2047),
    (3, 2048);

SELECT id, enabled, api_key, base_url, model FROM blog_ai_config WHERE id = 1;
SELECT menu_id, menu_name, parent_id, path, component, perms
FROM sys_menu
WHERE menu_id BETWEEN 2046 AND 2048
ORDER BY menu_id;
