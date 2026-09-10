package com.ruoyi.blog_xingce.task;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.ruoyi.blog_xingce.spider.GkzhentiSpider;

/**
 * 公开真题库定时抓取任务
 * invokeTarget = gkzhentiTask.fetch 或 gkzhentiTask.fetchParams('行测,江西,3')
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Component("gkzhentiTask")
public class GkzhentiTask
{
    private static final Logger log = LoggerFactory.getLogger(GkzhentiTask.class);

    @Autowired
    private GkzhentiSpider spider;

    /**
     * 无参入口：默认抓「行测 + 江西 + 近3年」
     */
    public void fetch()
    {
        run("行测", "江西", 3);
    }

    /**
     * 带参入口：params 形如 "类别,省份,近N年"（如 "行测,江西,3"）
     */
    public void fetchParams(String params)
    {
        String cls = "行测";
        String province = "江西";
        int years = 3;

        if (params != null && !params.trim().isEmpty())
        {
            String[] p = params.split(",");
            if (p.length >= 1 && !p[0].trim().isEmpty())
            {
                cls = p[0].trim();
            }
            if (p.length >= 2 && !p[1].trim().isEmpty())
            {
                province = p[1].trim();
            }
            if (p.length >= 3)
            {
                try
                {
                    years = Integer.parseInt(p[2].trim());
                }
                catch (NumberFormatException ignore)
                {
                    // 保留默认值
                }
            }
        }
        run(cls, province, years);
    }

    private void run(String cls, String province, int years)
    {
        try
        {
            String result = spider.crawl(cls, province, years);
            log.info("[真题爬取] 定时任务完成：{}", result);
        }
        catch (Exception e)
        {
            // 异常不抛断，由 sys_job_log 兜底
            log.error("[真题爬取] 定时任务异常：{}", e.getMessage(), e);
        }
    }
}