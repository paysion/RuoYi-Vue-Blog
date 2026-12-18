package com.ruoyi.study.xingce.service;

import java.util.List;
import com.ruoyi.study.xingce.domain.XingcePaperQuestion;
import com.ruoyi.study.xingce.domain.XingceQuestion;

/**
 * 行测卷-题关联 服务层
 *
 * @author ruoyi
 * @date 2026-09-08
 */
public interface IXingcePaperQuestionService
{
    /**
     * 查询行测卷-题关联列表
     *
     * @param xingcePaperQuestion 关联
     * @return 关联集合
     */
    public List<XingcePaperQuestion> selectXingcePaperQuestionList(XingcePaperQuestion xingcePaperQuestion);

    /**
     * 新增行测卷-题关联
     *
     * @param xingcePaperQuestion 关联
     * @return 结果
     */
    public int insertXingcePaperQuestion(XingcePaperQuestion xingcePaperQuestion);

    /**
     * 删除某卷的全部关联
     *
     * @param paperId 卷ID
     * @return 结果
     */
    public int deleteXingcePaperQuestionByPaperId(Long paperId);

    /**
     * 按卷联表查询整卷题目（含题干/选项/答案/解析与资料分析材料，按卷内题号排序）
     *
     * @param paperId 卷ID
     * @return 卷内题目集合
     */
    public List<XingceQuestion> selectQuestionListByPaperId(Long paperId);
}