package com.ruoyi.blog.ai.service;

import com.ruoyi.blog.ai.domain.AiChatRequest;
import com.ruoyi.blog.ai.domain.AiSummaryRequest;
import org.springframework.web.multipart.MultipartFile;

/**
 * 博客 AI 写作助手服务。
 */
public interface IBlogAiService
{
    String generateSummary(AiSummaryRequest request, Long userId);

    String chat(AiChatRequest request, Long userId);

    String chatWithImage(MultipartFile file, AiChatRequest request, Long userId);
}
