package com.ruoyi.blog.article.mapper;

import java.util.List;
import com.ruoyi.blog.article.domain.BlogCategory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 博客分类Mapper接口
 * 
 * @author ruoyi
 * @date 2026-07-27
 */
@Mapper
public interface BlogCategoryMapper 
{
    /**
     * 查询博客分类
     * 
     * @param id 博客分类主键
     * @return 博客分类
     */
    public BlogCategory selectBlogCategoryById(Long id);

    /**
     * 查询博客分类列表
     * 
     * @param blogCategory 博客分类
     * @return 博客分类集合
     */
    public List<BlogCategory> selectBlogCategoryList(BlogCategory blogCategory);

    /**
     * 新增博客分类
     * 
     * @param blogCategory 博客分类
     * @return 结果
     */
    public int insertBlogCategory(BlogCategory blogCategory);

    /**
     * 修改博客分类
     * 
     * @param blogCategory 博客分类
     * @return 结果
     */
    public int updateBlogCategory(BlogCategory blogCategory);

    /**
     * 删除博客分类
     * 
     * @param id 博客分类主键
     * @return 结果
     */
    public int deleteBlogCategoryById(Long id);

    /**
     * 批量删除博客分类
     * 
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteBlogCategoryByIds(@Param("ids") Long[] ids);

    /**
     * 根据code查询分类
     */
    public BlogCategory selectBlogCategoryByCode(String code);
}
