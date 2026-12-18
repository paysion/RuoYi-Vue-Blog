package com.ruoyi.study.xingce.controller;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.ruoyi.study.xingce.domain.XingceMaterialCard;
import com.ruoyi.study.xingce.service.IXingceMaterialCardService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 行测素材卡前台接口（工作台私密，需登录）
 *
 * 与 blog_xingce_material 明确区分：后者是资料分析题附带的阅读材料，
 * 本接口存储用户自己整理的公式、口诀、易错点和速记表。
 *
 * @author ruoyi
 * @date 2026-12-08
 */
@RestController
@RequestMapping("/blog/workbench/xingce/card")
public class XingceMaterialCardController extends BaseController
{
    @Autowired
    private IXingceMaterialCardService xingceMaterialCardService;

    /**
     * 当前用户的素材卡列表（分页）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "200") Integer pageSize,
                           XingceMaterialCard query)
    {
        query.setUserId(SecurityUtils.getUserId());
        PageHelper.startPage(pageNum, pageSize);
        List<XingceMaterialCard> list = xingceMaterialCardService.selectXingceMaterialCardList(query);
        PageInfo<XingceMaterialCard> page = new PageInfo<>(list);
        return AjaxResult.success()
                .put("rows", page.getList())
                .put("total", page.getTotal());
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(assertOwned(id));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public AjaxResult add(@RequestBody XingceMaterialCard card)
    {
        validateCard(card);
        card.setUserId(SecurityUtils.getUserId());
        xingceMaterialCardService.insertXingceMaterialCard(card);
        return success(assertOwned(card.getId()));
    }

    @PreAuthorize("isAuthenticated()")
    @PutMapping
    public AjaxResult edit(@RequestBody XingceMaterialCard card)
    {
        if (card.getId() == null)
        {
            throw new ServiceException("缺少素材卡ID");
        }
        assertOwned(card.getId());
        validateCard(card);
        xingceMaterialCardService.updateXingceMaterialCard(card);
        return success(assertOwned(card.getId()));
    }

    /**
     * 复习一次：累加复习次数并刷新最近复习时间。
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{id}/review")
    public AjaxResult review(@PathVariable Long id)
    {
        assertOwned(id);
        return success(xingceMaterialCardService.reviewXingceMaterialCard(id, SecurityUtils.getUserId()));
    }

    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        for (Long id : ids)
        {
            assertOwned(id);
        }
        return toAjax(xingceMaterialCardService.deleteXingceMaterialCardByIds(ids));
    }

    private void validateCard(XingceMaterialCard card)
    {
        if (card.getTitle() == null || card.getTitle().trim().isEmpty())
        {
            throw new ServiceException("素材卡标题不能为空");
        }
        String type = card.getCardType();
        if (type == null || type.trim().isEmpty())
        {
            type = "text";
            card.setCardType(type);
        }
        if (!"text".equals(type) && !"table".equals(type))
        {
            throw new ServiceException("不支持的素材卡类型");
        }
        if ("text".equals(type) && (card.getContent() == null || card.getContent().trim().isEmpty()))
        {
            throw new ServiceException("文字卡正文不能为空");
        }
        if ("table".equals(type) && (card.getContentJson() == null || card.getContentJson().trim().isEmpty()))
        {
            throw new ServiceException("表格卡内容不能为空");
        }
        card.setTitle(card.getTitle().trim());
    }

    private XingceMaterialCard assertOwned(Long id)
    {
        XingceMaterialCard card = xingceMaterialCardService.selectXingceMaterialCardById(id);
        if (card == null || !SecurityUtils.getUserId().equals(card.getUserId()))
        {
            throw new ServiceException("素材卡不存在或无权访问");
        }
        return card;
    }
}
