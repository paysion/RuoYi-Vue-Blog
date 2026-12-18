package com.ruoyi.study.shenlun.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 申论文章对象 blog_shenlun_article
 *
 * 三类内容共用本表，用 articleType 区分：
 *   fanwen   范文（自己收集的参考文章）
 *   practice 练习稿（对应某套卷某道题的作答）
 *   review   复盘笔记（写完对照后的复盘，本来就是「一篇文章」，不必新建表）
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

    /** 类型（fanwen范文 practice练习 review复盘笔记） */
    private String articleType;

    /** 关联申论真题卷ID（自拟题时为空） */
    private Long paperId;

    /** 题号（对应作答要求第几题，自拟题时为空） */
    private String questionNo;

    /** 状态（0草稿 1完成） */
    private String status;

    /** 字数 */
    private Integer wordCount;

    /** 标签（逗号分隔） */
    private String tags;

    /** 用户ID（工作台私人数据隔离；NULL=早期无归属的公共数据） */
    private Long userId;
}