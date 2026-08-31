package com.ruoyi.blog_people_daily.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.ruoyi.blog_people_daily.domain.BlogPeopleDaily;
import com.ruoyi.blog_people_daily.service.IBlogPeopleDailyService;
import com.ruoyi.blog_people_daily.service.PeopleDailyFetcher;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.LimitType;

/**
 * 人民日报时评 前台只读接口
 * 登录可见（common+ 角色），未登录由 SecurityConfig 默认 authenticated() 拦截
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/blog/renmin")
public class BlogFrontPeopleDailyController extends BaseController
{
    @Autowired
    private IBlogPeopleDailyService peopleDailyService;

    @Autowired
    private PeopleDailyFetcher peopleDailyFetcher;

    /**
     * 时评列表（按 publish_time 倒序，分页）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "10") Integer pageSize,
                           BlogPeopleDaily query)
    {
        PageHelper.startPage(pageNum, pageSize);
        List<BlogPeopleDaily> list = peopleDailyService.selectBlogPeopleDailyList(query);
        PageInfo<BlogPeopleDaily> page = new PageInfo<>(list);
        return AjaxResult.success()
                .put("rows", page.getList())
                .put("total", page.getTotal());
    }

    /**
     * 时评详情（阅读数 +1）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public AjaxResult detail(@PathVariable Long id)
    {
        BlogPeopleDaily article = peopleDailyService.selectBlogPeopleDailyById(id);
        if (article == null)
        {
            return AjaxResult.error("文章不存在");
        }
        return AjaxResult.success(article);
    }

    /**
     * 手动抓取最新人民时评（前端仅“今天”空态触发，去重幂等）
     */
    @PreAuthorize("isAuthenticated()")
    @RateLimiter(key = "renmin:fetch", time = 60, count = 3, limitType = LimitType.IP)
    @PostMapping("/fetch")
    public AjaxResult fetch()
    {
        int count = peopleDailyFetcher.fetchAndStore();
        return AjaxResult.success(count);
    }

    /**
     * 归档文章（永久保留，不受过期清理影响）
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/archive/{id}")
    public AjaxResult archive(@PathVariable Long id)
    {
        return toAjax(peopleDailyService.archiveDaily(id));
    }

    /**
     * 取消归档文章
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/unarchive/{id}")
    public AjaxResult unarchive(@PathVariable Long id)
    {
        return toAjax(peopleDailyService.unarchiveDaily(id));
    }
}
