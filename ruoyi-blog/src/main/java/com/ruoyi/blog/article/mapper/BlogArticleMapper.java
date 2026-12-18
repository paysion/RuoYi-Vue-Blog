package com.ruoyi.blog.article.mapper;

import com.ruoyi.blog.article.domain.BlogArticle;
import com.ruoyi.blog.article.domain.BlogCategory;
import com.ruoyi.blog.article.domain.BlogTag;
import com.ruoyi.blog.article.domain.dto.ArticleStatisticsDTO;
import com.ruoyi.blog.article.domain.dto.UserProfileVO;
import com.ruoyi.blog.article.domain.vo.BlogArticleSearchVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 博客文章 数据层
 *
 * @author ruoyi
 */
@Mapper
public interface BlogArticleMapper {

    // ==================== XML 方法（BlogArticleMapper.xml） ====================

    /**
     * 根据文章ID查询文章
     *
     * @param id 文章ID
     * @return 文章对象
     */
    BlogArticle selectBlogArticleById(Long id);

    /**
     * 查询文章列表
     *
     * @param blogArticle 文章查询条件
     * @return 文章集合
     */
    List<BlogArticle> selectBlogArticleList(BlogArticle blogArticle);

    /**
     * 新增文章
     *
     * @param blogArticle 文章对象
     * @return 影响行数
     */
    int insertBlogArticle(BlogArticle blogArticle);

    /**
     * 修改文章
     *
     * @param blogArticle 文章对象
     * @return 影响行数
     */
    int updateBlogArticle(BlogArticle blogArticle);

    /**
     * 根据文章ID删除文章
     *
     * @param id 文章ID
     * @return 影响行数
     */
    int deleteBlogArticleById(Long id);

    /**
     * 批量删除文章
     *
     * @param ids 文章ID数组
     * @return 影响行数
     */
    int deleteBlogArticleByIds(@Param("ids") Long[] ids);

    /**
     * 分页查询文章（含作者信息）
     *
     * @param status     状态
     * @param categoryId 分类ID
     * @param userId     作者ID（为空时不限制）
     * @return 文章集合
     */
    List<BlogArticle> selectArticlePage(@Param("status") String status,
                                        @Param("categoryId") Long categoryId,
                                        @Param("userId") Long userId,
                                        @Param("title") String title);

    /**
     * 公开文章搜索。仅匹配已发布文章，并按标题、摘要、正文/标签的相关度排序。
     *
     * @param keyword       原始关键词（用于标题精确匹配）
     * @param keywordLike   已转义 LIKE 通配符的关键词
     * @param categoryCode  一级频道编码（为空时不限制）
     * @return 搜索结果
     */
    List<BlogArticleSearchVO> searchPublishedArticles(@Param("keyword") String keyword,
                                                      @Param("keywordLike") String keywordLike,
                                                      @Param("categoryCode") String categoryCode);

    /**
     * 查询用户文章列表（含作者信息）
     *
     * @param userId 用户ID
     * @param status 状态
     * @return 文章集合
     */
    List<BlogArticle> selectUserArticles(@Param("userId") Long userId,
                                         @Param("status") String status,
                                         @Param("folderId") Long folderId,
                                         @Param("includeChildren") boolean includeChildren,
                                         @Param("keyword") String keyword);

    /**
     * 查询文章及作者信息
     *
     * @param id 文章ID
     * @return 文章对象
     */
    BlogArticle selectArticleWithAuthor(@Param("id") Long id);

    /**
     * 统计用户的文章数量、浏览量、点赞量、草稿数、标签数、评论数
     *
     * @param userId 用户ID
     * @return 文章统计DTO
     */
    ArticleStatisticsDTO selectStatistics(@Param("userId") Long userId);

    /**
     * 浏览量 +1
     *
     * @param id 文章ID
     * @return 影响行数
     */
    int incrementViewCount(@Param("id") Long id);

    /**
     * 点赞数 +1
     *
     * @param id 文章ID
     * @return 影响行数
     */
    int incrementLikeCount(@Param("id") Long id);

    /**
     * 点赞数 -1，最低保留为 0。
     */
    int decrementLikeCount(@Param("id") Long id);

    int insertArticleLike(@Param("articleId") Long articleId, @Param("userId") Long userId);

    int deleteArticleLike(@Param("articleId") Long articleId, @Param("userId") Long userId);

    int existsArticleLike(@Param("articleId") Long articleId, @Param("userId") Long userId);

    Long countArticleLikes(@Param("articleId") Long articleId);

    int insertArticleFavorite(@Param("articleId") Long articleId, @Param("userId") Long userId);

    int deleteArticleFavorite(@Param("articleId") Long articleId, @Param("userId") Long userId);

    int existsArticleFavorite(@Param("articleId") Long articleId, @Param("userId") Long userId);

    Long countArticleFavorites(@Param("articleId") Long articleId);

    List<BlogArticle> selectFavoriteArticles(@Param("userId") Long userId);

    List<BlogArticle> selectLatestPublished(@Param("limit") int limit);

    List<BlogArticle> selectPopularPublished(@Param("limit") int limit);

    Long countPublishedArticles();

    /**
     * 批量删除文章。userId 为空时表示管理员/编辑全量删除。
     *
     * @param ids    文章ID数组
     * @param userId 用户ID
     * @return 影响行数
     */
    int softDeleteByIds(@Param("ids") Long[] ids, @Param("userId") Long userId);

    /**
     * 批量移动文章。ids 为空时按 folderIds 匹配文件夹，用于删除文件夹后兜底归档。
     */
    int updateArticleFolder(@Param("ids") Long[] ids,
                            @Param("folderId") Long folderId,
                            @Param("userId") Long userId,
                            @Param("folderIds") List<Long> folderIds);

    /**
     * 更新文章评论数
     *
     * @param id    文章ID
     * @param count 评论数
     * @return 影响行数
     */
    int updateCommentCount(@Param("id") Long id, @Param("count") Long count);

    /**
     * 查询用户公开资料（昵称/头像/简介，个人主页使用）
     *
     * @param userId 用户ID
     * @return 用户公开资料VO
     */
    UserProfileVO selectUserProfile(@Param("userId") Long userId);

    /**
     * 我的已发布文章按分类聚合
     *
     * @param userId 用户ID
     * @param status 文章状态（0发布 1草稿）
     * @return 分类聚合结果（含 articleCount）
     */
    List<BlogCategory> selectCategoryCount(@Param("userId") Long userId, @Param("status") String status);

    /**
     * 我的已发布文章按标签聚合
     *
     * @param userId 用户ID
     * @param status 文章状态（0发布 1草稿）
     * @return 标签聚合结果（含 articleCount）
     */
    List<BlogTag> selectTagCount(@Param("userId") Long userId, @Param("status") String status);
}
