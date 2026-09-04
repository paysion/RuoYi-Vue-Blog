package com.ruoyi.blog_people_daily.mapper;

import java.util.List;
import com.ruoyi.blog_people_daily.domain.BlogSourceSubscription;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 订阅源Mapper接口
 *
 * @author ruoyi
 * @date 2026-09-03
 */
@Mapper
public interface BlogSourceSubscriptionMapper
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
     * 修改订阅源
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
    public int updateStatus(@Param("id") Long id, @Param("status") String status);

    /**
     * 按来源唯一键幂等新增订阅源（存在则忽略，保持原启停状态）
     *
     * @param sourceKey 来源唯一键
     * @param sourceName 来源展示名
     * @return 结果（0=已存在未插入 1=新插入）
     */
    public int insertIfAbsent(@Param("sourceKey") String sourceKey, @Param("sourceName") String sourceName);

    /**
     * 查询全部已启用的来源唯一键
     *
     * @return 启用来源键集合
     */
    public List<String> selectEnabledSourceKeys();
}