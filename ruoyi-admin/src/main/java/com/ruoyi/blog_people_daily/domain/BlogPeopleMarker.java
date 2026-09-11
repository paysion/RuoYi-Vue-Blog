package com.ruoyi.blog_people_daily.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 人民时评正文标记对象 blog_people_marker
 *
 * @author ruoyi
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
public class BlogPeopleMarker extends BaseEntity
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

    /** 标记类型（bold/underline/highlight-point/issue/evidence/reason/meaning/quote） */
    private String markType;

    /** 纯文本字符偏移（含） */
    private Integer startOffset;

    /** 纯文本字符偏移（不含） */
    private Integer endOffset;

    /** 选中文字（校验用） */
    private String selectedText;
    // createTime/updateTime 由 BaseEntity 提供
}
