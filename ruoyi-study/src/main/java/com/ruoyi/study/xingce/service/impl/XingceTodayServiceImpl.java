package com.ruoyi.study.xingce.service.impl;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.study.xingce.domain.XingceAnswerRecord;
import com.ruoyi.study.xingce.domain.XingceFeynmanCard;
import com.ruoyi.study.xingce.domain.XingceStatItem;
import com.ruoyi.study.xingce.mapper.XingceAnswerRecordMapper;
import com.ruoyi.study.xingce.mapper.XingceFeynmanCardMapper;
import com.ruoyi.study.xingce.mapper.XingceFeynmanReviewMapper;
import com.ruoyi.study.xingce.service.IXingceTodayService;

/**
 * 工作台「今日」页的补充数据 服务实现
 *
 * @author ruoyi
 * @date 2026-09-24
 */
@Service
public class XingceTodayServiceImpl implements IXingceTodayService
{
    /** 「连续学习天数」最多回溯多少天。查多了没意义，还会拖长 group by */
    private static final int STREAK_LOOKBACK_DAYS = 90;

    /** 「本周」口径：含今天在内的最近 7 天（不是自然周，避免周一打开只剩 1 天数据） */
    private static final int WEEK_DAYS = 7;

    private static final String DATE_PATTERN = "yyyy-MM-dd";

    @Autowired
    private XingceAnswerRecordMapper answerRecordMapper;

    @Autowired
    private XingceFeynmanCardMapper feynmanCardMapper;

    @Autowired
    private XingceFeynmanReviewMapper feynmanReviewMapper;

    /**
     * 查询「接着上次」（行测侧）
     *
     * @param userId 当前登录用户
     * @return 续刷信息
     */
    @Override
    public Map<String, Object> selectResume(Long userId)
    {
        Map<String, Object> resume = new LinkedHashMap<>();
        XingceAnswerRecord last = answerRecordMapper.selectLastAnswered(userId);
        if (last == null)
        {
            resume.put("hasRecord", false);
            return resume;
        }
        resume.put("hasRecord", true);
        resume.put("moduleId", last.getModuleId());
        resume.put("moduleName", last.getModuleName());
        resume.put("questionId", last.getQuestionId());
        resume.put("mode", last.getMode());
        resume.put("lastTime", last.getCreateTime());
        return resume;
    }

    /**
     * 查询学习统计
     *
     * @param userId 当前登录用户
     * @return 统计结果
     */
    @Override
    public Map<String, Object> selectStats(Long userId)
    {
        SimpleDateFormat fmt = new SimpleDateFormat(DATE_PATTERN);
        String today = fmt.format(new Date());
        String weekStart = fmt.format(daysAgo(WEEK_DAYS - 1));

        List<XingceStatItem> daily =
                answerRecordMapper.selectDailyStats(userId, daysAgo(STREAK_LOOKBACK_DAYS));
        List<XingceStatItem> reviewDaily =
                feynmanReviewMapper.selectDailyReviewStats(userId, daysAgo(STREAK_LOOKBACK_DAYS));

        // 今日：直接取当天那一行
        int todayTotal = 0;
        int todayCorrect = 0;
        int todayReviews = 0;
        Set<String> activeDates = new HashSet<>();
        for (XingceStatItem row : daily)
        {
            activeDates.add(row.getStatDate());
            if (today.equals(row.getStatDate()))
            {
                todayTotal = nz(row.getTotal());
                todayCorrect = nz(row.getCorrect());
            }
        }
        for (XingceStatItem row : reviewDaily)
        {
            activeDates.add(row.getStatDate());
            if (today.equals(row.getStatDate()))
            {
                todayReviews = nz(row.getTotal());
            }
        }

        // 本周：日期字符串按 yyyy-MM-dd 可直接比较大小
        int weekTotal = 0;
        int weekCorrect = 0;
        int weekReviews = 0;
        for (XingceStatItem row : daily)
        {
            if (row.getStatDate() != null && row.getStatDate().compareTo(weekStart) >= 0)
            {
                weekTotal += nz(row.getTotal());
                weekCorrect += nz(row.getCorrect());
            }
        }
        for (XingceStatItem row : reviewDaily)
        {
            if (row.getStatDate() != null && row.getStatDate().compareTo(weekStart) >= 0)
            {
                weekReviews += nz(row.getTotal());
            }
        }

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("todayTotal", todayTotal);
        stats.put("todayCorrect", todayCorrect);
        stats.put("todayRate", rate(todayCorrect, todayTotal));
        stats.put("todayReviews", todayReviews);
        stats.put("weekTotal", weekTotal);
        stats.put("weekCorrect", weekCorrect);
        stats.put("weekRate", rate(weekCorrect, weekTotal));
        stats.put("weekReviews", weekReviews);
        stats.put("streakDays", calcStreak(activeDates, fmt));
        stats.put("masteredKp", feynmanCardMapper.countByStatus(userId, XingceFeynmanCard.STATUS_MASTERED));
        stats.put("totalCards", feynmanCardMapper.countByUser(userId));
        stats.put("byModule", moduleRates(userId, daysAgo(WEEK_DAYS - 1)));
        return stats;
    }

    // ==================== 私有方法 ====================

    /**
     * 各模块正确率（本周）
     *
     * @param userId 用户ID
     * @param from 起始时间
     * @return 每个模块一项
     */
    private List<Map<String, Object>> moduleRates(Long userId, Date from)
    {
        List<Map<String, Object>> list = new ArrayList<>();
        for (XingceStatItem row : answerRecordMapper.selectModuleStats(userId, from))
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("moduleId", row.getModuleId());
            item.put("moduleName", row.getModuleName());
            item.put("total", nz(row.getTotal()));
            item.put("correct", nz(row.getCorrect()));
            item.put("rate", rate(nz(row.getCorrect()), nz(row.getTotal())));
            list.add(item);
        }
        return list;
    }

    /**
     * 连续学习天数
     *
     * 从今天往回数连续有记录的天数。若今天还没做题，则从昨天起算 ——
     * 一天还没过完就显示「连续 0 天」会让人误以为断了，实际上今天刚开始。
     *
     * MySQL 5.7 没有窗口函数，所以断点判断只能放在这里做。
     *
     * @param activeDates 有记录的日期集合
     * @param fmt 日期格式
     * @return 连续天数
     */
    private int calcStreak(Set<String> activeDates, SimpleDateFormat fmt)
    {
        if (activeDates.isEmpty())
        {
            return 0;
        }
        Calendar cursor = Calendar.getInstance();
        if (!activeDates.contains(fmt.format(cursor.getTime())))
        {
            // 今天还没做题：从昨天起算，别把还没结束的今天算成断档
            cursor.add(Calendar.DAY_OF_MONTH, -1);
        }
        int streak = 0;
        while (activeDates.contains(fmt.format(cursor.getTime())))
        {
            streak++;
            cursor.add(Calendar.DAY_OF_MONTH, -1);
        }
        return streak;
    }

    /**
     * 当前时间往前 n 天的 00:00:00
     *
     * @param n 天数
     * @return 时间点
     */
    private Date daysAgo(int n)
    {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_MONTH, -n);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTime();
    }

    /**
     * 正确率（百分比整数）。分母为 0 时返回 0，避免前端拿到 NaN
     *
     * @param correct 正确数
     * @param total 总数
     * @return 0-100
     */
    private int rate(int correct, int total)
    {
        return total <= 0 ? 0 : Math.round(correct * 100.0f / total);
    }

    /**
     * null 安全取整
     *
     * @param value 值
     * @return 非 null 整数
     */
    private int nz(Integer value)
    {
        return value == null ? 0 : value;
    }
}
