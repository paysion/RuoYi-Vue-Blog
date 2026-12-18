package com.ruoyi.study.xingce.controller;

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
import com.ruoyi.study.xingce.domain.XingceMaterial;
import com.ruoyi.study.xingce.service.IXingceMaterialService;

/**
 * 行测资料分析材料 前台接口（工作台私密，需登录）
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@RestController
@RequestMapping("/blog/workbench/xingce/material")
public class XingceMaterialController extends BaseController
{
    @Autowired
    private IXingceMaterialService xingceMaterialService;

    /**
     * 行测资料分析材料列表（分页）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "10") Integer pageSize,
                           XingceMaterial query)
    {
        PageHelper.startPage(pageNum, pageSize);
        List<XingceMaterial> list = xingceMaterialService.selectXingceMaterialList(query);
        PageInfo<XingceMaterial> page = new PageInfo<>(list);
        return AjaxResult.success()
                .put("rows", page.getList())
                .put("total", page.getTotal());
    }

    /**
     * 行测资料分析材料详情
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(xingceMaterialService.selectXingceMaterialById(id));
    }

    /**
     * 新增行测资料分析材料
     */
    @PreAuthorize("@ss.hasPermi('study:xingce:material:add')")
    @PostMapping
    public AjaxResult add(@RequestBody XingceMaterial xingceMaterial)
    {
        return toAjax(xingceMaterialService.insertXingceMaterial(xingceMaterial));
    }

    /**
     * 修改行测资料分析材料
     */
    @PreAuthorize("@ss.hasPermi('study:xingce:material:edit')")
    @PutMapping
    public AjaxResult edit(@RequestBody XingceMaterial xingceMaterial)
    {
        return toAjax(xingceMaterialService.updateXingceMaterial(xingceMaterial));
    }

    /**
     * 删除行测资料分析材料
     */
    @PreAuthorize("@ss.hasPermi('study:xingce:material:remove')")
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(xingceMaterialService.deleteXingceMaterialByIds(ids));
    }
}
