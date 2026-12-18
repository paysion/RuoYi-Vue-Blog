package com.ruoyi.blog.article.domain;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 博客分类对象 blog_category
 * 
 * @author ruoyi
 * @date 2026-07-27
 */
@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BlogCategory extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 分类ID */
    private Long id;

    /** 父分类ID */
    @Excel(name = "父分类ID")
    private Long parentId;

    /** 祖级列表 */
    @Excel(name = "祖级列表")
    private String ancestors;

    /** 分类名称 */
    @Excel(name = "分类名称")
    private String name;

    /** 分类标识 */
    @Excel(name = "分类标识")
    private String code;

    /** 分类描述 */
    @Excel(name = "分类描述")
    private String description;

    /** 显示排序 */
    @Excel(name = "显示排序")
    private Long sort;

    /** icon图标 */
    private String icon;

    /** 文章数量 */
    @Excel(name = "文章数量")
    private Long articleCount;

    /** 状态（0正常 1停用） */
    @Excel(name = "状态", readConverterExp = "0=正常,1=停用")
    private String status;

    /** 子分类 */
    private List<BlogCategory> children;

}
