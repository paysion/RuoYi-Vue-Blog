package com.ruoyi.study.shenlun.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.study.shenlun.domain.ShenlunPaper;
import com.ruoyi.study.shenlun.mapper.ShenlunPaperMapper;
import com.ruoyi.study.shenlun.service.IShenlunPaperService;
import com.ruoyi.common.utils.DateUtils;

/**
 * 申论真题卷 服务实现
 *
 * @author ruoyi
 * @date 2026-09-11
 */
@Service
public class ShenlunPaperServiceImpl implements IShenlunPaperService
{
    @Autowired
    private ShenlunPaperMapper shenlunPaperMapper;

    /**
     * 查询申论真题卷列表（不含整卷 HTML 大字段）
     */
    @Override
    public List<ShenlunPaper> selectShenlunPaperList(ShenlunPaper shenlunPaper)
    {
        return shenlunPaperMapper.selectShenlunPaperList(shenlunPaper);
    }

    /**
     * 查询申论真题卷详情（含整卷 HTML）
     */
    @Override
    public ShenlunPaper selectShenlunPaperById(Long id)
    {
        return shenlunPaperMapper.selectShenlunPaperById(id);
    }

    /**
     * 根据源站卷ID查询申论真题卷（爬虫幂等去重）
     */
    @Override
    public ShenlunPaper selectShenlunPaperBySource(String source)
    {
        return shenlunPaperMapper.selectShenlunPaperBySource(source);
    }

    /**
     * 新增申论真题卷（爬虫落库）
     */
    @Override
    public int insertShenlunPaper(ShenlunPaper shenlunPaper)
    {
        shenlunPaper.setCreateTime(DateUtils.getNowDate());
        return shenlunPaperMapper.insertShenlunPaper(shenlunPaper);
    }

    /**
     * 更新整卷清洗切分结果（材料/作答要求回填）
     */
    @Override
    public int updateSplitContent(ShenlunPaper shenlunPaper)
    {
        return shenlunPaperMapper.updateSplitContent(shenlunPaper);
    }
}
