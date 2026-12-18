package com.ruoyi.blog.article.mapper;

import java.util.List;
import com.ruoyi.blog.article.domain.BlogTag;
import com.ruoyi.blog.article.domain.vo.BlogTagVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 博客标签Mapper接口
 * 
 * @author ruoyi
 * @date 2026-07-24
 */
@Mapper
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
    public int deleteBlogTagByIds(@Param("ids") Long[] ids);

    /**
     * 根据articleIds查询博客标签列表
     * @param articleIds 文章ID列表
     * @return 标签列表
     */
    public List<BlogTagVO> selectTagsByArticleIds(@Param("articleIds") List<Long> articleIds);

    /**
     * 删除文章的所有标签关联
     * @param articleId 文章ID
     * @return 结果
     */
    public int deleteArticleTagsByArticleId(@Param("articleId") Long articleId);

    /**
     * 批量插入文章标签关联
     * @param articleId 文章ID
     * @param tagIds 标签ID列表
     * @return 结果
     */
    public int insertArticleTags(@Param("articleId") Long articleId, @Param("tagIds") List<Long> tagIds);
}
