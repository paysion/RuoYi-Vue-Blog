package com.ruoyi.blog_article.domain;

import com.ruoyi.blog_article.domain.vo.BlogTagVO;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.Length;

import java.util.Date;
import java.util.List;

/**
 * 博客文章对象 blog_article
 *
 * @author ruoyi
 * @date 2026-04-07
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
public class BlogArticle extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 文章ID */
    private Long id;

    /** 文章标题 */
    @Excel(name = "文章标题")
    @NotBlank(message = "文章标题不能为空")
    @Length(min = 1, max = 20, message = "文章标题长度必须在1-20字符之间")
    private String title;

    /** 文章摘要 */
    @Excel(name = "文章摘要")
    @Length(max = 500, message = "文章摘要长度不能超过500字符")
    private String summary;

    /** 文章内容 */
    @Excel(name = "文章内容")
    @NotBlank(message = "文章内容不能为空")
    @Length(min = 10, max = 100000, message = "文章内容长度必须在10-100000字符之间")
    private String content;

    /** 封面图片 */
    @Excel(name = "封面图片")
    private String cover;

    /** 分类id */
    private Long categoryId;

    /** 作者私有文件夹id，null 表示未归档 */
    private Long folderId;

    /** 浏览量 */
    @Excel(name = "浏览量")
    private Long viewCount;

    /** 点赞数 */
    @Excel(name = "点赞数")
    private Long likeCount;

    /** 评论数 */
    @Excel(name = "评论数")
    private Long commentCount;

    /** 作者ID（关联sys_user） */
    @Excel(name = "作者ID", readConverterExp = "关=联sys_user")
    private Long userId;

    /** 状态（0发布 1草稿） */
    @Excel(name = "状态", readConverterExp = "0=发布,1=草稿")
    private String status;


    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

    /** 作者昵称（非数据库字段，用于接收关联查询结果） */
    private String authorName;

    /** 作者头像（非数据库字段，用于接收关联查询结果） */
    private String authorAvatar;

    /** 分类名称（非数据库字段，用于接收关联查询结果） */
    private String categoryName;

    /** 私有文件夹名称（非数据库字段，用于接收关联查询结果） */
    private String folderName;

    /** 分类编码（非数据库字段，用于接收关联查询结果） */
    private String categoryCode;

    /** 父分类ID（非数据库字段，用于接收关联查询结果） */
    private Long parentCategoryId;

    /** 父分类名称（非数据库字段，用于接收关联查询结果） */
    private String parentCategoryName;

    /** 父分类编码（非数据库字段，用于接收关联查询结果） */
    private String parentCategoryCode;

    /** 文章标签 */
    private List<BlogTagVO> tags;

    /** 标签ids */
    private List<Long> tagIds;

    /** 收藏时间（个人收藏列表联表带出，不入库） */
    private Date favoriteTime;
}
