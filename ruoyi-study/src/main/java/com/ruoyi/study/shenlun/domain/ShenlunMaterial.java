package com.ruoyi.study.shenlun.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.ruoyi.common.core.domain.BaseEntity;

import java.util.Date;

/**
 * 申论素材对象 blog_shenlun_material
 *
 * 工作台「素材卡」的存储：精读/复盘时划出的好句、案例、金句沉淀在这里。
 * 「类别」用 tags 字段承载（预置一组考公高频话题，不做自由输入 ——
 * 自由输入会把标签碎成几十个同义词）。
 * reviewCount / lastReviewTime 与费曼卡字段对齐，为的是素材卡也能进「今日」做抽卡复习。
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ShenlunMaterial extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 素材ID */
    private Long id;

    /** 素材标题 */
    private String title;

    /** 素材内容（HTML） */
    private String content;

    /** 标签/类别（逗号分隔） */
    private String tags;

    /** 来源 */
    private String source;

    /** 来源申论卷ID（从精读沉淀时带上，便于溯源） */
    private Long paperId;

    /** 发布日期 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date pubDate;

    /** 累计复习（抽卡）次数 */
    private Integer reviewCount;

    /** 最近复习时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastReviewTime;

    /** 用户ID（工作台私人数据隔离；NULL=早期无归属的公共数据） */
    private Long userId;
}