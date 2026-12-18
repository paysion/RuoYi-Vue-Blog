package com.ruoyi.study.xingce.service.impl;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.study.xingce.domain.XingceFeynmanCard;
import com.ruoyi.study.xingce.domain.XingceKnowledgePoint;
import com.ruoyi.study.xingce.domain.XingceQuestion;
import com.ruoyi.study.xingce.mapper.XingceFeynmanCardMapper;
import com.ruoyi.study.xingce.mapper.XingceKnowledgePointMapper;
import com.ruoyi.study.xingce.mapper.XingceQuestionKpMapper;
import com.ruoyi.study.xingce.mapper.XingceQuestionMapper;
import com.ruoyi.study.xingce.service.IXingceKnowledgePointService;

/**
 * 行测知识点树 服务实现
 *
 * @author ruoyi
 * @date 2026-09-23
 */
@Service
public class XingceKnowledgePointServiceImpl implements IXingceKnowledgePointService
{
    /** 无卡 */
    private static final String NODE_STATUS_NONE = "none";

    @Autowired
    private XingceKnowledgePointMapper knowledgePointMapper;

    @Autowired
    private XingceFeynmanCardMapper feynmanCardMapper;

    @Autowired
    private XingceQuestionKpMapper questionKpMapper;

    @Autowired
    private XingceQuestionMapper questionMapper;

    /**
     * 查询知识点树
     *
     * @param module 模块名（可空）
     * @param userId 当前登录用户
     * @return 知识点树
     */
    @Override
    public List<XingceKnowledgePoint> selectTree(String module, Long userId)
    {
        XingceKnowledgePoint query = new XingceKnowledgePoint();
        query.setModule(module);
        query.setUserId(userId);
        List<XingceKnowledgePoint> all = knowledgePointMapper.selectXingceKnowledgePointList(query);
        List<XingceKnowledgePoint> tree = buildTree(all, 0L);
        // 后序遍历填状态点：叶子取自己的卡片状态，父节点取子节点聚合
        for (XingceKnowledgePoint root : tree)
        {
            fillNodeStatus(root);
        }
        return tree;
    }

    /**
     * 查询知识点列表
     *
     * @param query 查询条件
     * @return 知识点集合
     */
    @Override
    public List<XingceKnowledgePoint> selectList(XingceKnowledgePoint query)
    {
        return knowledgePointMapper.selectXingceKnowledgePointList(query);
    }

    /**
     * 查询知识点
     *
     * @param id 知识点主键
     * @return 知识点
     */
    @Override
    public XingceKnowledgePoint selectById(Long id)
    {
        return knowledgePointMapper.selectXingceKnowledgePointById(id);
    }

    /**
     * 新增知识点
     *
     * @param knowledgePoint 知识点
     * @return 结果
     */
    @Override
    public int insert(XingceKnowledgePoint knowledgePoint)
    {
        if (knowledgePoint.getParentId() == null)
        {
            knowledgePoint.setParentId(0L);
        }
        if (knowledgePoint.getSort() == null)
        {
            knowledgePoint.setSort(0L);
        }
        if (knowledgePoint.getStatus() == null)
        {
            knowledgePoint.setStatus("0");
        }
        setAncestors(knowledgePoint);
        knowledgePoint.setCreateTime(DateUtils.getNowDate());
        knowledgePoint.setUpdateTime(DateUtils.getNowDate());
        return knowledgePointMapper.insertXingceKnowledgePoint(knowledgePoint);
    }

    /**
     * 修改知识点
     *
     * @param knowledgePoint 知识点
     * @return 结果
     */
    @Override
    public int update(XingceKnowledgePoint knowledgePoint)
    {
        // 允许改挂父节点的场景极少，这里只在显式传了 parentId 时重算 ancestors
        if (knowledgePoint.getParentId() != null)
        {
            setAncestors(knowledgePoint);
        }
        knowledgePoint.setUpdateTime(DateUtils.getNowDate());
        return knowledgePointMapper.updateXingceKnowledgePoint(knowledgePoint);
    }

    /**
     * 批量删除知识点（带删除保护）
     *
     * @param ids 需要删除的主键集合
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteByIds(Long[] ids)
    {
        for (Long id : ids)
        {
            XingceKnowledgePoint kp = knowledgePointMapper.selectXingceKnowledgePointById(id);
            if (kp == null)
            {
                continue;
            }
            int childCount = knowledgePointMapper.countChildrenByParentId(id);
            if (childCount > 0)
            {
                throw new ServiceException("「" + kp.getName() + "」下还有 " + childCount + " 个子节点，请先删除子节点");
            }
            int cardCount = feynmanCardMapper.countByKpId(id);
            if (cardCount > 0)
            {
                throw new ServiceException("「" + kp.getName() + "」下已有 " + cardCount + " 张费曼卡，请先删除卡片");
            }
        }
        // 题目关联属于「知识点归属」而非用户创作内容，随知识点一并清理，不阻断删除
        return knowledgePointMapper.deleteXingceKnowledgePointByIds(ids);
    }

    /**
     * 查询某知识点下已关联的题目ID
     *
     * @param knowledgePointId 知识点ID
     * @return 题目ID集合
     */
    @Override
    public List<Long> selectLinkedQuestionIds(Long knowledgePointId)
    {
        return questionKpMapper.selectQuestionIdsByKpId(knowledgePointId);
    }

    /**
     * 查询某知识点下已挂的题目（带题干）
     *
     * @param knowledgePointId 知识点ID
     * @return 题目集合
     */
    @Override
    public List<XingceQuestion> selectLinkedQuestions(Long knowledgePointId)
    {
        return questionMapper.selectQuestionsByKpId(knowledgePointId, null, null);
    }

    /**
     * 批量把题目挂到知识点下
     *
     * @param knowledgePointId 知识点ID
     * @param questionIds 题目ID集合
     * @return 实际新增条数
     */
    @Override
    public int linkQuestions(Long knowledgePointId, Long[] questionIds)
    {
        assertLeaf(knowledgePointId);
        if (questionIds == null || questionIds.length == 0)
        {
            return 0;
        }
        return questionKpMapper.batchInsertQuestionKp(knowledgePointId, questionIds);
    }

    /**
     * 解除某知识点下若干题目的关联
     *
     * @param knowledgePointId 知识点ID
     * @param questionIds 题目ID集合
     * @return 结果
     */
    @Override
    public int unlinkQuestions(Long knowledgePointId, Long[] questionIds)
    {
        if (questionIds == null || questionIds.length == 0)
        {
            return 0;
        }
        return questionKpMapper.deleteQuestionKp(knowledgePointId, questionIds);
    }

    // ==================== 私有方法 ====================

    /**
     * 校验目标知识点是叶子节点
     *
     * 只有叶子可以挂题、建卡。「讲清言语理解与表达」没有意义，
     * 父节点若能建卡，树与卡的关系就乱了，所以这道校验放在服务端统一兜底。
     *
     * @param knowledgePointId 知识点ID
     */
    private void assertLeaf(Long knowledgePointId)
    {
        XingceKnowledgePoint kp = knowledgePointMapper.selectXingceKnowledgePointById(knowledgePointId);
        if (kp == null)
        {
            throw new ServiceException("知识点不存在");
        }
        if (knowledgePointMapper.countChildrenByParentId(knowledgePointId) > 0)
        {
            throw new ServiceException("「" + kp.getName() + "」是父节点，请选择具体的知识点（叶子节点）");
        }
    }

    /**
     * 组树（复用 blog_category 的写法）
     *
     * @param all 全部节点
     * @param parentId 父节点ID
     * @return 子树
     */
    private List<XingceKnowledgePoint> buildTree(List<XingceKnowledgePoint> all, Long parentId)
    {
        return all.stream()
                .filter(k -> parentId.equals(k.getParentId()))
                .peek(k -> {
                    List<XingceKnowledgePoint> children = buildTree(all, k.getId());
                    k.setChildren(children.isEmpty() ? null : children);
                })
                .collect(Collectors.toList());
    }

    /**
     * 后序遍历填状态点，返回节点自身的聚合状态
     *
     * @param node 当前节点
     * @return 该节点的 nodeStatus
     */
    private String fillNodeStatus(XingceKnowledgePoint node)
    {
        if (node.getChildren() == null || node.getChildren().isEmpty())
        {
            String self = (node.getCardStatus() == null || node.getCardStatus().isEmpty())
                    ? NODE_STATUS_NONE : node.getCardStatus();
            node.setNodeStatus(self);
            return self;
        }
        Set<String> childStatuses = new LinkedHashSet<>();
        for (XingceKnowledgePoint child : node.getChildren())
        {
            childStatuses.add(fillNodeStatus(child));
        }
        String aggregated = aggregateStatus(childStatuses);
        node.setNodeStatus(aggregated);
        return aggregated;
    }

    /**
     * 子节点状态聚合：全掌握即为已掌握，否则取「最该先处理」的那个
     *
     * 顺序是 卡壳 &gt; 需复习 &gt; 复述中 &gt; 无卡：卡壳代表这块根本没讲通，优先级最高。
     *
     * @param statuses 子节点状态集合
     * @return 聚合状态
     */
    private String aggregateStatus(Set<String> statuses)
    {
        statuses.remove(NODE_STATUS_NONE);
        if (statuses.isEmpty())
        {
            return NODE_STATUS_NONE;
        }
        if (statuses.size() == 1 && statuses.contains(XingceFeynmanCard.STATUS_MASTERED))
        {
            return XingceFeynmanCard.STATUS_MASTERED;
        }
        if (statuses.contains(XingceFeynmanCard.STATUS_STUCK))
        {
            return XingceFeynmanCard.STATUS_STUCK;
        }
        if (statuses.contains(XingceFeynmanCard.STATUS_REVIEW))
        {
            return XingceFeynmanCard.STATUS_REVIEW;
        }
        if (statuses.contains(XingceFeynmanCard.STATUS_DRAFT))
        {
            return XingceFeynmanCard.STATUS_DRAFT;
        }
        return XingceFeynmanCard.STATUS_MASTERED;
    }

    /**
     * 按父节点回填祖级列表（与 blog_category 一致）
     *
     * @param knowledgePoint 知识点
     */
    private void setAncestors(XingceKnowledgePoint knowledgePoint)
    {
        Long parentId = knowledgePoint.getParentId();
        if (parentId == null || parentId == 0L)
        {
            knowledgePoint.setAncestors("0");
            return;
        }
        XingceKnowledgePoint parent = knowledgePointMapper.selectXingceKnowledgePointById(parentId);
        if (parent == null)
        {
            throw new ServiceException("父知识点不存在");
        }
        knowledgePoint.setAncestors(parent.getAncestors() + "," + parentId);
    }
}
