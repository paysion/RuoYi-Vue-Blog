package com.ruoyi.blog_xingce.mapper;

import java.util.List;
import com.ruoyi.blog_xingce.domain.XingceQuestion;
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
     * 查询题库中实际存在的模块列表（按首次出现顺序）
     * 供前台工作台的筛选 chips 数据驱动使用，避免硬编码模块枚举
     *
     * @return 模块名集合
     */
    public List<String> selectDistinctModules();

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