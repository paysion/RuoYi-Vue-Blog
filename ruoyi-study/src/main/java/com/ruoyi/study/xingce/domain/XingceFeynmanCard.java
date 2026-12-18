package com.ruoyi.study.xingce.domain;

import java.util.Date;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 费曼学习卡片对象 blog_xingce_feynman_card
 *
 * 一个知识点一人一卡（唯一键 uk_kp_user）。字段分工：
 *   myExplanation     首次基线复述，可通过显式编辑修正；历史复述仍保留在复习时间线
 *   secondExplanation 最近一次复述，冗余存，供列表与今日页展示，避免 join 复习表
 *   stuckPoints       卡壳点：哪里讲不顺、用了哪个术语糊弄自己、逻辑断在哪
 *   stuckTags         结构化卡壳标签（JSON 数组字符串）
 * 完整复习历史见 blog_xingce_feynman_review。
 *
 * @author ruoyi
 * @date 2026-09-23
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class XingceFeynmanCard extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 状态：复述中（刚建卡或只写了首次复述，不排期） */
    public static final String STATUS_DRAFT = "draft";

    /** 状态：卡壳（讲不顺，须尽快回炉） */
    public static final String STATUS_STUCK = "stuck";

    /** 状态：需复习 */
    public static final String STATUS_REVIEW = "review";

    /** 状态：已掌握 */
    public static final String STATUS_MASTERED = "mastered";

    /** 建卡来源：主动建卡（知识树里点叶子） */
    public static final String SOURCE_MANUAL = "manual";

    /** 建卡来源：错题触发 */
    public static final String SOURCE_WRONG_BOOK = "wrongbook";

    /** 卡片ID */
    private Long id;

    /** 知识点ID */
    private Long knowledgePointId;

    /** 用户ID */
    private Long userId;

    /** 卡片标题（默认取知识点名） */
    private String title;

    /** 首次复述（HTML，用自己的话讲给新手） */
    private String myExplanation;

    /** 卡壳点补充说明 */
    private String stuckPoints;

    /** 结构化卡壳标签（JSON 数组字符串） */
    private String stuckTags;

    /** 最近一次复述（HTML），冗余存，列表展示用 */
    private String secondExplanation;

    /** 状态（draft复述中/stuck卡壳/mastered已掌握/review需复习） */
    private String status;

    /** 自评掌握度（0-5，5=能流畅讲清） */
    private Integer masteryLevel;

    /** 建卡来源（manual主动/wrongbook错题触发） */
    private String source;

    /** 触发建卡的题目ID（blog_xingce_question.id，非错题本行ID） */
    private Long sourceQuestionId;

    /** 累计复习次数 */
    private Integer reviewCount;

    /** 最近复习时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastReviewTime;

    /** 下次复习时间（服务端按掌握度与状态计算；为 null 表示不进到期队列） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date nextReviewTime;

    // ==================== 以下为查询时附带的信息，不落库 ====================

    /** 知识点名称 */
    private String kpName;

    /** 知识点所属模块 */
    private String module;

    /** 知识点题型 */
    private String questionType;

    /** 知识点祖级路径名称（如「判断推理 / 逻辑判断」，供卡头展示） */
    private String kpPath;

    /** 逾期天数（nextReviewTime 早于今天时为正值，未逾期为 0） */
    private Integer overdueDays;

    /** 该知识点下关联的题目（触发题优先） */
    private List<XingceQuestion> questions;

    /** 复习时间线（倒序） */
    private List<XingceFeynmanReview> reviewHistory;
}
