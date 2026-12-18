package com.ruoyi.study.xingce.service;

import java.util.List;
import com.ruoyi.study.xingce.domain.XingceQuestion;

/**
 * 行测题目 服务层
 *
 * @author ruoyi
 * @date 2026-09-08
 */
public interface IXingceQuestionService
{
    /**
     * 查询行测题目
     *
     * @param id 行测题目主键
     * @return 行测题目
     */
    public XingceQuestion selectXingceQuestionById(Long id);

    /**
     * 查询行测题目列表
     *
     * @param xingceQuestion 行测题目
     * @return 行测题目集合
     */
    public List<XingceQuestion> selectXingceQuestionList(XingceQuestion xingceQuestion);

    /**
     * 新增行测题目
     *
     * @param xingceQuestion 行测题目
     * @return 结果
     */
    public int insertXingceQuestion(XingceQuestion xingceQuestion);

    /**
     * 修改行测题目
     *
     * @param xingceQuestion 行测题目
     * @return 结果
     */
    public int updateXingceQuestion(XingceQuestion xingceQuestion);

    /**
     * 批量删除行测题目
     *
     * @param ids 需要删除的行测题目主键集合
     * @return 结果
     */
    public int deleteXingceQuestionByIds(Long[] ids);
}