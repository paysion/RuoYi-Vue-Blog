package com.ruoyi.blog.article.domain.dto;

import com.ruoyi.blog.article.domain.BlogArticleFolder;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 工作台文章文件夹树及顶层统计。
 */
@Data
public class ArticleFolderTreeDTO
{
    private List<BlogArticleFolder> folders = new ArrayList<>();
    private Long allCount = 0L;
    private Long unfiledCount = 0L;
}
