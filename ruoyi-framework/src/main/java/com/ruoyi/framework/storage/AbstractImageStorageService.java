package com.ruoyi.framework.storage;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import com.ruoyi.common.storage.ImageFileValidator;
import com.ruoyi.common.storage.ImageStorageService;
import com.ruoyi.common.storage.MediaResourceUtils;
import com.ruoyi.common.storage.StoredImage;
import com.ruoyi.common.utils.uuid.IdUtils;
import org.springframework.web.multipart.MultipartFile;

/**
 * 图片存储公共逻辑。
 */
public abstract class AbstractImageStorageService implements ImageStorageService
{
    private static final DateTimeFormatter DATE_PATH = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    private static final DateTimeFormatter FILE_TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private static final int SIGNATURE_HEADER_LENGTH = 12;

    protected final StorageProperties properties;

    protected AbstractImageStorageService(StorageProperties properties)
    {
        this.properties = properties;
    }

    @Override
    public StoredImage store(MultipartFile file, String keyPrefix) throws IOException
    {
        String extension = ImageFileValidator.validateAndGetExtension(file, properties.getMaxImageSize());
        String prefix = MediaResourceUtils.normalizeObjectKey(keyPrefix);
        LocalDateTime now = LocalDateTime.now();
        String objectKey = prefix + "/" + now.format(DATE_PATH) + "/"
                + now.format(FILE_TIMESTAMP) + "-"
                + IdUtils.fastSimpleUUID().substring(0, 12) + "." + extension;
        try (InputStream inputStream = file.getInputStream())
        {
            return putInternal(objectKey, inputStream, file.getSize());
        }
    }

    @Override
    public StoredImage store(MultipartFile file, String keyPrefix, String title) throws IOException
    {
        String extension = ImageFileValidator.validateAndGetExtension(file, properties.getMaxImageSize());
        String prefix = MediaResourceUtils.normalizeObjectKey(keyPrefix);
        String baseName = MediaResourceUtils.sanitizeFileBaseName(title);
        LocalDateTime now = LocalDateTime.now();
        String objectKey = prefix + "/" + now.format(DATE_PATH) + "/"
                + baseName + "-"
                + now.format(FILE_TIMESTAMP) + "-"
                + IdUtils.fastSimpleUUID().substring(0, 4) + "." + extension;
        try (InputStream inputStream = file.getInputStream())
        {
            return putInternal(objectKey, inputStream, file.getSize());
        }
    }

    /**
     * 按指定对象 key 保存图片流。
     *
     * <p>调用方传入的 contentType 不可信，统一根据已校验的扩展名推导，避免写入非图片类型元数据。</p>
     */
    @Override
    public StoredImage store(String objectKey, InputStream inputStream, long contentLength, String contentType)
            throws IOException
    {
        String normalizedKey = MediaResourceUtils.normalizeObjectKey(objectKey);
        String extension = ImageFileValidator.getExtension(normalizedKey);
        if (!ImageFileValidator.isSupportedExtension(extension))
        {
            throw new IllegalArgumentException("仅支持 JPG、PNG、GIF、BMP、WEBP 图片");
        }
        if (inputStream == null)
        {
            throw new IllegalArgumentException("图片内容不能为空");
        }

        BufferedInputStream bufferedStream = inputStream instanceof BufferedInputStream existing
                ? existing
                : new BufferedInputStream(inputStream);
        bufferedStream.mark(SIGNATURE_HEADER_LENGTH);
        byte[] header = bufferedStream.readNBytes(SIGNATURE_HEADER_LENGTH);
        bufferedStream.reset();
        ImageFileValidator.validateSignature(header, extension);
        return putInternal(normalizedKey, bufferedStream, contentLength);
    }

    protected StoredImage putInternal(String objectKey, InputStream inputStream, long contentLength)
            throws IOException
    {
        String normalizedKey = MediaResourceUtils.normalizeObjectKey(objectKey);
        if (inputStream == null)
        {
            throw new IllegalArgumentException("图片内容不能为空");
        }
        if (contentLength <= 0)
        {
            throw new IllegalArgumentException("图片内容不能为空");
        }
        String extension = ImageFileValidator.getExtension(normalizedKey);
        String contentType = ImageFileValidator.getContentType(extension);
        if (contentType == null)
        {
            throw new IllegalArgumentException("不支持的图片格式");
        }
        writeObject(normalizedKey, inputStream, contentLength, contentType);
        return new StoredImage(getStorageType(), normalizedKey, getPublicPath(normalizedKey));
    }

    protected abstract void writeObject(String objectKey, InputStream inputStream, long contentLength,
            String contentType) throws IOException;
}
