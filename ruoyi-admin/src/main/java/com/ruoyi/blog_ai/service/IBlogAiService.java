package com.ruoyi.blog_ai.service;

import com.ruoyi.blog_ai.domain.AiChatRequest;
import com.ruoyi.blog_ai.domain.AiSummaryRequest;

/**
 * 博客 AI 写作助手服务。
 */
public interface IBlogAiService
{
    String generateSummary(AiSummaryRequest request, Long userId);

    String chat(AiChatRequest request, Long userId);
}
