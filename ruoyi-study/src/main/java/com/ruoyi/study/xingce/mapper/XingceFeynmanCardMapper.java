package com.ruoyi.study.xingce.mapper;

import java.util.List;
import com.ruoyi.study.xingce.domain.XingceFeynmanCard;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 费曼学习卡片Mapper接口
 *
 * @author ruoyi
 * @date 2026-09-23
 */
@Mapper
public interface XingceFeynmanCardMapper
{
    /**
     * 查询卡片详情（联知识点表带出知识点名/模块/题型）
     *
     * @param id 卡片主键
     * @return 卡片
     */
    public XingceFeynmanCard selectXingceFeynmanCardById(Long id);

    /**
     * 按知识点与用户查询卡片（选完知识点后判断「建新卡」还是「进复习」）
     *
     * @param knowledgePointId 知识点ID
     * @param userId 用户ID
     * @return 卡片，无则 null
     */
    public XingceFeynmanCard selectByKpAndUser(@Param("knowledgePointId") Long knowledgePointId,
                                              @Param("userId") Long userId);

    /**
     * 查询到期待复习的卡片（状态不为 draft 且已到复习时间，走 idx_next_review）
     *
     * @param userId 用户ID
     * @param limit 条数上限
     * @return 卡片集合（按到期时间升序，逾期越久越靠前）
     */
    public List<XingceFeynmanCard> selectDueCards(@Param("userId") Long userId,
                                                 @Param("limit") Integer limit);

    /**
     * 统计到期卡总数（「今日」页要显示「还有 N 张」，列表本身有显示上限）
     *
     * @param userId 用户ID
     * @return 到期卡数
     */
    public int countDueCards(@Param("userId") Long userId);

    /**
     * 查询未完成的卡片（状态 draft，即只写了首次复述就搁下的）
     *
     * @param userId 用户ID
     * @return 卡片集合
     */
    public List<XingceFeynmanCard> selectUndoneCards(@Param("userId") Long userId);

    /**
     * 查询卡片列表（分页/筛选用）
     *
     * @param xingceFeynmanCard 查询条件
     * @return 卡片集合
     */
    public List<XingceFeynmanCard> selectXingceFeynmanCardList(XingceFeynmanCard xingceFeynmanCard);

    /**
     * 统计引用某知识点的卡片数（知识点删除保护用）
     *
     * @param knowledgePointId 知识点ID
     * @return 卡片数
     */
    public int countByKpId(Long knowledgePointId);

    /**
     * 统计某状态下的卡片数（今日页显示「已掌握 N 个知识点」用）
     *
     * @param userId 用户ID
     * @param status 状态（draft/stuck/mastered/review）
     * @return 卡片数
     */
    public int countByStatus(@Param("userId") Long userId, @Param("status") String status);

    /**
     * 统计某用户的卡片总数（今日页显示「讲台共有 N 张卡」用）
     *
     * @param userId 用户ID
     * @return 卡片数
     */
    public int countByUser(@Param("userId") Long userId);

    /**
     * 新增卡片
     *
     * @param xingceFeynmanCard 卡片
     * @return 结果
     */
    public int insertXingceFeynmanCard(XingceFeynmanCard xingceFeynmanCard);

    /**
     * 修改卡片
     *
     * @param xingceFeynmanCard 卡片
     * @return 结果
     */
    public int updateXingceFeynmanCard(XingceFeynmanCard xingceFeynmanCard);

    /**
     * 批量删除卡片
     *
     * @param ids 需要删除的主键集合
     * @return 结果
     */
    public int deleteXingceFeynmanCardByIds(@Param("ids") Long[] ids);
}
