package com.ruoyi.tool.pdf.provider;

/**
 * WPS 转换任务查询结果。
 */
public record WpsTaskResult(
        Integer status,
        Integer progress,
        String errorMessage,
        String downloadUrl,
        Integer pageCount,
        Double duration)
{
}
