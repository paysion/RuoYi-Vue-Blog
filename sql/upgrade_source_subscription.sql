-- ============================================================================
-- 滚动升级脚本：新增「订阅源管理」表 + 管理端菜单
-- 背景：多源时评抓取（人民时评/半月谈…）支持运行期订阅/退订。
--       来源本体仍由 Provider 代码定义，本表只存订阅元数据（启停/展示名/备注/排序），
--       随代码 Provider 集合自动同步（缺省启用，即加即生效）。
-- id 空档（2020+）为博客模块已占用区外的空闲号。
-- ============================================================================

use ruoyi;   -- 若数据库名不同，替换为实际库名

-- 1) 订阅源表（幂等：已存在则跳过）
CREATE TABLE IF NOT EXISTS blog_source_subscription (
    id           bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '订阅源ID',
    source_key   varchar(100) NOT NULL COMMENT '来源唯一键（对应 Provider.sourceKey()，稳定不可变）',
    source_name  varchar(100) DEFAULT NULL COMMENT '来源展示名（对应 Provider.sourceName()）',
    status       char(1)      DEFAULT '0'            COMMENT '状态（0正常/启用 1停用）',
    sort         int(11)      DEFAULT 0              COMMENT '显示顺序',
    remark       varchar(500) DEFAULT NULL COMMENT '备注（如停用原因）',
    create_by    varchar(64)  DEFAULT '' COMMENT '创建者',
    create_time  datetime     DEFAULT NULL COMMENT '创建时间',
    update_by    varchar(64)  DEFAULT '' COMMENT '更新者',
    update_time  datetime     DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_source_key (source_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订阅源管理（多源抓取启停元数据）';

-- 2) 管理端菜单：C 菜单 + F 按钮（挂 2000 博客管理 目录下）
INSERT INTO sys_menu
    (menu_id, menu_name, parent_id, order_num, path, component, query, route_name,
     is_frame, is_cache, menu_type, visible, status, perms, icon,
     create_by, create_time, update_by, update_time, remark)
VALUES
    ('2020', '订阅源管理', '2000', '10', 'blog_people_daily/source',
     'blog_people_daily/source/index', '', '',
     1, 0, 'C', '0', '0', 'blog_people_daily:source:list', 'list',
     'admin', sysdate(), '', NULL, '订阅源管理菜单'),
    ('2021', '订阅源查询', '2020', '1', '', '', '', '',
     1, 0, 'F', '0', '0', 'blog_people_daily:source:query', '#',
     'admin', sysdate(), '', NULL, ''),
    ('2022', '订阅源编辑', '2020', '2', '', '', '', '',
     1, 0, 'F', '0', '0', 'blog_people_daily:source:edit', '#',
     'admin', sysdate(), '', NULL, '');

-- 3) 校验结果
SELECT menu_id, menu_name, parent_id, menu_type, perms FROM sys_menu WHERE menu_id BETWEEN 2020 AND 2022;