package com.ruoyi.blog.article.domain.dto;

import lombok.Data;

/**
 * 当前用户与一篇文章的互动状态。
 */
@Data
public class BlogArticleInteractionDTO
{
    private Boolean liked;

    private Boolean favorited;

    private Long likeCount;

    private Long favoriteCount;
}
