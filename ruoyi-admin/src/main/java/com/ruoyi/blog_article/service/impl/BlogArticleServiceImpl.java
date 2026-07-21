package com.ruoyi.blog_article.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.blog_article.domain.BlogArticle;
import com.ruoyi.blog_article.mapper.BlogArticleMapper;
import com.ruoyi.blog_article.service.IBlogArticleService;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.utils.BlogUrlUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class BlogArticleServiceImpl extends ServiceImpl<BlogArticleMapper, BlogArticle> implements IBlogArticleService {
    @Autowired
    private BlogArticleMapper blogArticleMapper;
    @Autowired
    private BlogUrlUtils blogUrlUtils;

    // ==================== 后台管理 ====================

    @Override
    public BlogArticle selectBlogArticleById(Long id) {
        BlogArticle article = blogArticleMapper.selectBlogArticleById(id);
        blogUrlUtils.processUrls(article);
        return article;
    }

    @Override
    public List<BlogArticle> selectBlogArticleList(BlogArticle blogArticle) {
        List<BlogArticle> list = blogArticleMapper.selectBlogArticleList(blogArticle);
        list.forEach(blogUrlUtils::processUrls);
        return list;
    }

    @Override
    public int insertBlogArticle(BlogArticle blogArticle) {
        blogArticle.setCreateTime(DateUtils.getNowDate());
        return blogArticleMapper.insertBlogArticle(blogArticle);
    }

    @Override
    public int updateBlogArticle(BlogArticle blogArticle) {
        blogArticle.setUpdateTime(DateUtils.getNowDate());
        return blogArticleMapper.updateBlogArticle(blogArticle);
    }

    @Override
    public int deleteBlogArticleByIds(Long[] ids) {
        return blogArticleMapper.deleteBlogArticleByIds(ids);
    }

    @Override
    public int deleteBlogArticleById(Long id) {
        return blogArticleMapper.deleteBlogArticleById(id);
    }

    // ==================== 前端博客 ====================

    @Override
    public IPage<BlogArticle> getArticlePage(Integer pageNum, Integer pageSize, String category, String status) {
        Page<BlogArticle> page = new Page<>(pageNum, pageSize);
        IPage<BlogArticle> result = blogArticleMapper.selectArticlePage(page, status, category);
        result.getRecords().forEach(blogUrlUtils::processUrls);
        return result;
    }

    @Override
    public BlogArticle getArticleWithAuthor(Long id) {
        BlogArticle article = blogArticleMapper.selectArticleWithAuthor(id);
        if (article == null) return null;
        if ("1".equals(article.getStatus())) return null;
        blogUrlUtils.processUrls(article);
        return article;
    }

    @Override
    public Map<String, Long> getStatistics(Long id) {
        Map<String, Object> result = blogArticleMapper.selectStatistics(id);
        Map<String, Long> statistics = new HashMap<>();
        Map.of("count", "total_count", "viewCount", "total_view", "likeCount", "total_like", "draftCount", "draft_count")
                .forEach((key, dbKey) -> statistics.put(key, ((Number) result.getOrDefault(dbKey, 0)).longValue()));
        return statistics;
    }

    @Override
    public IPage<BlogArticle> getUserArticles(Long userId, Integer pageNum, Integer pageSize, String status) {
        Page<BlogArticle> page = new Page<>(pageNum, pageSize);
        IPage<BlogArticle> result = blogArticleMapper.selectUserArticles(page, userId, status);
        result.getRecords().forEach(blogUrlUtils::processUrls);
        return result;
    }

    @Override
    @Transactional
    public boolean saveArticle(BlogArticle article, Long userId) {
        article.setUserId(userId);
        article.setCover(blogUrlUtils.extractRelativePath(article.getCover()));
        article.setViewCount(0L);
        article.setLikeCount(0L);
        article.setCommentCount(0L);
        article.setCreateTime(new Date());
        article.setUpdateTime(new Date());
        return this.save(article);
    }

    @Override
    @Transactional
    public boolean updateArticle(BlogArticle article) {
        article.setUpdateTime(new Date());
        return this.updateById(article);
    }

    @Override
    @Transactional
    public boolean deleteArticles(Long[] ids, Long userId) {
        LambdaQueryWrapper<BlogArticle> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(BlogArticle::getId, ids).eq(BlogArticle::getUserId, userId);
        return this.remove(wrapper);
    }

    @Override
    @Transactional
    public void incrementViewCount(Long id) {
        BlogArticle article = this.getById(id);
        if (article != null) {
            article.setViewCount(article.getViewCount() + 1);
            this.updateById(article);
        }
    }

    @Override
    @Transactional
    public boolean toggleLike(Long id) {
        BlogArticle article = this.getById(id);
        if (article == null) return false;
        article.setLikeCount(article.getLikeCount() + 1);
        return this.updateById(article);
    }

    @Override
    public String uploadImage(MultipartFile file) {
        try {
            return FileUploadUtils.upload(RuoYiConfig.getUploadPath(), file);
        } catch (Exception e) {
            throw new RuntimeException("图片上传失败：" + e.getMessage());
        }
    }
}
