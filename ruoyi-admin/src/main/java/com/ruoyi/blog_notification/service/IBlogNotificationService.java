package com.ruoyi.blog_notification.service;

import java.util.List;
import com.ruoyi.blog_notification.domain.BlogNotification;

public interface IBlogNotificationService
{
    void createNotification(Long recipientId, Long actorId, String type, String sourceType,
                            String sourceId, Long articleId, String commentId, String content);

    Long getUnreadCount(Long recipientId);

    List<BlogNotification> getNotificationList(Long recipientId, Integer pageNum, Integer pageSize, boolean unreadOnly);

    Long getNotificationCount(Long recipientId, boolean unreadOnly);

    boolean markRead(Long id, Long recipientId);

    boolean markAllRead(Long recipientId);
}
