package com.ruoyi.study.xingce.service;

import java.util.List;
import com.ruoyi.study.xingce.domain.XingceKnowledgePoint;
import com.ruoyi.study.xingce.domain.XingceQuestion;

/**
 * 行测知识点树 服务层
 *
 * @author ruoyi
 * @date 2026-09-23
 */
public interface IXingceKnowledgePointService
{
    /**
     * 查询知识点树（带当前用户的卡片状态，供讲台左栏「知识树」页签）
     *
     * @param module 模块名（可为空，空则返回全部六个模块）
     * @param userId 当前登录用户
     * @return 知识点树
     */
    public List<XingceKnowledgePoint> selectTree(String module, Long userId);

    /**
     * 查询知识点列表（扁平，不分页）
     *
     * @param query 查询条件
     * @return 知识点集合
     */
    public List<XingceKnowledgePoint> selectList(XingceKnowledgePoint query);

    /**
     * 查询知识点
     *
     * @param id 知识点主键
     * @return 知识点
     */
    public XingceKnowledgePoint selectById(Long id);

    /**
     * 新增知识点
     *
     * @param knowledgePoint 知识点
     * @return 结果
     */
    public int insert(XingceKnowledgePoint knowledgePoint);

    /**
     * 修改知识点
     *
     * @param knowledgePoint 知识点
     * @return 结果
     */
    public int update(XingceKnowledgePoint knowledgePoint);

    /**
     * 批量删除知识点
     *
     * 删除前校验：有子节点、或已被费曼卡引用、或已挂题目，均拒绝删除。
     * 表上没有外键，这个校验只能写在服务层，不能指望数据库拦。
     *
     * @param ids 需要删除的主键集合
     * @return 结果
     */
    public int deleteByIds(Long[] ids);

    /**
     * 查询某知识点下已关联的题目ID
     *
     * @param knowledgePointId 知识点ID
     * @return 题目ID集合
     */
    public List<Long> selectLinkedQuestionIds(Long knowledgePointId);

    /**
     * 查询某知识点下已挂的题目（带题干，供维护页展示）
     *
     * @param knowledgePointId 知识点ID
     * @return 题目集合
     */
    public List<XingceQuestion> selectLinkedQuestions(Long knowledgePointId);

    /**
     * 批量把题目挂到知识点下
     *
     * @param knowledgePointId 知识点ID
     * @param questionIds 题目ID集合
     * @return 实际新增条数
     */
    public int linkQuestions(Long knowledgePointId, Long[] questionIds);

    /**
     * 解除某知识点下若干题目的关联
     *
     * @param knowledgePointId 知识点ID
     * @param questionIds 题目ID集合
     * @return 结果
     */
    public int unlinkQuestions(Long knowledgePointId, Long[] questionIds);
}
