package com.ruoyi.blog.notification.mapper;

import java.util.List;
import com.ruoyi.blog.notification.domain.BlogNotification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BlogNotificationMapper
{
    int insertNotification(BlogNotification notification);

    Long countUnread(@Param("recipientId") Long recipientId);

    Long countNotifications(@Param("recipientId") Long recipientId,
                            @Param("unreadOnly") boolean unreadOnly);

    List<BlogNotification> selectNotificationList(@Param("recipientId") Long recipientId,
                                                  @Param("unreadOnly") boolean unreadOnly,
                                                  @Param("offset") int offset,
                                                  @Param("limit") int limit);

    int markRead(@Param("id") Long id, @Param("recipientId") Long recipientId);

    int markAllRead(@Param("recipientId") Long recipientId);
}
