package com.ruoyi.blog_xingce.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.blog_xingce.domain.XingcePaper;
import com.ruoyi.blog_xingce.domain.XingceQuestion;
import com.ruoyi.blog_xingce.service.IXingcePaperService;
import com.ruoyi.blog_xingce.service.IXingcePaperQuestionService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;

/**
 * 行测真题卷 前台接口（免登录，供「往年真题」阅卷浏览页使用）
 *
 * 与工作台接口的区别：本控制器挂在 /blog/xingce/** 下，由 SecurityConfig 的 /blog/** 整体放行，
 * 不标注 @PreAuthorize；而 /blog/workbench/xingce/** 下同名接口均为登录私密。
 *
 * @author ruoyi
 * @date 2026-09-14
 */
@RestController
@RequestMapping("/blog/xingce/paper")
public class BlogFrontXingcePaperController extends BaseController
{
    @Autowired
    private IXingcePaperService xingcePaperService;

    @Autowired
    private IXingcePaperQuestionService xingcePaperQuestionService;

    /**
     * 查询行测真题卷列表（免登录；仅元信息，不含题目）
     */
    @GetMapping("/list")
    public AjaxResult list(XingcePaper xingcePaper)
    {
        List<XingcePaper> list = xingcePaperService.selectXingcePaperList(xingcePaper);
        return success(list);
    }

    /**
     * 查询行测真题卷详情（卷信息 + 按卷内题号排序的整卷题目，含答案/解析与资料分析材料）
     *
     * @param withAnswer 是否带出答案与解析。套卷模拟作答时必须传 false ——
     *                   这个接口是免登录的，默认带答案意味着答案就在浏览器里，
     *                   作答就变成了走形式。阅卷浏览页才需要 true。
     */
    @GetMapping("/{id}/questions")
    public AjaxResult questions(@PathVariable Long id,
                                @RequestParam(defaultValue = "true") boolean withAnswer)
    {
        XingcePaper paper = xingcePaperService.selectXingcePaperById(id);
        if (paper == null)
        {
            return error("试卷不存在");
        }
        List<XingceQuestion> questions = xingcePaperQuestionService.selectQuestionListByPaperId(id);
        if (!withAnswer)
        {
            for (XingceQuestion question : questions)
            {
                question.setAnswer(null);
                question.setAnalysis(null);
            }
        }
        return AjaxResult.success().put("paper", paper).put("questions", questions);
    }
}