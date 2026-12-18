package com.ruoyi.study.shenlun.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.study.shenlun.spider.ShenlunSpider;

/**
 * 申论真题爬取 触发接口（工作台私密，需登录；整卷清洗后入库往年真题 blog_shenlun_paper）
 *
 * @author ruoyi
 * @date 2026-09-11
 */
@RestController
@RequestMapping("/blog/workbench/shenlun/spider")
public class ShenlunSpiderController extends BaseController
{
    @Autowired
    private ShenlunSpider spider;

    /**
     * 手动触发一次申论爬取（后台异步执行；全量抓取，按来源卷幂等去重）
     *
     * 注意：本端点会触发整卷写入 + 图片下载，必须保留鉴权。
     * /blog/** 在 SecurityConfig 中是 permitAll，方法级注解是唯一门禁；
     * application.yml 的 admin.allowed-ips 只作用于登录流程，不是全局拦截器。
     */
    @PreAuthorize("@ss.hasRole('editor')")
    @PostMapping("/crawl")
    public AjaxResult crawl(@RequestParam(defaultValue = "国考") String province)
    {
        spider.crawlAsync(province);
        return success("爬取任务已启动（后台执行，完成后查看日志 / 往年真题列表）");
    }

    /**
     * 对已入库的存量卷重跑清洗，回填材料/作答要求切分字段（同步执行，本地处理秒级完成）
     */
    @PreAuthorize("@ss.hasRole('editor')")
    @PostMapping("/reclean")
    public AjaxResult reclean()
    {
        return success(spider.recleanAll());
    }
}
