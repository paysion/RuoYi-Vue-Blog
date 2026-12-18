package com.ruoyi.tool.pdf.worker;

import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import com.ruoyi.tool.pdf.config.PdfConvertProperties;
import com.ruoyi.tool.pdf.domain.PdfConvertStatus;
import com.ruoyi.tool.pdf.mapper.PdfConvertTaskMapper;
import com.ruoyi.tool.pdf.service.IPdfConvertService;
import jakarta.annotation.PostConstruct;

/**
 * 扫描未完成任务，并在服务重启后自动恢复轮询。
 */
@Component
public class PdfConvertWorker
{
    private static final Logger log = LoggerFactory.getLogger(PdfConvertWorker.class);

    private final ScheduledExecutorService scheduler;
    private final PdfConvertTaskDispatcher dispatcher;
    private final PdfConvertTaskMapper taskMapper;
    private final IPdfConvertService convertService;
    private final PdfConvertProperties properties;
    private volatile boolean scanning;

    public PdfConvertWorker(
            @Qualifier("scheduledExecutorService") ScheduledExecutorService scheduler,
            PdfConvertTaskDispatcher dispatcher,
            PdfConvertTaskMapper taskMapper,
            IPdfConvertService convertService,
            PdfConvertProperties properties)
    {
        this.scheduler = scheduler;
        this.dispatcher = dispatcher;
        this.taskMapper = taskMapper;
        this.convertService = convertService;
        this.properties = properties;
    }

    @PostConstruct
    public void start()
    {
        int interval = Math.max(1000, properties.getPollIntervalMs());
        scheduler.scheduleWithFixedDelay(this::scan, interval, interval, TimeUnit.MILLISECONDS);
        scheduler.scheduleWithFixedDelay(this::cleanup, 30, 6 * 60, TimeUnit.MINUTES);
    }

    private void scan()
    {
        if (scanning || !properties.isEnabled() || !properties.isConfigured())
        {
            return;
        }
        scanning = true;
        try
        {
            List<Long> ids = taskMapper.selectActiveTaskIds(
                    PdfConvertStatus.ACTIVE_STATUSES, Math.max(1, properties.getMaxScanPerRound()));
            ids.forEach(dispatcher::dispatch);
        }
        catch (Exception e)
        {
            log.warn("扫描 PDF 转换任务失败: {}", e.getMessage());
        }
        finally
        {
            scanning = false;
        }
    }

    private void cleanup()
    {
        if (!properties.isEnabled())
        {
            return;
        }
        try
        {
            int deleted = convertService.cleanupExpiredTasks();
            if (deleted > 0)
            {
                log.info("清理 PDF 转换任务 {} 条", deleted);
            }
        }
        catch (Exception e)
        {
            log.warn("清理 PDF 转换任务失败: {}", e.getMessage());
        }
    }
}
