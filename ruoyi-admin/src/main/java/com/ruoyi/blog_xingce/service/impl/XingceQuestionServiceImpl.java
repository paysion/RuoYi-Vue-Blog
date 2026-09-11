package com.ruoyi.blog_xingce.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.blog_xingce.mapper.XingceQuestionMapper;
import com.ruoyi.blog_xingce.domain.XingceQuestion;
import com.ruoyi.blog_xingce.service.IXingceQuestionService;

/**
 * 行测题目Service业务层处理
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Service
public class XingceQuestionServiceImpl implements IXingceQuestionService
{
    @Autowired
    private XingceQuestionMapper xingceQuestionMapper;

    /**
     * 查询行测题目
     *
     * @param id 行测题目主键
     * @return 行测题目
     */
    @Override
    public XingceQuestion selectXingceQuestionById(Long id)
    {
        return xingceQuestionMapper.selectXingceQuestionById(id);
    }

    /**
     * 查询行测题目列表
     *
     * @param xingceQuestion 行测题目
     * @return 行测题目集合
     */
    @Override
    public List<XingceQuestion> selectXingceQuestionList(XingceQuestion xingceQuestion)
    {
        return xingceQuestionMapper.selectXingceQuestionList(xingceQuestion);
    }

    /**
     * 查询题库中实际存在的模块列表
     *
     * @return 模块名集合
     */
    @Override
    public List<String> selectDistinctModules()
    {
        return xingceQuestionMapper.selectDistinctModules();
    }

    /**
     * 新增行测题目
     *
     * @param xingceQuestion 行测题目
     * @return 结果
     */
    @Override
    public int insertXingceQuestion(XingceQuestion xingceQuestion)
    {
        xingceQuestion.setCreateTime(DateUtils.getNowDate());
        return xingceQuestionMapper.insertXingceQuestion(xingceQuestion);
    }

    /**
     * 修改行测题目
     *
     * @param xingceQuestion 行测题目
     * @return 结果
     */
    @Override
    public int updateXingceQuestion(XingceQuestion xingceQuestion)
    {
        xingceQuestion.setUpdateTime(DateUtils.getNowDate());
        return xingceQuestionMapper.updateXingceQuestion(xingceQuestion);
    }

    /**
     * 批量删除行测题目
     *
     * @param ids 需要删除的行测题目主键集合
     * @return 结果
     */
    @Override
    public int deleteXingceQuestionByIds(Long[] ids)
    {
        return xingceQuestionMapper.deleteXingceQuestionByIds(ids);
    }
}