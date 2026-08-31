package com.ruoyi.blog_people_daily.domain.vo;

import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 我的笔记 - 标记汇总条目（join 文章标题/发布时间）
 *
 * @author ruoyi
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class MarkerNoteVO
{
    /** 标记ID */
    private Long id;

    /** 文章ID */
    private Long articleId;

    /** 文章标题 */
    private String articleTitle;

    /** 原文发布时间 */
    private Date publishTime;

    /** 标记类型（bold/underline/wavy/highlight-point/issue/evidence/reason/meaning/quote） */
    private String markType;

    /** 选中文字 */
    private String selectedText;

    /** 纯文本字符偏移（含） */
    private Integer startOffset;

    /** 纯文本字符偏移（不含） */
    private Integer endOffset;

    /** 创建时间 */
    private Date createTime;
}
