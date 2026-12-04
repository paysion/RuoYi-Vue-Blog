package com.ruoyi.blog_ai.service.impl;

import com.ruoyi.blog_ai.domain.BlogAiConfig;
import com.ruoyi.blog_ai.domain.BlogAiConfigRequest;
import com.ruoyi.blog_ai.domain.vo.BlogAiConfigVO;
import com.ruoyi.blog_ai.mapper.BlogAiConfigMapper;
import com.ruoyi.blog_ai.service.IBlogAiConfigService;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * AI 写作助手配置服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BlogAiConfigServiceImpl implements IBlogAiConfigService
{
    private final BlogAiConfigMapper configMapper;

    @Override
    public BlogAiConfigVO getAdminConfig()
    {
        return toView(loadConfig());
    }

    @Override
    public BlogAiConfig getRuntimeConfig()
    {
        return loadConfig();
    }

    @Override
    @Transactional
    public BlogAiConfigVO updateConfig(BlogAiConfigRequest request, String username)
    {
        BlogAiConfig current = loadConfig();
        BlogAiConfig config = BlogAiConfig.defaults();
        config.setCreateBy(current.getCreateBy());
        config.setCreateTime(current.getCreateTime());
        config.setUpdateBy(username);

        config.setEnabled(request.getEnabled());
        config.setBaseUrl(request.getBaseUrl().trim().replaceAll("/+$", ""));
        config.setModel(request.getModel().trim());
        config.setConnectTimeout(request.getConnectTimeout());
        config.setReadTimeout(request.getReadTimeout());
        config.setMaxContextChars(request.getMaxContextChars());
        config.setMaxHistoryMessages(request.getMaxHistoryMessages());
        config.setSummaryMaxTokens(request.getSummaryMaxTokens());
        config.setChatMaxTokens(request.getChatMaxTokens());
        config.setSummaryRequestsPerMinute(request.getSummaryRequestsPerMinute());
        config.setChatRequestsPerMinute(request.getChatRequestsPerMinute());

        if (Boolean.TRUE.equals(request.getClearApiKey()))
        {
            config.setApiKey("");
        }
        else if (StringUtils.isNotBlank(request.getApiKey())
                && !request.getApiKey().contains("****"))
        {
            config.setApiKey(request.getApiKey().trim());
        }
        else
        {
            config.setApiKey(current.getApiKey());
        }

        validateBaseUrl(config.getBaseUrl());
        try
        {
            configMapper.upsertBlogAiConfig(config);
        }
        catch (DataAccessException e)
        {
            log.error("保存 AI 助手配置失败", e);
            throw tableNotInitialized();
        }
        return toView(loadConfig());
    }

    private BlogAiConfig loadConfig()
    {
        try
        {
            BlogAiConfig config = configMapper.selectBlogAiConfig();
            if (config == null)
            {
                return BlogAiConfig.defaults();
            }
            normalizeRuntimeConfig(config);
            return config;
        }
        catch (DataAccessException e)
        {
            log.error("读取 AI 助手配置失败", e);
            throw tableNotInitialized();
        }
    }

    private void normalizeRuntimeConfig(BlogAiConfig config)
    {
        BlogAiConfig defaults = BlogAiConfig.defaults();
        config.setId(1L);
        config.setEnabled(StringUtils.isBlank(config.getEnabled()) ? defaults.getEnabled() : config.getEnabled());
        config.setApiKey(StringUtils.trimToEmpty(config.getApiKey()));
        config.setBaseUrl(StringUtils.isBlank(config.getBaseUrl()) ? defaults.getBaseUrl() : config.getBaseUrl().trim());
        config.setModel(StringUtils.isBlank(config.getModel()) ? defaults.getModel() : config.getModel().trim());
        config.setConnectTimeout(valueOrDefault(config.getConnectTimeout(), defaults.getConnectTimeout()));
        config.setReadTimeout(valueOrDefault(config.getReadTimeout(), defaults.getReadTimeout()));
        config.setMaxContextChars(valueOrDefault(config.getMaxContextChars(), defaults.getMaxContextChars()));
        config.setMaxHistoryMessages(valueOrDefault(config.getMaxHistoryMessages(), defaults.getMaxHistoryMessages()));
        config.setSummaryMaxTokens(valueOrDefault(config.getSummaryMaxTokens(), defaults.getSummaryMaxTokens()));
        config.setChatMaxTokens(valueOrDefault(config.getChatMaxTokens(), defaults.getChatMaxTokens()));
        config.setSummaryRequestsPerMinute(valueOrDefault(
                config.getSummaryRequestsPerMinute(), defaults.getSummaryRequestsPerMinute()));
        config.setChatRequestsPerMinute(valueOrDefault(
                config.getChatRequestsPerMinute(), defaults.getChatRequestsPerMinute()));
    }

    private BlogAiConfigVO toView(BlogAiConfig config)
    {
        BlogAiConfigVO view = new BlogAiConfigVO();
        view.setEnabled(config.getEnabled());
        view.setApiKeyConfigured(StringUtils.isNotBlank(config.getApiKey()));
        view.setApiKeyMasked(maskApiKey(config.getApiKey()));
        view.setBaseUrl(config.getBaseUrl());
        view.setModel(config.getModel());
        view.setConnectTimeout(config.getConnectTimeout());
        view.setReadTimeout(config.getReadTimeout());
        view.setMaxContextChars(config.getMaxContextChars());
        view.setMaxHistoryMessages(config.getMaxHistoryMessages());
        view.setSummaryMaxTokens(config.getSummaryMaxTokens());
        view.setChatMaxTokens(config.getChatMaxTokens());
        view.setSummaryRequestsPerMinute(config.getSummaryRequestsPerMinute());
        view.setChatRequestsPerMinute(config.getChatRequestsPerMinute());
        view.setUpdateBy(config.getUpdateBy());
        view.setUpdateTime(config.getUpdateTime());
        return view;
    }

    private String maskApiKey(String apiKey)
    {
        if (StringUtils.isBlank(apiKey))
        {
            return "";
        }
        if (apiKey.length() <= 8)
        {
            return "****";
        }
        return apiKey.substring(0, 3) + "****" + apiKey.substring(apiKey.length() - 4);
    }

    private void validateBaseUrl(String baseUrl)
    {
        if (!baseUrl.startsWith("http://") && !baseUrl.startsWith("https://"))
        {
            throw new ServiceException("API 地址必须以 http:// 或 https:// 开头");
        }
    }

    private Integer valueOrDefault(Integer value, Integer defaultValue)
    {
        return value == null ? defaultValue : value;
    }

    private ServiceException tableNotInitialized()
    {
        return new ServiceException("AI 配置表尚未初始化，请先执行 sql/upgrade_blog_ai_config.sql");
    }
}
