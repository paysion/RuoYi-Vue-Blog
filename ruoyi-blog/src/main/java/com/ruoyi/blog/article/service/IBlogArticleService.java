package com.ruoyi.blog.article.service;

import com.github.pagehelper.PageInfo;
import com.ruoyi.blog.article.domain.BlogArticle;
import com.ruoyi.blog.article.domain.dto.ArticleStatisticsDTO;
import com.ruoyi.blog.article.domain.dto.BlogArticleInteractionDTO;
import com.ruoyi.blog.article.domain.dto.BlogHomeFeedDTO;
import com.ruoyi.blog.article.domain.dto.MigrateArticleDTO;
import com.ruoyi.blog.article.domain.dto.UserProfileDTO;
import com.ruoyi.blog.article.domain.vo.BlogArticleSearchVO;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

public interface IBlogArticleService {

    // ==================== 后台管理 ====================
    BlogArticle selectBlogArticleById(Long id);

    /**
     * 后台编辑文章时读取单篇：不增加浏览量、不过滤草稿，并附带标签
     *
     * @param id 文章id
     * @return 文章（含 tags / tagIds），不存在返回 null
     */
    BlogArticle getArticleForEdit(Long id);

    List<BlogArticle> selectBlogArticleList(BlogArticle blogArticle);
    int insertBlogArticle(BlogArticle blogArticle);
    int updateBlogArticle(BlogArticle blogArticle);
    int deleteBlogArticleByIds(Long[] ids);
    int deleteBlogArticleById(Long id);

    // ==================== 前端博客 ====================

    /**
     * 分页查询博客文章
     * @param pageNum 当前页
     * @param pageSize 页面size
     * @param categoryId 分类id
     * @param status 状态
     * @param userId 作者id（为空时不限制作者）
     * @return PageInfo<BlogArticle>
     */
    PageInfo<BlogArticle> getArticlePage(Integer pageNum, Integer pageSize, Long categoryId,
                                         String status, Long userId, String title);
    BlogArticle getArticleWithAuthor(Long id);

    /**
     * 公开文章搜索。
     *
     * @param keyword      关键词
     * @param categoryCode 一级频道编码（为空时不限制）
     * @param pageNum      页码
     * @param pageSize     每页条数（最大 20）
     * @return 轻量搜索结果
     */
    PageInfo<BlogArticleSearchVO> searchPublishedArticles(String keyword, String categoryCode,
                                                          Integer pageNum, Integer pageSize);

    /**
     * 统计文章数量，标签，评论数量
     * @param id 用户id
     * @return 文章统计DTO
     */
    ArticleStatisticsDTO getStatistics(Long id);
    PageInfo<BlogArticle> getUserArticles(Long userId,
                                          Integer pageNum,
                                          Integer pageSize,
                                          String status,
                                          Long folderId,
                                          boolean includeChildren,
                                          String keyword);

    PageInfo<BlogArticle> getFavoriteArticles(Long userId, Integer pageNum, Integer pageSize);

    /**
     * 获取用户个人主页聚合数据（资料 + 统计 + 文章分类/标签聚合）
     *
     * @param userId 用户ID
     * @return 个人主页聚合DTO
     */
    UserProfileDTO getUserProfile(Long userId);

    /**
     * 新增文章
     * @param article 文章
     * @param userId 作者id
     * @return boolean
     */
    boolean saveArticle(BlogArticle article, Long userId);

    /**
     * 修改文章
     * @param article 文章
     * @return boolean
     */
    boolean updateArticle(BlogArticle article, Long ownerId);
    boolean deleteArticles(Long[] ids, Long userId, boolean manageAll);
    void incrementViewCount(Long id);
    BlogArticleInteractionDTO getInteraction(Long articleId, Long userId);
    BlogArticleInteractionDTO toggleLike(Long articleId, Long userId);
    BlogArticleInteractionDTO toggleFavorite(Long articleId, Long userId);
    BlogHomeFeedDTO getHomeFeed(int latestLimit, int popularLimit);
    String uploadImage(MultipartFile file, String title);

    /**
     * 批量迁移文章
     */
    int migrateArticles(List<MigrateArticleDTO> articles, Long userId);
}
