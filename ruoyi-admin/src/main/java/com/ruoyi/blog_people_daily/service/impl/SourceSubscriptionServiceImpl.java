package com.ruoyi.blog_people_daily.service.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.blog_people_daily.domain.BlogSourceSubscription;
import com.ruoyi.blog_people_daily.mapper.BlogSourceSubscriptionMapper;
import com.ruoyi.blog_people_daily.provider.Provider;
import com.ruoyi.blog_people_daily.service.ISourceSubscriptionService;

/**
 * 订阅源管理 服务实现
 *
 * @author ruoyi
 */
@Service
public class SourceSubscriptionServiceImpl implements ISourceSubscriptionService
{
    @Autowired
    private BlogSourceSubscriptionMapper subscribeMapper;

    /**
     * 查询订阅源
     *
     * @param id 订阅源主键
     * @return 订阅源
     */
    @Override
    public BlogSourceSubscription selectBlogSourceSubscriptionById(Long id)
    {
        return subscribeMapper.selectBlogSourceSubscriptionById(id);
    }

    /**
     * 查询订阅源列表
     *
     * @param blogSourceSubscription 订阅源
     * @return 订阅源集合
     */
    @Override
    public List<BlogSourceSubscription> selectBlogSourceSubscriptionList(BlogSourceSubscription blogSourceSubscription)
    {
        return subscribeMapper.selectBlogSourceSubscriptionList(blogSourceSubscription);
    }

    /**
     * 修改订阅源（备注/排序）
     *
     * @param blogSourceSubscription 订阅源
     * @return 结果
     */
    @Override
    public int updateBlogSourceSubscription(BlogSourceSubscription blogSourceSubscription)
    {
        blogSourceSubscription.setUpdateTime(DateUtils.getNowDate());
        return subscribeMapper.updateBlogSourceSubscription(blogSourceSubscription);
    }

    /**
     * 修改订阅源启停状态
     *
     * @param id 订阅源主键
     * @param status 目标状态（0启用 1停用）
     * @return 结果
     */
    @Override
    public int changeStatus(Long id, String status)
    {
        return subscribeMapper.updateStatus(id, status);
    }

    /**
     * 把代码中的 {@link Provider} 集合同步进订阅表（幂等，缺省启用）
     *
     * @param providers 全部 Provider
     * @return 新落库的来源数
     */
    @Override
    public int syncProvidersFromCode(List<Provider> providers)
    {
        int inserted = 0;
        for (Provider provider : providers)
        {
            inserted += subscribeMapper.insertIfAbsent(provider.sourceKey(), provider.sourceName());
        }
        return inserted;
    }

    /**
     * 查询全部已启用来源唯一键，供 {@code SourceManager} 运行时过滤
     *
     * @return 启用来源键集合
     */
    @Override
    public Set<String> selectEnabledSourceKeys()
    {
        return new HashSet<>(subscribeMapper.selectEnabledSourceKeys());
    }
}