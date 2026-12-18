package com.ruoyi.study.xingce.service;

import java.util.List;
import com.ruoyi.study.xingce.domain.XingceWrongBook;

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
     * 查询错题列表（联题目/模块/费曼卡，带题干与「是否已建卡」）
     *
     * selectXingceWrongBookList 只查单表，界面拿到的只有 questionId、题干一片空白，
     * 所以错题本页面与「今日」的待讲清错题都走这个方法。
     *
     * @param xingceWrongBook 查询条件（userId 必传）
     * @return 错题集合
     */
    public List<XingceWrongBook> selectWrongListWithQuestion(XingceWrongBook xingceWrongBook);

    /**
     * 统计「还没讲清」的错题数（错题中且未建过费曼卡）
     *
     * @param userId 用户ID
     * @return 错题数
     */
    public int countWrongWithoutCard(Long userId);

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