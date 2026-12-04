package com.ruoyi.blog_ai.service;

import com.ruoyi.blog_ai.domain.BlogAiConfig;
import com.ruoyi.blog_ai.domain.BlogAiConfigRequest;
import com.ruoyi.blog_ai.domain.vo.BlogAiConfigVO;

/**
 * AI 写作助手配置服务。
 */
public interface IBlogAiConfigService
{
    BlogAiConfigVO getAdminConfig();

    BlogAiConfig getRuntimeConfig();

    BlogAiConfigVO updateConfig(BlogAiConfigRequest request, String username);
}
