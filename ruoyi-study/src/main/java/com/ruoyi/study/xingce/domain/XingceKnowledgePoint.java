package com.ruoyi.study.xingce.domain;

import java.util.Date;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 行测知识点树对象 blog_xingce_knowledge_point
 *
 * 三级结构：模块 → 题型 → 知识点，组树方式复用 blog_category 的 parent_id / ancestors 约定。
 * 只有叶子节点可以建费曼卡（服务端校验），父节点的 nodeStatus 由子节点聚合而来。
 *
 * @author ruoyi
 * @date 2026-09-23
 */
@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class XingceKnowledgePoint extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 知识点ID */
    private Long id;

    /** 父节点ID（根节点为0） */
    private Long parentId;

    /** 祖级列表（如 0,1,11） */
    private String ancestors;

    /** 节点名称 */
    private String name;

    /** 所属模块（常识/言语/数量/判断/资料/政治，叶子节点继承） */
    private String module;

    /** 题型描述（如 片段阅读/逻辑填空） */
    private String questionType;

    /** 节点说明 */
    private String description;

    /** 显示排序 */
    private Long sort;

    /** 状态（0正常 1停用） */
    private String status;

    /** 用户ID（NULL=公共大纲，否则=个人扩展节点） */
    private Long userId;

    /** 子节点 */
    private List<XingceKnowledgePoint> children;

    // ==================== 以下为查询时附带的状态，不落库 ====================

    /** 该知识点下当前用户的卡片ID（无卡为 null） */
    private Long cardId;

    /** 卡片状态（draft/stuck/mastered/review；无卡为 null） */
    private String cardStatus;

    /** 卡片掌握度（0-5） */
    private Integer masteryLevel;

    /** 卡片下次复习时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date nextReviewTime;

    /** 该知识点下已关联的题目数 */
    private Integer questionCount;

    /** 节点状态点：none 无卡 / draft 复述中 / stuck 卡壳 / review 需复习 / mastered 已掌握。父节点取子节点聚合 */
    private String nodeStatus;
}
