package com.ruoyi.blog_article.mapper;

import java.util.List;
import com.ruoyi.blog_article.domain.BlogTag;

/**
 * 博客标签Mapper接口
 * 
 * @author ruoyi
 * @date 2026-07-24
 */
public interface BlogTagMapper 
{
    /**
     * 查询博客标签
     * 
     * @param id 博客标签主键
     * @return 博客标签
     */
    public BlogTag selectBlogTagById(Long id);

    /**
     * 查询博客标签列表
     * 
     * @param blogTag 博客标签
     * @return 博客标签集合
     */
    public List<BlogTag> selectBlogTagList(BlogTag blogTag);

    /**
     * 新增博客标签
     * 
     * @param blogTag 博客标签
     * @return 结果
     */
    public int insertBlogTag(BlogTag blogTag);

    /**
     * 修改博客标签
     * 
     * @param blogTag 博客标签
     * @return 结果
     */
    public int updateBlogTag(BlogTag blogTag);

    /**
     * 删除博客标签
     * 
     * @param id 博客标签主键
     * @return 结果
     */
    public int deleteBlogTagById(Long id);

    /**
     * 批量删除博客标签
     * 
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteBlogTagByIds(Long[] ids);
}
