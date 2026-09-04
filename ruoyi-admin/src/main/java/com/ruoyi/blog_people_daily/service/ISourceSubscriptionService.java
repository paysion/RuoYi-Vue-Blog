package com.ruoyi.blog_people_daily.service;

import java.util.List;
import java.util.Set;
import com.ruoyi.blog_people_daily.domain.BlogSourceSubscription;
import com.ruoyi.blog_people_daily.provider.Provider;

/**
 * 订阅源管理 服务层
 *
 * <p>负责订阅元数据（启停/备注/排序）的读写，以及把代码里的 {@link Provider} 集合
 * 同步进订阅表（幂等，缺省启用）。
 *
 * @author ruoyi
 */
public interface ISourceSubscriptionService
{
    /**
     * 查询订阅源
     *
     * @param id 订阅源主键
     * @return 订阅源
     */
    public BlogSourceSubscription selectBlogSourceSubscriptionById(Long id);

    /**
     * 查询订阅源列表
     *
     * @param blogSourceSubscription 订阅源
     * @return 订阅源集合
     */
    public List<BlogSourceSubscription> selectBlogSourceSubscriptionList(BlogSourceSubscription blogSourceSubscription);

    /**
     * 修改订阅源（备注/排序）
     *
     * @param blogSourceSubscription 订阅源
     * @return 结果
     */
    public int updateBlogSourceSubscription(BlogSourceSubscription blogSourceSubscription);

    /**
     * 修改订阅源启停状态
     *
     * @param id 订阅源主键
     * @param status 目标状态（0启用 1停用）
     * @return 结果
     */
    public int changeStatus(Long id, String status);

    /**
     * 把代码中的 {@link Provider} 集合同步进订阅表：缺失的来源新增并默认启用，已存在的保持现状。
     * 幂等，支撑「新增 Provider 即加即生效」。
     *
     * @param providers 全部 Provider
     * @return 新落库的来源数
     */
    public int syncProvidersFromCode(List<Provider> providers);

    /**
     * 查询全部已启用来源唯一键，供 {@code SourceManager} 运行时过滤
     *
     * @return 启用来源键集合
     */
    public Set<String> selectEnabledSourceKeys();
}