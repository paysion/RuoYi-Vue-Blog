package com.ruoyi.study.xingce.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.study.xingce.mapper.XingcePaperMapper;
import com.ruoyi.study.xingce.domain.XingcePaper;
import com.ruoyi.study.xingce.service.IXingcePaperService;

/**
 * 行测真题卷Service业务层处理
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Service
public class XingcePaperServiceImpl implements IXingcePaperService
{
    @Autowired
    private XingcePaperMapper xingcePaperMapper;

    /**
     * 查询行测真题卷
     *
     * @param id 卷主键
     * @return 行测真题卷
     */
    @Override
    public XingcePaper selectXingcePaperById(Long id)
    {
        return xingcePaperMapper.selectXingcePaperById(id);
    }

    /**
     * 根据源站卷ID查询行测真题卷（去重）
     *
     * @param source 源站卷ID
     * @return 行测真题卷
     */
    @Override
    public XingcePaper selectXingcePaperBySource(String source)
    {
        return xingcePaperMapper.selectXingcePaperBySource(source);
    }

    /**
     * 查询行测真题卷列表
     *
     * @param xingcePaper 行测真题卷
     * @return 行测真题卷集合
     */
    @Override
    public List<XingcePaper> selectXingcePaperList(XingcePaper xingcePaper)
    {
        return xingcePaperMapper.selectXingcePaperList(xingcePaper);
    }

    /**
     * 新增行测真题卷
     *
     * @param xingcePaper 行测真题卷
     * @return 结果
     */
    @Override
    public int insertXingcePaper(XingcePaper xingcePaper)
    {
        if (xingcePaper.getDuration() == null || xingcePaper.getDuration() <= 0)
        {
            xingcePaper.setDuration(120);
        }
        xingcePaper.setCreateTime(DateUtils.getNowDate());
        return xingcePaperMapper.insertXingcePaper(xingcePaper);
    }

    /**
     * 修改行测真题卷
     *
     * @param xingcePaper 行测真题卷
     * @return 结果
     */
    @Override
    public int updateXingcePaper(XingcePaper xingcePaper)
    {
        xingcePaper.setUpdateTime(DateUtils.getNowDate());
        return xingcePaperMapper.updateXingcePaper(xingcePaper);
    }

    /**
     * 批量删除行测真题卷
     *
     * @param ids 需要删除的卷主键集合
     * @return 结果
     */
    @Override
    public int deleteXingcePaperByIds(Long[] ids)
    {
        return xingcePaperMapper.deleteXingcePaperByIds(ids);
    }
}
