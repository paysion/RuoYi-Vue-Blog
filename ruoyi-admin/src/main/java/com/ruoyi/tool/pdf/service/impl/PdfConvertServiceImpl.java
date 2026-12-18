package com.ruoyi.tool.pdf.service.impl;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.tool.pdf.config.PdfConvertProperties;
import com.ruoyi.tool.pdf.domain.PdfConvertConfigVO;
import com.ruoyi.tool.pdf.domain.PdfConvertDownload;
import com.ruoyi.tool.pdf.domain.PdfConvertStatus;
import com.ruoyi.tool.pdf.domain.PdfConvertTask;
import com.ruoyi.tool.pdf.domain.PdfConvertTaskVO;
import com.ruoyi.tool.pdf.mapper.PdfConvertTaskMapper;
import com.ruoyi.tool.pdf.provider.WpsApiException;
import com.ruoyi.tool.pdf.provider.WpsConvertClient;
import com.ruoyi.tool.pdf.provider.WpsTaskResult;
import com.ruoyi.tool.pdf.service.IPdfConvertService;
import com.ruoyi.tool.pdf.storage.PdfConvertStorageService;
import com.ruoyi.tool.pdf.storage.PdfConvertSourceStorageService;
import com.ruoyi.tool.pdf.storage.StoredPdfFile;

/**
 * PDF 转 Word 服务实现。
 */
@Service
public class PdfConvertServiceImpl implements IPdfConvertService
{
    private static final Logger log = LoggerFactory.getLogger(PdfConvertServiceImpl.class);
    private static final String TARGET_FORMAT = "docx";
    private static final long SUBMIT_STALE_MINUTES = 2L;

    private final PdfConvertTaskMapper taskMapper;
    private final PdfConvertStorageService storageService;
    private final PdfConvertSourceStorageService sourceStorageService;
    private final WpsConvertClient wpsClient;
    private final RedissonClient redissonClient;
    private final PdfConvertProperties properties;

    public PdfConvertServiceImpl(
            PdfConvertTaskMapper taskMapper,
            PdfConvertStorageService storageService,
            PdfConvertSourceStorageService sourceStorageService,
            WpsConvertClient wpsClient,
            RedissonClient redissonClient,
            PdfConvertProperties properties)
    {
        this.taskMapper = taskMapper;
        this.storageService = storageService;
        this.sourceStorageService = sourceStorageService;
        this.wpsClient = wpsClient;
        this.redissonClient = redissonClient;
        this.properties = properties;
    }

    @Override
    public PdfConvertTaskVO submit(MultipartFile file, Integer pageBegin, Integer pageEnd, Boolean textUnify)
    {
        ensureServiceReady();
        validateFile(file);
        validatePageRange(pageBegin, pageEnd);

        Long userId = SecurityUtils.getUserId();
        String username = SecurityUtils.getUsername();
        Date now = new Date();
        String token = UUID.randomUUID().toString().replace("-", "");

        StoredPdfFile stored;
        try
        {
            stored = sourceStorageService.storeSource(file, userId, token);
        }
        catch (Exception e)
        {
            log.warn("保存 PDF 源文件失败: {}", e.getMessage());
            throw new ServiceException("保存 PDF 文件失败，请稍后重试");
        }

        PdfConvertTask task = new PdfConvertTask();
        task.setUserId(userId);
        task.setCreateBy(username);
        task.setOriginalName(limitFilename(file.getOriginalFilename()));
        task.setSourcePath(stored.objectKey());
        task.setSourceToken(token);
        task.setSourceSize(stored.size());
        task.setTargetFormat(TARGET_FORMAT);
        task.setStatus(PdfConvertStatus.CREATED);
        task.setProgress(0);
        task.setPageBegin(pageBegin);
        task.setPageEnd(pageEnd);
        task.setTextUnify(textUnify == null || textUnify);
        task.setExpireTime(Date.from(Instant.now().plus(properties.getTaskExpireMinutes(), ChronoUnit.MINUTES)));
        task.setCreateTime(now);
        task.setUpdateTime(now);

        try
        {
            taskMapper.insertTask(task);
        }
        catch (Exception e)
        {
            sourceStorageService.deleteSource(stored.objectKey());
            log.error("创建 PDF 转换任务失败", e);
            throw new ServiceException("创建转换任务失败，请确认转换任务表已经初始化");
        }

        taskMapper.markSubmitting(task.getId());
        try
        {
            String sourceUrl = sourceStorageService.buildSourceUrl(stored.objectKey(), token);
            String wpsTaskId = wpsClient.submit(
                    sourceUrl, pageBegin, pageEnd, Boolean.TRUE.equals(task.getTextUnify()));
            taskMapper.markSubmitted(task.getId(), wpsTaskId, new Date());
        }
        catch (WpsApiException e)
        {
            markFailed(task, e.getMessage());
            throw new ServiceException(e.getMessage());
        }
        catch (Exception e)
        {
            markFailed(task, e.getMessage());
            throw new ServiceException(e.getMessage());
        }

        return PdfConvertTaskVO.from(taskMapper.selectTaskById(task.getId()));
    }

    @Override
    public List<PdfConvertTaskVO> listTasks(String status)
    {
        PdfConvertTask query = new PdfConvertTask();
        query.setUserId(SecurityUtils.getUserId());
        query.setStatus(StringUtils.trimToNull(status));
        return taskMapper.selectTaskList(query).stream()
                .map(PdfConvertTaskVO::from)
                .collect(Collectors.toList());
    }

    @Override
    public PdfConvertTaskVO getTask(Long id)
    {
        return PdfConvertTaskVO.from(requireAccessibleTask(id));
    }

    @Override
    public PdfConvertDownload getDownload(Long id)
    {
        PdfConvertTask task = requireAccessibleTask(id);
        if (!PdfConvertStatus.SUCCESS.equals(task.getStatus()) || StringUtils.isBlank(task.getResultPath()))
        {
            throw new ServiceException("转换结果尚未生成");
        }
        Path path = storageService.resolve(task.getResultPath());
        if (!Files.isRegularFile(path))
        {
            throw new ServiceException("转换结果文件不存在或已过期");
        }
        String filename = StringUtils.isBlank(task.getResultName())
                ? "document.docx" : task.getResultName();
        return new PdfConvertDownload(path, filename);
    }

    @Override
    public PdfConvertDownload getSourceDownload(String token)
    {
        if (StringUtils.isBlank(token))
        {
            throw new ServiceException("PDF 源文件地址无效");
        }
        PdfConvertTask task = taskMapper.selectTaskBySourceToken(token);
        if (task == null || !PdfConvertStatus.isActive(task.getStatus())
                || task.getExpireTime() == null || task.getExpireTime().before(new Date()))
        {
            throw new ServiceException("PDF 源文件不存在或已过期");
        }
        return sourceStorageService.getSourceDownload(task.getSourcePath(), task.getOriginalName());
    }

    @Override
    public void deleteTask(Long id)
    {
        PdfConvertTask task = requireAccessibleTask(id);
        if (PdfConvertStatus.isActive(task.getStatus()))
        {
            throw new ServiceException("转换任务尚未结束，暂不能删除");
        }
        sourceStorageService.deleteSource(task.getSourcePath());
        storageService.delete(task.getResultPath());
        taskMapper.deleteTaskById(id);
    }

    @Override
    public PdfConvertConfigVO getConfig()
    {
        return new PdfConvertConfigVO(
                properties.isEnabled(),
                properties.isConfigured(),
                properties.getMaxFileSizeBytes(),
                properties.getResultRetentionDays(),
                properties.getPollIntervalMs());
    }

    @Override
    public void pollTask(Long id)
    {
        PdfConvertTask task = taskMapper.selectTaskById(id);
        if (task == null || !PdfConvertStatus.isActive(task.getStatus()))
        {
            return;
        }
        if (StringUtils.isBlank(task.getWpsTaskId()))
        {
            failStaleSubmission(task);
            return;
        }
        if (task.getExpireTime() != null && task.getExpireTime().before(new Date()))
        {
            markTerminal(task, PdfConvertStatus.EXPIRED, "WPS 转换任务已过期，请重新提交");
            return;
        }
        if (task.getSubmittedTime() != null
                && task.getSubmittedTime().before(Date.from(Instant.now().minus(
                        Math.max(1, properties.getMaxPollMinutes()), ChronoUnit.MINUTES))))
        {
            markTerminal(task, PdfConvertStatus.EXPIRED, "WPS 转换超时，请重新提交");
            return;
        }

        RLock lock = redissonClient.getLock("pdf-convert:poll:" + id);
        boolean locked = false;
        try
        {
            locked = lock.tryLock(0, 60, TimeUnit.SECONDS);
            if (!locked)
            {
                return;
            }
            WpsTaskResult result = wpsClient.query(task.getWpsTaskId());
            applyResult(task, result);
        }
        catch (WpsApiException e)
        {
            if (Integer.valueOf(30003).equals(e.getCode()))
            {
                markTerminal(task, PdfConvertStatus.FAILED, e.getMessage());
            }
            else
            {
                log.warn("查询 PDF 转换任务 {} 暂时失败: {}", id, e.getMessage());
            }
        }
        catch (ServiceException e)
        {
            taskMapper.updateProgress(id, task.getStatus(), task.getProgress(), task.getWpsStatus(),
                    truncate(e.getMessage(), 500));
        }
        catch (Exception e)
        {
            log.warn("轮询 PDF 转换任务 {} 失败: {}", id, e.getMessage());
        }
        finally
        {
            if (locked && lock.isHeldByCurrentThread())
            {
                lock.unlock();
            }
        }
    }

    @Override
    public int cleanupExpiredTasks()
    {
        Date before = Date.from(Instant.now().minus(
                Math.max(1, properties.getResultRetentionDays()), ChronoUnit.DAYS));
        List<Long> ids = taskMapper.selectCleanupTaskIds(before, 100);
        int deleted = 0;
        for (Long id : ids)
        {
            PdfConvertTask task = taskMapper.selectTaskById(id);
            if (task == null)
            {
                continue;
            }
            sourceStorageService.deleteSource(task.getSourcePath());
            storageService.delete(task.getResultPath());
            deleted += taskMapper.deleteTaskById(id);
        }
        return deleted;
    }

    private void applyResult(PdfConvertTask task, WpsTaskResult result)
    {
        Integer wpsStatus = result.status();
        Integer progress = result.progress() == null ? task.getProgress() : result.progress();
        if (Integer.valueOf(1).equals(wpsStatus))
        {
            taskMapper.updateProgress(task.getId(), PdfConvertStatus.DOWNLOADING, progress, wpsStatus, null);
            if (StringUtils.isBlank(result.downloadUrl()))
            {
                taskMapper.updateProgress(task.getId(), PdfConvertStatus.DOWNLOADING, progress, wpsStatus,
                        "WPS 已完成转换，但下载地址尚未生成");
                return;
            }
            downloadResult(task, result.downloadUrl(), wpsStatus);
            return;
        }
        if (Integer.valueOf(2).equals(wpsStatus))
        {
            taskMapper.updateProgress(task.getId(), PdfConvertStatus.PROCESSING, progress, wpsStatus, null);
            return;
        }
        if (Integer.valueOf(3).equals(wpsStatus))
        {
            markTerminal(task, PdfConvertStatus.INTERRUPTED, "WPS 转换任务被中断，请重新提交");
            return;
        }
        if (Integer.valueOf(4).equals(wpsStatus))
        {
            String message = StringUtils.isBlank(result.errorMessage())
                    ? "WPS 转换失败，请检查 PDF 内容" : result.errorMessage();
            markTerminal(task, PdfConvertStatus.FAILED, message);
            return;
        }
        taskMapper.updateProgress(task.getId(), PdfConvertStatus.QUEUED, progress, wpsStatus, null);
    }

    private void downloadResult(PdfConvertTask task, String downloadUrl, Integer wpsStatus)
    {
        Path temp = null;
        try
        {
            temp = storageService.createTempFile();
            wpsClient.download(downloadUrl, temp);
            if (!isDocx(temp))
            {
                throw new ServiceException("WPS 返回的文件不是有效的 Word 文档");
            }
            String resultName = com.ruoyi.tool.pdf.storage.LocalPdfConvertStorageService.resultName(task.getOriginalName());
            StoredPdfFile stored = storageService.storeResult(temp, task.getUserId(), task.getOriginalName());
            temp = null;
            taskMapper.markSuccess(task.getId(), PdfConvertStatus.SUCCESS, 100, wpsStatus,
                    stored.objectKey(), resultName, stored.size());
            sourceStorageService.deleteSource(task.getSourcePath());
        }
        catch (ServiceException e)
        {
            taskMapper.updateProgress(task.getId(), PdfConvertStatus.DOWNLOADING,
                    task.getProgress(), wpsStatus, truncate(e.getMessage(), 500));
        }
        catch (Exception e)
        {
            log.warn("转存 PDF 转换结果失败: {}", e.getMessage());
            taskMapper.updateProgress(task.getId(), PdfConvertStatus.DOWNLOADING,
                    task.getProgress(), wpsStatus, "转存 Word 文件失败，系统将自动重试");
        }
        finally
        {
            if (temp != null)
            {
                try { Files.deleteIfExists(temp); } catch (Exception ignored) { }
            }
        }
    }

    private void failStaleSubmission(PdfConvertTask task)
    {
        Date threshold = Date.from(Instant.now().minus(SUBMIT_STALE_MINUTES, ChronoUnit.MINUTES));
        if (task.getCreateTime() != null && task.getCreateTime().before(threshold))
        {
            markTerminal(task, PdfConvertStatus.FAILED, "提交 WPS 转换任务超时，请重新提交");
        }
    }

    private void markFailed(PdfConvertTask task, String message)
    {
        markTerminal(task, PdfConvertStatus.FAILED, message);
    }

    private void markTerminal(PdfConvertTask task, String status, String message)
    {
        taskMapper.markTerminal(task.getId(), status, task.getWpsStatus(), truncate(message, 500));
        sourceStorageService.deleteSource(task.getSourcePath());
    }

    private PdfConvertTask requireAccessibleTask(Long id)
    {
        PdfConvertTask task = taskMapper.selectTaskById(id);
        if (task == null)
        {
            throw new ServiceException("转换任务不存在");
        }
        if (!SecurityUtils.isAdmin() && !task.getUserId().equals(SecurityUtils.getUserId()))
        {
            throw new ServiceException("无权访问该转换任务");
        }
        return task;
    }

    private void ensureServiceReady()
    {
        if (!properties.isEnabled())
        {
            throw new ServiceException("PDF 转 Word 服务已停用");
        }
        if (!properties.isConfigured())
        {
            throw new ServiceException("PDF 转 Word 服务尚未配置 WPS AppID/AppSecret");
        }
    }

    private void validateFile(MultipartFile file)
    {
        if (file == null || file.isEmpty())
        {
            throw new ServiceException("请选择要转换的 PDF 文件");
        }
        if (file.getSize() > properties.getMaxFileSizeBytes())
        {
            long maxMb = properties.getMaxFileSizeBytes() / 1024 / 1024;
            throw new ServiceException("PDF 文件不能超过 " + maxMb + " MB");
        }
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase(Locale.ROOT).endsWith(".pdf"))
        {
            throw new ServiceException("仅支持 PDF 文件");
        }
        try (InputStream input = file.getInputStream())
        {
            byte[] header = input.readNBytes(5);
            if (header.length < 5 || header[0] != '%' || header[1] != 'P'
                    || header[2] != 'D' || header[3] != 'F' || header[4] != '-')
            {
                throw new ServiceException("文件内容不是有效的 PDF");
            }
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new ServiceException("读取 PDF 文件失败");
        }
    }

    private void validatePageRange(Integer pageBegin, Integer pageEnd)
    {
        if (pageBegin == null && pageEnd == null)
        {
            return;
        }
        if (pageBegin == null || pageEnd == null || pageBegin < 1 || pageEnd < pageBegin)
        {
            throw new ServiceException("转换页码范围无效");
        }
    }

    private boolean isDocx(Path file) throws Exception
    {
        try (InputStream input = Files.newInputStream(file))
        {
            byte[] header = input.readNBytes(2);
            return header.length == 2 && header[0] == 'P' && header[1] == 'K';
        }
    }

    private String limitFilename(String filename)
    {
        String value = StringUtils.isBlank(filename) ? "document.pdf" : filename.trim();
        return value.length() > 255 ? value.substring(0, 255) : value;
    }

    private String truncate(String value, int maxLength)
    {
        if (value == null || value.length() <= maxLength)
        {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
