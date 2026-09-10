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
import com.ruoyi.blog_shenlun.domain.ShenlunMaterial;
import com.ruoyi.blog_shenlun.service.IShenlunMaterialService;

/**
 * 申论素材 前台接口（工作台私密，需登录）
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@RestController
@RequestMapping("/blog/workbench/shenlun/material")
public class ShenlunMaterialController extends BaseController
{
    @Autowired
    private IShenlunMaterialService shenlunMaterialService;

    /**
     * 申论素材列表（分页，可按标题/标签/来源检索）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "10") Integer pageSize,
                           ShenlunMaterial query)
    {
        PageHelper.startPage(pageNum, pageSize);
        List<ShenlunMaterial> list = shenlunMaterialService.selectShenlunMaterialList(query);
        PageInfo<ShenlunMaterial> page = new PageInfo<>(list);
        return AjaxResult.success()
                .put("rows", page.getList())
                .put("total", page.getTotal());
    }

    /**
     * 申论素材详情
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(shenlunMaterialService.selectShenlunMaterialById(id));
    }

    /**
     * 新增申论素材
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public AjaxResult add(@RequestBody ShenlunMaterial shenlunMaterial)
    {
        return toAjax(shenlunMaterialService.insertShenlunMaterial(shenlunMaterial));
    }

    /**
     * 修改申论素材
     */
    @PreAuthorize("isAuthenticated()")
    @PutMapping
    public AjaxResult edit(@RequestBody ShenlunMaterial shenlunMaterial)
    {
        return toAjax(shenlunMaterialService.updateShenlunMaterial(shenlunMaterial));
    }

    /**
     * 删除申论素材
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(shenlunMaterialService.deleteShenlunMaterialByIds(ids));
    }
}