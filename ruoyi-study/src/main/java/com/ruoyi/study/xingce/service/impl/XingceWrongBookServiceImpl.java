package com.ruoyi.study.xingce.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.study.xingce.mapper.XingceWrongBookMapper;
import com.ruoyi.study.xingce.domain.XingceWrongBook;
import com.ruoyi.study.xingce.service.IXingceWrongBookService;

/**
 * 行测错题本Service业务层处理
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Service
public class XingceWrongBookServiceImpl implements IXingceWrongBookService
{
    @Autowired
    private XingceWrongBookMapper xingceWrongBookMapper;

    /**
     * 查询行测错题本
     *
     * @param id 错题主键
     * @return 错题本
     */
    @Override
    public XingceWrongBook selectXingceWrongBookById(Long id)
    {
        return xingceWrongBookMapper.selectXingceWrongBookById(id);
    }

    /**
     * 查询行测错题本列表
     *
     * @param xingceWrongBook 错题本
     * @return 错题本集合
     */
    @Override
    public List<XingceWrongBook> selectXingceWrongBookList(XingceWrongBook xingceWrongBook)
    {
        return xingceWrongBookMapper.selectXingceWrongBookList(xingceWrongBook);
    }

    /**
     * 查询错题列表（联题目/模块/费曼卡）
     *
     * @param xingceWrongBook 错题本
     * @return 错题集合
     */
    @Override
    public List<XingceWrongBook> selectWrongListWithQuestion(XingceWrongBook xingceWrongBook)
    {
        return xingceWrongBookMapper.selectWrongListWithQuestion(xingceWrongBook);
    }

    /**
     * 统计「还没讲清」的错题数
     *
     * @param userId 用户ID
     * @return 错题数
     */
    @Override
    public int countWrongWithoutCard(Long userId)
    {
        return xingceWrongBookMapper.countWrongWithoutCard(userId);
    }

    /**
     * 根据题目与用户查询错题本记录
     *
     * @param questionId 题目ID
     * @param userId 用户ID
     * @return 错题本记录
     */
    @Override
    public XingceWrongBook selectByQuestionAndUser(Long questionId, Long userId)
    {
        return xingceWrongBookMapper.selectByQuestionAndUser(questionId, userId);
    }

    /**
     * 新增行测错题本
     *
     * @param xingceWrongBook 错题本
     * @return 结果
     */
    @Override
    public int insertXingceWrongBook(XingceWrongBook xingceWrongBook)
    {
        xingceWrongBook.setCreateTime(DateUtils.getNowDate());
        return xingceWrongBookMapper.insertXingceWrongBook(xingceWrongBook);
    }

    /**
     * 修改行测错题本
     *
     * @param xingceWrongBook 错题本
     * @return 结果
     */
    @Override
    public int updateXingceWrongBook(XingceWrongBook xingceWrongBook)
    {
        return xingceWrongBookMapper.updateXingceWrongBook(xingceWrongBook);
    }

    /**
     * 批量删除行测错题本
     *
     * @param ids 需要删除的错题主键集合
     * @return 结果
     */
    @Override
    public int deleteXingceWrongBookByIds(Long[] ids)
    {
        return xingceWrongBookMapper.deleteXingceWrongBookByIds(ids);
    }
}