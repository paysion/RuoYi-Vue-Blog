package com.ruoyi.study.shenlun.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 申论真题卷对象 blog_shenlun_paper（整卷 HTML 存储，gkzhenti 爬虫导入）
 *
 * @author ruoyi
 * @date 2026-09-11
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
public class ShenlunPaper extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 试卷ID */
    private Long id;

    /** 卷名（源站标题） */
    private String title;

    /** 年份（从卷名正则提取） */
    private String year;

    /** 地区/考试类型（国考、江西…，对应源站 province 参数） */
    private String province;

    /** 源站卷ID（幂等去重键） */
    private String source;

    /** 整卷HTML（材料+问题，图片已本地化，原文保留） */
    private String contentHtml;

    /** 给定材料HTML（服务端清洗切分） */
    private String materialHtml;

    /** 作答要求HTML（服务端清洗切分） */
    private String questionHtml;

    /** 参考答案HTML（预留，暂不抓取） */
    private String answerHtml;
    // createTime 由 BaseEntity 提供
}
