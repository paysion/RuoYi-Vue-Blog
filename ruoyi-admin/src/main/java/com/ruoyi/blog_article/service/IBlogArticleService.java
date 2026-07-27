package com.ruoyi.blog_article.service;

import com.github.pagehelper.PageInfo;
import com.ruoyi.blog_article.domain.BlogArticle;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.Map;

public interface IBlogArticleService {

    // ==================== 后台管理 ====================
    BlogArticle selectBlogArticleById(Long id);
    List<BlogArticle> selectBlogArticleList(BlogArticle blogArticle);
    int insertBlogArticle(BlogArticle blogArticle);
    int updateBlogArticle(BlogArticle blogArticle);
    int deleteBlogArticleByIds(Long[] ids);
    int deleteBlogArticleById(Long id);

    // ==================== 前端博客 ====================

    /**
     * 分页查询博客文章
     * @param pageNum
     * @param pageSize
     * @param category
     * @param status
     * @return
     */
    PageInfo<BlogArticle> getArticlePage(Integer pageNum, Integer pageSize, String category, String status);
    BlogArticle getArticleWithAuthor(Long id);
    Map<String, Long> getStatistics(Long id);
    PageInfo<BlogArticle> getUserArticles(Long userId, Integer pageNum, Integer pageSize, String status);
    boolean saveArticle(BlogArticle article, Long userId);

    /**
     * 修改文章
     * @param article
     * @return
     */
    boolean updateArticle(BlogArticle article);
    boolean deleteArticles(Long[] ids, Long userId);
    void incrementViewCount(Long id);
    boolean toggleLike(Long id);
    String uploadImage(MultipartFile file);
}
