package com.ruoyi.blog_people_daily.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 人民日报时评文章对象 blog_people_daily
 *
 * @author ruoyi
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
public class BlogPeopleDaily extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    
    private Long id;

    /** 文章标题 */
    private String title;

    /** 正文HTML（官方栏目页提取，渲染前 DOMPurify 清洗） */
    private String content;

    /** 摘要 */
    private String summary;

    /** 原文链接（去重键） */
    private String sourceUrl;

    /** 来源 */
    private String source;

    /** 栏目（评论 / 人民时评…，多源聚合用） */
    private String column;

    /** 作者 */
    private String author;

    /** 原文发布时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date publishTime;

    /** 查询用：按发布日期过滤（yyyy-MM-dd） */
    private String publishDate;

    /** 抓取入库时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date fetchTime;

    /** 状态（0正常 1隐藏） */
    private String status;

    /** 归档标记（0未归档 1已归档） */
    private String archived;

    /** 阅读数 */
    private Long viewCount;
    // createTime / updateTime / createBy / updateBy 由 BaseEntity 提供，不再重复声明
}
