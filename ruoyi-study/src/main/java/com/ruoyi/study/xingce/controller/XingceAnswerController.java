package com.ruoyi.study.xingce.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.study.xingce.domain.XingceAnswerRecord;
import com.ruoyi.study.xingce.domain.XingcePaperSubmit;
import com.ruoyi.study.xingce.service.IXingceAnswerRecordService;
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

    /**
     * 套卷批量交卷：一次事务判分全卷、批量落库、答错（且非空题）收录错题本
     *
     * 135 题逐题提交会产生 135 个事务，中途关闭还会留下半截数据，所以套卷必须走这个接口。
     * 空题（userAnswer 为空）不进错题本 —— 没做不等于做错。
     *
     * @param submit 交卷入参（paperId + 逐题作答）
     * @return total / answered / rightCount / wrongCount / blankCount / score + 逐题明细
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/submit-batch")
    public AjaxResult submitBatch(@RequestBody XingcePaperSubmit submit)
    {
        return success(xingceAnswerRecordService.submitPaper(submit, SecurityUtils.getUserId()));
    }

    /**
     * 查询作答记录（套卷断点续考用）
     *
     * 套卷作答状态可以完整重建：answer_record 上带 mode 与 paperId，
     * 所以关掉页面再回来能恢复答题卡。
     *
     * @param mode 作答模式（paper 为套卷）
     * @param paperId 套卷ID
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/records")
    public AjaxResult records(@RequestParam(required = false) String mode,
                              @RequestParam(required = false) Long paperId)
    {
        XingceAnswerRecord query = new XingceAnswerRecord();
        query.setUserId(SecurityUtils.getUserId());
        query.setMode(mode);
        query.setPaperId(paperId);
        return success(xingceAnswerRecordService.selectXingceAnswerRecordList(query));
    }
}
