package com.ruoyi.study.xingce.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 行测素材卡对象 blog_xingce_material_card
 *
 * 工作台私人速记数据。文字卡用 content 保存 Markdown；
 * 表格卡用 contentJson 保存 {"columns":[],"rows":[[]]}，支持任意行列，
 * 不使用固定列宽的 DTO，避免把速记表限制成两列对照。
 *
 * @author ruoyi
 * @date 2026-12-08
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class XingceMaterialCard extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 素材卡ID */
    private Long id;

    /** 标题 */
    private String title;

    /** 一句话说明 */
    private String summary;

    /** 卡片类型：text 文字卡 / table 表格卡 */
    private String cardType;

    /** 文字卡正文（Markdown，可含 LaTeX） */
    private String content;

    /** 表格卡内容（JSON：columns + rows） */
    private String contentJson;

    /** 行测模块ID（blog_xingce_module.id） */
    private Long moduleId;

    /** 模块名称（列表联表返回，不入库） */
    private String moduleName;

    /** 标签（逗号分隔） */
    private String tags;

    /** 来源 */
    private String source;

    /** 用户ID（工作台私人数据隔离） */
    private Long userId;

    /** 累计复习次数 */
    private Integer reviewCount;

    /** 最近复习时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastReviewTime;
}
