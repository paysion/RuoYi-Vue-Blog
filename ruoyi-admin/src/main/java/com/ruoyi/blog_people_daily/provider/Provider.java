package com.ruoyi.blog_people_daily.provider;

import java.util.List;

/**
 * 官媒时评栏目 数据源 Provider 接口。
 *
 * <p>每个官媒来源实现一个 Provider，内部负责「定位自己的官方栏目页 / 数字报评论版」并
 * 解析成统一的 {@link NormalizedEntry}。栏目身份（版名/栏目名，而非版号）在实现内部固定，
 * 从而彻底避免「报纸版号漂移」导致的抓取错位。
 *
 * <p>新增来源 = 新增一个 Provider 实现（自动被 {@link SourceManager} 收集加载）。
 *
 * @author ruoyi
 */
public interface Provider
{
    /**
     * 来源·栏目名，用于日志与统计、管理端展示，如 "人民日报·评论"、"半月谈·评论"
     *
     * @return 来源名（可展示、可随文案调整）
     */
    String sourceName();

    /**
     * 来源稳定标识，用于订阅表关联与启停匹配，如 "people_comment"、"banyuetan_comment"。
     *
     * <p>与 {@link #sourceName()} 不同，此值必须稳定唯一、不可随展示文案变动
     * （{@link SourceManager} 运行时按它过滤启停状态），一旦发布不可轻易更改。
     *
     * @return 来源唯一键
     */
    String sourceKey();

    /**
     * 抓取并归一化本来源的最新文章
     *
     * @return 归一化后的文章条目；为空表示本批无新内容（周末停刊等），不抛异常
     */
    List<NormalizedEntry> resolve();
}