package com.ruoyi.study.shenlun.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.study.shenlun.domain.ShenlunPaper;
import com.ruoyi.study.shenlun.service.IShenlunPaperService;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;

/**
 * 申论真题卷 前台接口（免登录，供「往年真题」浏览页使用）
 *
 * @author ruoyi
 * @date 2026-09-11
 */
@RestController
@RequestMapping("/blog/shenlun/paper")
public class BlogFrontShenlunPaperController extends BaseController
{
    @Autowired
    private IShenlunPaperService shenlunPaperService;

    /**
     * 查询申论真题卷列表（可按地区/年份过滤；不含整卷 HTML 大字段）
     */
    @Anonymous
    @GetMapping("/list")
    public AjaxResult list(ShenlunPaper shenlunPaper)
    {
        List<ShenlunPaper> list = shenlunPaperService.selectShenlunPaperList(shenlunPaper);
        return success(list);
    }

    /**
     * 查询申论真题卷详情（含整卷 HTML 与参考答案）
     */
    @Anonymous
    @GetMapping("/{id}")
    public AjaxResult detail(@PathVariable Long id)
    {
        return success(shenlunPaperService.selectShenlunPaperById(id));
    }
}
