package com.ruoyi.study.xingce.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 行测真题卷对象 blog_xingce_paper
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class XingcePaper extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 卷ID */
    private Long id;

    /** 卷名 */
    private String title;

    /** 年份 */
    private String year;

    /** 源站卷ID（去重键） */
    private String source;

    /** 卷说明 */
    private String description;

    /** 建议时限（分钟） */
    private Integer duration;

    /** 地区（国考/江西） */
    private String province;

    /** 卷内题目数（列表查询时相关子查询带出，不入库）。
     *  没有它，前端要显示每卷题量就得逐卷请求整卷题目 —— 62 套卷就是 62 个请求。 */
    private Integer questionCount;
}