package com.ruoyi.blog_comment.controller;

import com.github.pagehelper.PageInfo;
import com.ruoyi.blog_comment.domain.BlogFrontComment;
import com.ruoyi.blog_comment.service.IBlogFrontCommentService;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/blog/comment")
public class BlogFrontCommentController extends BaseController {

    @Autowired
    private IBlogFrontCommentService commentService;

    /**
     * 获取文章评论列表
     * @param articleId 文章ID
     * @ return 评论列表
     */
    @GetMapping("/list/{articleId}")
//    @PreAuthorize("isAuthenticated()")
    @Anonymous
    public AjaxResult list(@PathVariable Long articleId,
                              @RequestParam(defaultValue = "1") Integer pageNum,
                              @RequestParam(defaultValue = "10") Integer pageSize) {
        AjaxResult ajax = AjaxResult.success();
        PageInfo<BlogFrontComment> page =  commentService.getCommentPage(pageNum, pageSize, articleId);
        Long totalCommentCount = commentService.getTotalCommentCount(articleId);
        return ajax.success()
                .put("data", page.getList())
                .put("total", page.getTotal())
                .put("totalPages", page.getPages())
                .put("totalCommentCount", totalCommentCount);
    }

    /**
     * 获取更多子评论
     */
    @GetMapping("/children/{parentId}")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult getChildren(@PathVariable String parentId,
                                  @RequestParam(defaultValue = "1") Integer pageNum,
                                  @RequestParam(defaultValue = "5") Integer pageSize) {
        List<BlogFrontComment> children = commentService.getMoreChildComments(parentId, pageNum, pageSize);
        return AjaxResult.success(children);
    }

    /**
     * 获取某分类下最新的评论（用于文章列表右侧评论卡片）
     */
    @GetMapping("/latest/{categoryId}")
    @Anonymous
    public AjaxResult latest(@PathVariable Long categoryId,
                             @RequestParam(defaultValue = "8") Integer limit) {
        List<BlogFrontComment> comments = commentService.getLatestCommentsByCategory(categoryId, limit);
        return AjaxResult.success(comments);
    }

    /**
     * 全站最新评论（首页内容流使用）。
     */
    @GetMapping("/latest")
    @Anonymous
    public AjaxResult latest(@RequestParam(defaultValue = "6") Integer limit) {
        return AjaxResult.success(commentService.getLatestComments(limit));
    }

    /**
     * 发表评论。
     */
    @PostMapping("/add")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult add(@RequestBody BlogFrontComment comment) {
        try {
            BlogFrontComment savedComment = commentService.addComment(comment);
            //
            return AjaxResult.success("评论已提交，审核通过后展示", savedComment);
        } catch (Exception e) {
            return AjaxResult.error("评论失败：" + e.getMessage());
        }
    }

    /**
     * 点赞评论
     */
    @PostMapping("/like/{commentId}")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult like(@PathVariable String commentId) {
        return AjaxResult.success(commentService.likeComment(commentId));
    }

    /**
     * 删除评论
     */
    @DeleteMapping("/delete/{commentId}")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult delete(@PathVariable String commentId) {
        Long userId = SecurityUtils.getUserId();
        boolean success = commentService.deleteComment(commentId, userId);
        return success ? AjaxResult.success("删除成功") : AjaxResult.error("删除失败");
    }

}
