package com.ruoyi.blog.comment.service.impl;

import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;
import com.ruoyi.blog.article.mapper.BlogArticleMapper;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.blog.comment.mapper.BlogCommentMapper;
import com.ruoyi.blog.comment.mapper.BlogCommentFrontMapper;
import com.ruoyi.blog.comment.domain.BlogComment;
import com.ruoyi.blog.comment.service.IBlogCommentService;
import com.ruoyi.blog.comment.service.IBlogFrontCommentService;

/**
 * 博客评论Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-04-14
 */
@Service
public class BlogCommentServiceImpl implements IBlogCommentService 
{
    @Autowired
    private BlogCommentMapper blogCommentMapper;
    @Autowired
    private BlogCommentFrontMapper blogCommentFrontMapper;
    @Autowired
    private BlogArticleMapper blogArticleMapper;
    @Autowired
    private IBlogFrontCommentService blogFrontCommentService;

    /**
     * 查询博客评论
     * 
     * @param id 博客评论主键
     * @return 博客评论
     */
    @Override
    public BlogComment selectBlogCommentById(Long id)
    {
        return blogCommentMapper.selectBlogCommentById(id);
    }

    /**
     * 查询博客评论列表
     * 
     * @param blogComment 博客评论
     * @return 博客评论
     */
    @Override
    public List<BlogComment> selectBlogCommentList(BlogComment blogComment)
    {
        return blogCommentMapper.selectBlogCommentList(blogComment);
    }

    /**
     * 新增博客评论
     * 
     * @param blogComment 博客评论
     * @return 结果
     */
    @Override
    public int insertBlogComment(BlogComment blogComment)
    {
        if (blogComment.getStatus() == null || blogComment.getStatus().isEmpty()) {
            blogComment.setStatus("3");
        }
        if (blogComment.getParentId() == null) {
            blogComment.setParentId(0L);
        }
        if (blogComment.getLikeCount() == null) {
            blogComment.setLikeCount(0L);
        }
        blogComment.setCreateTime(DateUtils.getNowDate());
        int rows = blogCommentMapper.insertBlogComment(blogComment);
        refreshArticleCommentCount(blogComment.getArticleId());
        return rows;
    }

    /**
     * 修改博客评论
     * 
     * @param blogComment 博客评论
     * @return 结果
     */
    @Override
    @Transactional
    public int updateBlogComment(BlogComment blogComment)
    {
        BlogComment existing = blogCommentMapper.selectBlogCommentById(blogComment.getId());
        blogComment.setUpdateTime(DateUtils.getNowDate());
        int rows = blogCommentMapper.updateBlogComment(blogComment);
        if (existing != null) {
            refreshArticleCommentCount(existing.getArticleId());
            if (!"0".equals(existing.getStatus()) && "0".equals(blogComment.getStatus())) {
                blogFrontCommentService.notifyCommentApproved(blogComment.getId());
            }
        }
        if (blogComment.getArticleId() != null
                && (existing == null || !blogComment.getArticleId().equals(existing.getArticleId()))) {
            refreshArticleCommentCount(blogComment.getArticleId());
        }
        return rows;
    }

    /**
     * 批量删除博客评论
     * 
     * @param ids 需要删除的博客评论主键
     * @return 结果
     */
    @Override
    @Transactional
    public int deleteBlogCommentByIds(Long[] ids)
    {
        Set<Long> articleIds = new LinkedHashSet<>();
        for (Long id : ids) {
            BlogComment comment = blogCommentMapper.selectBlogCommentById(id);
            if (comment != null && comment.getArticleId() != null) {
                articleIds.add(comment.getArticleId());
            }
        }
        blogCommentMapper.deleteBlogCommentByParentIds(ids);
        int rows = blogCommentMapper.deleteBlogCommentByIds(ids);
        articleIds.forEach(this::refreshArticleCommentCount);
        return rows;
    }

    /**
     * 删除博客评论信息
     * 
     * @param id 博客评论主键
     * @return 结果
     */
    @Override
    @Transactional
    public int deleteBlogCommentById(Long id)
    {
        BlogComment comment = blogCommentMapper.selectBlogCommentById(id);
        blogCommentMapper.deleteBlogCommentByParentIds(new Long[] { id });
        int rows = blogCommentMapper.deleteBlogCommentById(id);
        if (comment != null) {
            refreshArticleCommentCount(comment.getArticleId());
        }
        return rows;
    }

    private void refreshArticleCommentCount(Long articleId)
    {
        if (articleId == null) {
            return;
        }
        Long count = blogCommentFrontMapper.countByArticleIdAndStatus(articleId, "0");
        blogArticleMapper.updateCommentCount(articleId, count == null ? 0L : count);
    }
}
