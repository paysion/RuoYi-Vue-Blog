package com.ruoyi.study.xingce.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.study.xingce.domain.XingceModule;

/**
 * 行测模块字典 服务层
 *
 * @author ruoyi
 * @date 2026-09-15
 */
public interface IXingceModuleService
{
    /**
     * 查询全部行测模块（按排序号升序）
     *
     * @return 行测模块集合
     */
    public List<XingceModule> selectXingceModuleList();

    /**
     * 按名称查询行测模块，不存在时抛出异常（暴露种子数据缺失）
     *
     * @param name 模块名称
     * @return 行测模块
     */
    public XingceModule selectXingceModuleByName(String name);

    /**
     * 查询模块名称到ID的映射（供爬虫一次建缓存，避免逐题查库）
     *
     * @return 模块名称 -> 模块ID
     */
    public Map<String, Long> selectNameIdMap();
}
