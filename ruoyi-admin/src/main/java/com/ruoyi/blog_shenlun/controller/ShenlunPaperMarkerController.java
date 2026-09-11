package com.ruoyi.blog_shenlun.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.blog_people_daily.domain.BlogPeopleMarker;
import com.ruoyi.blog_people_daily.service.IBlogPeopleMarkerService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 申论真题正文标记 前台接口（复用人民时评标记存储，module=shenlun_paper，需登录）
 *
 * @author ruoyi
 * @date 2026-09-11
 */
@RestController
@RequestMapping("/blog/shenlun/paper/marker")
public class ShenlunPaperMarkerController extends BaseController
{
    /** 标记存储所属模块：申论真题 */
    private static final String MODULE = "shenlun_paper";

    @Autowired
    private IBlogPeopleMarkerService markerService;

    /**
     * 获取当前用户对某试卷的标记列表
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list/{paperId}")
    public AjaxResult list(@PathVariable Long paperId)
    {
        List<BlogPeopleMarker> list = markerService.selectMarkerList(MODULE, paperId, SecurityUtils.getUserId());
        return success(list);
    }

    /**
     * 新增标记（返回带 id 的 marker）
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public AjaxResult add(@RequestBody BlogPeopleMarker marker)
    {
        marker.setUserId(SecurityUtils.getUserId());
        marker.setModule(MODULE);
        markerService.insertMarker(marker);
        return success(marker);
    }

    /**
     * 删除标记（校验归属）
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{id}")
    public AjaxResult delete(@PathVariable Long id)
    {
        return toAjax(markerService.deleteMarker(id, SecurityUtils.getUserId()));
    }
}
