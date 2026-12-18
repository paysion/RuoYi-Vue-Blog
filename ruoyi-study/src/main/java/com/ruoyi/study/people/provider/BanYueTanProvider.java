package com.ruoyi.study.people.provider;

import java.net.URI;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import com.ruoyi.study.common.FeedUtils;

/**
 * 半月谈·评论 Provider（官方「评论」栏目页）。
 *
 * <p>半月谈官网按栏目组织（评论栏目下混排「评论」与「今日谈」两条时评线），天生无版号问题。
 * 直接从栏目列表页 + 分页抓取最新文章，正文为普通 {@code <p>} 段落（无方正 ednp 标记），
 * 用 jsoup 按 {@code #detail_content} 容器提取。
 *
 * @author ruoyi
 */
@Component
public class BanYueTanProvider implements Provider
{
    private static final Logger log = LoggerFactory.getLogger(BanYueTanProvider.class);

    /** 半月谈「评论」栏目首页（分页为 index_N.html） */
    private static final String LIST_URL =
            "http://www.banyuetan.org/byt/banyuetanpinglun/index.html";

    /** 每次抓取的分页数（按时间倒序，第 1 页已是最新） */
    private static final int MAX_PAGES = 1;

    /** 评论区详情日期格式 yyyy-MM-dd HH:mm */
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ProviderHttp http;
    private final FeedUtils feedUtils;

    public BanYueTanProvider(ProviderHttp http, FeedUtils feedUtils)
    {
        this.http = http;
        this.feedUtils = feedUtils;
    }

    @Override
    public String sourceName()
    {
        return "半月谈·评论";
    }

    @Override
    public String sourceKey()
    {
        return "banyuetan_comment";
    }

    @Override
    public List<NormalizedEntry> resolve()
    {
        List<NormalizedEntry> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int page = 1; page <= MAX_PAGES; page++)
        {
            String listUrl = (page == 1) ? LIST_URL
                    : LIST_URL.replace("index.html", "index_" + page + ".html");
            try
            {
                String html = http.get(listUrl);
                Document doc = Jsoup.parse(html, listUrl);
                URI base = URI.create(listUrl);
                for (Element a : doc.select("a[href]"))
                {
                    String rel = a.attr("href");
                    String title = a.text().trim();
                    // 栏目内文章链接形如 banyuetan.org/pl/detail/ 或 /jrt/detail/，需在半月谈域内且含 /detail/
                    // 排除列表页混入的天猫等广告链接（host 非 banyuetan.org）
                    if (!rel.contains("/detail/") || !rel.contains("banyuetan.org")
                            || title.isEmpty() || !seen.add(rel))
                    {
                        continue;
                    }
                    String detailUrl = URI.create(rel).isAbsolute() ? rel : base.resolve(rel).toString();
                    try
                    {
                        result.add(parseDetail(detailUrl, title));
                    }
                    catch (Exception ex)
                    {
                        log.error("[半月谈] 详情解析失败 {}: {}", detailUrl, ex.getMessage());
                    }
                }
            }
            catch (Exception ex)
            {
                log.warn("[半月谈] 列表页 {}(第{}页) 获取失败: {}", LIST_URL, page, ex.getMessage());
            }
        }
        log.info("[半月谈] 评论栏目解析出 {} 篇", result.size());
        return result;
    }

    /**
     * 解析单篇详情页为归一化条目
     */
    private NormalizedEntry parseDetail(String detailUrl, String fallbackTitle)
    {
        String html = http.get(detailUrl);
        Document doc = Jsoup.parse(html, detailUrl);

        // 标题：优先 <h1>，否则用列表页标题
        Element h1 = doc.selectFirst("h1");
        String title = h1 != null ? cleanTitle(h1.text()) : fallbackTitle;

        // 正文：comment 容器
        Element body = doc.selectFirst("#detail_content");
        String content = body != null ? body.outerHtml() : "";

        Element timeEl = doc.selectFirst(".detail_tit_time");
        Date publishTime = timeEl != null ? parseTime(timeEl.text()) : null;

        return NormalizedEntry.builder()
                .title(title)
                .sourceUrl(detailUrl)
                .source("半月谈")
                .column("评论")
                .publishTime(publishTime)
                .content(content)
                .summary(feedUtils.summarize(content))
                .build();
    }

    /**
     * 清理标题：去空白，去除可能的站点后缀 "-半月谈"
     */
    private String cleanTitle(String title)
    {
        String t = title.trim();
        if (t.endsWith("-半月谈"))
        {
            t = t.substring(0, t.length() - "-半月谈".length()).trim();
        }
        return t;
    }

    /**
     * 解析 "yyyy-MM-dd HH:mm" 为 Date；失败返回 null
     */
    private Date parseTime(String text)
    {
        String s = text.trim();
        if (s.isEmpty())
        {
            return null;
        }
        try
        {
            return Date.from(LocalDateTime.parse(s, TIME_FMT).atZone(ZoneId.systemDefault()).toInstant());
        }
        catch (DateTimeParseException e)
        {
            log.warn("[半月谈] 日期解析失败: {}", s);
            return null;
        }
    }
}