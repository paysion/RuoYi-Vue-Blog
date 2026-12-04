package com.ruoyi.blog_ai.mapper;

import com.ruoyi.blog_ai.domain.BlogAiConfig;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 写作助手配置 Mapper。
 */
@Mapper
public interface BlogAiConfigMapper
{
    BlogAiConfig selectBlogAiConfig();

    int upsertBlogAiConfig(BlogAiConfig config);
}
