package com.ruoyi.blog_xingce.spider;

import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.time.Year;
import java.util.ArrayList;
import java.util.Collections;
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
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.blog_xingce.domain.XingceMaterial;
import com.ruoyi.blog_xingce.domain.XingcePaper;
import com.ruoyi.blog_xingce.domain.XingcePaperQuestion;
import com.ruoyi.blog_xingce.domain.XingceQuestion;
import com.ruoyi.blog_xingce.mapper.XingcePaperQuestionMapper;
import com.ruoyi.blog_xingce.service.IXingceMaterialService;
import com.ruoyi.blog_xingce.service.IXingcePaperService;
import com.ruoyi.blog_xingce.service.IXingceQuestionService;
import com.ruoyi.common.config.RuoYiConfig;

/**
 * 公开真题库（gwy.gkzhenti.cn）爬虫
 *
 * 三步流程：
 *   1. 拉卷列表 /api/json?cls=行测&province=江西；
 *   2. 抓题目 /paper/<id>（模块 subtitle + 材料 sub2title + 每题 row.left/right），图片落地并改写为本地路径；
 *   3. 抓答案 /answer/<id>（N、X 数列），按全卷连续题号回填。
 *
 * 只抓题目与答案，不抓解析（解析页有数学验证码，且版权归粉笔）。
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Component
public class GkzhentiSpider
{
    private static final Logger log = LoggerFactory.getLogger(GkzhentiSpider.class);

    /** 源站根地址 */
    private static final String BASE_URL = "https://gwy.gkzhenti.cn";

    private static final String UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36";

    /** 图片落地子目录：<profile>/blog_xingce/<paperId>/ */
    private static final String IMG_DIR = "blog_xingce";

    @Autowired
    private IXingcePaperService paperService;

    @Autowired
    private IXingceQuestionService questionService;

    @Autowired
    private IXingceMaterialService materialService;

    @Autowired
    private XingcePaperQuestionMapper paperQuestionMapper;

    /**
     * 异步爬取入口（供前台手动触发，避免长爬取阻塞/超时）
     *
     * @param cls      类别（行测/申论/面试等）
     * @param province 省份
     * @param recentYears 近 N 年（<=0 表示不限制年份）
     */
    @Async
    public void crawlAsync(String cls, String province, int recentYears)
    {
        try
        {
            String result = crawl(cls, province, recentYears);
            log.info("[真题爬取] 完成：{}", result);
        }
        catch (Exception e)
        {
            log.error("[真题爬取] 异常：{}", e.getMessage(), e);
        }
    }

    /**
     * 同步爬取：拉取卷列表 → 逐卷抓题+答案落库
     *
     * @param cls      类别
     * @param province 省份
     * @param recentYears 近 N 年（<=0 表示不限制年份）
     * @return 执行摘要（中文一行文本）
     */
    public String crawl(String cls, String province, int recentYears)
    {
        long t0 = System.currentTimeMillis();
        StringBuilder sb = new StringBuilder();

        int imported = 0, skipped = 0, failed = 0, totalQ = 0;
        int minYear = recentYears > 0 ? Year.now().getValue() - recentYears + 1 : 0;

        List<PaperMeta> all = fetchPaperList(cls, province);
        sb.append("扫描卷 ").append(all.size()).append(" 卷；");

        int filtered = 0;
        for (PaperMeta meta : all)
        {
            // 只留含「行测」的卷（剔除「人民警察基础知识」等混入卷）
            if (!meta.title.contains("行测"))
            {
                continue;
            }
            int year = parseYearInt(meta.title);
            if (minYear > 0 && year > 0 && year < minYear)
            {
                filtered++;
                continue;
            }

            // 幂等：按源站卷ID查重，重复导入跳过
            if (paperService.selectXingcePaperBySource(meta.id) != null)
            {
                skipped++;
                continue;
            }

            try
            {
                int q = importPaper(meta);
                imported++;
                totalQ += q;
            }
            catch (Exception e)
            {
                failed++;
                log.error("[真题爬取] 卷导入失败 id={} title={}", meta.id, meta.title, e);
                sb.append("失败[").append(meta.title).append(":").append(e.getMessage()).append("]；");
            }
        }

        sb.append("命中并导入 ").append(imported).append(" 卷 / ").append(totalQ)
          .append(" 题；跳过重复 ").append(skipped).append("；")
          .append("超出年份范围 ").append(filtered).append("；失败 ").append(failed).append("；")
          .append("耗时 ").append((System.currentTimeMillis() - t0) / 1000).append("s");
        return sb.toString();
    }

    /**
     * 拉取卷列表 JSON
     */
    private List<PaperMeta> fetchPaperList(String cls, String province)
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
     * 导入单张卷：抓题、图片落地、抓答案并落库
     *
     * @return 导入题目条数
     */
    private int importPaper(PaperMeta meta) throws Exception
    {
        // 1. 抓题目页
        String paperHtml = httpGetWithRetry(BASE_URL + "/paper/" + meta.id, 3);
        Document doc = Jsoup.parse(paperHtml);

        // 2. 图片落地 + 改写 src 为本地 /profile 路径
        rewriteImages(doc, meta.id);

        // 3. 解析题目与材料
        ParsedPaper pp = parsePaper(doc);
        if (pp.questions.isEmpty())
        {
            log.warn("[真题爬取] 卷 {} 未解析到题目，跳过", meta.title);
            return 0;
        }

        // 4. 抓答案
        Map<Integer, String> answers = Collections.emptyMap();
        try
        {
            String ansHtml = httpGetWithRetry(BASE_URL + "/answer/" + meta.id, 3);
            answers = parseAnswers(ansHtml);
        }
        catch (IOException e)
        {
            log.warn("[真题爬取] 卷 {} 答案页抓取失败，题目将以无答案入库：{}", meta.title, e.getMessage());
        }

        // 5. 落库：卷 → 材料 → 题目 → 卷题关联
        XingcePaper paper = new XingcePaper();
        paper.setTitle(meta.title);
        paper.setYear(extractYear(meta.title));
        paper.setSource(meta.id);
        paper.setDescription("公开真题库导入（源：粉笔）");
        paperService.insertXingcePaper(paper);

        List<Long> materialIds = new ArrayList<>();
        for (XingceMaterial m : pp.materials)
        {
            materialService.insertXingceMaterial(m);
            materialIds.add(m.getId());
        }

        List<XingcePaperQuestion> pqs = new ArrayList<>();
        for (ParsedQuestion pq : pp.questions)
        {
            XingceQuestion q = pq.question;
            if (pq.materialIndex >= 0 && pq.materialIndex < materialIds.size())
            {
                q.setMaterialId(materialIds.get(pq.materialIndex));
            }
            q.setAnswer(answers.get(pq.seq));
            q.setSource(meta.title);
            questionService.insertXingceQuestion(q);

            XingcePaperQuestion p = new XingcePaperQuestion();
            p.setPaperId(paper.getId());
            p.setQuestionId(q.getId());
            p.setSeq(pq.seq);
            pqs.add(p);
        }
        if (!pqs.isEmpty())
        {
            paperQuestionMapper.batchInsertXingcePaperQuestion(pqs);
        }

        log.info("[真题爬取] 卷导入完成：{}，题目 {}，材料 {}，关联 {}",
                meta.title, pp.questions.size(), pp.materials.size(), pqs.size());

        // 卷间限速，避免被误判高频
        sleep(1500L);
        return pp.questions.size();
    }

    /**
     * 解析题目页 div#printcontent：
     *   subtitle（模块）、sub2title（材料边界）、row.left/right（题目）、其余节点归入材料正文
     */
    private ParsedPaper parsePaper(Document doc)
    {
        ParsedPaper pp = new ParsedPaper();
        Element printContent = doc.getElementById("printcontent");
        if (printContent == null)
        {
            return pp;
        }

        String currentModule = null;
        XingceMaterial currentMaterial = null;
        StringBuilder materialHtml = new StringBuilder();
        int materialIndex = -1;

        // printcontent 结构：标题/分类后还包了一层外层 <div>，真正的 .row（模块/材料/题目）都在它里面。
        // 因此直接取所有 .row 逐一判断，而不是遍历 printcontent 的直接子节点（否则只能拿到外层那一个 div）。
        for (Element el : printContent.select("div.row"))
        {
            Element subtitle = el.selectFirst("div.subtitle");
            Element sub2title = el.selectFirst("div.sub2title");
            Element left = el.selectFirst("div.left");
            Element right = el.selectFirst("div.right");

            if (subtitle != null)
            {
                currentModule = mapModule(subtitle.text());
            }
            else if (sub2title != null)
            {
                // 结束上一个材料
                if (currentMaterial != null)
                {
                    currentMaterial.setContent(materialHtml.toString());
                    pp.materials.add(currentMaterial);
                }
                currentMaterial = new XingceMaterial();
                currentMaterial.setTitle(sub2title.text().trim());
                materialHtml = new StringBuilder();
                materialIndex = pp.materials.size();

                // 材料正文与标题同在一个 .row 内（标题下方是图表/文字），取标题之外的剩余部分
                Element rest = el.clone();
                Element titleEl = rest.selectFirst("div.sub2title");
                if (titleEl != null)
                {
                    titleEl.remove();
                }
                if (!rest.children().isEmpty())
                {
                    materialHtml.append(rest.html());
                }
            }
            else if (left != null && right != null)
            {
                // 题目：left 为全卷连续题号
                int seq;
                try
                {
                    seq = Integer.parseInt(left.text().trim());
                }
                catch (NumberFormatException e)
                {
                    continue;
                }
                XingceQuestion q = buildQuestion(right, currentModule);
                ParsedQuestion pq = new ParsedQuestion();
                pq.question = q;
                pq.materialIndex = materialIndex;
                pq.seq = seq;
                pp.questions.add(pq);
            }
            else
            {
                // 独立成行的材料正文（图/表/文字）
                if (currentMaterial != null)
                {
                    materialHtml.append(el.outerHtml());
                }
            }
        }

        // 结束最后一个材料
        if (currentMaterial != null)
        {
            currentMaterial.setContent(materialHtml.toString());
            pp.materials.add(currentMaterial);
        }
        return pp;
    }

    /**
     * 从题目的 right 列解析题干（<p>）与选项（col-xs-* 且 A/B/C/D 打头）
     */
    private XingceQuestion buildQuestion(Element right, String module)
    {
        XingceQuestion q = new XingceQuestion();
        // module 列 not null，未匹配到小节时兜底为「常识」，避免插入报错
        q.setModule(module == null || module.isEmpty() ? "常识" : module);

        StringBuilder stem = new StringBuilder();
        List<String> options = new ArrayList<>();

        for (Element child : right.children())
        {
            String tag = child.tagName();
            String cls = child.className();
            if ("div".equals(tag) && cls.contains("col-xs-"))
            {
                // 选项：保留内部 HTML（含内嵌图片），前缀 A、/B、… 一并保留
                options.add(child.html());
            }
            else
            {
                // 题干：<p>、<img>、表格等
                stem.append(child.outerHtml());
            }
        }

        q.setStem(stem.toString());
        q.setOptions(JSON.toJSONString(options));
        q.setQuestionType("资料".equals(module) ? "material" : "single");
        return q;
    }

    /**
     * 解析答案页：<div class="col-xs-1-5">N、X</div> 数列 → 题号到答案的映射
     */
    private Map<Integer, String> parseAnswers(String html)
    {
        Map<Integer, String> map = new HashMap<>();
        Document doc = Jsoup.parse(html);
        // 答案格子 class 固定为 col-xs-1-5（含连字符），hasClass 按空格分词匹配最稳
        for (Element el : doc.select("div.col-xs-1-5"))
        {
            String text = el.text().trim();
            String[] parts = text.split("、");
            if (parts.length == 2)
            {
                try
                {
                    map.put(Integer.parseInt(parts[0].trim()), parts[1].trim());
                }
                catch (NumberFormatException ignored)
                {
                    // 忽略无法解析的行
                }
            }
        }
        return map;
    }

    /**
     * 下载题目页内 upload.gkzhenti.cn 图片到本地，并把 src 改写为 /profile 资源路径
     */
    private void rewriteImages(Document doc, String paperId)
    {
        Map<String, String> cache = new HashMap<>();
        for (Element img : doc.select("img"))
        {
            String src = img.attr("src");
            if (src == null || !src.startsWith("//upload.gkzhenti.cn"))
            {
                continue;
            }
            String local = downloadImage(paperId, src, cache);
            img.attr("src", local != null ? local : ("https:" + src));
        }
    }

    /**
     * 下载单张图片，返回本地 /profile 路径；失败返回 null（保留原远程地址）
     */
    private String downloadImage(String paperId, String src, Map<String, String> cache)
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

            File dir = new File(RuoYiConfig.getProfile(), IMG_DIR + File.separator + paperId);
            if (!dir.exists() && !dir.mkdirs())
            {
                log.warn("[真题爬取] 图片目录创建失败：{}", dir.getAbsolutePath());
                return null;
            }
            File file = new File(dir, filename);
            Files.write(file.toPath(), bytes);

            String local = "/profile/" + IMG_DIR + "/" + paperId + "/" + filename;
            cache.put(src, local);
            return local;
        }
        catch (Exception e)
        {
            log.warn("[真题爬取] 图片下载失败 {}：{}", src, e.getMessage());
            return null;
        }
    }

    private boolean hasImageExt(String name)
    {
        String n = name.toLowerCase();
        return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg")
                || n.endsWith(".gif") || n.endsWith(".svg") || n.endsWith(".webp");
    }

    private String extFromContentType(String contentType)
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

    /**
     * 把 subtitle 文本映射到模块。注意：2026 起部分省考新增「政治理论」小节。
     */
    private String mapModule(String text)
    {
        if (text.contains("常识"))
        {
            return "常识";
        }
        if (text.contains("言语"))
        {
            return "言语";
        }
        if (text.contains("数量"))
        {
            return "数量";
        }
        if (text.contains("判断") || text.contains("推理"))
        {
            return "判断";
        }
        if (text.contains("资料"))
        {
            return "资料";
        }
        if (text.contains("政治") || text.contains("理论"))
        {
            return "政治";
        }
        return "常识";
    }

    private Integer parseYearInt(String title)
    {
        Matcher m = Pattern.compile("(20\\d{2})").matcher(title);
        return m.find() ? Integer.valueOf(m.group(1)) : 0;
    }

    private String extractYear(String title)
    {
        int y = parseYearInt(title);
        return y > 0 ? String.valueOf(y) : "";
    }

    private String httpGetWithRetry(String url, int retries) throws IOException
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

    private void sleep(long ms)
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
    private static class PaperMeta
    {
        String id;
        String title;

        PaperMeta(String id, String title)
        {
            this.id = id;
            this.title = title;
        }
    }

    /** 解析后的整卷内容 */
    private static class ParsedPaper
    {
        List<XingceMaterial> materials = new ArrayList<>();
        List<ParsedQuestion> questions = new ArrayList<>();
    }

    /** 单题（含所属材料下标与全卷题号） */
    private static class ParsedQuestion
    {
        XingceQuestion question;
        int materialIndex = -1;
        int seq;
    }
}