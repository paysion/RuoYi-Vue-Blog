package com.ruoyi.study.xingce.mapper;

import java.util.List;
import com.ruoyi.study.xingce.domain.XingceModule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 行测模块字典Mapper接口
 *
 * @author ruoyi
 * @date 2026-09-15
 */
@Mapper
public interface XingceModuleMapper
{
    /**
     * 查询全部行测模块（按排序号升序）
     *
     * @return 行测模块集合
     */
    public List<XingceModule> selectXingceModuleList();

    /**
     * 按名称查询行测模块
     *
     * @param name 模块名称
     * @return 行测模块
     */
    public XingceModule selectXingceModuleByName(@Param("name") String name);
}
