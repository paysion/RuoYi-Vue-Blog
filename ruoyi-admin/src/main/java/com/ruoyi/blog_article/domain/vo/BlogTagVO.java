package com.ruoyi.blog_article.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;


/**
 * 文章标签vo
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BlogTagVO {
    /** 文章ID */
    private Long articleId;

    /** 标签ID */
    private Long id;

    /** 标签名称 */
    private String name;

    /** 标签标识 */
    private String code;

    /** 文章数量 */
    private Long articleCount;

    /** 排序 */
    private Integer sort;

    /** 状态 */
    private String status;

    /** 创建时间 **/
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;
}
