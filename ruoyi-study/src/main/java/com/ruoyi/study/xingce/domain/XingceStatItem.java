package com.ruoyi.study.xingce.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 行测学习统计的聚合行（不落库）
 *
 * 一份结构服务两种聚合，按查询填不同字段：
 *   按天聚合：statDate + total + correct
 *   按模块聚合：moduleId + moduleName + total + correct
 *
 * @author ruoyi
 * @date 2026-09-24
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class XingceStatItem extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 统计日期（yyyy-MM-dd，按天聚合时） */
    private String statDate;

    /** 模块ID（按模块聚合时） */
    private Long moduleId;

    /** 模块名称（按模块聚合时） */
    private String moduleName;

    /** 做题数 */
    private Integer total;

    /** 正确数 */
    private Integer correct;
}
