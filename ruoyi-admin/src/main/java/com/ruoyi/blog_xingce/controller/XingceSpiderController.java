package com.ruoyi.blog_xingce.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.blog_xingce.spider.GkzhentiSpider;

/**
 * 行测真题爬取 触发接口（工作台私密，需登录；逐题入库题库表）
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@RestController
@RequestMapping("/blog/workbench/xingce/spider")
public class XingceSpiderController extends BaseController
{
    @Autowired
    private GkzhentiSpider spider;

    /**
     * 手动触发一次行测爬取（后台异步执行，结果写入日志与题库表）
     *
     * 注意：本端点会触发数百条写入 + 图片下载，必须保留鉴权。
     * /blog/** 在 SecurityConfig 中是 permitAll，方法级注解是唯一门禁；
     * application.yml 的 admin.allowed-ips 只作用于登录流程，不是全局拦截器。
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/crawl")
    public AjaxResult crawl(@RequestParam(defaultValue = "江西") String province,
                            @RequestParam(defaultValue = "3") int years)
    {
        spider.crawlAsync(province, years);
        return success("爬取任务已启动（后台执行，完成后查看日志 / 题库表）");
    }
}
