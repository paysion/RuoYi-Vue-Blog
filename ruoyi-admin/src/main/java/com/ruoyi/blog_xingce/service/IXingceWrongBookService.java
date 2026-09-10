package com.ruoyi.blog_xingce.service;

import java.util.List;
import com.ruoyi.blog_xingce.domain.XingceWrongBook;

/**
 * 行测错题本 服务层
 *
 * @author ruoyi
 * @date 2026-09-08
 */
public interface IXingceWrongBookService
{
    /**
     * 查询行测错题本
     *
     * @param id 错题主键
     * @return 错题本
     */
    public XingceWrongBook selectXingceWrongBookById(Long id);

    /**
     * 查询行测错题本列表
     *
     * @param xingceWrongBook 错题本
     * @return 错题本集合
     */
    public List<XingceWrongBook> selectXingceWrongBookList(XingceWrongBook xingceWrongBook);

    /**
     * 根据题目与用户查询错题本记录
     *
     * @param questionId 题目ID
     * @param userId 用户ID
     * @return 错题本记录
     */
    public XingceWrongBook selectByQuestionAndUser(Long questionId, Long userId);

    /**
     * 新增行测错题本
     *
     * @param xingceWrongBook 错题本
     * @return 结果
     */
    public int insertXingceWrongBook(XingceWrongBook xingceWrongBook);

    /**
     * 修改行测错题本
     *
     * @param xingceWrongBook 错题本
     * @return 结果
     */
    public int updateXingceWrongBook(XingceWrongBook xingceWrongBook);

    /**
     * 批量删除行测错题本
     *
     * @param ids 需要删除的错题主键集合
     * @return 结果
     */
    public int deleteXingceWrongBookByIds(Long[] ids);
}