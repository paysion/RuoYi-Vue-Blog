package com.ruoyi.study.shenlun.service.impl;

import java.util.Date;
import java.util.List;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.study.shenlun.mapper.ShenlunMaterialMapper;
import com.ruoyi.study.shenlun.domain.ShenlunMaterial;
import com.ruoyi.study.shenlun.service.IShenlunMaterialService;

/**
 * 申论素材Service业务层处理
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Service
public class ShenlunMaterialServiceImpl implements IShenlunMaterialService
{
    @Autowired
    private ShenlunMaterialMapper shenlunMaterialMapper;

    /**
     * 查询申论素材
     *
     * @param id 素材主键
     * @return 申论素材
     */
    @Override
    public ShenlunMaterial selectShenlunMaterialById(Long id)
    {
        return shenlunMaterialMapper.selectShenlunMaterialById(id);
    }

    /**
     * 查询申论素材列表
     *
     * @param shenlunMaterial 申论素材
     * @return 申论素材集合
     */
    @Override
    public List<ShenlunMaterial> selectShenlunMaterialList(ShenlunMaterial shenlunMaterial)
    {
        return shenlunMaterialMapper.selectShenlunMaterialList(shenlunMaterial);
    }

    /**
     * 新增申论素材
     *
     * @param shenlunMaterial 申论素材
     * @return 结果
     */
    @Override
    public int insertShenlunMaterial(ShenlunMaterial shenlunMaterial)
    {
        shenlunMaterial.setCreateTime(DateUtils.getNowDate());
        return shenlunMaterialMapper.insertShenlunMaterial(shenlunMaterial);
    }

    /**
     * 修改申论素材
     *
     * @param shenlunMaterial 申论素材
     * @return 结果
     */
    @Override
    public int updateShenlunMaterial(ShenlunMaterial shenlunMaterial)
    {
        shenlunMaterial.setUpdateTime(DateUtils.getNowDate());
        return shenlunMaterialMapper.updateShenlunMaterial(shenlunMaterial);
    }

    /**
     * 批量删除申论素材
     *
     * @param ids 需要删除的素材主键集合
     * @return 结果
     */
    @Override
    public int deleteShenlunMaterialByIds(Long[] ids)
    {
        return shenlunMaterialMapper.deleteShenlunMaterialByIds(ids);
    }

    /**
     * 抽卡复习一次：复习次数 +1、刷新最近复习时间
     *
     * @param id 素材主键
     * @return 更新后的素材
     */
    @Override
    public ShenlunMaterial reviewShenlunMaterial(Long id)
    {
        ShenlunMaterial material = shenlunMaterialMapper.selectShenlunMaterialById(id);
        if (material == null)
        {
            throw new ServiceException("素材不存在或已被删除");
        }
        Date now = DateUtils.getNowDate();
        ShenlunMaterial update = new ShenlunMaterial();
        update.setId(id);
        update.setReviewCount((material.getReviewCount() == null ? 0 : material.getReviewCount()) + 1);
        update.setLastReviewTime(now);
        update.setUpdateTime(now);
        shenlunMaterialMapper.updateShenlunMaterial(update);
        return shenlunMaterialMapper.selectShenlunMaterialById(id);
    }
}