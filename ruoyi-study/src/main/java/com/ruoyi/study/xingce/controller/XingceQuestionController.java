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
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.study.xingce.domain.XingceQuestion;
import com.ruoyi.study.xingce.service.IXingceModuleService;
import com.ruoyi.study.xingce.service.IXingceQuestionService;

/**
 * 行测题目 前台接口（工作台私密，需登录）
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@RestController
@RequestMapping("/blog/workbench/xingce/question")
public class XingceQuestionController extends BaseController
{
    @Autowired
    private IXingceQuestionService xingceQuestionService;

    @Autowired
    private IXingceModuleService xingceModuleService;

    /**
     * 行测题目列表（分页，可按模块/题型/材料过滤）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "10") Integer pageSize,
                           XingceQuestion query)
    {
        PageHelper.startPage(pageNum, pageSize);
        List<XingceQuestion> list = xingceQuestionService.selectXingceQuestionList(query);
        if (!canMaintainQuestions()) {
            list.forEach(question -> {
                question.setAnswer(null);
                question.setAnalysis(null);
            });
        }
        PageInfo<XingceQuestion> page = new PageInfo<>(list);
        return AjaxResult.success()
                .put("rows", page.getList())
                .put("total", page.getTotal());
    }

    /**
     * 行测模块字典列表（供工作台筛选 chips 使用，按排序号升序）
     * 与 {id} 同级，Spring 优先精确匹配字面量段，不会被 /{id} 吃掉
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/modules")
    public AjaxResult modules()
    {
        return success(xingceModuleService.selectXingceModuleList());
    }

    /**
     * 行测题目详情
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        XingceQuestion question = xingceQuestionService.selectXingceQuestionById(id);
        if (question != null && !canMaintainQuestions()) {
            question.setAnswer(null);
            question.setAnalysis(null);
        }
        return success(question);
    }

    /**
     * 新增行测题目
     */
    @PreAuthorize("@ss.hasPermi('study:xingce:question:add')")
    @PostMapping
    public AjaxResult add(@RequestBody XingceQuestion xingceQuestion)
    {
        return toAjax(xingceQuestionService.insertXingceQuestion(xingceQuestion));
    }

    /**
     * 修改行测题目
     */
    @PreAuthorize("@ss.hasPermi('study:xingce:question:edit')")
    @PutMapping
    public AjaxResult edit(@RequestBody XingceQuestion xingceQuestion)
    {
        return toAjax(xingceQuestionService.updateXingceQuestion(xingceQuestion));
    }

    /**
     * 删除行测题目
     */
    @PreAuthorize("@ss.hasPermi('study:xingce:question:remove')")
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(xingceQuestionService.deleteXingceQuestionByIds(ids));
    }

    private boolean canMaintainQuestions()
    {
        return SecurityUtils.hasPermi("study:xingce:question:edit");
    }
}
