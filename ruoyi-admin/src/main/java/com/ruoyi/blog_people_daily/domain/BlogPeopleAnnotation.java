package com.ruoyi.blog_people_daily.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 人民时评批注对象 blog_people_annotation
 *
 * @author ruoyi
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
public class BlogPeopleAnnotation extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 文章ID（关联blog_people_daily.id） */
    private Long articleId;

    /** 用户ID（关联sys_user.user_id） */
    private Long userId;

    /** 所属模块（renmin人民时评 shenlun_paper申论真题） */
    private String module;

    /** 语义标签（point/issue/evidence/reason/meaning/quote） */
    private String tag;

    /** 批注内容 */
    private String content;

    /** 排序 */
    private Integer sortOrder;
    // createTime/updateTime 由 BaseEntity 提供
}
