package com.ruoyi.tool.pdf.domain;

/**
 * 转换服务状态。
 */
public record PdfConvertConfigVO(
        boolean enabled,
        boolean configured,
        long maxFileSizeBytes,
        int resultRetentionDays,
        int pollIntervalMs)
{
}
