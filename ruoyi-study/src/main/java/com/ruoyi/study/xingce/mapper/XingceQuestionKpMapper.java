package com.ruoyi.study.xingce.mapper;

import java.util.List;
import com.ruoyi.study.xingce.domain.XingceQuestionKp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 行测题目-知识点关联Mapper接口
 *
 * @author ruoyi
 * @date 2026-09-23
 */
@Mapper
public interface XingceQuestionKpMapper
{
    /**
     * 查询某个知识点下已关联的题目ID
     *
     * @param knowledgePointId 知识点ID
     * @return 题目ID集合
     */
    public List<Long> selectQuestionIdsByKpId(Long knowledgePointId);

    /**
     * 查询某道题已关联的知识点ID
     *
     * @param questionId 题目ID
     * @return 知识点ID集合
     */
    public List<Long> selectKpIdsByQuestionId(Long questionId);

    /**
     * 批量关联题目到知识点（靠唯一键 uk_question_kp 幂等，重复挂载不报错也不重复插）
     *
     * @param knowledgePointId 知识点ID
     * @param questionIds 题目ID集合
     * @return 实际新增条数
     */
    public int batchInsertQuestionKp(@Param("knowledgePointId") Long knowledgePointId,
                                     @Param("questionIds") Long[] questionIds);

    /**
     * 解除某知识点下若干题目的关联
     *
     * @param knowledgePointId 知识点ID
     * @param questionIds 题目ID集合
     * @return 结果
     */
    public int deleteQuestionKp(@Param("knowledgePointId") Long knowledgePointId,
                                @Param("questionIds") Long[] questionIds);

    /**
     * 统计某知识点下已关联题目数
     *
     * @param knowledgePointId 知识点ID
     * @return 题目数
     */
    public int countByKpId(Long knowledgePointId);

    /**
     * 新增关联
     *
     * @param xingceQuestionKp 关联
     * @return 结果
     */
    public int insertXingceQuestionKp(XingceQuestionKp xingceQuestionKp);
}
