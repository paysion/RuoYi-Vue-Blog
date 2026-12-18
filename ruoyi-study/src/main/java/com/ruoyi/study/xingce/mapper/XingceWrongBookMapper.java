package com.ruoyi.study.xingce.mapper;

import java.util.Date;
import java.util.List;
import com.ruoyi.study.xingce.domain.XingceWrongBook;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 行测错题本Mapper接口
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Mapper
public interface XingceWrongBookMapper
{
    /**
     * 查询行测错题本
     *
     * @param id 错题主键
     * @return 行测错题本
     */
    public XingceWrongBook selectXingceWrongBookById(Long id);

    /**
     * 查询行测错题本列表
     *
     * @param xingceWrongBook 行测错题本
     * @return 行测错题本集合
     */
    public List<XingceWrongBook> selectXingceWrongBookList(XingceWrongBook xingceWrongBook);

    /**
     * 查询错题列表（联题目/模块/费曼卡）
     *
     * 上面那个 selectXingceWrongBookList 只查单表，界面拿到的只有 questionId，题干一片空白，
     * 所以错题本与「今日」的待讲清错题必须走这个方法。
     * 注意：LEFT JOIN 费曼卡依赖 blog_xingce_feynman_card.idx_source_question 索引。
     *
     * @param xingceWrongBook 查询条件（userId 必传；moduleId / status 可选）
     * @return 错题集合（带题干、模块名、是否已建卡）
     */
    public List<XingceWrongBook> selectWrongListWithQuestion(XingceWrongBook xingceWrongBook);

    /**
     * 统计「还没讲清」的错题数（错题中且未建过费曼卡）
     *
     * 「今日」页第②块只列未讲清的 —— 已建卡的错题已经进入复习队列，不该在待办里重复出现。
     *
     * @param userId 用户ID
     * @return 错题数
     */
    public int countWrongWithoutCard(@Param("userId") Long userId);

    /**
     * 根据题目与用户查询错题本记录
     *
     * @param questionId 题目ID
     * @param userId 用户ID
     * @return 错题本记录
     */
    public XingceWrongBook selectByQuestionAndUser(@Param("questionId") Long questionId, @Param("userId") Long userId);

    /**
     * 收录错题：不存在则插入，已存在则错误次数 +1、状态回到「错题中」、刷新最近错题时间
     * 依赖唯一键 uk_question_user(question_id, user_id) 做原子 upsert，
     * 避免 select-then-update 在并发下丢失 wrong_count 计数
     *
     * @param questionId 题目ID
     * @param userId 用户ID
     * @param lastWrongTime 本次答错时间
     * @return 结果
     */
    public int insertOrIncrementWrongBook(@Param("questionId") Long questionId,
                                          @Param("userId") Long userId,
                                          @Param("lastWrongTime") Date lastWrongTime);

    /**
     * 新增行测错题本
     *
     * @param xingceWrongBook 行测错题本
     * @return 结果
     */
    public int insertXingceWrongBook(XingceWrongBook xingceWrongBook);

    /**
     * 修改行测错题本
     *
     * @param xingceWrongBook 行测错题本
     * @return 结果
     */
    public int updateXingceWrongBook(XingceWrongBook xingceWrongBook);

    /**
     * 删除行测错题本
     *
     * @param id 错题主键
     * @return 结果
     */
    public int deleteXingceWrongBookById(Long id);

    /**
     * 批量删除行测错题本
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXingceWrongBookByIds(@Param("ids") Long[] ids);
}