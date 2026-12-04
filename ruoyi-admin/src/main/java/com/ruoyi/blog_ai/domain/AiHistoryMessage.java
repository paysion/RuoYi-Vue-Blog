package com.ruoyi.blog_ai.domain;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 对话历史消息。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiHistoryMessage
{
    @Pattern(regexp = "user|assistant", message = "消息角色不合法")
    private String role;

    @Size(max = 4000, message = "单条历史消息不能超过 4000 字符")
    private String content;
}
