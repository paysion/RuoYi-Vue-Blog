package com.ruoyi.blog.article.mapper;

import java.util.List;
import com.ruoyi.blog.article.domain.ArticleTagRelation;
import com.ruoyi.blog.article.domain.vo.BlogTagVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 文章标签关联Mapper接口
 *
 * @author ruoyi
 * @date 2026-07-27
 */
@Mapper
public interface ArticleTagRelationMapper
{
    /**
     * 查询文章标签关联
     *
     * @param articleId 文章标签关联主键
     * @return 文章标签关联
     */
    public ArticleTagRelation selectArticleTagRelationByArticleId(Long articleId);

    /**
     * 查询文章标签关联列表
     *
     * @param articleTagRelation 文章标签关联
     * @return 文章标签关联集合
     */
    public List<ArticleTagRelation> selectArticleTagRelationList(ArticleTagRelation articleTagRelation);

    /**
     * 新增文章标签关联（单条）
     *
     * @param articleTagRelation 文章标签关联
     * @return 结果
     */
    public int insertArticleTagRelation(ArticleTagRelation articleTagRelation);

    /**
     * 批量新增文章标签关联
     *
     * @param articleId 文章ID
     * @param tagIds 标签ID列表
     * @return 结果
     */
    public int batchInsertArticleTagRelation(@Param("articleId") Long articleId, @Param("tagIds") List<Long> tagIds);

    /**
     * 修改文章标签关联
     *
     * @param articleTagRelation 文章标签关联
     * @return 结果
     */
    public int updateArticleTagRelation(ArticleTagRelation articleTagRelation);

    /**
     * 根据文章ID删除关联
     *
     * @param articleId 文章ID
     * @return 结果
     */
    public int deleteArticleTagRelationByArticleId(Long articleId);

    /**
     * 批量删除文章标签关联
     *
     * @param articleIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteArticleTagRelationByArticleIds(@Param("ids") Long[] articleIds);

    /**
     * 根据文章ID集合查询标签列表（含标签详情）
     *
     * @param articleIds 文章ID列表
     * @return 标签VO列表
     */
    public List<BlogTagVO> selectTagsByArticleIds(@Param("articleIds") List<Long> articleIds);
}
