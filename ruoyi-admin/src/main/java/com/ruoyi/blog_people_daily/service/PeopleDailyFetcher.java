package com.ruoyi.blog_people_daily.service;

import java.io.StringReader;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import com.rometools.rome.feed.module.Module;
import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.modules.content.ContentModule;
import com.ruoyi.blog_people_daily.domain.BlogPeopleDaily;
import com.ruoyi.blog_people_daily.domain.PeopleProperties;

/**
 * 人民时评 RSS 抓取与解析
 *
 * @author ruoyi
 */
@Component
public class PeopleDailyFetcher
{
    private static final Logger log = LoggerFactory.getLogger(PeopleDailyFetcher.class);

    private final PeopleProperties peopleProperties;
    private final IBlogPeopleDailyService peopleDailyService;

    public PeopleDailyFetcher(PeopleProperties peopleProperties,
                              IBlogPeopleDailyService peopleDailyService)
    {
        this.peopleProperties = peopleProperties;
        this.peopleDailyService = peopleDailyService;
    }

    /**
     * 构建 RestTemplate（参考 PythonChatClient.createRestTemplate，带连接/读取超时）
     */
    private RestTemplate createRestTemplate()
    {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(peopleProperties.getRss().getConnectTimeout());
        factory.setReadTimeout(peopleProperties.getRss().getReadTimeout());
        return new RestTemplate(factory);
    }

    /**
     * 抓取并入库
     * @return 本次新增条数
     */
    public int fetchAndStore()
    {
        String url = peopleProperties.getRss().getUrl();
        log.info("[人民时评] 开始抓取: {}", url);
        String xml;
        try
        {
            xml = createRestTemplate().getForObject(url, String.class);
        }
        catch (Exception e)
        {
            log.error("[人民时评] 抓取失败（网络/超时），下次定时重试: {}", e.getMessage());
            return 0;
        }
        if (xml == null || xml.isEmpty())
        {
            log.warn("[人民时评] RSS 内容为空");
            return 0;
        }

        int inserted = 0;
        try
        {
            SyndFeedInput input = new SyndFeedInput();
            SyndFeed feed = input.build(new StringReader(xml));
            List<SyndEntry> entries = feed.getEntries();
            String source = peopleProperties.getRss().getSource();
            for (SyndEntry e : entries)
            {
                try
                {
                    String link = e.getLink();
                    if (link == null || link.isEmpty())
                    {
                        continue;
                    }
                    BlogPeopleDaily article = new BlogPeopleDaily();
                    article.setTitle(e.getTitle());
                    article.setSourceUrl(link);
                    article.setSource(source);
                    article.setAuthor(e.getAuthor());
                    article.setPublishTime(e.getPublishedDate());
                    String content = readContentEncoded(e);
                    article.setContent(content);
                    article.setSummary(buildSummary(e, content));
                    article.setStatus("0");
                    article.setViewCount(0L);
                    inserted += peopleDailyService.insertIfAbsent(article);
                }
                catch (Exception itemEx)
                {
                    log.error("[人民时评] 单条解析失败 link={} : {}", e.getLink(), itemEx.getMessage());
                }
            }
            log.info("[人民时评] 抓取完成，新增 {} 条", inserted);
        }
        catch (Exception parseEx)
        {
            log.error("[人民时评] RSS 解析失败: {}", parseEx.getMessage());
        }
        return inserted;
    }

    /** 读取 content:encoded（rome-modules ContentModule），回退到 description */
    @SuppressWarnings("unchecked")
    private String readContentEncoded(SyndEntry e)
    {
        Module module = e.getModule(ContentModule.URI);
        if (module instanceof ContentModule)
        {
            List<String> contents = ((ContentModule) module).getContents();
            if (contents != null && !contents.isEmpty())
            {
                return String.join("", contents);
            }
        }
        if (e.getDescription() != null && e.getDescription().getValue() != null)
        {
            return e.getDescription().getValue();
        }
        return "";
    }

    /** 摘要：取 description 纯文本（去 HTML 标签），无则截断正文纯文本到 200 字 */
    private String buildSummary(SyndEntry e, String content)
    {
        String desc = (e.getDescription() != null) ? e.getDescription().getValue() : null;
        String text;
        if (desc != null && !desc.isEmpty())
        {
            text = desc.replaceAll("<[^>]+>", "").replaceAll("\\s+", " ").trim();
        }
        else
        {
            text = content == null ? "" : content.replaceAll("<[^>]+>", "").trim();
        }
        return text.length() > 200 ? text.substring(0, 200) : text;
    }
}
