package com.ruoyi.study.xingce.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 行测卷-题关联对象 blog_xingce_paper_question
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class XingcePaperQuestion extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 关联ID */
    private Long id;

    /** 卷ID */
    private Long paperId;

    /** 题目ID */
    private Long questionId;

    /** 卷内题号（全卷连续） */
    private Integer seq;
}