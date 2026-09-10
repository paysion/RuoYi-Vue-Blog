package com.ruoyi.blog_shenlun.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 申论文章对象 blog_shenlun_article
 *
 * 范文 + 练习稿都存，用 articleType 区分（fanwen范文 / practice练习）。
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ShenlunArticle extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 文章ID */
    private Long id;

    /** 文章标题 */
    private String title;

    /** 文章内容（HTML） */
    private String content;

    /** 类型（fanwen范文 practice练习） */
    private String articleType;

    /** 状态（0草稿 1完成） */
    private String status;

    /** 字数 */
    private Integer wordCount;

    /** 标签（逗号分隔） */
    private String tags;
}