package com.ruoyi.blog.ai.service;

import com.ruoyi.blog.ai.domain.BlogAiConfig;
import com.ruoyi.blog.ai.domain.BlogAiConfigRequest;
import com.ruoyi.blog.ai.domain.vo.BlogAiConfigVO;

/**
 * AI 写作助手配置服务。
 */
public interface IBlogAiConfigService
{
    BlogAiConfigVO getAdminConfig();

    BlogAiConfig getRuntimeConfig();

    BlogAiConfigVO updateConfig(BlogAiConfigRequest request, String username);
}
