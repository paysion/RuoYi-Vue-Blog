package com.ruoyi.blog.article.mapper;

import com.ruoyi.blog.article.domain.BlogArticleFolder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 作者私有文章文件夹数据层。
 */
@Mapper
public interface BlogArticleFolderMapper
{
    List<BlogArticleFolder> selectFoldersByUserId(@Param("userId") Long userId);

    BlogArticleFolder selectFolderById(@Param("id") Long id);

    List<BlogArticleFolder> selectDirectArticleCounts(@Param("userId") Long userId);

    Long countAllArticles(@Param("userId") Long userId);

    Long countUnfiledArticles(@Param("userId") Long userId);

    Long countSameName(@Param("userId") Long userId,
                       @Param("parentId") Long parentId,
                       @Param("name") String name,
                       @Param("excludeId") Long excludeId);

    int insertFolder(BlogArticleFolder folder);

    int updateFolder(BlogArticleFolder folder);

    int deleteFolderByIds(@Param("ids") List<Long> ids, @Param("userId") Long userId);
}
