package com.ruoyi.study.xingce.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.study.xingce.mapper.XingcePaperQuestionMapper;
import com.ruoyi.study.xingce.domain.XingcePaperQuestion;
import com.ruoyi.study.xingce.domain.XingceQuestion;
import com.ruoyi.study.xingce.service.IXingcePaperQuestionService;

/**
 * 行测卷-题关联Service业务层处理
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Service
public class XingcePaperQuestionServiceImpl implements IXingcePaperQuestionService
{
    @Autowired
    private XingcePaperQuestionMapper xingcePaperQuestionMapper;

    /**
     * 查询行测卷-题关联列表
     *
     * @param xingcePaperQuestion 关联
     * @return 关联集合
     */
    @Override
    public List<XingcePaperQuestion> selectXingcePaperQuestionList(XingcePaperQuestion xingcePaperQuestion)
    {
        return xingcePaperQuestionMapper.selectXingcePaperQuestionList(xingcePaperQuestion);
    }

    /**
     * 新增行测卷-题关联
     *
     * @param xingcePaperQuestion 关联
     * @return 结果
     */
    @Override
    public int insertXingcePaperQuestion(XingcePaperQuestion xingcePaperQuestion)
    {
        return xingcePaperQuestionMapper.insertXingcePaperQuestion(xingcePaperQuestion);
    }

    /**
     * 删除某卷的全部关联
     *
     * @param paperId 卷ID
     * @return 结果
     */
    @Override
    public int deleteXingcePaperQuestionByPaperId(Long paperId)
    {
        return xingcePaperQuestionMapper.deleteXingcePaperQuestionByPaperId(paperId);
    }

    /**
     * 按卷联表查询整卷题目（含题干/选项/答案/解析与资料分析材料，按卷内题号排序）
     *
     * @param paperId 卷ID
     * @return 卷内题目集合
     */
    @Override
    public List<XingceQuestion> selectQuestionListByPaperId(Long paperId)
    {
        return xingcePaperQuestionMapper.selectQuestionListByPaperId(paperId);
    }
}