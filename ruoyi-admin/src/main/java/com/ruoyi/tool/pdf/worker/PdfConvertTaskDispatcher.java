package com.ruoyi.tool.pdf.worker;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import com.ruoyi.tool.pdf.service.IPdfConvertService;

/**
 * 本地去重后的转换任务调度器。
 */
@Component
public class PdfConvertTaskDispatcher
{
    private final Set<Long> inFlight = ConcurrentHashMap.newKeySet();
    private final ThreadPoolTaskExecutor executor;
    private final IPdfConvertService convertService;

    public PdfConvertTaskDispatcher(
            @Qualifier("pdfConvertExecutor") ThreadPoolTaskExecutor executor,
            IPdfConvertService convertService)
    {
        this.executor = executor;
        this.convertService = convertService;
    }

    public void dispatch(Long taskId)
    {
        if (taskId == null || !inFlight.add(taskId))
        {
            return;
        }
        executor.execute(() -> {
            try
            {
                convertService.pollTask(taskId);
            }
            finally
            {
                inFlight.remove(taskId);
            }
        });
    }
}
