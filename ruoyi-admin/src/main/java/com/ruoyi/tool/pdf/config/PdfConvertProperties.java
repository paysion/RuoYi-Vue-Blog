package com.ruoyi.tool.pdf.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * PDF 转 Word 服务配置。
 */
@Component
@ConfigurationProperties(prefix = "tool.pdf-convert")
public class PdfConvertProperties
{
    private boolean enabled = true;
    private String appId;
    private String appSecret;
    private String baseUrl = "https://solution.wps.cn";
    private String publicBaseUrl;
    private long maxFileSizeBytes = 50L * 1024 * 1024;
    private int connectTimeoutMs = 10000;
    private int readTimeoutMs = 30000;
    private int pollIntervalMs = 3000;
    private int maxPollMinutes = 15;
    private int taskExpireMinutes = 60;
    private int resultRetentionDays = 7;
    private int workerThreads = 2;
    private int maxScanPerRound = 6;

    public boolean isConfigured()
    {
        return appId != null && !appId.isBlank()
                && appSecret != null && !appSecret.isBlank();
    }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getAppId() { return appId; }
    public void setAppId(String appId) { this.appId = appId; }
    public String getAppSecret() { return appSecret; }
    public void setAppSecret(String appSecret) { this.appSecret = appSecret; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getPublicBaseUrl() { return publicBaseUrl; }
    public void setPublicBaseUrl(String publicBaseUrl) { this.publicBaseUrl = publicBaseUrl; }
    public long getMaxFileSizeBytes() { return maxFileSizeBytes; }
    public void setMaxFileSizeBytes(long maxFileSizeBytes) { this.maxFileSizeBytes = maxFileSizeBytes; }
    public int getConnectTimeoutMs() { return connectTimeoutMs; }
    public void setConnectTimeoutMs(int connectTimeoutMs) { this.connectTimeoutMs = connectTimeoutMs; }
    public int getReadTimeoutMs() { return readTimeoutMs; }
    public void setReadTimeoutMs(int readTimeoutMs) { this.readTimeoutMs = readTimeoutMs; }
    public int getPollIntervalMs() { return pollIntervalMs; }
    public void setPollIntervalMs(int pollIntervalMs) { this.pollIntervalMs = pollIntervalMs; }
    public int getMaxPollMinutes() { return maxPollMinutes; }
    public void setMaxPollMinutes(int maxPollMinutes) { this.maxPollMinutes = maxPollMinutes; }
    public int getTaskExpireMinutes() { return taskExpireMinutes; }
    public void setTaskExpireMinutes(int taskExpireMinutes) { this.taskExpireMinutes = taskExpireMinutes; }
    public int getResultRetentionDays() { return resultRetentionDays; }
    public void setResultRetentionDays(int resultRetentionDays) { this.resultRetentionDays = resultRetentionDays; }
    public int getWorkerThreads() { return workerThreads; }
    public void setWorkerThreads(int workerThreads) { this.workerThreads = workerThreads; }
    public int getMaxScanPerRound() { return maxScanPerRound; }
    public void setMaxScanPerRound(int maxScanPerRound) { this.maxScanPerRound = maxScanPerRound; }
}
