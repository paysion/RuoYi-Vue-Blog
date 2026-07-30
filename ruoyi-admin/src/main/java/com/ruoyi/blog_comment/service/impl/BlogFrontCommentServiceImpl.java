package com.ruoyi.blog_comment.service.impl;

import com.github.pagehelper.PageInfo;
import com.ruoyi.blog_article.mapper.BlogArticleMapper;
import com.ruoyi.blog_comment.domain.BlogFrontComment;
import com.ruoyi.blog_comment.mapper.BlogCommentFrontMapper;
import com.ruoyi.blog_comment.service.IBlogFrontCommentService;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.utils.BlogUrlUtils;
import com.ruoyi.utils.SnowflakeIdGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BlogFrontCommentServiceImpl implements IBlogFrontCommentService {
    private final BlogCommentFrontMapper commentMapper;
    private final BlogUrlUtils blogUrlUtils;
    private final BlogArticleMapper blogArticleMapper;
    private final SnowflakeIdGenerator idGenerator;

    @Override
    public PageInfo<BlogFrontComment> getCommentPage(Integer pageNum, Integer pageSize, Long articleId) {
        int offset = (pageNum - 1) * pageSize;
        List<BlogFrontComment> topLevelComments = commentMapper.selectTopLevelComments(articleId, offset, pageSize);

        Long total = commentMapper.countByCondition(articleId, "0", "0");

        for (BlogFrontComment comment : topLevelComments) {
            blogUrlUtils.processCommentUrls(comment);
            comment.setChildren(null);
        }

        PageInfo<BlogFrontComment> pageInfo = new PageInfo<>(topLevelComments);
        pageInfo.setPageNum(pageNum);
        pageInfo.setPageSize(pageSize);
        pageInfo.setTotal(total);
        return pageInfo;
    }

    @Override
    public Long getTotalCommentCount(Long articleId) {
        return blogArticleMapper.selectBlogArticleById(articleId).getCommentCount();
    }

    @Override
    public List<BlogFrontComment> getLatestCommentsByCategory(Long categoryId, int limit) {
        List<BlogFrontComment> comments = commentMapper.selectLatestByCategoryId(categoryId, limit);
        for (BlogFrontComment comment : comments) {
            blogUrlUtils.processCommentUrls(comment);
            comment.setChildren(null);
        }
        return comments;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BlogFrontComment addComment(BlogFrontComment comment) {
        comment.setId(idGenerator.nextId());
        comment.setUserId(SecurityUtils.getUserId());
        comment.setLikeCount(0);
        comment.setStatus("0");
        comment.setCreateTime(LocalDateTime.now());
        comment.setUpdateTime(LocalDateTime.now());
        if (comment.getParentId() == null) {
            comment.setParentId("0");
        }
        commentMapper.insert(comment);
        updateArticleCommentCount(comment.getArticleId());
        return comment;
    }

    @Override
    public List<BlogFrontComment> getMoreChildComments(String parentId, Integer pageNum, Integer pageSize) {
        int offset = (pageNum - 1) * pageSize;
        List<BlogFrontComment> blogFrontComments =
                commentMapper.selectChildCommentsByParentId(parentId, offset, pageSize);
        for (BlogFrontComment comment : blogFrontComments) {
            blogUrlUtils.processCommentUrls(comment);
        }
        return blogFrontComments;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteComment(String commentId, Long userId) {
        BlogFrontComment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            return false;
        }
        if (!comment.getUserId().equals(userId) && !SecurityUtils.isAdmin()) {
            return false;
        }
        comment.setStatus("2");
        comment.setUpdateTime(LocalDateTime.now());
        boolean result = commentMapper.updateById(comment) > 0;

        if (comment.getParentId().equals("0")) {
            commentMapper.updateStatusByParentId(commentId, "2");
        }

        if (result) {
            updateArticleCommentCount(comment.getArticleId());
        }
        return result;
    }

    public void updateArticleCommentCount(Long articleId) {
        if (articleId == null) {
            return;
        }
        Long commentCount = commentMapper.countByArticleIdExcludeStatus(articleId, "2");
        blogArticleMapper.updateCommentCount(articleId, commentCount);
    }

    @Override
    public boolean likeComment(String commentId) {
        BlogFrontComment comment = commentMapper.selectById(commentId);
        if (comment == null) return false;
        comment.setLikeCount(comment.getLikeCount() + 1);
        comment.setUpdateTime(LocalDateTime.now());
        return commentMapper.updateById(comment) > 0;
    }
}
