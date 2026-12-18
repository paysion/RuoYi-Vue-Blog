package com.ruoyi.web.controller.tool;

import java.io.IOException;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.tool.pdf.service.IPdfConvertService;

/**
 * 本地存储模式下供 WPS 下载源 PDF 的公开接口。
 *
 * <p>COS 存储模式直接向 WPS 提供对象存储的临时签名地址，不经过此接口。</p>
 */
@RestController
@RequestMapping("/open/pdf-convert")
public class PdfConvertSourceController
{
    private final IPdfConvertService convertService;

    public PdfConvertSourceController(IPdfConvertService convertService)
    {
        this.convertService = convertService;
    }

    @Anonymous
    @GetMapping("/source/{token}.pdf")
    public ResponseEntity<Resource> source(@PathVariable String token) throws IOException
    {
        return PdfConvertController.fileResponse(convertService.getSourceDownload(token), false);
    }
}
