package com.ruoyi.study.xingce.mapper;

import java.util.List;
import com.ruoyi.study.xingce.domain.XingceQuestion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 行测题目Mapper接口
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Mapper
public interface XingceQuestionMapper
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
     * 查询挂在某个知识点下的题目（讲台的「关联题目」区）
     *
     * 依赖 blog_xingce_question_kp 多对多关联。触发建卡的那道题排在首位，
     * 因为讲台里最该先看的就是「让我栽跟头的那道题」。
     *
     * @param kpId 知识点ID
     * @param preferQuestionId 需要置顶的题目ID（触发题），可为 null
     * @param limit 条数上限，可为 null
     * @return 题目集合
     */
    public List<XingceQuestion> selectQuestionsByKpId(@Param("kpId") Long kpId,
                                                      @Param("preferQuestionId") Long preferQuestionId,
                                                      @Param("limit") Integer limit);

    /**
     * 按题目ID批量查询（套卷交卷判分用）
     *
     * 交卷要一次判 100+ 题，逐题 selectById 会打 100+ 次数据库。
     *
     * @param ids 题目ID集合（非空）
     * @return 题目集合
     */
    public List<XingceQuestion> selectXingceQuestionByIds(@Param("ids") List<Long> ids);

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
     * 删除行测题目
     *
     * @param id 行测题目主键
     * @return 结果
     */
    public int deleteXingceQuestionById(Long id);

    /**
     * 批量删除行测题目
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXingceQuestionByIds(@Param("ids") Long[] ids);
}