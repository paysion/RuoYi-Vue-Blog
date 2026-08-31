package com.ruoyi.blog_people_daily.task;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.ruoyi.blog_people_daily.service.IBlogPeopleDailyService;
import com.ruoyi.blog_people_daily.service.PeopleDailyFetcher;

/**
 * 人民时评定时抓取任务
 * invokeTarget = peopleDailyTask.fetch（见 sys_job 种子）
 *
 * @author ruoyi
 */
@Component("peopleDailyTask")
public class PeopleDailyTask
{
    private static final Logger log = LoggerFactory.getLogger(PeopleDailyTask.class);

    @Autowired
    private PeopleDailyFetcher peopleDailyFetcher;

    @Autowired
    private IBlogPeopleDailyService peopleDailyService;

    /**
     * 无参入口：Quartz 每日 09:30 调用
     */
    public void fetch()
    {
        try
        {
            int inserted = peopleDailyFetcher.fetchAndStore();
            log.info("[人民时评] 定时任务完成，新增 {} 条", inserted);
        }
        catch (Exception e)
        {
            // 异常不抛断，记日志由 sys_job_log 兜底
            log.error("[人民时评] 定时任务异常: {}", e.getMessage(), e);
        }
    }

    /**
     * 无参入口：Quartz 每月 1 号 03:00 调用，清理上月及更早的过期数据
     */
    public void purge()
    {
        try
        {
            int purged = peopleDailyService.purgeExpired();
            log.info("[人民时评] 月度清理完成，删除 {} 条过期文章", purged);
        }
        catch (Exception e)
        {
            // 异常不抛断，记日志由 sys_job_log 兜底
            log.error("[人民时评] 月度清理异常: {}", e.getMessage(), e);
        }
    }
}
