package com.ruoyi.study.shenlun.service;

import java.util.List;
import com.ruoyi.study.shenlun.domain.ShenlunMaterial;

/**
 * 申论素材 服务层
 *
 * @author ruoyi
 * @date 2026-09-08
 */
public interface IShenlunMaterialService
{
    /**
     * 查询申论素材
     *
     * @param id 素材主键
     * @return 申论素材
     */
    public ShenlunMaterial selectShenlunMaterialById(Long id);

    /**
     * 查询申论素材列表
     *
     * @param shenlunMaterial 申论素材
     * @return 申论素材集合
     */
    public List<ShenlunMaterial> selectShenlunMaterialList(ShenlunMaterial shenlunMaterial);

    /**
     * 新增申论素材
     *
     * @param shenlunMaterial 申论素材
     * @return 结果
     */
    public int insertShenlunMaterial(ShenlunMaterial shenlunMaterial);

    /**
     * 修改申论素材
     *
     * @param shenlunMaterial 申论素材
     * @return 结果
     */
    public int updateShenlunMaterial(ShenlunMaterial shenlunMaterial);

    /**
     * 批量删除申论素材
     *
     * @param ids 需要删除的素材主键集合
     * @return 结果
     */
    public int deleteShenlunMaterialByIds(Long[] ids);

    /**
     * 抽卡复习一次：复习次数 +1、刷新最近复习时间
     *
     * @param id 素材主键
     * @return 更新后的素材
     */
    public ShenlunMaterial reviewShenlunMaterial(Long id);
}