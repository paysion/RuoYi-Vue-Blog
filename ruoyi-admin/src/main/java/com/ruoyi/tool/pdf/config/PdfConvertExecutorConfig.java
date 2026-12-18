package com.ruoyi.tool.pdf.config;

import java.util.concurrent.ThreadPoolExecutor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * PDF 转换专用线程池，避免占用通用异步线程池。
 */
@Configuration
public class PdfConvertExecutorConfig
{
    @Bean(name = "pdfConvertExecutor")
    public ThreadPoolTaskExecutor pdfConvertExecutor(PdfConvertProperties properties)
    {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        int threads = Math.max(1, properties.getWorkerThreads());
        executor.setCorePoolSize(threads);
        executor.setMaxPoolSize(threads);
        executor.setQueueCapacity(100);
        executor.setKeepAliveSeconds(60);
        executor.setThreadNamePrefix("pdf-convert-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        return executor;
    }
}
