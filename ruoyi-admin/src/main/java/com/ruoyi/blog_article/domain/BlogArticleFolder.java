package com.ruoyi.blog_article.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 作者私有文章文件夹。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class BlogArticleFolder extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long userId;
    private Long parentId;
    private String ancestors;
    private String name;
    private Integer sortOrder;
    private String icon;
    private String color;
    private Date createTime;
    private Date updateTime;

    /** 当前文件夹直属文章数，仅用于聚合计算。 */
    private Integer directArticleCount;

    /** 当前文件夹及子文件夹文章数。 */
    private Integer articleCount;

    private List<BlogArticleFolder> children = new ArrayList<>();
}
