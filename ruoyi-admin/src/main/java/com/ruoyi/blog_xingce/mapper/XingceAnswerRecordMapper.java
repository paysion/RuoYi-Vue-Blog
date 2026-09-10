package com.ruoyi.blog_xingce.mapper;

import java.util.List;
import com.ruoyi.blog_xingce.domain.XingceAnswerRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 行测做题记录Mapper接口
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Mapper
public interface XingceAnswerRecordMapper
{
    /**
     * 查询行测做题记录
     *
     * @param id 记录主键
     * @return 行测做题记录
     */
    public XingceAnswerRecord selectXingceAnswerRecordById(Long id);

    /**
     * 查询行测做题记录列表
     *
     * @param xingceAnswerRecord 行测做题记录
     * @return 行测做题记录集合
     */
    public List<XingceAnswerRecord> selectXingceAnswerRecordList(XingceAnswerRecord xingceAnswerRecord);

    /**
     * 新增行测做题记录
     *
     * @param xingceAnswerRecord 行测做题记录
     * @return 结果
     */
    public int insertXingceAnswerRecord(XingceAnswerRecord xingceAnswerRecord);

    /**
     * 批量新增行测做题记录
     *
     * @param list 记录集合
     * @return 结果
     */
    public int batchInsertXingceAnswerRecord(@Param("list") List<XingceAnswerRecord> list);

    /**
     * 修改行测做题记录
     *
     * @param xingceAnswerRecord 行测做题记录
     * @return 结果
     */
    public int updateXingceAnswerRecord(XingceAnswerRecord xingceAnswerRecord);

    /**
     * 删除行测做题记录
     *
     * @param id 记录主键
     * @return 结果
     */
    public int deleteXingceAnswerRecordById(Long id);
}