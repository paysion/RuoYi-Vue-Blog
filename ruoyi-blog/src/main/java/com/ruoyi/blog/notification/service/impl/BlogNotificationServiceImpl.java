package com.ruoyi.blog.notification.service.impl;

import java.util.Collections;
import java.util.List;
import com.ruoyi.blog.notification.domain.BlogNotification;
import com.ruoyi.blog.notification.mapper.BlogNotificationMapper;
import com.ruoyi.blog.notification.service.IBlogNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BlogNotificationServiceImpl implements IBlogNotificationService
{
    private final BlogNotificationMapper notificationMapper;

    @Override
    public void createNotification(Long recipientId, Long actorId, String type, String sourceType,
                                   String sourceId, Long articleId, String commentId, String content)
    {
        if (recipientId == null || actorId == null || recipientId.equals(actorId))
        {
            return;
        }
        String safeContent = content == null ? "" : content.trim();
        if (safeContent.isEmpty())
        {
            return;
        }
        if (safeContent.length() > 500)
        {
            safeContent = safeContent.substring(0, 500);
        }

        BlogNotification notification = new BlogNotification();
        notification.setRecipientId(recipientId);
        notification.setActorId(actorId);
        notification.setType(type);
        notification.setSourceType(sourceType);
        notification.setSourceId(sourceId);
        notification.setArticleId(articleId);
        notification.setCommentId(commentId);
        notification.setContent(safeContent);
        notificationMapper.insertNotification(notification);
    }

    @Override
    public Long getUnreadCount(Long recipientId)
    {
        if (recipientId == null)
        {
            return 0L;
        }
        return notificationMapper.countUnread(recipientId);
    }

    @Override
    public List<BlogNotification> getNotificationList(Long recipientId, Integer pageNum, Integer pageSize,
                                                       boolean unreadOnly)
    {
        if (recipientId == null)
        {
            return Collections.emptyList();
        }
        int safePageNum = Math.max(1, pageNum == null ? 1 : pageNum);
        int safePageSize = Math.max(1, Math.min(pageSize == null ? 10 : pageSize, 50));
        int offset = (safePageNum - 1) * safePageSize;
        return notificationMapper.selectNotificationList(recipientId, unreadOnly, offset, safePageSize);
    }

    @Override
    public Long getNotificationCount(Long recipientId, boolean unreadOnly)
    {
        if (recipientId == null)
        {
            return 0L;
        }
        return notificationMapper.countNotifications(recipientId, unreadOnly);
    }

    @Override
    public boolean markRead(Long id, Long recipientId)
    {
        return id != null && recipientId != null && notificationMapper.markRead(id, recipientId) > 0;
    }

    @Override
    public boolean markAllRead(Long recipientId)
    {
        return recipientId != null && notificationMapper.markAllRead(recipientId) > 0;
    }
}
