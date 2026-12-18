package com.ruoyi.study.xingce.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.study.xingce.mapper.XingceMaterialMapper;
import com.ruoyi.study.xingce.domain.XingceMaterial;
import com.ruoyi.study.xingce.service.IXingceMaterialService;

/**
 * 行测资料分析材料Service业务层处理
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Service
public class XingceMaterialServiceImpl implements IXingceMaterialService
{
    @Autowired
    private XingceMaterialMapper xingceMaterialMapper;

    /**
     * 查询行测资料分析材料
     *
     * @param id 材料主键
     * @return 材料
     */
    @Override
    public XingceMaterial selectXingceMaterialById(Long id)
    {
        return xingceMaterialMapper.selectXingceMaterialById(id);
    }

    /**
     * 查询行测资料分析材料列表
     *
     * @param xingceMaterial 材料
     * @return 材料集合
     */
    @Override
    public List<XingceMaterial> selectXingceMaterialList(XingceMaterial xingceMaterial)
    {
        return xingceMaterialMapper.selectXingceMaterialList(xingceMaterial);
    }

    /**
     * 新增行测资料分析材料
     *
     * @param xingceMaterial 材料
     * @return 结果
     */
    @Override
    public int insertXingceMaterial(XingceMaterial xingceMaterial)
    {
        xingceMaterial.setCreateTime(DateUtils.getNowDate());
        return xingceMaterialMapper.insertXingceMaterial(xingceMaterial);
    }

    /**
     * 修改行测资料分析材料
     *
     * @param xingceMaterial 材料
     * @return 结果
     */
    @Override
    public int updateXingceMaterial(XingceMaterial xingceMaterial)
    {
        xingceMaterial.setUpdateTime(DateUtils.getNowDate());
        return xingceMaterialMapper.updateXingceMaterial(xingceMaterial);
    }

    /**
     * 批量删除行测资料分析材料
     *
     * @param ids 需要删除的材料主键集合
     * @return 结果
     */
    @Override
    public int deleteXingceMaterialByIds(Long[] ids)
    {
        return xingceMaterialMapper.deleteXingceMaterialByIds(ids);
    }
}