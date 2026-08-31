package com.ruoyi.blog_people_daily.service;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import com.rometools.rome.feed.synd.SyndEntry;
import com.ruoyi.blog_people_daily.domain.BlogPeopleDaily;
import com.ruoyi.blog_people_daily.domain.PeopleProperties;
import com.ruoyi.utils.FeedUtils;

/**
 * 人民时评 RSS 抓取与入库
 *
 * @author ruoyi
 */
@Component
public class PeopleDailyFetcher
{
    private static final Logger log = LoggerFactory.getLogger(PeopleDailyFetcher.class);

    /** 标题版别前缀正则：形如 "05版 - 标题"，group(1)=版别，group(2)=干净标题 */
    private static final Pattern EDITION_PREFIX = Pattern.compile("^(\\d{2}版)\\s*-\\s*(.*)$");

    private final PeopleProperties peopleProperties;
    private final IBlogPeopleDailyService peopleDailyService;
    private final FeedUtils feedUtils;

    public PeopleDailyFetcher(PeopleProperties peopleProperties,
                              IBlogPeopleDailyService peopleDailyService,
                              FeedUtils feedUtils)
    {
        this.peopleProperties = peopleProperties;
        this.peopleDailyService = peopleDailyService;
        this.feedUtils = feedUtils;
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

        List<SyndEntry> entries = feedUtils.parseEntries(xml);
        int inserted = 0;
        String source = peopleProperties.getRss().getSource();
        String targetEdition = peopleProperties.getRss().getEdition();
        for (SyndEntry e : entries)
        {
            try
            {
                // 解析版别前缀（如 "05版 - 标题"），只保留配置的版别，并剥掉前缀
                Matcher matcher = EDITION_PREFIX.matcher(e.getTitle() == null ? "" : e.getTitle());
                if (!matcher.matches() || !targetEdition.equals(matcher.group(1)))
                {
                    continue;
                }
                String cleanTitle = matcher.group(2).trim();
                // 剔除版面噪声（责编署名/征稿/图片报道等非评论文章条目）
                if (isNoiseTitle(cleanTitle))
                {
                    continue;
                }
                String link = e.getLink();
                if (link == null || link.isEmpty())
                {
                    continue;
                }
                BlogPeopleDaily article = new BlogPeopleDaily();
                article.setTitle(cleanTitle);
                article.setSourceUrl(link);
                article.setSource(source);
                article.setAuthor(e.getAuthor());
                article.setPublishTime(e.getPublishedDate());
                String rawContent = feedUtils.readContent(e);
                String content = feedUtils.extractEnpContent(rawContent);
                if (content == null || content.trim().isEmpty())
                {
                    content = rawContent;
                }
                article.setContent(content);
                article.setSummary(feedUtils.buildSummary(e, content));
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
        return inserted;
    }

    /**
     * 标题是否属于应剔除的版面噪声（责编署名、征稿启事、图片报道等非评论文章条目）
     *
     * @param title 已剥掉版别前缀的干净标题
     * @return true 表示应跳过不入库
     */
    private boolean isNoiseTitle(String title)
    {
        if (title == null || title.isEmpty())
        {
            return true;
        }
        return title.startsWith("本版责编")
                || title.startsWith("欢迎赐稿")
                || title.startsWith("图片报道")
                || title.contains("征集");
    }
}
