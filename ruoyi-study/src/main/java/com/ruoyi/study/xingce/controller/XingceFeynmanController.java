package com.ruoyi.study.xingce.controller;

import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.study.xingce.domain.XingceFeynmanCard;
import com.ruoyi.study.xingce.service.IXingceFeynmanService;

/**
 * 费曼学习卡片 前台接口（工作台私密，需登录）
 *
 * 对应工作台「讲台」页。三个动作要分清：
 *   POST          建卡（首次复述 → 时间线第 1 行）
 *   POST /{id}/review 复习（追加时间线一行 + 重算排期）
 *   PUT           编辑（只改内容，不追加复习记录、不重算次数）
 *
 * 请求体里的 userId 会被服务端无条件覆写为当前登录用户，传了也不生效。
 *
 * @author ruoyi
 * @date 2026-09-23
 */
@RestController
@RequestMapping("/blog/workbench/xingce/feynman")
public class XingceFeynmanController extends BaseController
{
    @Autowired
    private IXingceFeynmanService xingceFeynmanService;

    /**
     * 讲台左栏「待讲」队列
     *
     * @return due（今日到期）/ undone（未完成）/ pendingWrong（待讲清的错题）+ 两个总数
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/queue")
    public AjaxResult queue()
    {
        Map<String, Object> queue = xingceFeynmanService.selectQueue(SecurityUtils.getUserId());
        return success(queue);
    }

    /**
     * 按知识点取卡（选完知识点后判断「建新卡」还是「进复习」）
     *
     * 无卡时 data 为 null，前端据此进入建卡模式。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/byKp/{kpId}")
    public AjaxResult getByKp(@PathVariable Long kpId)
    {
        return success(xingceFeynmanService.selectCardByKp(kpId, SecurityUtils.getUserId()));
    }

    /**
     * 卡片详情（含关联题目、复习时间线、知识点路径、逾期天数）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{cardId}")
    public AjaxResult getInfo(@PathVariable Long cardId)
    {
        return success(xingceFeynmanService.selectCardDetail(cardId, SecurityUtils.getUserId()));
    }

    /**
     * 新建卡片
     *
     * myExplanation 不能为空；状态为 mastered 或掌握度 >= 4 时要求 secondExplanation 非空（防自欺）。
     * 返回体里带服务端算好的 nextReviewTime。
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public AjaxResult add(@RequestBody XingceFeynmanCard card)
    {
        return success(xingceFeynmanService.saveCard(card, SecurityUtils.getUserId()));
    }

    /**
     * 编辑卡片（修正已有内容，不追加复习记录）
     */
    @PreAuthorize("isAuthenticated()")
    @PutMapping
    public AjaxResult edit(@RequestBody XingceFeynmanCard card)
    {
        return success(xingceFeynmanService.updateCard(card, SecurityUtils.getUserId()));
    }

    /**
     * 复习一次：追加时间线一行、更新最近复述与排期
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{cardId}/review")
    public AjaxResult review(@PathVariable Long cardId, @RequestBody XingceFeynmanCard card)
    {
        return success(xingceFeynmanService.reviewCard(cardId, card, SecurityUtils.getUserId()));
    }

    /**
     * 删除卡片（连同复习时间线）
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(xingceFeynmanService.deleteByIds(ids, SecurityUtils.getUserId()));
    }
}
