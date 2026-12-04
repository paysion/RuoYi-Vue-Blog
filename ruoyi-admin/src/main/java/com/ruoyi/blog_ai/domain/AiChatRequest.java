package com.ruoyi.blog_ai.domain;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * AI 写作问答请求。
 */
@Data
public class AiChatRequest
{
    @NotBlank(message = "问题不能为空")
    @Size(max = 2000, message = "问题不能超过 2000 字符")
    private String question;

    @Size(max = 200, message = "文章标题不能超过 200 字符")
    private String title;

    @Size(max = 100, message = "模块名称不能超过 100 字符")
    private String categoryName;

    @Size(max = 100000, message = "文章上下文不能超过 100000 字符")
    private String context;

    @Valid
    @Size(max = 8, message = "最多携带 8 条历史消息")
    private List<AiHistoryMessage> history;
}
