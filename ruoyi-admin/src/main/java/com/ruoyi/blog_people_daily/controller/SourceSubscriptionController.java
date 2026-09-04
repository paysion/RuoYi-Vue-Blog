package com.ruoyi.blog_people_daily.controller;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.blog_people_daily.domain.BlogSourceSubscription;
import com.ruoyi.blog_people_daily.provider.Provider;
import com.ruoyi.blog_people_daily.service.ISourceSubscriptionService;

/**
 * 订阅源管理 Controller
 *
 * <p>仅提供「启停 + 备注/排序编辑」，不做新增/删除：来源本体由 {@link Provider} 代码决定，
 * 新增来源 = 新增一个 Provider 实现，订阅表随查询自动同步。
 *
 * @author ruoyi
 * @date 2026-09-03
 */
@RestController
@RequestMapping("/blog_people_daily/source")
public class SourceSubscriptionController extends BaseController
{
    @Autowired
    private ISourceSubscriptionService subscribeService;

    /** 全部 Provider（Spring 按类型收集），用于把代码来源同步进订阅表 */
    @Autowired
    private List<Provider> providers;

    /**
     * 查询订阅源列表（先同步代码来源，保证新 Provider 出现即入表且默认启用）
     */
    @PreAuthorize("@ss.hasPermi('blog_people_daily:source:list')")
    @GetMapping("/list")
    public TableDataInfo list(BlogSourceSubscription blogSourceSubscription)
    {
        subscribeService.syncProvidersFromCode(providers);
        startPage();
        List<BlogSourceSubscription> list = subscribeService.selectBlogSourceSubscriptionList(blogSourceSubscription);
        return getDataTable(list);
    }

    /**
     * 获取订阅源详细信息
     */
    @PreAuthorize("@ss.hasPermi('blog_people_daily:source:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(subscribeService.selectBlogSourceSubscriptionById(id));
    }

    /**
     * 修改订阅源（备注/排序）
     */
    @PreAuthorize("@ss.hasPermi('blog_people_daily:source:edit')")
    @Log(title = "订阅源管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody BlogSourceSubscription blogSourceSubscription)
    {
        return toAjax(subscribeService.updateBlogSourceSubscription(blogSourceSubscription));
    }

    /**
     * 修改订阅源启停状态
     */
    @PreAuthorize("@ss.hasPermi('blog_people_daily:source:edit')")
    @Log(title = "订阅源管理", businessType = BusinessType.UPDATE)
    @PutMapping("/changeStatus/{id}/{status}")
    public AjaxResult changeStatus(@PathVariable("id") Long id, @PathVariable("status") String status)
    {
        return toAjax(subscribeService.changeStatus(id, status));
    }
}