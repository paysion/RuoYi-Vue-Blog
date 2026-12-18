package com.ruoyi.study.xingce.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.ruoyi.common.core.domain.BaseEntity;

import java.util.Date;

/**
 * 行测错题本对象 blog_xingce_wrong_book
 *
 * 维护「当前是否在错题本 / 是否已掌握」状态。
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class XingceWrongBook extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 错题ID */
    private Long id;

    /** 题目ID */
    private Long questionId;

    /** 用户ID（本期作者本人） */
    private Long userId;

    /** 状态（0错题中 1已掌握） */
    private String status;

    /** 累计错误次数 */
    private Integer wrongCount;

    /** 最近错误时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastWrongTime;

    // ==================== 以下为联表查询时带出的信息，不落库 ====================

    /** 题干（联题目表） */
    private String stem;

    /** 选项 JSON 数组（联题目表） */
    private String options;

    /** 答案（联题目表） */
    private String answer;

    /** 解析（联题目表） */
    private String analysis;

    /** 模块ID（联题目表） */
    private Long moduleId;

    /** 模块名称（联模块字典表） */
    private String moduleName;

    /** 所属材料ID（资料分析题） */
    private Long materialId;

    /** 是否已就该题建过费曼卡（今日页用来区分「待讲清」与「在复习」） */
    private Boolean hasCard;

    /** 已建卡时的卡片ID */
    private Long cardId;
}