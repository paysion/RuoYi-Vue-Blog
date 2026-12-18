package com.ruoyi.study.shenlun.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.study.shenlun.mapper.ShenlunArticleMapper;
import com.ruoyi.study.shenlun.domain.ShenlunArticle;
import com.ruoyi.study.shenlun.service.IShenlunArticleService;

/**
 * 申论文章Service业务层处理
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Service
public class ShenlunArticleServiceImpl implements IShenlunArticleService
{
    @Autowired
    private ShenlunArticleMapper shenlunArticleMapper;

    /**
     * 查询申论文章
     *
     * @param id 文章主键
     * @return 申论文章
     */
    @Override
    public ShenlunArticle selectShenlunArticleById(Long id)
    {
        return shenlunArticleMapper.selectShenlunArticleById(id);
    }

    /**
     * 查询申论文章列表
     *
     * @param shenlunArticle 申论文章
     * @return 申论文章集合
     */
    @Override
    public List<ShenlunArticle> selectShenlunArticleList(ShenlunArticle shenlunArticle)
    {
        return shenlunArticleMapper.selectShenlunArticleList(shenlunArticle);
    }

    /**
     * 新增申论文章
     *
     * @param shenlunArticle 申论文章
     * @return 结果
     */
    @Override
    public int insertShenlunArticle(ShenlunArticle shenlunArticle)
    {
        shenlunArticle.setCreateTime(DateUtils.getNowDate());
        shenlunArticle.setUpdateTime(DateUtils.getNowDate());
        return shenlunArticleMapper.insertShenlunArticle(shenlunArticle);
    }

    /**
     * 修改申论文章
     *
     * @param shenlunArticle 申论文章
     * @return 结果
     */
    @Override
    public int updateShenlunArticle(ShenlunArticle shenlunArticle)
    {
        shenlunArticle.setUpdateTime(DateUtils.getNowDate());
        return shenlunArticleMapper.updateShenlunArticle(shenlunArticle);
    }

    /**
     * 批量删除申论文章
     *
     * @param ids 需要删除的文章主键集合
     * @return 结果
     */
    @Override
    public int deleteShenlunArticleByIds(Long[] ids)
    {
        return shenlunArticleMapper.deleteShenlunArticleByIds(ids);
    }
}