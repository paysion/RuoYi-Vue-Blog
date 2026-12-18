package com.ruoyi.study.xingce.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 行测题目对象 blog_xingce_question
 *
 * 单选与资料分析共用本表：单选 materialId 为 null；资料分析题挂 materialId（一拖五）。
 * moduleId：关联行测模块字典表（blog_xingce_module，常识/言语/数量/判断/资料/政治）；questionType：single 单选 / material 资料分析。
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class XingceQuestion extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 题目ID */
    private Long id;

    /** 模块ID（关联 blog_xingce_module） */
    private Long moduleId;

    /** 模块名称（联表回填，不入库） */
    private String moduleName;

    /** 题型（single单选 material资料分析） */
    private String questionType;

    /** 题干（HTML，可含图片/公式） */
    private String stem;

    /** 选项（JSON数组） */
    private String options;

    /** 答案（A/B/C/D） */
    private String answer;

    /** 解析（可选） */
    private String analysis;

    /** 所属材料ID（资料分析题，单选为空） */
    private Long materialId;

    /** 来源卷标题 */
    private String source;

    /** 卷内题号（来自关联表 seq，仅用于「往年真题阅卷」联表回填，不入库） */
    private Integer seq;

    /** 材料标题（资料分析题联表回填，不入库） */
    private String materialTitle;

    /** 材料正文（资料分析题联表回填，不入库，HTML） */
    private String materialContent;

    /** 题干关键词（查询用，不入库）。给「知识点大纲 → 题目挂载」的搜题框用：
     *  全库 8000+ 题，只按模块翻页没法挑题。 */
    private String keyword;
}