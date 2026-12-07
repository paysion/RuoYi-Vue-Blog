package com.ruoyi.blog_ai.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 写作助手配置。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class BlogAiConfig extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 固定配置 ID。 */
    private Long id;

    /** 是否启用（0 启用 1 停用）。 */
    private String enabled;

    /** DeepSeek API Key。 */
    private String apiKey;

    /** DeepSeek API 基础地址。 */
    private String baseUrl;

    /** 使用的模型。 */
    private String model;

    /** 建立连接超时时间（毫秒）。 */
    private Integer connectTimeout;

    /** 单次请求超时时间（毫秒）。 */
    private Integer readTimeout;

    /** 单次最多发送给模型的上下文字符数。 */
    private Integer maxContextChars;

    /** 最多带入的历史消息数。 */
    private Integer maxHistoryMessages;

    /** 摘要最大输出 token 数。 */
    private Integer summaryMaxTokens;

    /** 问答最大输出 token 数。 */
    private Integer chatMaxTokens;

    /** 每个用户每分钟最多生成摘要次数。 */
    private Integer summaryRequestsPerMinute;

    /** 每个用户每分钟最多问答次数。 */
    private Integer chatRequestsPerMinute;

    public static BlogAiConfig defaults()
    {
        BlogAiConfig config = new BlogAiConfig();
        config.setId(1L);
        config.setEnabled("0");
        config.setApiKey("");
        config.setBaseUrl("https://api.deepseek.com");
        config.setModel("deepseek-chat");
        config.setConnectTimeout(10000);
        config.setReadTimeout(60000);
        config.setMaxContextChars(30000);
        config.setMaxHistoryMessages(6);
        config.setSummaryMaxTokens(1000);
        config.setChatMaxTokens(4096);
        config.setSummaryRequestsPerMinute(60);
        config.setChatRequestsPerMinute(60);
        return config;
    }
}
