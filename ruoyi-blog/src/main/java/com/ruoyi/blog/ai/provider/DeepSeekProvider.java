package com.ruoyi.blog.ai.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ruoyi.blog.ai.domain.BlogAiConfig;
import com.ruoyi.blog.ai.domain.AiHistoryMessage;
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
import java.util.Base64;
import java.util.List;
import java.util.Locale;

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
        validateConfig(config);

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
            return extractAnswer(root);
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

    /**
     * 调用支持视觉理解的模型，结合历史消息回答用户问题。
     */
    public String completeVision(
            String model,
            List<AiHistoryMessage> history,
            String prompt,
            byte[] imageBytes,
            String mediaType,
            int maxTokens,
            double temperature,
            BlogAiConfig config)
    {
        return requestVision(model, history, prompt, imageBytes, mediaType, maxTokens, temperature, config);
    }

    private String requestVision(
            String model,
            List<AiHistoryMessage> history,
            String prompt,
            byte[] imageBytes,
            String mediaType,
            int maxTokens,
            double temperature,
            BlogAiConfig config)
    {
        validateConfig(config);
        if (imageBytes == null || imageBytes.length == 0)
        {
            throw new ServiceException("识别图片不能为空");
        }

        try
        {
            ObjectNode body = OBJECT_MAPPER.createObjectNode();
            body.put("model", model);
            body.put("stream", false);
            body.put("temperature", temperature);
            body.put("max_tokens", maxTokens);

            ArrayNode messageNodes = body.putArray("messages");
            if (history != null)
            {
                for (AiHistoryMessage historyMessage : history)
                {
                    if (historyMessage == null || StringUtils.isBlank(historyMessage.getContent()))
                    {
                        continue;
                    }
                    ObjectNode historyNode = messageNodes.addObject();
                    historyNode.put("role", historyMessage.getRole());
                    historyNode.put("content", historyMessage.getContent());
                }
            }

            ObjectNode messageNode = messageNodes.addObject();
            messageNode.put("role", "user");
            ArrayNode contentNodes = messageNode.putArray("content");

            ObjectNode textNode = contentNodes.addObject();
            textNode.put("type", "text");
            textNode.put("text", prompt);

            ObjectNode imageNode = contentNodes.addObject();
            imageNode.put("type", "image_url");
            ObjectNode imageUrlNode = imageNode.putObject("image_url");
            imageUrlNode.put("url", "data:" + normalizeMediaType(mediaType)
                    + ";base64," + Base64.getEncoder().encodeToString(imageBytes));
            imageUrlNode.put("detail", "original");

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
                log.warn("DeepSeek vision API returned status {}: {}",
                        response.statusCode(), truncate(response.body(), 800));
                throw mapHttpError(response.statusCode());
            }

            JsonNode root = OBJECT_MAPPER.readTree(response.body());
            return extractAnswer(root);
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
            throw new ServiceException("图片识别超时，请压缩图片后重试");
        }
        catch (Exception e)
        {
            log.error("调用 DeepSeek 视觉 API 失败", e);
            throw new ServiceException("图片识别服务暂时不可用，请稍后重试");
        }
    }

    private String buildChatUrl(String baseUrl)
    {
        return baseUrl.replaceAll("/+$", "") + "/chat/completions";
    }

    private String extractAnswer(JsonNode root)
    {
        JsonNode choice = root.path("choices").path(0);
        JsonNode message = choice.path("message");
        String content = extractText(message.path("content"));
        if (StringUtils.isNotBlank(content))
        {
            return content.trim();
        }

        String finishReason = choice.path("finish_reason").asText("");
        int reasoningLength = extractText(message.path("reasoning_content")).length();
        long completionTokens = root.path("usage").path("completion_tokens").asLong(0);
        log.warn("DeepSeek response has no final content: finishReason={}, contentLength={}, "
                        + "reasoningLength={}, completionTokens={}",
                finishReason, content.length(), reasoningLength, completionTokens);

        if ("length".equals(finishReason))
        {
            String messageText = reasoningLength > 0
                    ? "AI 推理过程已达到输出上限，未生成最终回答，请在后台提高最大 token 后重试"
                    : "AI 回答已达到输出上限，请在后台提高最大 token 后重试";
            throw new ServiceException(messageText);
        }
        throw new ServiceException("AI 没有返回有效内容，请稍后重试");
    }

    private String extractText(JsonNode node)
    {
        if (node == null || node.isMissingNode() || node.isNull())
        {
            return "";
        }
        if (node.isTextual())
        {
            return node.asText();
        }
        if (node.isArray())
        {
            StringBuilder text = new StringBuilder();
            for (JsonNode part : node)
            {
                if (part.isTextual())
                {
                    text.append(part.asText());
                    continue;
                }
                JsonNode partText = part.path("text");
                if (partText.isTextual())
                {
                    text.append(partText.asText());
                }
            }
            return text.toString();
        }
        return node.asText("");
    }

    private void validateConfig(BlogAiConfig config)
    {
        if (!"0".equals(config.getEnabled()))
        {
            throw new ServiceException("AI 写作助手已停用");
        }
        if (StringUtils.isBlank(config.getApiKey()))
        {
            throw new ServiceException("AI 服务尚未配置 API Key，请先到后台 AI 助手设置中填写");
        }
    }

    private String normalizeMediaType(String mediaType)
    {
        String normalized = mediaType == null ? "" : mediaType.toLowerCase(Locale.ROOT).trim();
        if ("image/jpg".equals(normalized))
        {
            return "image/jpeg";
        }
        if (!List.of("image/jpeg", "image/png", "image/gif", "image/webp").contains(normalized))
        {
            throw new ServiceException("图片格式不支持识别，请使用 JPG、PNG、GIF 或 WebP");
        }
        return normalized;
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
