package com.ruoyi.tool.pdf.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.storage.ObjectStorageService;
import com.ruoyi.common.storage.StoredObject;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.storage.StorageProperties;
import com.ruoyi.tool.pdf.config.PdfConvertProperties;
import com.ruoyi.tool.pdf.domain.PdfConvertDownload;

/**
 * PDF 转换源文件存储。
 *
 * <p>COS 存储模式下源文件上传到对象存储并生成短时签名地址；本地模式下保存到本地上传目录，
 * 通过公开令牌接口供 WPS 下载。</p>
 */
@Service
public class PdfConvertSourceStorageService
{
    private static final Logger log = LoggerFactory.getLogger(PdfConvertSourceStorageService.class);
    private static final String CONTENT_TYPE_PDF = "application/pdf";
    private static final String COS_SOURCE_PREFIX = "tool/pdf-convert/source/";
    private static final DateTimeFormatter DATE_PATH = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    private final PdfConvertStorageService localStorage;
    private final ObjectProvider<ObjectStorageService> objectStorageProvider;
    private final StorageProperties storageProperties;
    private final PdfConvertProperties properties;

    @Value("${ruoyi.domain}")
    private String ruoyiDomain;

    public PdfConvertSourceStorageService(
            PdfConvertStorageService localStorage,
            ObjectProvider<ObjectStorageService> objectStorageProvider,
            StorageProperties storageProperties,
            PdfConvertProperties properties)
    {
        this.localStorage = localStorage;
        this.objectStorageProvider = objectStorageProvider;
        this.storageProperties = storageProperties;
        this.properties = properties;
    }

    public StoredPdfFile storeSource(MultipartFile file, Long userId, String sourceToken) throws IOException
    {
        if (usesCosStorage())
        {
            ObjectStorageService objectStorage = requireObjectStorage();
            String objectKey = COS_SOURCE_PREFIX + LocalDate.now().format(DATE_PATH)
                    + "/" + sourceToken + ".pdf";
            try (InputStream input = file.getInputStream())
            {
                StoredObject stored = objectStorage.store(
                        objectKey, input, file.getSize(), CONTENT_TYPE_PDF);
                return new StoredPdfFile(stored.objectKey(), stored.size());
            }
        }

        String objectKey = LocalPdfConvertStorageService.buildKey("source", userId, "pdf");
        Path target = localStorage.resolve(objectKey);
        Files.createDirectories(target.getParent());
        try (InputStream input = file.getInputStream())
        {
            Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
        }
        return new StoredPdfFile(objectKey, Files.size(target));
    }

    public String buildSourceUrl(String objectKey, String sourceToken) throws IOException
    {
        if (isCosSourceKey(objectKey))
        {
            long validityMinutes = Math.max(5, properties.getTaskExpireMinutes());
            return requireObjectStorage().generateTemporaryUrl(
                    objectKey, Duration.ofMinutes(validityMinutes));
        }
        return publicBaseUrl() + "/open/pdf-convert/source/" + sourceToken + ".pdf";
    }

    public PdfConvertDownload getSourceDownload(String objectKey, String originalName)
    {
        if (isCosSourceKey(objectKey))
        {
            throw new ServiceException("当前 PDF 源文件使用 COS 临时地址，不支持通过公开接口下载");
        }
        Path source = localStorage.resolve(objectKey);
        if (!Files.isRegularFile(source))
        {
            throw new ServiceException("PDF 源文件不存在或已过期");
        }
        return new PdfConvertDownload(source, originalName);
    }

    public void deleteSource(String objectKey)
    {
        if (StringUtils.isBlank(objectKey))
        {
            return;
        }
        try
        {
            if (isCosSourceKey(objectKey))
            {
                ObjectStorageService objectStorage = objectStorageProvider.getIfAvailable();
                if (objectStorage == null)
                {
                    log.warn("COS 对象存储服务未启用，跳过删除 PDF 源文件: {}", objectKey);
                    return;
                }
                objectStorage.delete(objectKey);
            }
            else
            {
                localStorage.delete(objectKey);
            }
        }
        catch (Exception e)
        {
            log.warn("删除 PDF 源文件失败 {}: {}", objectKey, e.getMessage());
        }
    }

    static boolean isCosSourceKey(String objectKey)
    {
        return objectKey != null && objectKey.startsWith(COS_SOURCE_PREFIX);
    }

    private boolean usesCosStorage()
    {
        return "cos".equalsIgnoreCase(storageProperties.getType());
    }

    private ObjectStorageService requireObjectStorage()
    {
        ObjectStorageService objectStorage = objectStorageProvider.getIfAvailable();
        if (objectStorage == null)
        {
            throw new IllegalStateException("当前已启用 COS 存储，但对象存储服务不可用");
        }
        return objectStorage;
    }

    private String publicBaseUrl()
    {
        String base = StringUtils.isNotBlank(properties.getPublicBaseUrl())
                ? properties.getPublicBaseUrl() : ruoyiDomain;
        return base == null ? "" : base.replaceAll("/+$", "");
    }
}
