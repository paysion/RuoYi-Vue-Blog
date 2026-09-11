package com.ruoyi.blog_xingce.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.blog_xingce.domain.XingceAnswerRecord;
import com.ruoyi.blog_xingce.service.IXingceAnswerRecordService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 行测答题 前台接口（工作台私密，需登录）
 *
 * @author ruoyi
 * @date 2026-09-10
 */
@RestController
@RequestMapping("/blog/workbench/xingce/answer")
public class XingceAnswerController extends BaseController
{
    @Autowired
    private IXingceAnswerRecordService xingceAnswerRecordService;

    /**
     * 提交单题作答：判分 + 落做题记录 + 答错收录错题本
     *
     * 入参直接复用 XingceAnswerRecord（形状恰为 questionId/userAnswer/mode/paperId）。
     * 请求体里的 userId 与 isCorrect 会被服务端无条件覆写，传了也不生效。
     *
     * @param body 作答内容
     * @return 判分结果（isCorrect / answer / analysis）
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/submit")
    public AjaxResult submit(@RequestBody XingceAnswerRecord body)
    {
        return success(xingceAnswerRecordService.submitAnswer(
                body.getQuestionId(),
                body.getUserAnswer(),
                body.getMode(),
                body.getPaperId(),
                SecurityUtils.getUserId()));
    }
}
