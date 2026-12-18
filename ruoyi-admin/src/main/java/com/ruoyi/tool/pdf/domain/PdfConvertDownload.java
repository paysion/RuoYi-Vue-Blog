package com.ruoyi.tool.pdf.domain;

import java.nio.file.Path;

/**
 * 转换结果下载信息。
 */
public record PdfConvertDownload(Path path, String filename)
{
}
