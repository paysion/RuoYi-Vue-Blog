package com.ruoyi.blog_people_daily.service;

import java.util.List;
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
                String content = feedUtils.readContent(e);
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
}
