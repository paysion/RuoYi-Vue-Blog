package com.ruoyi.blog.comment.service;

import com.github.pagehelper.PageInfo;
import com.ruoyi.blog.comment.domain.BlogCommentLikeResult;
import com.ruoyi.blog.comment.domain.BlogFrontComment;

import java.util.List;

public interface IBlogFrontCommentService {

    PageInfo<BlogFrontComment> getCommentPage(Integer pageNum, Integer pageSize, Long articleId);
    Long getTotalCommentCount(Long articleId);
    List<BlogFrontComment> getLatestCommentsByCategory(Long categoryId, int limit);
    List<BlogFrontComment> getLatestComments(int limit);
    BlogFrontComment addComment(BlogFrontComment comment);
    List<BlogFrontComment> getMoreChildComments(String parentId, Integer pageNum, Integer pageSize);
    BlogCommentLikeResult likeComment(String commentId);
    boolean deleteComment(String commentId, Long userId);
    void updateArticleCommentCount(Long articleId);
    void notifyCommentApproved(Long commentId);
}
