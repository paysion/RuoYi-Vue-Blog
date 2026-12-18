package com.ruoyi.blog.article.service;

import com.ruoyi.blog.article.domain.BlogArticleFolder;
import com.ruoyi.blog.article.domain.dto.ArticleFolderTreeDTO;

/**
 * 作者私有文章文件夹服务。
 */
public interface IBlogArticleFolderService
{
    ArticleFolderTreeDTO getFolderTree(Long userId);

    BlogArticleFolder createFolder(BlogArticleFolder folder, Long userId);

    boolean updateFolder(BlogArticleFolder folder, Long userId);

    boolean deleteFolder(Long id, Long userId);

    boolean folderBelongsToUser(Long folderId, Long userId);

    int moveArticles(Long[] articleIds, Long folderId, Long userId);
}
