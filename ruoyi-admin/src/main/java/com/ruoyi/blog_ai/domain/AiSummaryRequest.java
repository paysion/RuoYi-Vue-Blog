package com.ruoyi.blog_ai.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * AI 文章摘要请求。
 */
@Data
public class AiSummaryRequest
{
    @Size(max = 200, message = "文章标题不能超过 200 字符")
    private String title;

    @Size(max = 100, message = "模块名称不能超过 100 字符")
    private String categoryName;

    @NotBlank(message = "文章正文不能为空")
    @Size(max = 100000, message = "文章正文不能超过 100000 字符")
    private String content;
}
