package com.ruoyi.study.xingce.service.impl;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.study.xingce.mapper.XingceModuleMapper;
import com.ruoyi.study.xingce.domain.XingceModule;
import com.ruoyi.study.xingce.service.IXingceModuleService;

/**
 * 行测模块字典Service业务层处理
 *
 * @author ruoyi
 * @date 2026-09-15
 */
@Service
public class XingceModuleServiceImpl implements IXingceModuleService
{
    @Autowired
    private XingceModuleMapper xingceModuleMapper;

    /**
     * 查询全部行测模块（按排序号升序）
     *
     * @return 行测模块集合
     */
    @Override
    public List<XingceModule> selectXingceModuleList()
    {
        return xingceModuleMapper.selectXingceModuleList();
    }

    /**
     * 按名称查询行测模块，不存在时抛出异常（暴露种子数据缺失）
     *
     * @param name 模块名称
     * @return 行测模块
     */
    @Override
    public XingceModule selectXingceModuleByName(String name)
    {
        XingceModule module = xingceModuleMapper.selectXingceModuleByName(name);
        if (module == null)
        {
            throw new ServiceException("未知行测模块：" + name);
        }
        return module;
    }

    /**
     * 查询模块名称到ID的映射（供爬虫一次建缓存，避免逐题查库）
     *
     * @return 模块名称 -> 模块ID
     */
    @Override
    public Map<String, Long> selectNameIdMap()
    {
        return xingceModuleMapper.selectXingceModuleList().stream()
                .collect(Collectors.toMap(XingceModule::getName, XingceModule::getId));
    }
}
