package com.ruoyi.blog_ai.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

/**
 * AI 写作助手后台配置展示对象。
 */
@Data
public class BlogAiConfigVO
{
    private String enabled;
    private Boolean apiKeyConfigured;
    private String apiKeyMasked;
    private String baseUrl;
    private String model;
    private Integer connectTimeout;
    private Integer readTimeout;
    private Integer maxContextChars;
    private Integer maxHistoryMessages;
    private Integer summaryMaxTokens;
    private Integer chatMaxTokens;
    private Integer summaryRequestsPerMinute;
    private Integer chatRequestsPerMinute;
    private String updateBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
}
