package com.ruoyi.blog.ai.domain;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * AI 写作助手后台配置请求。
 */
@Data
public class BlogAiConfigRequest
{
    @NotBlank(message = "启用状态不能为空")
    @Pattern(regexp = "[01]", message = "启用状态不合法")
    private String enabled;

    @Size(max = 500, message = "API Key 不能超过 500 个字符")
    private String apiKey;

    /** 显式清除已保存的 API Key。 */
    private Boolean clearApiKey;

    @NotBlank(message = "API 地址不能为空")
    @Size(max = 500, message = "API 地址不能超过 500 个字符")
    private String baseUrl;

    @NotBlank(message = "模型名称不能为空")
    @Size(max = 100, message = "模型名称不能超过 100 个字符")
    private String model;

    @Min(value = 1000, message = "连接超时不能小于 1000 毫秒")
    @Max(value = 30000, message = "连接超时不能超过 30000 毫秒")
    @NotNull(message = "连接超时不能为空")
    private Integer connectTimeout;

    @Min(value = 5000, message = "请求超时不能小于 5000 毫秒")
    @Max(value = 60000, message = "请求超时不能超过 60000 毫秒")
    @NotNull(message = "请求超时不能为空")
    private Integer readTimeout;

    @Min(value = 1000, message = "上下文长度不能小于 1000 字符")
    @Max(value = 100000, message = "上下文长度不能超过 100000 字符")
    @NotNull(message = "上下文长度不能为空")
    private Integer maxContextChars;

    @Min(value = 0, message = "历史消息数不能小于 0")
    @Max(value = 20, message = "历史消息数不能超过 20")
    @NotNull(message = "历史消息数不能为空")
    private Integer maxHistoryMessages;

    @Min(value = 100, message = "摘要 token 数不能小于 100")
    @Max(value = 2000, message = "摘要 token 数不能超过 2000")
    @NotNull(message = "摘要 token 数不能为空")
    private Integer summaryMaxTokens;

    @Min(value = 100, message = "问答 token 数不能小于 100")
    @Max(value = 8000, message = "问答 token 数不能超过 8000")
    @NotNull(message = "问答 token 数不能为空")
    private Integer chatMaxTokens;

    @Min(value = 1, message = "摘要限流次数不能小于 1")
    @Max(value = 120, message = "摘要限流次数不能超过 120")
    @NotNull(message = "摘要限流次数不能为空")
    private Integer summaryRequestsPerMinute;

    @Min(value = 1, message = "问答限流次数不能小于 1")
    @Max(value = 120, message = "问答限流次数不能超过 120")
    @NotNull(message = "问答限流次数不能为空")
    private Integer chatRequestsPerMinute;
}
