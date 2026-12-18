package com.ruoyi.tool.pdf.storage;

import java.io.IOException;
import java.nio.file.Path;

/**
 * PDF 转换结果与临时文件存储（本地磁盘）。
 */
public interface PdfConvertStorageService
{
    StoredPdfFile storeResult(Path tempFile, Long userId, String originalName) throws IOException;
    Path createTempFile() throws IOException;
    Path resolve(String objectKey);
    void delete(String objectKey);
}
