package com.ruoyi.blog_ai.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ruoyi.blog_ai.domain.BlogAiConfig;
import com.ruoyi.blog_ai.domain.AiHistoryMessage;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.List;

/**
 * DeepSeek Chat Completions 客户端。
 */
@Slf4j
@Component
public class DeepSeekProvider
{
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    public String complete(List<AiHistoryMessage> messages, int maxTokens, double temperature, BlogAiConfig config)
    {
        if (!"0".equals(config.getEnabled()))
        {
            throw new ServiceException("AI 写作助手已停用");
        }
        if (StringUtils.isBlank(config.getApiKey()))
        {
            throw new ServiceException("AI 服务尚未配置 API Key，请先到后台 AI 助手设置中填写");
        }

        try
        {
            ObjectNode body = OBJECT_MAPPER.createObjectNode();
            body.put("model", config.getModel());
            body.put("stream", false);
            body.put("temperature", temperature);
            body.put("max_tokens", maxTokens);

            ArrayNode messageNodes = body.putArray("messages");
            for (AiHistoryMessage message : messages)
            {
                ObjectNode messageNode = messageNodes.addObject();
                messageNode.put("role", message.getRole());
                messageNode.put("content", message.getContent());
            }

            HttpClient httpClient = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofMillis(config.getConnectTimeout()))
                    .build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(buildChatUrl(config.getBaseUrl())))
                    .timeout(Duration.ofMillis(config.getReadTimeout()))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .header("Authorization", "Bearer " + config.getApiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(OBJECT_MAPPER.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300)
            {
                log.warn("DeepSeek API returned status {}: {}", response.statusCode(), truncate(response.body(), 800));
                throw mapHttpError(response.statusCode());
            }

            JsonNode root = OBJECT_MAPPER.readTree(response.body());
            String content = root.path("choices").path(0).path("message").path("content").asText("");
            if (StringUtils.isBlank(content))
            {
                throw new ServiceException("AI 没有返回有效内容，请稍后重试");
            }
            return content.trim();
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            throw new ServiceException("AI 请求已取消，请稍后重试");
        }
        catch (HttpTimeoutException e)
        {
            throw new ServiceException("AI 服务响应超时，请稍后重试");
        }
        catch (Exception e)
        {
            log.error("调用 DeepSeek API 失败", e);
            throw new ServiceException("AI 服务暂时不可用，请稍后重试");
        }
    }

    private String buildChatUrl(String baseUrl)
    {
        return baseUrl.replaceAll("/+$", "") + "/chat/completions";
    }

    private ServiceException mapHttpError(int statusCode)
    {
        if (statusCode == 401 || statusCode == 403)
        {
            return new ServiceException("DeepSeek API Key 无效或没有访问权限");
        }
        if (statusCode == 429)
        {
            return new ServiceException("AI 服务调用过于频繁，请稍后再试");
        }
        return new ServiceException("AI 服务暂时不可用，请稍后重试");
    }

    private String truncate(String value, int maxLength)
    {
        if (value == null || value.length() <= maxLength)
        {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
