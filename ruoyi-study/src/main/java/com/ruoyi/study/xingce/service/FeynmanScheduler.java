package com.ruoyi.study.xingce.service;

import java.util.Calendar;
import java.util.Date;
import com.ruoyi.study.xingce.domain.XingceFeynmanCard;

/**
 * 费曼卡复习调度：把「状态 + 掌握度 + 已复习次数」换算成下次复习间隔
 *
 * 必须放在服务端，不能交给前端：
 * 「今日」页的到期卡查询是 where next_review_time &lt;= now()，
 * 它依赖一个写进库里的、可信的时间戳。前端只负责展示服务端返回的 nextReviewTime，规则只存这一份。
 *
 * 规则：
 * <pre>
 *   掌握度 0（讲不出）  → 不排期（留在「未完成」）
 *   掌握度 1 / 2 / 3 / 4 / 5 → 1 / 2 / 4 / 7 / 15 天
 * 覆盖规则（优先级更高）：
 *   状态 = 卡壳        → 固定 1 天（卡壳必须尽快回炉，与自评高低无关）
 *   状态 = 复述中      → 不排期（首次复述都没完成，进不了复习队列）
 *   状态 = 已掌握 且 已复习 >= 3 次 → 间隔 ×1.5（已经固化，拉长）
 * </pre>
 *
 * @author ruoyi
 * @date 2026-09-23
 */
public final class FeynmanScheduler
{
    /** 掌握度 → 基础间隔（天）。下标即掌握度，[0] 为 null 表示不排期 */
    private static final Integer[] BASE_INTERVAL_DAYS = { null, 1, 2, 4, 7, 15 };

    /** 已成固化的判定阈值：复习次数达到该值且状态为已掌握时，间隔拉长 */
    private static final int SOLID_REVIEW_COUNT = 3;

    /** 固化后的间隔放大倍数 */
    private static final double SOLID_MULTIPLIER = 1.5;

    /** 卡壳状态的固定回炉间隔（天） */
    private static final int STUCK_INTERVAL_DAYS = 1;

    private FeynmanScheduler()
    {
    }

    /**
     * 计算下次复习间隔天数
     *
     * @param status 卡片状态（draft/stuck/mastered/review）
     * @param masteryLevel 自评掌握度（0-5，超范围会被夹紧）
     * @param reviewCount 累计复习次数
     * @return 间隔天数；null 表示不排期
     */
    public static Integer reviewIntervalDays(String status, Integer masteryLevel, Integer reviewCount)
    {
        if (XingceFeynmanCard.STATUS_DRAFT.equals(status))
        {
            return null;
        }
        if (XingceFeynmanCard.STATUS_STUCK.equals(status))
        {
            return STUCK_INTERVAL_DAYS;
        }
        int level = clampMastery(masteryLevel);
        Integer days = BASE_INTERVAL_DAYS[level];
        if (days == null)
        {
            return null;
        }
        int reviews = (reviewCount == null || reviewCount < 0) ? 0 : reviewCount;
        if (XingceFeynmanCard.STATUS_MASTERED.equals(status) && reviews >= SOLID_REVIEW_COUNT)
        {
            days = (int) Math.round(days * SOLID_MULTIPLIER);
        }
        return days;
    }

    /**
     * 计算下次复习时间点
     *
     * @param status 卡片状态
     * @param masteryLevel 自评掌握度
     * @param reviewCount 累计复习次数
     * @param from 起算时间（一般为当前时间）
     * @return 下次复习时间；null 表示不排期
     */
    public static Date nextReviewTime(String status, Integer masteryLevel, Integer reviewCount, Date from)
    {
        Integer days = reviewIntervalDays(status, masteryLevel, reviewCount);
        if (days == null)
        {
            return null;
        }
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(from == null ? new Date() : from);
        calendar.add(Calendar.DAY_OF_MONTH, days);
        return calendar.getTime();
    }

    /**
     * 掌握度夹紧到 0-5
     *
     * @param masteryLevel 原始掌握度，可为 null
     * @return 0-5 之间的值
     */
    public static int clampMastery(Integer masteryLevel)
    {
        if (masteryLevel == null)
        {
            return 0;
        }
        if (masteryLevel < 0)
        {
            return 0;
        }
        return Math.min(masteryLevel, BASE_INTERVAL_DAYS.length - 1);
    }
}
