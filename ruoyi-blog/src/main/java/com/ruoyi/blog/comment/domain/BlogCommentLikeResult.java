package com.ruoyi.blog.comment.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 评论点赞切换结果。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BlogCommentLikeResult
{
    private Boolean liked;
    private Long likeCount;
}
