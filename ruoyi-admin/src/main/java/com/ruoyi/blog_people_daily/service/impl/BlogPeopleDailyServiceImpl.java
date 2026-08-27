package com.ruoyi.blog_people_daily.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.blog_people_daily.domain.BlogPeopleDaily;
import com.ruoyi.blog_people_daily.mapper.BlogPeopleDailyMapper;
import com.ruoyi.blog_people_daily.service.IBlogPeopleDailyService;
import com.ruoyi.common.utils.DateUtils;

/**
 * 人民日报时评 服务实现
 *
 * @author ruoyi
 */
@Service
public class BlogPeopleDailyServiceImpl implements IBlogPeopleDailyService
{
    @Autowired
    private BlogPeopleDailyMapper blogPeopleDailyMapper;

    /**
     * 查询人民日报时评列表
     */
    @Override
    public List<BlogPeopleDaily> selectBlogPeopleDailyList(BlogPeopleDaily query)
    {
        return blogPeopleDailyMapper.selectBlogPeopleDailyList(query);
    }

    /**
     * 按ID查询人民日报时评（阅读数+1）
     */
    @Override
    public BlogPeopleDaily selectBlogPeopleDailyById(Long id)
    {
        blogPeopleDailyMapper.incrViewCount(id);
        return blogPeopleDailyMapper.selectBlogPeopleDailyById(id);
    }

    /**
     * 按 source_url 去重新增：预检 + 唯一索引兜底
     */
    @Override
    public int insertIfAbsent(BlogPeopleDaily article)
    {
        if (blogPeopleDailyMapper.selectCountBySourceUrl(article.getSourceUrl()) > 0)
        {
            return 0;
        }
        article.setFetchTime(DateUtils.getNowDate());
        article.setCreateTime(DateUtils.getNowDate());
        return blogPeopleDailyMapper.insertBlogPeopleDaily(article);
    }
}
