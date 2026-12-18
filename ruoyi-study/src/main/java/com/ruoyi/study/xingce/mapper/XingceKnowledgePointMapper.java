package com.ruoyi.study.xingce.mapper;

import java.util.List;
import com.ruoyi.study.xingce.domain.XingceKnowledgePoint;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 行测知识点树Mapper接口
 *
 * @author ruoyi
 * @date 2026-09-23
 */
@Mapper
public interface XingceKnowledgePointMapper
{
    /**
     * 查询知识点列表（组树用；同时带出当前用户的卡片状态与已关联题目数）
     *
     * userId 承担两个角色：过滤「公共大纲 + 本人扩展节点」，以及匹配本人在该知识点下的卡片。
     *
     * @param query 查询条件（module 可空；userId 传当前登录用户）
     * @return 知识点集合（扁平，未组树）
     */
    public List<XingceKnowledgePoint> selectXingceKnowledgePointList(XingceKnowledgePoint query);

    /**
     * 查询知识点
     *
     * @param id 知识点主键
     * @return 知识点
     */
    public XingceKnowledgePoint selectXingceKnowledgePointById(Long id);

    /**
     * 统计某节点下的直接子节点数（删除保护用）
     *
     * @param parentId 父节点ID
     * @return 子节点数
     */
    public int countChildrenByParentId(Long parentId);

    /**
     * 新增知识点
     *
     * @param xingceKnowledgePoint 知识点
     * @return 结果
     */
    public int insertXingceKnowledgePoint(XingceKnowledgePoint xingceKnowledgePoint);

    /**
     * 修改知识点
     *
     * @param xingceKnowledgePoint 知识点
     * @return 结果
     */
    public int updateXingceKnowledgePoint(XingceKnowledgePoint xingceKnowledgePoint);

    /**
     * 批量删除知识点
     *
     * @param ids 需要删除的主键集合
     * @return 结果
     */
    public int deleteXingceKnowledgePointByIds(@Param("ids") Long[] ids);
}
