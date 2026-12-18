package com.ruoyi.blog.ai.controller;

import com.ruoyi.blog.ai.domain.BlogAiConfigRequest;
import com.ruoyi.blog.ai.domain.AiChatRequest;
import com.ruoyi.blog.ai.domain.AiSummaryRequest;
import com.ruoyi.blog.ai.service.IBlogAiConfigService;
import com.ruoyi.blog.ai.service.IBlogAiService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

/**
 * 博客 AI 写作助手接口。
 */
@RestController
@RequestMapping("/blog/ai")
@RequiredArgsConstructor
public class BlogAiController extends BaseController
{
    private final IBlogAiService blogAiService;
    private final IBlogAiConfigService configService;

    @GetMapping("/config")
    @PreAuthorize("@ss.hasPermi('blog_ai:config:query')")
    public AjaxResult getConfig()
    {
        return success(configService.getAdminConfig());
    }

    @PutMapping("/config")
    @PreAuthorize("@ss.hasPermi('blog_ai:config:edit')")
    @Log(title = "AI 助手设置", businessType = BusinessType.UPDATE, isSaveRequestData = false, isSaveResponseData = false)
    public AjaxResult updateConfig(@Validated @RequestBody BlogAiConfigRequest request)
    {
        return success(configService.updateConfig(request, getUsername()));
    }

    @PostMapping("/summary")
    @PreAuthorize("@ss.hasAnyPermi('blog_article:article:add,blog_article:article:edit')")
    public AjaxResult summary(@Validated @RequestBody AiSummaryRequest request)
    {
        String content = blogAiService.generateSummary(request, SecurityUtils.getUserId());
        return AjaxResult.success("摘要生成成功").put("content", content);
    }

    @PostMapping("/chat")
    @PreAuthorize("@ss.hasAnyPermi('blog_article:article:add,blog_article:article:edit')")
    public AjaxResult chat(@Validated @RequestBody AiChatRequest request)
    {
        String content = blogAiService.chat(request, SecurityUtils.getUserId());
        return AjaxResult.success().put("content", content);
    }

    @PostMapping(value = "/chat-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@ss.hasAnyPermi('blog_article:article:add,blog_article:article:edit')")
    public AjaxResult chatWithImage(
            @Valid @RequestPart("request") AiChatRequest request,
            @RequestPart("file") MultipartFile file)
    {
        String content = blogAiService.chatWithImage(file, request, SecurityUtils.getUserId());
        return AjaxResult.success().put("content", content);
    }
}
