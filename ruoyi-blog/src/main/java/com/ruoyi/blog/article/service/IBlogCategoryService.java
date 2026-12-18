package com.ruoyi.blog.article.service;

import java.util.List;
import com.ruoyi.blog.article.domain.BlogCategory;

/**
 * 博客分类Service接口
 * 
 * @author ruoyi
 * @date 2026-07-27
 */
public interface IBlogCategoryService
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
     * 批量删除博客分类
     *
     * @param ids 需要删除的博客分类主键集合
     * @return 结果
     */
    public int deleteBlogCategoryByIds(Long[] ids);

    /**
     * 删除博客分类信息
     *
     * @param id 博客分类主键
     * @return 结果
     */
    public int deleteBlogCategoryById(Long id);

    /**
     * 构建分类树（用于管理页面表格展示）
     * @return 分类树集合
     */
    public List<BlogCategory> buildCategoryTree();

    /**
     * 构建分类树（用于下拉选择）
     * @return 分类树集合
     */
    public List<BlogCategory> buildCategoryTreeSelect();

    /**
     * 根据code获取分类子树
     * @param code 分类标识
     * @return 分类树
     */
    public BlogCategory getCategoryTreeByCode(String code);
}
