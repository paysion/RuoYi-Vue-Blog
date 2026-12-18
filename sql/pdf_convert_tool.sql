-- PDF 转 Word 工具（WPS 开放平台）迁移脚本
-- 可重复执行；执行后请让在线用户重新登录以刷新菜单和权限。

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `tool_pdf_convert_task`
(
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '任务ID',
    `user_id`       BIGINT       NOT NULL COMMENT '提交用户ID',
    `create_by`     VARCHAR(64)  DEFAULT '' COMMENT '提交用户名',
    `original_name` VARCHAR(255) NOT NULL COMMENT '原始 PDF 文件名',
    `source_path`   VARCHAR(512) DEFAULT NULL COMMENT '源文件对象键',
    `source_token`  CHAR(32)     NOT NULL COMMENT '公开下载令牌',
    `source_size`   BIGINT       DEFAULT 0 COMMENT '源文件字节数',
    `wps_task_id`   VARCHAR(128) DEFAULT NULL COMMENT 'WPS 任务ID',
    `target_format` VARCHAR(16)  NOT NULL DEFAULT 'docx' COMMENT '目标格式',
    `status`        VARCHAR(32)  NOT NULL COMMENT '任务状态',
    `progress`      SMALLINT     NOT NULL DEFAULT 0 COMMENT '转换进度',
    `wps_status`    TINYINT      DEFAULT NULL COMMENT 'WPS 原始状态',
    `page_begin`    INT          DEFAULT NULL COMMENT '起始页',
    `page_end`      INT          DEFAULT NULL COMMENT '结束页',
    `text_unify`    TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '是否统一文本格式',
    `result_path`   VARCHAR(512) DEFAULT NULL COMMENT 'Word 文件对象键',
    `result_name`   VARCHAR(255) DEFAULT NULL COMMENT '下载文件名',
    `result_size`   BIGINT       DEFAULT NULL COMMENT 'Word 文件字节数',
    `error_msg`     VARCHAR(500) DEFAULT NULL COMMENT '错误信息',
    `expire_time`   DATETIME     NOT NULL COMMENT 'WPS 任务过期时间',
    `submitted_time` DATETIME    DEFAULT NULL COMMENT 'WPS 提交时间',
    `finish_time`   DATETIME     DEFAULT NULL COMMENT '完成时间',
    `create_time`   DATETIME     NOT NULL COMMENT '创建时间',
    `update_time`   DATETIME     NOT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_pdf_convert_source_token` (`source_token`),
    KEY `idx_pdf_convert_user_status` (`user_id`, `status`, `create_time`),
    KEY `idx_pdf_convert_active` (`status`, `update_time`),
    KEY `idx_pdf_convert_wps_task` (`wps_task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='PDF 转 Word 任务';

START TRANSACTION;

INSERT IGNORE INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
 is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES
(2130, 'PDF 转 Word', 3, 4, 'pdf', 'tool/pdf/index', '', '', 1, 0, 'C', '0', '0',
 'tool:pdf:list', 'documentation', 'admin', NOW(), '使用 WPS 开放平台将 PDF 转换为 Word'),
(2131, 'PDF 转换', 2130, 1, '', NULL, '', '', 1, 0, 'F', '0', '0',
 'tool:pdf:convert', '#', 'admin', NOW(), '提交 PDF 转 Word 任务'),
(2132, 'PDF 任务查询', 2130, 2, '', NULL, '', '', 1, 0, 'F', '0', '0',
 'tool:pdf:query', '#', 'admin', NOW(), '查询 PDF 转换任务'),
(2133, 'PDF 结果下载', 2130, 3, '', NULL, '', '', 1, 0, 'F', '0', '0',
 'tool:pdf:download', '#', 'admin', NOW(), '下载 PDF 转换结果'),
(2134, 'PDF 任务删除', 2130, 4, '', NULL, '', '', 1, 0, 'F', '0', '0',
 'tool:pdf:remove', '#', 'admin', NOW(), '删除 PDF 转换记录');

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
INNER JOIN sys_menu m ON m.menu_id BETWEEN 2130 AND 2134
WHERE r.role_key = 'admin'
  AND r.del_flag = '0';

COMMIT;
