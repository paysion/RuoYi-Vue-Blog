package com.ruoyi.study.xingce.mapper;

import java.util.Date;
import java.util.List;
import com.ruoyi.study.xingce.domain.XingceAnswerRecord;
import com.ruoyi.study.xingce.domain.XingceStatItem;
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
     * 查询最近一次作答（联题目与模块，带出模块名）
     *
     * 今日页「接着上次刷」用它派生「上次刷的是哪个模块」。
     * 库里没有「答题位置」这个概念（只有 question_id + create_time），
     * 所以这不是精确的续刷位置，只是「上次刷到哪个模块」的近似 —— 中途换模块会失真。
     *
     * @param userId 用户ID
     * @return 最近一条记录；无记录返回 null
     */
    public XingceAnswerRecord selectLastAnswered(@Param("userId") Long userId);

    /**
     * 按天聚合做题量与正确数（连续学习天数、今日/本周进度用）
     *
     * @param userId 用户ID
     * @param fromDate 起始时间（含）
     * @return 每天一行，按日期倒序
     */
    public List<XingceStatItem> selectDailyStats(@Param("userId") Long userId,
                                                 @Param("fromDate") Date fromDate);

    /**
     * 按模块聚合做题量与正确数（各模块正确率用）
     *
     * 必须 join 题目表：answer_record 没有 module_id，不能直接 group by。
     *
     * @param userId 用户ID
     * @param fromDate 起始时间（含）
     * @return 每个模块一行
     */
    public List<XingceStatItem> selectModuleStats(@Param("userId") Long userId,
                                                  @Param("fromDate") Date fromDate);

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