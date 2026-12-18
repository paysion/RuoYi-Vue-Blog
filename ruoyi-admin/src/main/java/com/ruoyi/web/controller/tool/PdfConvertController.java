package com.ruoyi.web.controller.tool;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.tool.pdf.domain.PdfConvertDownload;
import com.ruoyi.tool.pdf.domain.PdfConvertTaskVO;
import com.ruoyi.tool.pdf.service.IPdfConvertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * PDF 转 Word 管理接口。
 */
@Tag(name = "PDF 转 Word")
@RestController
@RequestMapping("/tool/pdf-convert")
public class PdfConvertController extends BaseController
{
    private static final MediaType DOCX_MEDIA_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    private final IPdfConvertService convertService;

    public PdfConvertController(IPdfConvertService convertService)
    {
        this.convertService = convertService;
    }

    @Operation(summary = "提交 PDF 转 Word 任务")
    @PreAuthorize("@ss.hasPermi('tool:pdf:convert')")
    @PostMapping(value = "/tasks", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AjaxResult submit(@RequestParam("file") MultipartFile file,
            @RequestParam(value = "pageBegin", required = false) Integer pageBegin,
            @RequestParam(value = "pageEnd", required = false) Integer pageEnd,
            @RequestParam(value = "textUnify", defaultValue = "true") Boolean textUnify)
    {
        return success(convertService.submit(file, pageBegin, pageEnd, textUnify));
    }

    @Operation(summary = "查询当前用户的转换记录")
    @PreAuthorize("@ss.hasPermi('tool:pdf:list')")
    @GetMapping("/tasks")
    public AjaxResult list(@RequestParam(value = "status", required = false) String status)
    {
        List<PdfConvertTaskVO> tasks = convertService.listTasks(status);
        return success(tasks);
    }

    @Operation(summary = "查询转换任务详情")
    @PreAuthorize("@ss.hasPermi('tool:pdf:query')")
    @GetMapping("/tasks/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(convertService.getTask(id));
    }

    @Operation(summary = "下载转换结果")
    @PreAuthorize("@ss.hasPermi('tool:pdf:download')")
    @GetMapping("/tasks/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) throws IOException
    {
        return fileResponse(convertService.getDownload(id), true);
    }

    @Operation(summary = "删除转换记录")
    @PreAuthorize("@ss.hasPermi('tool:pdf:remove')")
    @DeleteMapping("/tasks/{id}")
    public AjaxResult remove(@PathVariable Long id)
    {
        convertService.deleteTask(id);
        return success();
    }

    @Operation(summary = "查询 PDF 转换服务配置")
    @PreAuthorize("@ss.hasPermi('tool:pdf:list')")
    @GetMapping("/config")
    public AjaxResult config()
    {
        return success(convertService.getConfig());
    }

    static ResponseEntity<Resource> fileResponse(PdfConvertDownload download, boolean attachment)
            throws IOException
    {
        ContentDisposition disposition = (attachment
                ? ContentDisposition.attachment()
                : ContentDisposition.inline())
                .filename(download.filename(), StandardCharsets.UTF_8)
                .build();
        FileSystemResource resource = new FileSystemResource(download.path());
        return ResponseEntity.ok()
                .contentType(attachment ? DOCX_MEDIA_TYPE : MediaType.APPLICATION_PDF)
                .contentLength(Files.size(download.path()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(resource);
    }
}
