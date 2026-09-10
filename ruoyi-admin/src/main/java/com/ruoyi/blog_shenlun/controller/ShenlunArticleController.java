package com.ruoyi.blog_shenlun.controller;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.blog_shenlun.domain.ShenlunArticle;
import com.ruoyi.blog_shenlun.service.IShenlunArticleService;

/**
 * 申论文章 前台接口（工作台私密，需登录）
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@RestController
@RequestMapping("/blog/workbench/shenlun/article")
public class ShenlunArticleController extends BaseController
{
    @Autowired
    private IShenlunArticleService shenlunArticleService;

    /**
     * 申论文章列表（分页，可按类型/状态/标题/标签过滤）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "10") Integer pageSize,
                           ShenlunArticle query)
    {
        PageHelper.startPage(pageNum, pageSize);
        List<ShenlunArticle> list = shenlunArticleService.selectShenlunArticleList(query);
        PageInfo<ShenlunArticle> page = new PageInfo<>(list);
        return AjaxResult.success()
                .put("rows", page.getList())
                .put("total", page.getTotal());
    }

    /**
     * 申论文章详情
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(shenlunArticleService.selectShenlunArticleById(id));
    }

    /**
     * 新增申论文章
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public AjaxResult add(@RequestBody ShenlunArticle shenlunArticle)
    {
        return toAjax(shenlunArticleService.insertShenlunArticle(shenlunArticle));
    }

    /**
     * 修改申论文章
     */
    @PreAuthorize("isAuthenticated()")
    @PutMapping
    public AjaxResult edit(@RequestBody ShenlunArticle shenlunArticle)
    {
        return toAjax(shenlunArticleService.updateShenlunArticle(shenlunArticle));
    }

    /**
     * 删除申论文章
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(shenlunArticleService.deleteShenlunArticleByIds(ids));
    }
}