package com.ruoyi.study.xingce.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.study.xingce.service.IXingceTodayService;

/**
 * 工作台「今日」页的补充接口（工作台私密，需登录）
 *
 * 行动清单（待复习 / 待讲清的错题）在
 * {@link XingceFeynmanController#queue()} 里，这里只补两块：
 *   ③「接着上次」的续刷信息  ④「进度与统计」的聚合数字
 *
 * 刻意拆两个接口而不是合成一个巨石 DTO：stats 计算重（跨天聚合）将来可以单独加缓存，
 * resume 只是一个单行查询；合成一个以后加字段就要动整个接口。
 *
 * @author ruoyi
 * @date 2026-09-24
 */
@RestController
@RequestMapping("/blog/workbench/xingce/today")
public class XingceTodayController extends BaseController
{
    @Autowired
    private IXingceTodayService xingceTodayService;

    /**
     * 接着上次刷（行测侧）
     *
     * @return hasRecord 为 false 表示还没做过题
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/resume")
    public AjaxResult resume()
    {
        return success(xingceTodayService.selectResume(SecurityUtils.getUserId()));
    }

    /**
     * 学习统计
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/stats")
    public AjaxResult stats()
    {
        return success(xingceTodayService.selectStats(SecurityUtils.getUserId()));
    }
}
