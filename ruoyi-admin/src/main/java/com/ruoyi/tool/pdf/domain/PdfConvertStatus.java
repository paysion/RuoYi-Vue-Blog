package com.ruoyi.tool.pdf.domain;

import java.util.List;

/**
 * PDF 转换任务状态。
 */
public final class PdfConvertStatus
{
    public static final String CREATED = "CREATED";
    public static final String SUBMITTING = "SUBMITTING";
    public static final String QUEUED = "QUEUED";
    public static final String PROCESSING = "PROCESSING";
    public static final String DOWNLOADING = "DOWNLOADING";
    public static final String SUCCESS = "SUCCESS";
    public static final String FAILED = "FAILED";
    public static final String INTERRUPTED = "INTERRUPTED";
    public static final String EXPIRED = "EXPIRED";
    public static final List<String> ACTIVE_STATUSES = List.of(
            CREATED, SUBMITTING, QUEUED, PROCESSING, DOWNLOADING);

    private PdfConvertStatus() { }

    public static boolean isActive(String status) { return ACTIVE_STATUSES.contains(status); }
    public static boolean isTerminal(String status)
    {
        return SUCCESS.equals(status) || FAILED.equals(status)
                || INTERRUPTED.equals(status) || EXPIRED.equals(status);
    }
}
