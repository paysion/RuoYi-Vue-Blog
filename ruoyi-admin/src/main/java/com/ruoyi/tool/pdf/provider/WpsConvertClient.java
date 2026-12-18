package com.ruoyi.tool.pdf.provider;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.tool.pdf.config.PdfConvertProperties;

/**
 * WPS PDF 转 docx 客户端。
 */
@Component
public class WpsConvertClient
{
    private static final Logger log = LoggerFactory.getLogger(WpsConvertClient.class);
    private static final String CONTENT_TYPE = "application/json";
    private static final String SUBMIT_PATH = "/api/developer/v1/office/pdf/convert/to/docx";
    private static final String TASK_PATH = "/api/developer/v1/tasks/convert/to/docx/";

    private final PdfConvertProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public WpsConvertClient(PdfConvertProperties properties)
    {
        this.properties = properties;
        this.objectMapper = new ObjectMapper();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(properties.getConnectTimeoutMs()))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public String submit(String sourceUrl, Integer pageBegin, Integer pageEnd, boolean textUnify)
    {
        ensureConfigured();
        try
        {
            ObjectNode body = objectMapper.createObjectNode();
            body.put("url", sourceUrl);
            if (pageBegin != null && pageEnd != null)
            {
                body.put("page_num_begin", pageBegin);
                body.put("page_num_end", pageEnd);
            }
            body.put("text_unify", textUnify);

            String bodyText = objectMapper.writeValueAsString(body);
            HttpResponse<String> response = sendPost(SUBMIT_PATH, bodyText);
            JsonNode root = parseResponse(response, "WPS 提交转换失败");
            String taskId = root.path("data").path("task_id").asText("");
            if (taskId.isBlank())
            {
                throw new WpsApiException(null, "WPS 未返回转换任务 ID");
            }
            return taskId;
        }
        catch (WpsApiException e)
        {
            throw e;
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            throw new ServiceException("提交 WPS 转换任务已取消");
        }
        catch (Exception e)
        {
            log.warn("提交 WPS 转换任务失败: {}", e.getMessage());
            throw new ServiceException("提交 WPS 转换任务失败，请稍后重试");
        }
    }

    public WpsTaskResult query(String taskId)
    {
        ensureConfigured();
        String path = TASK_PATH + taskId;
        try
        {
            String contentMd5 = WpsSignatureUtils.md5Hex(path);
            String date = WpsSignatureUtils.date(Instant.now());
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(normalizedBaseUrl() + path))
                    .timeout(Duration.ofMillis(properties.getReadTimeoutMs()))
                    .header("Date", date)
                    .header("Content-Md5", contentMd5)
                    .header("Content-Type", CONTENT_TYPE)
                    .header("Authorization", WpsSignatureUtils.authorization(
                            properties.getAppId(), properties.getAppSecret(), contentMd5, CONTENT_TYPE, date))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode root = parseResponse(response, "查询 WPS 转换结果失败");
            JsonNode data = root.path("data");
            return new WpsTaskResult(
                    intOrNull(data.path("status")),
                    intOrNull(data.path("progress")),
                    firstText(data.path("errMsgs"), data.path("message")),
                    textOrNull(data.path("download_url")),
                    intOrNull(data.path("page_count")),
                    data.path("duration").isNumber() ? data.path("duration").asDouble() : null);
        }
        catch (WpsApiException e)
        {
            throw e;
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            throw new ServiceException("WPS 转换查询已取消");
        }
        catch (Exception e)
        {
            throw new ServiceException("查询 WPS 转换结果失败，请稍后重试");
        }
    }

    public long download(String downloadUrl, Path target)
    {
        if (downloadUrl == null || downloadUrl.isBlank())
        {
            throw new ServiceException("WPS 转换结果下载地址为空");
        }
        try
        {
            URI uri = URI.create(downloadUrl);
            if (!"https".equalsIgnoreCase(uri.getScheme()) && !"http".equalsIgnoreCase(uri.getScheme()))
            {
                throw new ServiceException("WPS 转换结果下载地址无效");
            }
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(uri)
                    .timeout(Duration.ofMillis(properties.getReadTimeoutMs()))
                    .GET()
                    .build();
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() < 200 || response.statusCode() >= 300)
            {
                try (InputStream ignored = response.body())
                {
                    throw new ServiceException("下载 WPS 转换结果失败，HTTP " + response.statusCode());
                }
            }
            Files.createDirectories(target.getParent());
            try (InputStream input = response.body())
            {
                Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return Files.size(target);
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            throw new ServiceException("下载 WPS 转换结果已取消");
        }
        catch (IOException e)
        {
            log.warn("下载 WPS 转换结果失败: {}", e.getMessage());
            throw new ServiceException("下载 WPS 转换结果失败，请稍后重试");
        }
    }

    private HttpResponse<String> sendPost(String path, String bodyText) throws IOException, InterruptedException
    {
        String contentMd5 = WpsSignatureUtils.md5Hex(bodyText);
        String date = WpsSignatureUtils.date(Instant.now());
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(normalizedBaseUrl() + path))
                .timeout(Duration.ofMillis(properties.getReadTimeoutMs()))
                .header("Date", date)
                .header("Content-Md5", contentMd5)
                .header("Content-Type", CONTENT_TYPE)
                .header("Authorization", WpsSignatureUtils.authorization(
                        properties.getAppId(), properties.getAppSecret(), contentMd5, CONTENT_TYPE, date))
                .POST(HttpRequest.BodyPublishers.ofString(bodyText))
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode parseResponse(HttpResponse<String> response, String fallbackMessage) throws IOException
    {
        JsonNode root = null;
        if (response.body() != null && !response.body().isBlank())
        {
            root = objectMapper.readTree(response.body());
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300)
        {
            if (root != null && root.path("code").isNumber())
            {
                throw new WpsApiException(root.path("code").asInt(), apiMessage(root, fallbackMessage));
            }
            throw new ServiceException(fallbackMessage + "，HTTP " + response.statusCode());
        }
        if (root == null)
        {
            throw new ServiceException(fallbackMessage + "，WPS 返回空响应");
        }
        int code = root.path("code").asInt(-1);
        if (code != 0)
        {
            throw new WpsApiException(code, apiMessage(root, fallbackMessage));
        }
        return root;
    }

    private String apiMessage(JsonNode root, String fallbackMessage)
    {
        String message = firstText(root.path("message"), root.path("msg"), root.path("data").path("message"));
        if (message == null)
        {
            message = fallbackMessage;
        }
        return switch (root.path("code").asInt(-1))
        {
            case 10001 -> "WPS 转换参数无效：" + message;
            case 10002 -> "WPS 转换服务超时，请稍后重试";
            case 30002 -> "WPS 接口调用过于频繁，请稍后重试";
            case 30003 -> "WPS 请求签名校验失败，请检查 AppID 和 AppSecret";
            case 30008 -> "PDF 文件超过 WPS 当前应用允许的大小";
            case 30009 -> "WPS 无法下载源文件，请检查公网 PDF 地址";
            case 30010 -> "WPS 转换任务过多，请稍后重试";
            default -> message;
        };
    }

    private String firstText(JsonNode... nodes)
    {
        for (JsonNode node : nodes)
        {
            String value = textOrNull(node);
            if (value != null)
            {
                return value;
            }
        }
        return null;
    }

    private String textOrNull(JsonNode node)
    {
        if (node == null || node.isMissingNode() || node.isNull())
        {
            return null;
        }
        String value = node.asText("").trim();
        return value.isEmpty() ? null : value;
    }

    private Integer intOrNull(JsonNode node)
    {
        return node != null && node.isNumber() ? node.asInt() : null;
    }

    private String normalizedBaseUrl()
    {
        return properties.getBaseUrl().replaceAll("/+$", "");
    }

    private void ensureConfigured()
    {
        if (!properties.isEnabled())
        {
            throw new ServiceException("PDF 转 Word 服务已停用");
        }
        if (!properties.isConfigured())
        {
            throw new ServiceException("PDF 转 Word 服务尚未配置 WPS AppID/AppSecret");
        }
    }
}
