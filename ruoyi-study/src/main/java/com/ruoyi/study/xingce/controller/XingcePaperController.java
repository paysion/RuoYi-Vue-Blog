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
import com.ruoyi.study.xingce.domain.XingcePaper;
import com.ruoyi.study.xingce.service.IXingcePaperService;

/**
 * 行测真题卷 前台接口（工作台私密，需登录）
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@RestController
@RequestMapping("/blog/workbench/xingce/paper")
public class XingcePaperController extends BaseController
{
    @Autowired
    private IXingcePaperService xingcePaperService;

    /**
     * 行测真题卷列表（分页，可按年份过滤）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "10") Integer pageSize,
                           XingcePaper query)
    {
        PageHelper.startPage(pageNum, pageSize);
        List<XingcePaper> list = xingcePaperService.selectXingcePaperList(query);
        PageInfo<XingcePaper> page = new PageInfo<>(list);
        return AjaxResult.success()
                .put("rows", page.getList())
                .put("total", page.getTotal());
    }

    /**
     * 行测真题卷详情
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(xingcePaperService.selectXingcePaperById(id));
    }

    /**
     * 新增行测真题卷
     */
    @PreAuthorize("@ss.hasPermi('study:xingce:paper:add')")
    @PostMapping
    public AjaxResult add(@RequestBody XingcePaper xingcePaper)
    {
        return toAjax(xingcePaperService.insertXingcePaper(xingcePaper));
    }

    /**
     * 修改行测真题卷
     */
    @PreAuthorize("@ss.hasPermi('study:xingce:paper:edit')")
    @PutMapping
    public AjaxResult edit(@RequestBody XingcePaper xingcePaper)
    {
        return toAjax(xingcePaperService.updateXingcePaper(xingcePaper));
    }

    /**
     * 删除行测真题卷
     */
    @PreAuthorize("@ss.hasPermi('study:xingce:paper:remove')")
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(xingcePaperService.deleteXingcePaperByIds(ids));
    }
}
