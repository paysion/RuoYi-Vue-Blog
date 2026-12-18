package com.ruoyi.study.shenlun.spider;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import com.ruoyi.study.shenlun.domain.ShenlunPaper;
import com.ruoyi.study.shenlun.service.IShenlunPaperService;
import com.ruoyi.study.xingce.spider.GkzhentiSpiderSupport;

/**
 * 公开真题库（gwy.gkzhenti.cn）申论爬虫（整卷轻量分支）
 *
 * 按 /paper/<id> 整卷 HTML 入库 blog_shenlun_paper，
 * 不做逐题解析、不抓答案（answer_html 预留，待探明源站答案形态后补充）。
 *
 * 入库前做一次服务端清洗（cleanPaperContent）：把整卷按「给定材料 / 作答要求」
 * 切分进 material_html / question_html 两个字段，content_html 始终保留原文。
 *
 * @author ruoyi
 * @date 2026-09-11
 */
@Component
public class ShenlunSpider extends GkzhentiSpiderSupport
{
    /** 材料起点标题：「给定材料 / 二、给定资料」等（正文形态实测仅 h2 或大字号加粗 p） */
    private static final Pattern MATERIAL_HEAD = Pattern.compile("^([一二三四五六七八九十\\d]+、)?\\s*给定(材料|资料)$");

    /** 作答起点标题：「作答要求 / 三、作答要求」等 */
    private static final Pattern QUESTION_HEAD = Pattern.compile("^([一二三四五六七八九十\\d]+、)?\\s*作答要求$");

    @Autowired
    private IShenlunPaperService shenlunPaperService;

    /**
     * 异步爬取入口（供前台手动触发，避免长爬取阻塞/超时）
     *
     * @param province 省份
     */
    @Async
    public void crawlAsync(String province)
    {
        try
        {
            String result = crawl(province);
            log.info("[真题爬取] 申论完成：{}", result);
        }
        catch (Exception e)
        {
            log.error("[真题爬取] 申论异常：{}", e.getMessage(), e);
        }
    }

    /**
     * 同步爬取：拉取申论卷列表 → 逐卷整卷 HTML 清洗落库（全量抓取，抓取一次即可，幂等去重兜底）
     *
     * @param province 省份
     * @return 执行摘要（中文一行文本）
     */
    public String crawl(String province)
    {
        long t0 = System.currentTimeMillis();
        StringBuilder sb = new StringBuilder();

        int imported = 0, skipped = 0, failed = 0;

        List<PaperMeta> all = fetchPaperList("申论", province);
        sb.append("扫描卷 ").append(all.size()).append(" 卷；");

        for (PaperMeta meta : all)
        {
            // 幂等：按源站卷ID查重，重复导入跳过
            if (shenlunPaperService.selectShenlunPaperBySource(meta.id) != null)
            {
                skipped++;
                continue;
            }

            try
            {
                importShenlunPaper(meta, province);
                imported++;
            }
            catch (Exception e)
            {
                failed++;
                log.error("[真题爬取] 申论卷导入失败 id={} title={}", meta.id, meta.title, e);
                sb.append("失败[").append(meta.title).append(":").append(e.getMessage()).append("]；");
            }
        }

        sb.append("命中并导入 ").append(imported).append(" 卷")
          .append("；跳过重复 ").append(skipped).append("；失败 ").append(failed).append("；")
          .append("耗时 ").append((System.currentTimeMillis() - t0) / 1000).append("s");
        return sb.toString();
    }

    /**
     * 导入单张申论卷：
     *   抓 /paper/<id> 整卷 HTML → 图片落地改写 → 清洗切分 → 入库 blog_shenlun_paper。
     *   不做逐题解析、不抓答案（answer_html 预留，待探明源站答案形态后补充）。
     */
    private void importShenlunPaper(PaperMeta meta, String province) throws Exception
    {
        // 1. 抓整卷页面
        String paperHtml = httpGetWithRetry(BASE_URL + "/paper/" + meta.id, 3);
        Document doc = Jsoup.parse(paperHtml);

        // 2. 图片保存到统一图片存储 + 改写 src 为 /media 路径（与行测共用图片目录，按卷ID天然隔离）
        rewriteImages(doc, meta.id);
        String contentHtml = doc.getElementById("printcontent") != null
                ? doc.getElementById("printcontent").html() : doc.body().html();
        if (contentHtml == null || contentHtml.trim().isEmpty())
        {
            log.warn("[真题爬取] 申论卷 {} 正文为空，跳过", meta.title);
            return;
        }

        // 3. 清洗切分：材料 / 作答要求
        String[] split = cleanPaperContent(contentHtml);

        // 4. 落库
        ShenlunPaper paper = new ShenlunPaper();
        paper.setTitle(meta.title);
        paper.setYear(extractYear(meta.title));
        paper.setProvince(province);
        paper.setSource(meta.id);
        paper.setContentHtml(contentHtml);
        paper.setMaterialHtml(split[0]);
        paper.setQuestionHtml(split[1]);
        shenlunPaperService.insertShenlunPaper(paper);

        log.info("[真题爬取] 申论卷导入完成：{}", meta.title);

        // 卷间限速，避免被误判高频
        sleep(1500L);
    }

    /**
     * 对已入库的存量卷重跑清洗，回填 material_html / question_html（不重新下载）
     *
     * @return 执行摘要（中文一行文本）
     */
    public String recleanAll()
    {
        List<ShenlunPaper> papers = shenlunPaperService.selectShenlunPaperList(new ShenlunPaper());
        int cleaned = 0, fallback = 0;
        for (ShenlunPaper brief : papers)
        {
            ShenlunPaper full = shenlunPaperService.selectShenlunPaperById(brief.getId());
            if (full == null || full.getContentHtml() == null || full.getContentHtml().trim().isEmpty())
            {
                continue;
            }
            String[] split = cleanPaperContent(full.getContentHtml());
            ShenlunPaper upd = new ShenlunPaper();
            upd.setId(full.getId());
            upd.setMaterialHtml(split[0]);
            upd.setQuestionHtml(split[1]);
            shenlunPaperService.updateSplitContent(upd);
            cleaned++;
            if (split[1].isEmpty())
            {
                fallback++;
            }
        }
        return "重清洗 " + cleaned + " 卷，其中 " + fallback + " 卷未识别到「作答要求」，已整卷放材料栏";
    }

    /**
     * 整卷清洗：按「给定材料 / 作答要求」标题把整卷 HTML 切成两段
     *
     * 规则（基于源站 26 卷实测，仅 A/B/C 三种形态）：
     *   1. 标题元素 = h1/h2，或文本长度 ≤ 12 的 p/div（排除正文长段落里出现「作答要求」字样的干扰）；
     *   2. 材料起点 = 文档序首个匹配「^([一二三四五六七八九十\d]+、)?给定(材料|资料)$」的标题元素；
     *   3. 作答起点 = 材料起点之后首个匹配「^([一二三四五六七八九十\d]+、)?作答要求$」的标题元素；
     *   4. material = 材料起点（含）→ 作答起点（不含），注意事项区丢弃；
     *      question = 作答起点（含）→ 卷尾；content_html 原文不动。
     *
     * @param html 整卷 HTML（图片已本地化）
     * @return [0]=materialHtml，[1]=questionHtml；识别不到作答起点时 material=整卷、question=空
     */
    public String[] cleanPaperContent(String html)
    {
        if (html == null || html.trim().isEmpty())
        {
            return new String[] { "", "" };
        }
        Element root = Jsoup.parse(html).body();

        // 文档序定位材料/作答起点
        Element materialStart = null, answerStart = null;
        for (Element el : root.getAllElements())
        {
            if (el == root || !isHeadElement(el))
            {
                continue;
            }
            String text = el.text().trim();
            if (materialStart == null)
            {
                if (MATERIAL_HEAD.matcher(text).matches())
                {
                    materialStart = el;
                }
            }
            else if (answerStart == null && QUESTION_HEAD.matcher(text).matches())
            {
                answerStart = el;
                break;
            }
        }

        if (answerStart == null)
        {
            // 兜底：未识别到作答起点，整卷放材料栏
            log.warn("[真题清洗] 未识别到「作答要求」标题，整卷放材料栏");
            return new String[] { html, "" };
        }

        // question = 作答起点（含）→ 卷尾
        Element clone = root.clone();
        trimBeforeInPlace(clone, locate(clone, root, answerStart));
        String questionHtml = clone.html();

        // material = 材料起点（含）→ 作答起点（不含）；找不到材料起点则从卷首算起
        String materialHtml;
        if (materialStart != null)
        {
            clone = root.clone();
            trimFromInPlace(clone, locate(clone, root, answerStart));
            trimBeforeInPlace(clone, locate(clone, root, materialStart));
            materialHtml = clone.html();
        }
        else
        {
            clone = root.clone();
            trimFromInPlace(clone, locate(clone, root, answerStart));
            materialHtml = clone.html();
        }
        return new String[] { materialHtml, questionHtml };
    }

    /**
     * 标题元素判定：h1/h2，或文本长度 ≤ 12 的 p/div
     */
    private boolean isHeadElement(Element el)
    {
        String tag = el.tagName();
        if ("h1".equals(tag) || "h2".equals(tag))
        {
            return true;
        }
        return ("p".equals(tag) || "div".equals(tag)) && el.text().length() <= 12;
    }

    /**
     * 计算 target 相对 origRoot 的元素索引路径，并到 cloneRoot 中定位对应节点
     */
    private Element locate(Element cloneRoot, Element origRoot, Element target)
    {
        Deque<Integer> path = new ArrayDeque<>();
        for (Element n = target; n != null && n != origRoot; n = n.parent())
        {
            path.addFirst(n.parent().children().indexOf(n));
        }
        Element node = cloneRoot;
        for (int idx : path)
        {
            node = node.children().get(idx);
        }
        return node;
    }

    /**
     * 就地裁掉 node 及其在文档序之后的所有内容（首层连同 node 一起裁，上层保留已裁剪的祖先子树）
     */
    private void trimFromInPlace(Element cloneRoot, Element node)
    {
        boolean first = true;
        while (node != cloneRoot)
        {
            Element parent = node.parent();
            List<Element> sib = new ArrayList<>(parent.children());
            int i = sib.indexOf(node);
            sib.subList(first ? i : i + 1, sib.size()).forEach(Element::remove);
            first = false;
            node = parent;
        }
    }

    /**
     * 就地裁掉 node 在文档序之前的所有内容（各层规则一致：删前置兄弟、保留本层节点）
     */
    private void trimBeforeInPlace(Element cloneRoot, Element node)
    {
        while (node != cloneRoot)
        {
            Element parent = node.parent();
            List<Element> sib = new ArrayList<>(parent.children());
            int i = sib.indexOf(node);
            sib.subList(0, i).forEach(Element::remove);
            node = parent;
        }
    }
}
