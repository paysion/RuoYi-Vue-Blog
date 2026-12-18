package com.ruoyi.study.xingce.service;

import java.util.Map;
import com.ruoyi.study.xingce.domain.XingceFeynmanCard;

/**
 * 费曼学习卡片 服务层
 *
 * @author ruoyi
 * @date 2026-09-23
 */
public interface IXingceFeynmanService
{
    /**
     * 查询讲台左栏「待讲」队列
     *
     * @param userId 当前登录用户
     * @return 三组队列：due（今日到期）/ undone（未完成）/ pendingWrong（待讲清的错题），
     *         另附 dueTotal / pendingWrongTotal 两个总数（列表有显示上限，界面要显示「还有 N 张」）
     */
    public Map<String, Object> selectQueue(Long userId);

    /**
     * 查询卡片详情（含关联题目、复习时间线、知识点路径、逾期天数）
     *
     * @param cardId 卡片ID
     * @param userId 当前登录用户（校验归属）
     * @return 卡片详情
     */
    public XingceFeynmanCard selectCardDetail(Long cardId, Long userId);

    /**
     * 按知识点查询当前用户的卡片
     *
     * 供「选完知识点后判断是建新卡还是进复习」用；无卡返回 null。
     *
     * @param knowledgePointId 知识点ID
     * @param userId 当前登录用户
     * @return 卡片详情或 null
     */
    public XingceFeynmanCard selectCardByKp(Long knowledgePointId, Long userId);

    /**
     * 新建卡片
     *
     * 会同时写入复习时间线的第一行（首次复述即基线），因此 reviewCount 初始为 1。
     * 若来源是错题触发，还会把触发题挂到该知识点下。
     *
     * @param card 卡片
     * @param userId 当前登录用户
     * @return 保存后的卡片详情
     */
    public XingceFeynmanCard saveCard(XingceFeynmanCard card, Long userId);

    /**
     * 修改卡片（不追加复习记录，用于修正已有的卡）
     *
     * @param card 卡片
     * @param userId 当前登录用户
     * @return 保存后的卡片详情
     */
    public XingceFeynmanCard updateCard(XingceFeynmanCard card, Long userId);

    /**
     * 复习一次：追加一行复习记录，并更新卡片的最近复述与排期
     *
     * @param cardId 卡片ID
     * @param body 本次复习内容（secondExplanation 为本次复述，stuckPoints / masteryLevel / status 一并提交）
     * @param userId 当前登录用户
     * @return 保存后的卡片详情
     */
    public XingceFeynmanCard reviewCard(Long cardId, XingceFeynmanCard body, Long userId);

    /**
     * 批量删除卡片（连同复习时间线一起清理）
     *
     * @param ids 需要删除的主键集合
     * @param userId 当前登录用户
     * @return 结果
     */
    public int deleteByIds(Long[] ids, Long userId);
}
