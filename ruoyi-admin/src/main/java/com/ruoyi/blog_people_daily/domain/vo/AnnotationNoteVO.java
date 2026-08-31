package com.ruoyi.blog_people_daily.domain.vo;

import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 我的笔记 - 批注汇总条目（join 文章标题/发布时间）
 *
 * @author ruoyi
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AnnotationNoteVO
{
    /** 批注ID */
    private Long id;

    /** 文章ID */
    private Long articleId;

    /** 文章标题 */
    private String articleTitle;

    /** 原文发布时间 */
    private Date publishTime;

    /** 语义标签（point/issue/evidence/reason/meaning/quote） */
    private String tag;

    /** 批注内容 */
    private String content;

    /** 创建时间 */
    private Date createTime;
}
