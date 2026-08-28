package com.ruoyi.utils;

import java.io.StringReader;
import java.util.Collections;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import com.rometools.rome.feed.module.Module;
import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.modules.content.ContentModule;

/**
 * RSS / Atom Feed 解析工具类
 *
 * <p>基于 Rome（com.rometools:rome + rome-modules）解析 RSSHub 等订阅源，
 * 提供「XML → 条目列表」「正文（content:encoded）提取」「摘要生成」等通用能力。
 * 供「人民时评」「半月谈」等定时抓取模块复用，避免解析逻辑重复。
 *
 * @author ruoyi
 */
@Component
public class FeedUtils
{
    private static final Logger log = LoggerFactory.getLogger(FeedUtils.class);

    /** 摘要截断长度（字符） */
    private static final int SUMMARY_MAX_LENGTH = 200;

    /**
     * 解析 RSS / Atom XML 字符串为条目列表
     *
     * @param xml feed 原始 XML 文本
     * @return 条目集合；解析失败或内容为空时返回空列表（不抛异常，由调用方决定重试语义）
     */
    public List<SyndEntry> parseEntries(String xml)
    {
        if (xml == null || xml.trim().isEmpty())
        {
            return Collections.emptyList();
        }
        try
        {
            SyndFeedInput input = new SyndFeedInput();
            SyndFeed feed = input.build(new StringReader(xml));
            List<SyndEntry> entries = feed.getEntries();
            return entries == null ? Collections.emptyList() : entries;
        }
        catch (Exception e)
        {
            log.error("[FeedUtils] RSS 解析失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * 读取条目正文：优先 content:encoded（rome-modules ContentModule），回退到 description
     *
     * @param entry feed 条目
     * @return 正文 HTML 字符串；无正文返回空串
     */
    @SuppressWarnings("unchecked")
    public String readContent(SyndEntry entry)
    {
        Module module = entry.getModule(ContentModule.URI);
        if (module instanceof ContentModule)
        {
            List<String> contents = ((ContentModule) module).getContents();
            if (contents != null && !contents.isEmpty())
            {
                return String.join("", contents);
            }
        }
        if (entry.getDescription() != null && entry.getDescription().getValue() != null)
        {
            return entry.getDescription().getValue();
        }
        return "";
    }

    /**
     * 生成摘要：优先 description 纯文本（去 HTML 标签），无则截断正文纯文本到 200 字
     *
     * @param entry   feed 条目
     * @param content 已提取的正文 HTML
     * @return 纯文本摘要
     */
    public String buildSummary(SyndEntry entry, String content)
    {
        String desc = (entry.getDescription() != null) ? entry.getDescription().getValue() : null;
        String text;
        if (desc != null && !desc.isEmpty())
        {
            text = stripHtml(desc);
        }
        else
        {
            text = content == null ? "" : stripHtml(content);
        }
        return text.length() > SUMMARY_MAX_LENGTH ? text.substring(0, SUMMARY_MAX_LENGTH) : text;
    }

    /**
     * 去除 HTML 标签并压缩空白
     *
     * @param html 原始 HTML 文本
     * @return 纯文本
     */
    private String stripHtml(String html)
    {
        if (html == null)
        {
            return "";
        }
        return html.replaceAll("<[^>]+>", "").replaceAll("\\s+", " ").trim();
    }
}
