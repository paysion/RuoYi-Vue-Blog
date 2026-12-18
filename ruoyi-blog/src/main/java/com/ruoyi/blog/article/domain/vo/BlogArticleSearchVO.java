package com.ruoyi.blog.article.domain.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 公开文章搜索结果。
 *
 * 正文仅供服务端生成摘要片段，不参与接口序列化。
 */
@Data
public class BlogArticleSearchVO
{
    private Long id;

    private String title;

    private String summary;

    private String excerpt;

    private String cover;

    private Long categoryId;

    private String categoryCode;

    private String categoryName;

    private String authorName;

    private String authorAvatar;

    private Date createTime;

    private Long viewCount;

    private Long likeCount;

    private Long commentCount;

    private List<BlogTagVO> tags;

    @JsonIgnore
    private String content;
}