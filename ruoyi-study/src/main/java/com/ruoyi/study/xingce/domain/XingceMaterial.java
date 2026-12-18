package com.ruoyi.study.xingce.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 行测资料分析材料对象 blog_xingce_material
 *
 * 一拖五：一道材料下挂多道资料分析题（question_type = material）。
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class XingceMaterial extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 材料ID */
    private Long id;

    /** 材料标题 */
    private String title;

    /** 材料正文（HTML，可含图表图片） */
    private String content;
}