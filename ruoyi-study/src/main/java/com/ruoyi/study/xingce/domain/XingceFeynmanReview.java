package com.ruoyi.study.xingce.domain;

import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 费曼卡片复习记录对象 blog_xingce_feynman_review
 *
 * 每复习一次追加一行，形成完整时间线，用于回看「上次是怎么讲的、这次改进了什么」。
 * 卡片表上的 secondExplanation 只是最近一次的冗余快照，完整历史以本表为准。
 *
 * @author ruoyi
 * @date 2026-09-23
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class XingceFeynmanReview extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 复习记录ID */
    private Long id;

    /** 卡片ID（blog_xingce_feynman_card.id） */
    private Long cardId;

    /** 用户ID */
    private Long userId;

    /** 本次复述内容（HTML） */
    private String explanationHtml;

    /** 本次卡壳点补充说明 */
    private String stuckPoints;

    /** 本次结构化卡壳标签（JSON 数组字符串） */
    private String stuckTags;

    /** 本次自评掌握度（0-5） */
    private Integer masteryLevel;

    /** 本次结束时的状态（draft/stuck/mastered/review） */
    private String status;

    /** 复习时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date reviewTime;
}
