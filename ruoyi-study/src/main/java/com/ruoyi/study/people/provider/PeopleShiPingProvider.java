package com.ruoyi.study.people.provider;

import java.net.URI;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import com.ruoyi.study.common.FeedUtils;

/**
 * 人民日报·评论版 Provider（数字报版名定位，无版号）。
 *
 * <p>人民日报的「评论」版在数字报上的版号不固定（如 5 月为 05版、9 月为 09版），
 * 但版名始终是「评论」。本 Provider 通过日报数字报的版次导航页按「版名=评论」定位评论版，
 * 再抓取该版文章，从而彻底规避版号漂移。正文沿用方正 CMS 的 enpproperty 提取，兼容既有链路。
 *
 * @author ruoyi
 */
@Component
public class PeopleShiPingProvider implements Provider
{
    private static final Logger log = LoggerFactory.getLogger(PeopleShiPingProvider.class);

    /** 人民日报数字报首页版次导航（node_01 列出全部版次及版名） */
    private static final String PAPER_INDEX_TEMPLATE =
            "http://paper.people.com.cn/rmrb/pc/layout/%s/node_01.html";

    /** 报纸日期路径格式 yyyyMM/dd（数字报 URL 用紧凑年月，如 layout/202609/01/node_01.html） */
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMM/dd");

    /** 最多回退天数查找「含评论版」的最新报纸（覆盖周末/节假日停刊） */
    private static final int EDITION_BACKOFF_MAX = 3;

    private final ProviderHttp http;
    private final FeedUtils feedUtils;

    public PeopleShiPingProvider(ProviderHttp http, FeedUtils feedUtils)
    {
        this.http = http;
        this.feedUtils = feedUtils;
    }

    @Override
    public String sourceName()
    {
        return "人民日报·评论";
    }

    @Override
    public String sourceKey()
    {
        return "people_comment";
    }

    @Override
    public List<NormalizedEntry> resolve()
    {
        List<NormalizedEntry> result = new ArrayList<>();
        EditionTarget target = findCommentEdition();
        if (target == null)
        {
            log.warn("[人民时评] 最近 {} 天未发现含「评论」版的报纸，可能周末/节假日停刊", EDITION_BACKOFF_MAX);
            return result;
        }

        String nodeHtml = http.get(target.nodeUrl);
        Document nodeDoc = Jsoup.parse(nodeHtml);
        URI nodeBase = URI.create(target.nodeUrl);
        for (Element a : nodeDoc.select("a[href]"))
        {
            String title = a.text().trim();
            String rel = a.attr("href");
            if (title.isEmpty() || !rel.contains("content") || isNoiseTitle(title))
            {
                continue;
            }
            String contentUrl = nodeBase.resolve(rel).toString();
            try
            {
                String detailHtml = http.get(contentUrl);
                String body = feedUtils.extractEnpContent(detailHtml);
                String author = feedUtils.extractEnpProperty(detailHtml, "author");
                Date publishTime = parseEnpDate(feedUtils.extractEnpProperty(detailHtml, "date"), target);
                result.add(NormalizedEntry.builder()
                        .title(title)
                        .sourceUrl(contentUrl)
                        .source("人民日报")
                        .column("评论")
                        .author(author)
                        .publishTime(publishTime)
                        .content(body)
                        .summary(feedUtils.summarize(body))
                        .build());
            }
            catch (Exception ex)
            {
                log.error("[人民时评] 详情解析失败 {}: {}", contentUrl, ex.getMessage());
            }
        }
        log.info("[人民时评] {} 评论版解析出 {} 篇", target, result.size());
        return result;
    }

    /**
     * 从最近几天的数字报中定位「版名=评论」的版次
     *
     * @return 评论版目标（报纸日期 + 评论版节点 URL）；未找到返回 null
     */
    private EditionTarget findCommentEdition()
    {
        LocalDate cursor = LocalDate.now();
        for (int i = 0; i < EDITION_BACKOFF_MAX; i++)
        {
            LocalDate d = cursor.minusDays(i);
            // "http://paper.people.com.cn/rmrb/pc/layout/%s/node_01.html" format用时间替换成 "http://paper.people.com.cn/rmrb/pc/layout/2026-09-03/node_01.html"
            String node01 = String.format(PAPER_INDEX_TEMPLATE, DATE_FMT.format(d));
            try
            {
                String html = http.get(node01);
                Document doc = Jsoup.parse(html, node01);
                for (Element a : doc.select("a[href]"))
                {
                    String href = a.attr("href");
                    String text = a.text().trim();
                    // 版次导航锚点形如 "09版：评论"，取冒号后的版名精确匹配「评论」，避免其它版名误判
                    if (href.contains("node_") && extractVersionName(text).equals("评论"))
                    {
                        String nodeUrl = URI.create(node01).resolve(href).toString();
                        return new EditionTarget(d, nodeUrl);
                    }
                }
            }
            catch (Exception ex)
            {
                log.warn("[人民时评] {} 报纸版次获取失败，回退下一天: {}", d, ex.getMessage());
            }
        }
        return null;
    }

    /**
     * 从版次锚点文本 "09版：评论" 中取版名（冒号后内容）；无冒号返回原串
     */
    private String extractVersionName(String nodeAnchorText)
    {
        int idx = nodeAnchorText.indexOf('：');
        return idx >= 0 ? nodeAnchorText.substring(idx + 1).trim() : nodeAnchorText;
    }

    /**
     * 解析 enpproperty 中的 date（形如 "2026-09-01 00:00:00:0"），失败则回退到报纸日期 00:00
     */
    private Date parseEnpDate(String raw, EditionTarget target)
    {
        if (raw != null && !raw.trim().isEmpty())
        {
            String s = raw.trim();
            if (s.endsWith(":0"))
            {
                s = s.substring(0, s.length() - 2);
            }
            try
            {
                return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(s);
            }
            catch (ParseException e)
            {
                // 回退报纸日期
            }
        }
        return Date.from(target.date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    /**
     * 评论版版面噪声（责编署名、图片报道、征稿等非评论文章条目）应予剔除
     */
    private boolean isNoiseTitle(String title)
    {
        return title.startsWith("本版责编")
                || title.startsWith("图片报道")
                || title.startsWith("欢迎赐稿")
                || title.startsWith("图片新闻")
                || title.contains("征集");
    }

    /** 定位到的评论版目标：报纸日期 + 评论版节点 URL */
    private static class EditionTarget
    {
        final LocalDate date;
        final String nodeUrl;

        EditionTarget(LocalDate date, String nodeUrl)
        {
            this.date = date;
            this.nodeUrl = nodeUrl;
        }

        @Override
        public String toString()
        {
            return date.toString();
        }
    }
}