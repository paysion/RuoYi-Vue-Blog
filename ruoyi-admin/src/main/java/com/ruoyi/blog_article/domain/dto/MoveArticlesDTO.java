package com.ruoyi.blog_article.domain.dto;

import lombok.Data;

/**
 * 批量移动文章到私有文件夹。
 */
@Data
public class MoveArticlesDTO
{
    private Long[] ids;

    /** 0 或 null 表示移动到未归档。 */
    private Long folderId;
}
