package com.ruoyi.study.xingce.mapper;

import java.util.Date;
import java.util.List;
import com.ruoyi.study.xingce.domain.XingceFeynmanReview;
import com.ruoyi.study.xingce.domain.XingceStatItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 费曼卡片复习记录Mapper接口
 *
 * @author ruoyi
 * @date 2026-09-23
 */
@Mapper
public interface XingceFeynmanReviewMapper
{
    /**
     * 查询某张卡的复习时间线（倒序）
     *
     * @param cardId 卡片ID
     * @return 复习记录集合
     */
    public List<XingceFeynmanReview> selectReviewListByCardId(Long cardId);

    /**
     * 按天统计复习次数（今日统计与连续学习天数使用）
     *
     * @param userId 用户ID
     * @param fromDate 起始时间
     * @return 按天聚合的复习次数
     */
    public List<XingceStatItem> selectDailyReviewStats(@Param("userId") Long userId,
                                                       @Param("fromDate") Date fromDate);

    /**
     * 新增一条复习记录
     *
     * @param xingceFeynmanReview 复习记录
     * @return 结果
     */
    public int insertXingceFeynmanReview(XingceFeynmanReview xingceFeynmanReview);

    /**
     * 删除某张卡的全部复习记录（删卡时一并清理）
     *
     * @param cardIds 卡片ID集合
     * @return 结果
     */
    public int deleteByCardIds(@Param("cardIds") Long[] cardIds);
}
