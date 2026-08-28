package com.ruoyi.blog_article.domain.dto;

import lombok.*;

/**
 * 文章统计DTO
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class ArticleStatisticsDTO {

    /** 文章总数 */
    private Long articleCount;

    /** 总浏览量 */
    private Long viewCount;

    /** 总点赞数 */
    private Long likeCount;

    /** 草稿数 */
    private Long draftCount;

    /** 标签数量 */
    private Long tagCount;

    /** 评论数量 */
    private Long commentCount;
}
