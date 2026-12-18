package com.ruoyi.study.shenlun.mapper;

import java.util.List;
import com.ruoyi.study.shenlun.domain.ShenlunArticle;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 申论文章Mapper接口
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Mapper
public interface ShenlunArticleMapper
{
    /**
     * 查询申论文章
     *
     * @param id 文章主键
     * @return 申论文章
     */
    public ShenlunArticle selectShenlunArticleById(Long id);

    /**
     * 查询申论文章列表
     *
     * @param shenlunArticle 申论文章
     * @return 申论文章集合
     */
    public List<ShenlunArticle> selectShenlunArticleList(ShenlunArticle shenlunArticle);

    /**
     * 新增申论文章
     *
     * @param shenlunArticle 申论文章
     * @return 结果
     */
    public int insertShenlunArticle(ShenlunArticle shenlunArticle);

    /**
     * 修改申论文章
     *
     * @param shenlunArticle 申论文章
     * @return 结果
     */
    public int updateShenlunArticle(ShenlunArticle shenlunArticle);

    /**
     * 删除申论文章
     *
     * @param id 文章主键
     * @return 结果
     */
    public int deleteShenlunArticleById(Long id);

    /**
     * 批量删除申论文章
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteShenlunArticleByIds(@Param("ids") Long[] ids);
}