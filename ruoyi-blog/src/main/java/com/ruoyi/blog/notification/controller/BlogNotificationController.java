package com.ruoyi.blog.notification.controller;

import java.util.List;
import com.ruoyi.blog.notification.domain.BlogNotification;
import com.ruoyi.blog.notification.service.IBlogNotificationService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 博客站内通知。
 */
@RestController
@RequestMapping("/blog/notification")
@RequiredArgsConstructor
public class BlogNotificationController extends BaseController
{
    private final IBlogNotificationService notificationService;

    @GetMapping("/unread-count")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult unreadCount()
    {
        return AjaxResult.success()
                .put("count", notificationService.getUnreadCount(SecurityUtils.getUserId()));
    }

    @GetMapping("/list")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult list(@RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "10") Integer pageSize,
                           @RequestParam(defaultValue = "false") boolean unreadOnly)
    {
        Long userId = SecurityUtils.getUserId();
        List<BlogNotification> rows = notificationService.getNotificationList(
                userId, pageNum, pageSize, unreadOnly);
        Long total = notificationService.getNotificationCount(userId, unreadOnly);
        Long unreadCount = notificationService.getUnreadCount(userId);
        return AjaxResult.success()
                .put("rows", rows)
                .put("total", total)
                .put("unreadCount", unreadCount);
    }

    @PutMapping("/read/{id}")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult read(@PathVariable Long id)
    {
        boolean success = notificationService.markRead(id, SecurityUtils.getUserId());
        return success ? AjaxResult.success("已读") : AjaxResult.error("通知不存在或已读");
    }

    @PutMapping("/read-all")
    @PreAuthorize("isAuthenticated()")
    public AjaxResult readAll()
    {
        notificationService.markAllRead(SecurityUtils.getUserId());
        return AjaxResult.success("全部已读");
    }
}
