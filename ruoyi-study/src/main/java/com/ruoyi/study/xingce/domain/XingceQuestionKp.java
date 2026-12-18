package com.ruoyi.study.xingce.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 行测题目-知识点关联对象 blog_xingce_question_kp
 *
 * 多对多。「这题考的是行程问题」属于客观事实而非个人观点，因此本表刻意不带 user_id，共享。
 * 一个知识点一个人只能有一张费曼卡（卡片表 uk_kp_user），所以一道题涉及多个知识点时，
 * 只有一个是「主卡」，其余写进本表但不建卡。
 *
 * @author ruoyi
 * @date 2026-09-23
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class XingceQuestionKp extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 关联ID */
    private Long id;

    /** 题目ID */
    private Long questionId;

    /** 知识点ID */
    private Long knowledgePointId;
}
