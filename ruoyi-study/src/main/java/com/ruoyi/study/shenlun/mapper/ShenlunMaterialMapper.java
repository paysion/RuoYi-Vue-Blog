package com.ruoyi.study.shenlun.mapper;

import java.util.List;
import com.ruoyi.study.shenlun.domain.ShenlunMaterial;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 申论素材Mapper接口
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Mapper
public interface ShenlunMaterialMapper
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
     * 删除申论素材
     *
     * @param id 素材主键
     * @return 结果
     */
    public int deleteShenlunMaterialById(Long id);

    /**
     * 批量删除申论素材
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteShenlunMaterialByIds(@Param("ids") Long[] ids);
}