package com.ruoyi.blog_article.domain.dto;

import com.ruoyi.blog_article.domain.BlogArticle;
import com.ruoyi.blog_comment.domain.BlogFrontComment;
import lombok.Data;

import java.util.List;

/**
 * 首页内容流聚合结果。
 */
@Data
public class BlogHomeFeedDTO
{
    private Long totalArticles;

    private List<BlogArticle> latestArticles;

    private List<BlogArticle> popularArticles;

    private List<BlogFrontComment> latestComments;
}
