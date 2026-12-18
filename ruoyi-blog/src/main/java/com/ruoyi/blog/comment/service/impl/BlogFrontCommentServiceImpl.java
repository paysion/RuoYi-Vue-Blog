package com.ruoyi.blog.comment.service.impl;

import com.github.pagehelper.PageInfo;
import com.ruoyi.blog.article.mapper.BlogArticleMapper;
import com.ruoyi.blog.comment.domain.BlogCommentLikeResult;
import com.ruoyi.blog.comment.domain.BlogFrontComment;
import com.ruoyi.blog.comment.mapper.BlogCommentFrontMapper;
import com.ruoyi.blog.comment.service.IBlogFrontCommentService;
import com.ruoyi.blog.article.domain.BlogArticle;
import com.ruoyi.blog.notification.service.IBlogNotificationService;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.blog.common.BlogUrlUtils;
import com.ruoyi.blog.common.SnowflakeIdGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BlogFrontCommentServiceImpl implements IBlogFrontCommentService {
    private final BlogCommentFrontMapper commentMapper;
    private final BlogUrlUtils blogUrlUtils;
    private final BlogArticleMapper blogArticleMapper;
    private final SnowflakeIdGenerator idGenerator;
    private final IBlogNotificationService notificationService;

    @Override
    public PageInfo<BlogFrontComment> getCommentPage(Integer pageNum, Integer pageSize, Long articleId) {
        int offset = (pageNum - 1) * pageSize;
        List<BlogFrontComment> topLevelComments = commentMapper.selectTopLevelComments(
                articleId, getCurrentUserIdOrNull(), offset, pageSize);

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
    public List<BlogFrontComment> getLatestComments(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 20));
        List<BlogFrontComment> comments = commentMapper.selectLatestComments(safeLimit);
        for (BlogFrontComment comment : comments) {
            blogUrlUtils.processCommentUrls(comment);
            comment.setChildren(null);
        }
        return comments;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BlogFrontComment addComment(BlogFrontComment comment) {
        if (comment == null || comment.getArticleId() == null) {
            throw new ServiceException("文章参数不能为空");
        }
        String content = comment.getContent() == null ? "" : comment.getContent().trim();
        if (content.isEmpty()) {
            throw new ServiceException("评论内容不能为空");
        }
        if (content.length() > 500) {
            throw new ServiceException("评论内容不能超过500个字符");
        }
        BlogArticle article = blogArticleMapper.selectBlogArticleById(comment.getArticleId());
        if (article == null || !"0".equals(article.getStatus())) {
            throw new ServiceException("文章不存在或未发布");
        }
        comment.setContent(content);
        comment.setId(idGenerator.nextId());
        comment.setUserId(SecurityUtils.getUserId());
        comment.setLikeCount(0);
        comment.setStatus("3");
        comment.setCreateTime(LocalDateTime.now());
        comment.setUpdateTime(LocalDateTime.now());
        comment.setIsLiked(false);
        if (comment.getParentId() == null) {
            comment.setParentId("0");
        }

        BlogFrontComment parent = null;
        if (!"0".equals(comment.getParentId())) {
            parent = commentMapper.selectById(comment.getParentId());
            if (parent == null || !"0".equals(parent.getStatus())
                    || !article.getId().equals(parent.getArticleId())) {
                throw new ServiceException("回复的评论不存在或已删除");
            }
            comment.setReplyToUserId(parent.getUserId());
        } else {
            comment.setReplyToUserId(null);
        }

        commentMapper.insert(comment);
        return comment;
    }

    @Override
    public void notifyCommentApproved(Long commentId) {
        if (commentId == null) {
            return;
        }
        BlogFrontComment comment = commentMapper.selectById(String.valueOf(commentId));
        if (comment == null || !"0".equals(comment.getStatus())) {
            return;
        }
        BlogArticle article = blogArticleMapper.selectBlogArticleById(comment.getArticleId());
        if (article == null) {
            return;
        }
        BlogFrontComment parent = null;
        if (comment.getParentId() != null && !"0".equals(comment.getParentId())) {
            parent = commentMapper.selectById(comment.getParentId());
        }
        notifyCommentCreated(article, comment, parent);
    }

    @Override
    public List<BlogFrontComment> getMoreChildComments(String parentId, Integer pageNum, Integer pageSize) {
        int offset = (pageNum - 1) * pageSize;
        List<BlogFrontComment> blogFrontComments =
                commentMapper.selectChildCommentsByParentId(
                        parentId, getCurrentUserIdOrNull(), offset, pageSize);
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
        if (!comment.getUserId().equals(userId)
                && !SecurityUtils.isAdmin()
                && !SecurityUtils.hasRole("editor")) {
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
        Long commentCount = commentMapper.countByArticleIdAndStatus(articleId, "0");
        blogArticleMapper.updateCommentCount(articleId, commentCount == null ? 0L : commentCount);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BlogCommentLikeResult likeComment(String commentId) {
        BlogFrontComment comment = commentMapper.selectById(commentId);
        if (comment == null || !"0".equals(comment.getStatus())) {
            throw new ServiceException("评论不存在或已删除");
        }

        Long userId = SecurityUtils.getUserId();
        boolean liked;
        if (commentMapper.existsCommentLike(commentId, userId) > 0) {
            commentMapper.deleteCommentLike(commentId, userId);
            liked = false;
        } else {
            commentMapper.insertCommentLike(commentId, userId);
            liked = true;
            notificationService.createNotification(
                    comment.getUserId(),
                    userId,
                    "COMMENT_LIKE",
                    "comment",
                    commentId,
                    comment.getArticleId(),
                    commentId,
                    "赞了你的评论「" + excerpt(comment.getContent(), 36) + "」"
            );
        }

        Long likeCount = commentMapper.countCommentLikes(commentId);
        commentMapper.updateCommentLikeCount(commentId, likeCount);
        return new BlogCommentLikeResult(liked, likeCount);
    }

    private void notifyCommentCreated(BlogArticle article, BlogFrontComment comment, BlogFrontComment parent) {
        Long actorId = comment.getUserId();
        Set<Long> notifiedRecipients = new HashSet<>();
        String excerpt = excerpt(comment.getContent(), 42);

        if (article.getUserId() != null && !article.getUserId().equals(actorId)) {
            notificationService.createNotification(
                    article.getUserId(),
                    actorId,
                    "ARTICLE_COMMENT",
                    "comment",
                    comment.getId(),
                    article.getId(),
                    comment.getId(),
                    "评论了你的文章《" + excerpt(article.getTitle(), 32) + "》"
            );
            notifiedRecipients.add(article.getUserId());
        }

        if (parent != null && parent.getUserId() != null
                && !parent.getUserId().equals(actorId)
                && !notifiedRecipients.contains(parent.getUserId())) {
            notificationService.createNotification(
                    parent.getUserId(),
                    actorId,
                    "COMMENT_REPLY",
                    "comment",
                    comment.getId(),
                    article.getId(),
                    comment.getId(),
                    "回复了你的评论「" + excerpt(parent.getContent(), 36) + "」"
            );
        }
    }

    private String excerpt(String value, int maxLength) {
        String text = value == null ? "" : value.trim().replaceAll("\\s+", " ");
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength) + "...";
    }

    private Long getCurrentUserIdOrNull() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof LoginUser loginUser) {
            return loginUser.getUserId();
        }
        return null;
    }
}
