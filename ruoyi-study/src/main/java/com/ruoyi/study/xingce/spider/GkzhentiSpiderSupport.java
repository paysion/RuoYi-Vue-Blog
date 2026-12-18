package com.ruoyi.study.xingce.spider;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.storage.ImageFileValidator;
import com.ruoyi.common.storage.ImageStorageService;
import com.ruoyi.common.storage.StoredImage;

/**
 * 公开真题库（gwy.gkzhenti.cn）爬虫公共基类
 *
 * 承载行测/申论两个子类共用的基础设施：卷列表拉取、HTTP 重试、
 * 图片存储与路径改写、年份解析等。
 *
 * 只抓题目与答案，不抓解析（解析页有数学验证码，且版权归粉笔）。
 *
 * @author ruoyi
 * @date 2026-09-11
 */
public abstract class GkzhentiSpiderSupport
{
    protected static final Logger log = LoggerFactory.getLogger(GkzhentiSpiderSupport.class);

    /** 源站根地址 */
    protected static final String BASE_URL = "https://gwy.gkzhenti.cn";

    protected static final String UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36";

    /** 图片对象 key 前缀：blog_xingce/<paperId>/（申论与行测共用，按卷 ID 天然隔离） */
    protected static final String IMG_DIR = "blog_xingce";

    /** 统一图片存储（local / cos），由 Spring 注入 */
    @Autowired
    protected ImageStorageService imageStorageService;

    /**
     * 拉取卷列表 JSON
     */
    protected List<PaperMeta> fetchPaperList(String cls, String province)
    {
        List<PaperMeta> list = new ArrayList<>();
        try
        {
            String url = BASE_URL + "/api/json?cls=" + URLEncoder.encode(cls, "UTF-8")
                    + "&province=" + URLEncoder.encode(province, "UTF-8");
            String json = httpGetWithRetry(url, 3);
            JSONArray arr = JSON.parseArray(json);
            if (arr == null)
            {
                return list;
            }
            for (int i = 0; i < arr.size(); i++)
            {
                JSONObject o = arr.getJSONObject(i);
                String no = o.getString("No");
                String title = o.getString("Title");
                if (no == null || title == null || no.indexOf('/') < 0)
                {
                    continue;
                }
                // No 为完整 URL（如 https://gwy.gkzhenti.cn/paper/1775360736151），抽末尾卷ID
                String id = no.substring(no.lastIndexOf('/') + 1);
                list.add(new PaperMeta(id, title));
            }
        }
        catch (Exception e)
        {
            log.error("[真题爬取] 卷列表获取失败：{}", e.getMessage(), e);
        }
        return list;
    }

    /**
     * 下载题目页内 upload.gkzhenti.cn 图片并保存到统一图片存储，把 src 改写为 /media 资源路径；
     * 保存失败时保留原远程地址，不再写入新的 /profile 引用。
     */
    protected void rewriteImages(Document doc, String paperId)
    {
        Map<String, String> cache = new HashMap<>();
        for (Element img : doc.select("img"))
        {
            String src = img.attr("src");
            if (src == null || !src.startsWith("//upload.gkzhenti.cn"))
            {
                continue;
            }
            String storedPath = downloadImage(paperId, src, cache);
            img.attr("src", storedPath != null ? storedPath : ("https:" + src));
        }
    }

    /**
     * 下载单张图片，返回统一存储的 /media 路径；下载、格式校验或上传失败时返回 null（保留原远程地址）
     */
    protected String downloadImage(String paperId, String src, Map<String, String> cache)
    {
        String cached = cache.get(src);
        if (cached != null)
        {
            return cached;
        }

        String filename = src.substring(src.lastIndexOf('/') + 1);
        int qs = filename.indexOf('?');
        if (qs >= 0)
        {
            filename = filename.substring(0, qs);
        }
        filename = filename.replaceAll("[^A-Za-z0-9._-]", "");
        if (filename.isEmpty())
        {
            filename = "img";
        }

        try
        {
            Connection.Response resp = Jsoup.connect("https:" + src)
                    .userAgent(UA).referrer(BASE_URL + "/")
                    .ignoreContentType(true).timeout(20000).execute();
            byte[] bytes = resp.bodyAsBytes();
            // TeX 公式图等无后缀资源，按响应 Content-Type 补后缀
            if (!hasImageExt(filename))
            {
                filename = filename + "." + extFromContentType(resp.contentType());
            }
            if (!ImageFileValidator.isSupportedImageFilename(filename))
            {
                log.info("[真题爬取] 跳过暂不支持的图片格式 {}，保留源站地址：{}", filename, src);
                return null;
            }
            if (imageStorageService == null)
            {
                log.warn("[真题爬取] 图片存储服务未注入，保留源站地址：{}", src);
                return null;
            }

            String objectKey = IMG_DIR + "/" + paperId + "/" + filename;
            try
            {
                StoredImage stored = imageStorageService.store(
                        objectKey, new ByteArrayInputStream(bytes), bytes.length,
                        ImageFileValidator.getContentType(ImageFileValidator.getExtension(filename)));
                cache.put(src, stored.publicPath());
                return stored.publicPath();
            }
            catch (Exception e)
            {
                log.warn("[真题爬取] 图片保存到存储失败，保留源站地址 {}：{}", src, e.getMessage());
                return null;
            }
        }
        catch (Exception e)
        {
            log.warn("[真题爬取] 图片下载失败 {}：{}", src, e.getMessage());
            return null;
        }
    }

    protected boolean hasImageExt(String name)
    {
        String n = name.toLowerCase();
        return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg")
                || n.endsWith(".gif") || n.endsWith(".svg") || n.endsWith(".webp");
    }

    protected String extFromContentType(String contentType)
    {
        if (contentType == null)
        {
            return "png";
        }
        String c = contentType.toLowerCase();
        if (c.contains("jpeg") || c.contains("jpg"))
        {
            return "jpg";
        }
        if (c.contains("gif"))
        {
            return "gif";
        }
        if (c.contains("svg"))
        {
            return "svg";
        }
        if (c.contains("webp"))
        {
            return "webp";
        }
        return "png";
    }

    protected Integer parseYearInt(String title)
    {
        Matcher m = Pattern.compile("(20\\d{2})").matcher(title);
        return m.find() ? Integer.valueOf(m.group(1)) : 0;
    }

    protected String extractYear(String title)
    {
        int y = parseYearInt(title);
        return y > 0 ? String.valueOf(y) : "";
    }

    protected String httpGetWithRetry(String url, int retries) throws IOException
    {
        IOException last = null;
        for (int i = 0; i <= retries; i++)
        {
            try
            {
                return Jsoup.connect(url)
                        .userAgent(UA).referrer(BASE_URL + "/")
                        .ignoreContentType(true).timeout(20000).maxBodySize(0)
                        .execute().body();
            }
            catch (IOException e)
            {
                last = e;
                if (i < retries)
                {
                    sleep(1000L * (i + 1));
                }
            }
        }
        throw last;
    }

    protected void sleep(long ms)
    {
        try
        {
            Thread.sleep(ms);
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
        }
    }

    /** 卷元信息 */
    protected static class PaperMeta
    {
        public String id;
        public String title;

        PaperMeta(String id, String title)
        {
            this.id = id;
            this.title = title;
        }
    }
}
