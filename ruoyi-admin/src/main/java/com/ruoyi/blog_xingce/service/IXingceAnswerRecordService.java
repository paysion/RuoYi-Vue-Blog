package com.ruoyi.blog_xingce.service;

import java.util.List;
import com.ruoyi.blog_xingce.domain.XingceAnswerRecord;

/**
 * 行测做题记录 服务层
 *
 * @author ruoyi
 * @date 2026-09-08
 */
public interface IXingceAnswerRecordService
{
    /**
     * 查询行测做题记录列表
     *
     * @param xingceAnswerRecord 记录
     * @return 记录集合
     */
    public List<XingceAnswerRecord> selectXingceAnswerRecordList(XingceAnswerRecord xingceAnswerRecord);

    /**
     * 新增行测做题记录
     *
     * @param xingceAnswerRecord 记录
     * @return 结果
     */
    public int insertXingceAnswerRecord(XingceAnswerRecord xingceAnswerRecord);

    /**
     * 批量新增行测做题记录
     *
     * @param list 记录集合
     * @return 结果
     */
    public int batchInsertXingceAnswerRecord(List<XingceAnswerRecord> list);
}