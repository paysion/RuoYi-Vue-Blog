package com.ruoyi.blog_notification.domain;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 站内消息通知对象 blog_user_notification。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BlogNotification
{
    private Long id;
    private Long recipientId;
    private Long actorId;
    private String type;
    private String sourceType;
    private String sourceId;
    private Long articleId;
    private String commentId;
    private String content;
    private String isRead;
    private LocalDateTime createTime;

    /** 关联查询结果，不落库 */
    private String actorName;
    private String actorAvatar;
    private String articleTitle;
}
