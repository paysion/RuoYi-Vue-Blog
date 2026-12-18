package com.ruoyi.study.xingce.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 行测做题记录对象 blog_xingce_answer_record（统计源，全部统计从本表聚合）
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class XingceAnswerRecord extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 记录ID */
    private Long id;

    /** 题目ID */
    private Long questionId;

    /** 用户ID（本期作者本人） */
    private Long userId;

    /** 用户作答（A/B/C/D） */
    private String userAnswer;

    /** 是否正确（0错 1对） */
    private String isCorrect;

    /** 作答模式（practice刷题 paper套卷 daily每日一练 wrong错题重练） */
    private String mode;

    /** 套卷ID（套卷模式时） */
    private Long paperId;

    // ==================== 以下为联表查询时带出的信息，不落库 ====================

    /** 模块ID（联题目表）。answer_record 本身不存模块，统计必须 join 题目表 */
    private Long moduleId;

    /** 模块名称（联模块字典表） */
    private String moduleName;
}