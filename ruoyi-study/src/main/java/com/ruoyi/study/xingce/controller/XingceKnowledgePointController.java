package com.ruoyi.study.xingce.controller;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.study.xingce.domain.XingceKnowledgePoint;
import com.ruoyi.study.xingce.domain.XingceQuestion;
import com.ruoyi.study.xingce.service.IXingceKnowledgePointService;

/**
 * 行测知识点树 前台接口（工作台私密，需登录）
 *
 * 「知识点大纲维护」页面同时服务两个页签：大纲树（树 CRUD）与题目挂载（link/unlink）。
 * 只有叶子节点可以挂题与建卡，父节点会被服务端拒绝。
 *
 * @author ruoyi
 * @date 2026-09-23
 */
@RestController
@RequestMapping("/blog/workbench/xingce/kp")
public class XingceKnowledgePointController extends BaseController
{
    @Autowired
    private IXingceKnowledgePointService xingceKnowledgePointService;

    /**
     * 知识点树（讲台左栏「知识树」页签 / 大纲维护页签）
     *
     * 每个节点附带当前用户的卡片状态（nodeStatus），父节点取子节点聚合。
     *
     * @param module 模块名（可空，空则返回全部六个模块）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/tree")
    public AjaxResult tree(@RequestParam(required = false) String module)
    {
        return success(xingceKnowledgePointService.selectTree(module, SecurityUtils.getUserId()));
    }

    /**
     * 知识点列表（扁平，不带卡片状态，供维护表格用）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public AjaxResult list(XingceKnowledgePoint query)
    {
        query.setUserId(SecurityUtils.getUserId());
        return success(xingceKnowledgePointService.selectList(query));
    }

    /**
     * 知识点详情
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(requireVisible(id));
    }

    /**
     * 新增知识点
     *
     * 请求体里的 userId 会被服务端覆写为当前登录用户（个人扩展节点），传了也不生效。
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public AjaxResult add(@RequestBody XingceKnowledgePoint knowledgePoint)
    {
        validateParent(knowledgePoint.getParentId());
        // 作者/编辑/管理员维护公共大纲；普通学习者新增的是自己的个人扩展节点
        knowledgePoint.setUserId(canManagePublic() ? null : SecurityUtils.getUserId());
        return toAjax(xingceKnowledgePointService.insert(knowledgePoint));
    }

    /**
     * 修改知识点
     */
    @PreAuthorize("isAuthenticated()")
    @PutMapping
    public AjaxResult edit(@RequestBody XingceKnowledgePoint knowledgePoint)
    {
        if (knowledgePoint.getId() == null)
        {
            throw new ServiceException("知识点ID不能为空");
        }
        requireManageable(knowledgePoint.getId());
        validateParent(knowledgePoint.getParentId());
        return toAjax(xingceKnowledgePointService.update(knowledgePoint));
    }

    /**
     * 删除知识点
     *
     * 有子节点或已被费曼卡引用时会被拒绝，错误信息里带节点名，便于定位。
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        for (Long id : ids)
        {
            requireManageable(id);
        }
        return toAjax(xingceKnowledgePointService.deleteByIds(ids));
    }

    /**
     * 某知识点下已挂的题目（带题干，供维护页展示）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{kpId}/questions")
    public AjaxResult linkedQuestions(@PathVariable Long kpId)
    {
        requireVisible(kpId);
        List<XingceQuestion> questions = xingceKnowledgePointService.selectLinkedQuestions(kpId);
        return success(questions);
    }

    /**
     * 批量把题目挂到知识点下（重复挂载幂等，不会报错也不会重复插）
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{kpId}/link")
    public AjaxResult link(@PathVariable Long kpId, @RequestBody Long[] questionIds)
    {
        requireManageable(kpId);
        return success(xingceKnowledgePointService.linkQuestions(kpId, questionIds));
    }

    /**
     * 解除某知识点下若干题目的关联
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{kpId}/link")
    public AjaxResult unlink(@PathVariable Long kpId, @RequestBody Long[] questionIds)
    {
        requireManageable(kpId);
        return toAjax(xingceKnowledgePointService.unlinkQuestions(kpId, questionIds));
    }

    private XingceKnowledgePoint requireVisible(Long id)
    {
        XingceKnowledgePoint knowledgePoint = requireExisting(id);
        if (knowledgePoint.getUserId() == null
                || knowledgePoint.getUserId().equals(SecurityUtils.getUserId())
                || SecurityUtils.hasRole("admin"))
        {
            return knowledgePoint;
        }
        throw new ServiceException("无权访问他人的个人知识点");
    }

    private XingceKnowledgePoint requireManageable(Long id)
    {
        XingceKnowledgePoint knowledgePoint = requireExisting(id);
        // 公共节点只允许作者/编辑/管理员维护；个人节点只允许本人（或管理员）维护
        if ((knowledgePoint.getUserId() == null && canManagePublic())
                || (knowledgePoint.getUserId() != null
                && (knowledgePoint.getUserId().equals(SecurityUtils.getUserId())
                || SecurityUtils.hasRole("admin"))))
        {
            return knowledgePoint;
        }
        throw new ServiceException("无权修改该知识点");
    }

    private XingceKnowledgePoint requireExisting(Long id)
    {
        XingceKnowledgePoint knowledgePoint = xingceKnowledgePointService.selectById(id);
        if (knowledgePoint == null)
        {
            throw new ServiceException("知识点不存在");
        }
        return knowledgePoint;
    }

    private void validateParent(Long parentId)
    {
        if (parentId != null && parentId != 0L)
        {
            requireVisible(parentId);
        }
    }

    private boolean canManagePublic()
    {
        return SecurityUtils.hasRole("admin")
                || SecurityUtils.hasRole("editor")
                || SecurityUtils.hasRole("author");
    }
}
