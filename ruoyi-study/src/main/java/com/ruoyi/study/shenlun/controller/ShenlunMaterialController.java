package com.ruoyi.study.shenlun.controller;

import java.util.List;
import java.util.Objects;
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
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.study.shenlun.domain.ShenlunMaterial;
import com.ruoyi.study.shenlun.service.IShenlunMaterialService;

/**
 * 申论素材 前台接口（工作台私密，需登录）
 *
 * 工作台「素材卡」的存储。类别用 tags 承载；「抽卡复习」只累加 reviewCount 与最近复习时间，
 * 不做间隔调度 —— 素材卡的目的是「还能不能想起来」，不需要费曼卡那套掌握度排期。
 *
 * 用户隔离：工作台是私人空间，所有读写都按当前登录用户过滤。
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@RestController
@RequestMapping("/blog/workbench/shenlun/material")
public class ShenlunMaterialController extends BaseController
{
    @Autowired
    private IShenlunMaterialService shenlunMaterialService;

    /**
     * 申论素材列表（分页，可按标题/内容/标签/来源/试卷检索）
     *
     * 列表默认拉得比较全（卡片墙一次显示一屏），前端按类别 chip 再筛。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "200") Integer pageSize,
                           ShenlunMaterial query)
    {
        query.setUserId(SecurityUtils.getUserId());
        PageHelper.startPage(pageNum, pageSize);
        List<ShenlunMaterial> list = shenlunMaterialService.selectShenlunMaterialList(query);
        PageInfo<ShenlunMaterial> page = new PageInfo<>(list);
        return AjaxResult.success()
                .put("rows", page.getList())
                .put("total", page.getTotal());
    }

    /**
     * 申论素材详情
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(assertOwned(id));
    }

    /**
     * 新增申论素材（素材卡）
     *
     * 返回创建后的实体（含自增 id），便于调用方接着做后续操作（如「抽卡复习」）。
     * 请求体里的 userId 会被服务端覆写为当前登录用户。
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public AjaxResult add(@RequestBody ShenlunMaterial shenlunMaterial)
    {
        shenlunMaterial.setUserId(SecurityUtils.getUserId());
        shenlunMaterialService.insertShenlunMaterial(shenlunMaterial);
        return success(shenlunMaterial);
    }

    /**
     * 修改申论素材
     */
    @PreAuthorize("isAuthenticated()")
    @PutMapping
    public AjaxResult edit(@RequestBody ShenlunMaterial shenlunMaterial)
    {
        if (shenlunMaterial.getId() == null)
        {
            throw new ServiceException("缺少素材ID");
        }
        assertOwned(shenlunMaterial.getId());
        return toAjax(shenlunMaterialService.updateShenlunMaterial(shenlunMaterial));
    }

    /**
     * 删除申论素材
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        for (Long id : ids)
        {
            assertOwned(id);
        }
        return toAjax(shenlunMaterialService.deleteShenlunMaterialByIds(ids));
    }

    /**
     * 抽卡复习一次：复习次数 +1、刷新最近复习时间
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{id}/review")
    public AjaxResult review(@PathVariable Long id)
    {
        assertOwned(id);
        return success(shenlunMaterialService.reviewShenlunMaterial(id));
    }

    /**
     * 校验素材存在且属于当前用户
     *
     * @param id 素材ID
     * @return 素材
     */
    private ShenlunMaterial assertOwned(Long id)
    {
        ShenlunMaterial material = shenlunMaterialService.selectShenlunMaterialById(id);
        if (material == null)
        {
            throw new ServiceException("素材不存在或已被删除");
        }
        Long userId = SecurityUtils.getUserId();
        if (!Objects.equals(material.getUserId(), userId))
        {
            throw new ServiceException("无权操作他人的素材");
        }
        return material;
    }
}
