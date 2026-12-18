package com.ruoyi.tool.pdf.service;

import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.tool.pdf.domain.PdfConvertConfigVO;
import com.ruoyi.tool.pdf.domain.PdfConvertDownload;
import com.ruoyi.tool.pdf.domain.PdfConvertTaskVO;

/**
 * PDF 转 Word 服务。
 */
public interface IPdfConvertService
{
    PdfConvertTaskVO submit(MultipartFile file, Integer pageBegin, Integer pageEnd, Boolean textUnify);

    List<PdfConvertTaskVO> listTasks(String status);

    PdfConvertTaskVO getTask(Long id);

    PdfConvertDownload getDownload(Long id);

    PdfConvertDownload getSourceDownload(String token);

    void deleteTask(Long id);

    PdfConvertConfigVO getConfig();

    void pollTask(Long id);

    int cleanupExpiredTasks();
}
