package com.ruoyi.blog_xingce.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.blog_xingce.mapper.XingceAnswerRecordMapper;
import com.ruoyi.blog_xingce.domain.XingceAnswerRecord;
import com.ruoyi.blog_xingce.service.IXingceAnswerRecordService;

/**
 * 行测做题记录Service业务层处理
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Service
public class XingceAnswerRecordServiceImpl implements IXingceAnswerRecordService
{
    @Autowired
    private XingceAnswerRecordMapper xingceAnswerRecordMapper;

    /**
     * 查询行测做题记录列表
     *
     * @param xingceAnswerRecord 记录
     * @return 记录集合
     */
    @Override
    public List<XingceAnswerRecord> selectXingceAnswerRecordList(XingceAnswerRecord xingceAnswerRecord)
    {
        return xingceAnswerRecordMapper.selectXingceAnswerRecordList(xingceAnswerRecord);
    }

    /**
     * 新增行测做题记录
     *
     * @param xingceAnswerRecord 记录
     * @return 结果
     */
    @Override
    public int insertXingceAnswerRecord(XingceAnswerRecord xingceAnswerRecord)
    {
        xingceAnswerRecord.setCreateTime(DateUtils.getNowDate());
        return xingceAnswerRecordMapper.insertXingceAnswerRecord(xingceAnswerRecord);
    }

    /**
     * 批量新增行测做题记录
     *
     * @param list 记录集合
     * @return 结果
     */
    @Override
    public int batchInsertXingceAnswerRecord(List<XingceAnswerRecord> list)
    {
        return xingceAnswerRecordMapper.batchInsertXingceAnswerRecord(list);
    }
}