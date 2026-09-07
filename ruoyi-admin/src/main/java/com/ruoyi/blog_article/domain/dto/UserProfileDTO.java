package com.ruoyi.blog_article.domain.dto;

import com.ruoyi.blog_article.domain.BlogCategory;
import com.ruoyi.blog_article.domain.BlogTag;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 个人主页聚合 DTO：用户资料 + 数据统计 + 文章分类/标签聚合
 *
 * @author ruoyi
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserProfileDTO {

    /** 用户公开资料 */
    private UserProfileVO user;

    /** 数据统计（文章数/浏览/点赞/草稿/评论/标签数） */
    private ArticleStatisticsDTO statistics;

    /** 我的已发布文章按分类聚合 */
    private List<BlogCategory> categories;

    /** 我的已发布文章按标签聚合 */
    private List<BlogTag> tags;
}