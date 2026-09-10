package com.ruoyi.blog_xingce.domain;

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
}