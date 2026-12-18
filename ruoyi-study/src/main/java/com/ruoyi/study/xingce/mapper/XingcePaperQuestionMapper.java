package com.ruoyi.study.xingce.mapper;

import java.util.List;
import com.ruoyi.study.xingce.domain.XingcePaperQuestion;
import com.ruoyi.study.xingce.domain.XingceQuestion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 行测卷-题关联Mapper接口
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Mapper
public interface XingcePaperQuestionMapper
{
    /**
     * 查询行测卷-题关联
     *
     * @param id 关联主键
     * @return 行测卷-题关联
     */
    public XingcePaperQuestion selectXingcePaperQuestionById(Long id);

    /**
     * 查询行测卷-题关联列表
     *
     * @param xingcePaperQuestion 行测卷-题关联
     * @return 行测卷-题关联集合
     */
    public List<XingcePaperQuestion> selectXingcePaperQuestionList(XingcePaperQuestion xingcePaperQuestion);

    /**
     * 新增行测卷-题关联
     *
     * @param xingcePaperQuestion 行测卷-题关联
     * @return 结果
     */
    public int insertXingcePaperQuestion(XingcePaperQuestion xingcePaperQuestion);

    /**
     * 批量新增行测卷-题关联
     *
     * @param list 关联集合
     * @return 结果
     */
    public int batchInsertXingcePaperQuestion(@Param("list") List<XingcePaperQuestion> list);

    /**
     * 修改行测卷-题关联
     *
     * @param xingcePaperQuestion 行测卷-题关联
     * @return 结果
     */
    public int updateXingcePaperQuestion(XingcePaperQuestion xingcePaperQuestion);

    /**
     * 删除行测卷-题关联
     *
     * @param id 关联主键
     * @return 结果
     */
    public int deleteXingcePaperQuestionById(Long id);

    /**
     * 删除某卷的全部关联
     *
     * @param paperId 卷ID
     * @return 结果
     */
    public int deleteXingcePaperQuestionByPaperId(@Param("paperId") Long paperId);

    /**
     * 按卷联表查询整卷题目（含题干/选项/答案/解析与资料分析材料，按卷内题号排序）
     *
     * @param paperId 卷ID
     * @return 卷内题目集合
     */
    public List<XingceQuestion> selectQuestionListByPaperId(@Param("paperId") Long paperId);
}