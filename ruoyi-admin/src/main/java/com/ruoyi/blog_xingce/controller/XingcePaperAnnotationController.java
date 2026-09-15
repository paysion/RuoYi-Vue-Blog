package com.ruoyi.blog_xingce.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.blog_people_daily.domain.BlogPeopleAnnotation;
import com.ruoyi.blog_people_daily.service.IBlogPeopleAnnotationService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 行测真题批注 前台接口（复用人民时评批注存储，module=xingce_paper，需登录）
 *
 * @author ruoyi
 * @date 2026-09-15
 */
@RestController
@RequestMapping("/blog/xingce/paper/annotation")
public class XingcePaperAnnotationController extends BaseController
{
    /** 批注存储所属模块：行测真题 */
    private static final String MODULE = "xingce_paper";

    @Autowired
    private IBlogPeopleAnnotationService annotationService;

    /**
     * 获取当前用户对某试卷的批注列表
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list/{paperId}")
    public AjaxResult list(@PathVariable Long paperId)
    {
        List<BlogPeopleAnnotation> list = annotationService.selectAnnotationList(MODULE, paperId, SecurityUtils.getUserId());
        return success(list);
    }

    /**
     * 新增批注（返回带 id 的 annotation）
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public AjaxResult add(@RequestBody BlogPeopleAnnotation annotation)
    {
        annotation.setUserId(SecurityUtils.getUserId());
        annotation.setModule(MODULE);
        annotationService.insertAnnotation(annotation);
        return success(annotation);
    }

    /**
     * 更新批注（校验归属）
     */
    @PreAuthorize("isAuthenticated()")
    @PutMapping
    public AjaxResult update(@RequestBody BlogPeopleAnnotation annotation)
    {
        annotation.setUserId(SecurityUtils.getUserId());
        return toAjax(annotationService.updateAnnotation(annotation));
    }

    /**
     * 删除批注（校验归属）
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{id}")
    public AjaxResult delete(@PathVariable Long id)
    {
        return toAjax(annotationService.deleteAnnotation(id, SecurityUtils.getUserId()));
    }
}
