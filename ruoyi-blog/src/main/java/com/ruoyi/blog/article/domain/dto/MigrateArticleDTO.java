package com.ruoyi.blog.article.domain.dto;

import lombok.*;

import java.util.List;


/**
 * 文章迁移DTO
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class MigrateArticleDTO {

    /** 标题 */
    private String title;

    /** 内容 */
    private String content;

    /** 分类ID */
    private Long categoryId;

    /** 摘要 */
    private String summary;

    /** 标签ID列表 */
    private List<Long> tagIds;
}
