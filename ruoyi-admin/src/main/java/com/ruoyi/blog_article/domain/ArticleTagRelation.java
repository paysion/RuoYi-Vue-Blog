package com.ruoyi.blog_article.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 文章标签关联对象 article_tag_relation
 * 
 * @author ruoyi
 * @date 2026-07-27
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ArticleTagRelation extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 文章ID */
    private Long articleId;

    /** 标签ID */
    private Long tagId;

}
