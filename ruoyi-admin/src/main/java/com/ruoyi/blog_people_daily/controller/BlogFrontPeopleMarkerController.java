package com.ruoyi.blog_people_daily.controller;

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
 * 人民时评正文标记 前台接口（登录可见，按 user 私有）
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/blog/renmin/marker")
public class BlogFrontPeopleMarkerController extends BaseController
{
    @Autowired
    private IBlogPeopleMarkerService markerService;

    /**
     * 获取当前用户对某文章的标记列表
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list/{articleId}")
    public AjaxResult list(@PathVariable Long articleId)
    {
        List<BlogPeopleMarker> list = markerService.selectMarkerList("renmin", articleId, SecurityUtils.getUserId());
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
