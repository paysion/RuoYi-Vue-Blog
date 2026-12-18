package com.ruoyi.study.xingce.controller;

import java.util.List;
import java.util.Objects;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.study.xingce.domain.XingceWrongBook;
import com.ruoyi.study.xingce.service.IXingceWrongBookService;

/**
 * 行测错题本 前台接口（工作台私密，需登录）
 *
 * 错题的入口在「刷题」答错时自动收录（见 XingceAnswerController），本控制器只负责读与状态流转。
 * 注意：错题的终局动作是「去讲台讲清它」，所以错题本不单独占工作台菜单，它同时服务于
 * 「今日」页第②块和讲台左栏的「待讲清的错题」分组。
 *
 * @author ruoyi
 * @date 2026-09-23
 */
@RestController
@RequestMapping("/blog/workbench/xingce/wrong")
public class XingceWrongBookController extends BaseController
{
    @Autowired
    private IXingceWrongBookService xingceWrongBookService;

    /**
     * 错题列表（联题目表带出题干、选项、答案、解析、模块名，以及是否已建费曼卡）
     *
     * @param status 状态（0错题中 1已掌握，空则全部）
     * @param moduleId 模块ID（可空）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "10") Integer pageSize,
                           @RequestParam(required = false) String status,
                           @RequestParam(required = false) Long moduleId)
    {
        XingceWrongBook query = new XingceWrongBook();
        query.setUserId(SecurityUtils.getUserId());
        query.setStatus(status);
        query.setModuleId(moduleId);
        PageHelper.startPage(pageNum, pageSize);
        List<XingceWrongBook> list = xingceWrongBookService.selectWrongListWithQuestion(query);
        PageInfo<XingceWrongBook> page = new PageInfo<>(list);
        return AjaxResult.success()
                .put("rows", page.getList())
                .put("total", page.getTotal());
    }

    /**
     * 修改错题状态（标记「已掌握」或重新放回「错题中」）
     *
     * 只允许改 status：question_id / user_id / wrong_count 由判分流程维护，不接受外部覆写。
     */
    @PreAuthorize("isAuthenticated()")
    @PutMapping("/{id}")
    public AjaxResult edit(@PathVariable Long id, @RequestBody XingceWrongBook body)
    {
        XingceWrongBook owned = assertOwned(id);
        XingceWrongBook update = new XingceWrongBook();
        update.setId(owned.getId());
        update.setStatus(body.getStatus());
        return toAjax(xingceWrongBookService.updateXingceWrongBook(update));
    }

    /**
     * 移出错题本（物理删除；题目的做题记录不受影响）
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        for (Long id : ids)
        {
            assertOwned(id);
        }
        return toAjax(xingceWrongBookService.deleteXingceWrongBookByIds(ids));
    }

    /**
     * 校验错题存在且属于当前用户
     *
     * @param id 错题主键
     * @return 错题
     */
    private XingceWrongBook assertOwned(Long id)
    {
        XingceWrongBook wrong = xingceWrongBookService.selectXingceWrongBookById(id);
        if (wrong == null)
        {
            throw new com.ruoyi.common.exception.ServiceException("错题记录不存在");
        }
        Long userId = SecurityUtils.getUserId();
        if (!Objects.equals(wrong.getUserId(), userId))
        {
            throw new com.ruoyi.common.exception.ServiceException("无权操作他人的错题");
        }
        return wrong;
    }
}
