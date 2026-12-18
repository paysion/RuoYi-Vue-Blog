package com.ruoyi.study.common;

import java.io.StringReader;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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

    /** 方正 CMS 正文开始标记 */
    private static final Pattern ENP_CONTENT_START =
            Pattern.compile("\u003c!--\\s*enpcontent\\s*--\u003e", Pattern.CASE_INSENSITIVE);

    /** 方正 CMS 正文结束标记 */
    private static final Pattern ENP_CONTENT_END =
            Pattern.compile("\u003c!--\\s*/enpcontent\\s*--\u003e", Pattern.CASE_INSENSITIVE);

    /** script 标签 */
    private static final Pattern SCRIPT_TAG =
            Pattern.compile("(?is)\u003cscript\\b[^\u003e]*\u003e.*?\u003c/script\\s*\u003e");

    /** style 标签 */
    private static final Pattern STYLE_TAG =
            Pattern.compile("(?is)\u003cstyle\\b[^\u003e]*\u003e.*?\u003c/style\\s*\u003e");

    /** iframe 标签 */
    private static final Pattern IFRAME_TAG =
            Pattern.compile("(?is)\u003ciframe\\b[^\u003e]*\u003e.*?\u003c/iframe\\s*\u003e");

    /** HTML 注释 */
    private static final Pattern HTML_COMMENT =
            Pattern.compile("\u003c!--.*?--\u003e", Pattern.DOTALL);

    /** 事件处理属性 onxxx="..." / onxxx='...' */
    private static final Pattern EVENT_HANDLER =
            Pattern.compile("(?i)\\s+on\\w+\\s*=\\s*(?:\"[^\"]*\"|'[^']*')");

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
     * 从正文 HTML 生成纯文本摘要（供官方栏目页 Provider 使用，无 SyndEntry 上下文）
     *
     * @param content 正文 HTML
     * @return 去标签后的纯文本摘要，截断到 {@link #SUMMARY_MAX_LENGTH} 字符
     */
    public String summarize(String content)
    {
        String text = content == null ? "" : stripHtml(content);
        return text.length() > SUMMARY_MAX_LENGTH ? text.substring(0, SUMMARY_MAX_LENGTH) : text;
    }

    /**
     * 从方正 CMS 的 enpproperty 元数据块中取指定字段值（如 date / author / nodename）。
     *
     * <p>人民网数字报正文 HTML 尾部带有 {@code <!--enpproperty ... <date>..</date> ... /enpproperty-->}
     * 元数据块。本方法先定位该块，再取块内指定标签的文本。找不到返回空串。
     *
     * @param html 正文 HTML
     * @param key  字段名（如 "date"、"author"）
     * @return 字段文本（已 trim）；无该字段返回空串
     */
    public String extractEnpProperty(String html, String key)
    {
        if (html == null || html.isEmpty() || key == null || key.isEmpty())
        {
            return "";
        }
        Matcher block = ENP_PROPERTY_BLOCK.matcher(html);
        if (!block.find())
        {
            return "";
        }
        Matcher field = Pattern.compile("<" + Pattern.quote(key) + ">(.*?)</" + Pattern.quote(key) + ">",
                Pattern.DOTALL).matcher(block.group(1));
        return field.find() ? field.group(1).trim() : "";
    }

    /** 方正 CMS 元数据块 <!--enpproperty ... /enpproperty--> */
    private static final Pattern ENP_PROPERTY_BLOCK =
            Pattern.compile("(?is)<!--\\s*enpproperty(.*?)/enpproperty\\s*-->");

    /**
     * 从方正 CMS 格式的 HTML 中提取 <!--enpcontent--> 到 <!--/enpcontent--> 区间内容。
     *
     * <p>提取后会做轻量清洗（移除 script/style/iframe/注释/事件属性），保留段落、图片、链接等
     * 合法结构。若未找到开始标记或提取结果为空，则回退返回原 html，避免丢数据。
     *
     * @param html 原始 HTML 正文
     * @return 提取并清洗后的 HTML；无标记时返回原 html
     */
    public String extractEnpContent(String html)
    {
        if (html == null || html.isEmpty())
        {
            return html;
        }

        Matcher startMatcher = ENP_CONTENT_START.matcher(html);
        if (!startMatcher.find())
        {
            return html;
        }

        int begin = startMatcher.end();
        int end = html.length();

        Matcher endMatcher = ENP_CONTENT_END.matcher(html);
        if (endMatcher.find(begin))
        {
            end = endMatcher.start();
        }
        else
        {
            int literalEnd = html.indexOf("</enpcontent>", begin);
            if (literalEnd != -1)
            {
                end = literalEnd;
            }
        }

        if (begin >= end)
        {
            return html;
        }

        String body = html.substring(begin, end).trim();
        if (body.isEmpty())
        {
            return html;
        }

        return sanitizeHtml(body);
    }

    /**
     * 轻量 HTML 清洗：保留段落、图片、链接、样式属性等，去除脚本/广告等噪声。
     *
     * @param html 待清洗 HTML
     * @return 清洗后的 HTML
     */
    private String sanitizeHtml(String html)
    {
        if (html == null || html.isEmpty())
        {
            return html;
        }
        String s = html;
        s = SCRIPT_TAG.matcher(s).replaceAll("");
        s = STYLE_TAG.matcher(s).replaceAll("");
        s = IFRAME_TAG.matcher(s).replaceAll("");
        s = HTML_COMMENT.matcher(s).replaceAll("");
        s = EVENT_HANDLER.matcher(s).replaceAll("");
        return s.trim();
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
