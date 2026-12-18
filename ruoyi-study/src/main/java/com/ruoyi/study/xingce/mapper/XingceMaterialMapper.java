package com.ruoyi.study.xingce.mapper;

import java.util.List;
import com.ruoyi.study.xingce.domain.XingceMaterial;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 行测资料分析材料Mapper接口
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Mapper
public interface XingceMaterialMapper
{
    /**
     * 查询行测资料分析材料
     *
     * @param id 材料主键
     * @return 材料
     */
    public XingceMaterial selectXingceMaterialById(Long id);

    /**
     * 查询行测资料分析材料列表
     *
     * @param xingceMaterial 材料
     * @return 材料集合
     */
    public List<XingceMaterial> selectXingceMaterialList(XingceMaterial xingceMaterial);

    /**
     * 新增行测资料分析材料
     *
     * @param xingceMaterial 材料
     * @return 结果
     */
    public int insertXingceMaterial(XingceMaterial xingceMaterial);

    /**
     * 修改行测资料分析材料
     *
     * @param xingceMaterial 材料
     * @return 结果
     */
    public int updateXingceMaterial(XingceMaterial xingceMaterial);

    /**
     * 删除行测资料分析材料
     *
     * @param id 材料主键
     * @return 结果
     */
    public int deleteXingceMaterialById(Long id);

    /**
     * 批量删除行测资料分析材料
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXingceMaterialByIds(@Param("ids") Long[] ids);
}