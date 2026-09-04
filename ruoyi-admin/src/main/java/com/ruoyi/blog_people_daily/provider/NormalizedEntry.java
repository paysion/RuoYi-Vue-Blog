package com.ruoyi.blog_people_daily.provider;

import java.util.Date;
import com.ruoyi.blog_people_daily.domain.BlogPeopleDaily;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 各来源 Provider 产出的「统一归一化条目」。
 *
 * <p>不同官媒（人民日报数字报、半月谈官网…）的抓取结果统一收敛到本结构，
 * 由 {@link SourceManager} 统一转成 {@link BlogPeopleDaily} 入库，去重键为 sourceUrl。
 *
 * @author ruoyi
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NormalizedEntry
{
    /** 干净标题（无版号/来源前缀） */
    private String title;

    /** 原文链接（全库去重键） */
    private String sourceUrl;

    /** 来源名（人民日报 / 半月谈） */
    private String source;

    /** 栏目名（评论 / 人民时评…） */
    private String column;

    /** 作者（人民网评论版多带作者，可空） */
    private String author;

    /** 原文发布时间 */
    private Date publishTime;

    /** 正文 HTML */
    private String content;

    /** 纯文本摘要 */
    private String summary;

    /**
     * 转成入库实体。status=0（正常）、viewCount=0。
     */
    public BlogPeopleDaily toEntity()
    {
        BlogPeopleDaily article = new BlogPeopleDaily();
        article.setTitle(title);
        article.setContent(content);
        article.setSummary(summary);
        article.setSourceUrl(sourceUrl);
        article.setSource(source);
        article.setColumn(column);
        article.setAuthor(author);
        article.setPublishTime(publishTime);
        article.setStatus("0");
        article.setViewCount(0L);
        return article;
    }
}