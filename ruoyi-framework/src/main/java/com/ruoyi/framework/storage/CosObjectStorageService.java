package com.ruoyi.framework.storage;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.exception.CosClientException;
import com.qcloud.cos.http.HttpMethodName;
import com.qcloud.cos.model.GeneratePresignedUrlRequest;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.model.PutObjectRequest;
import com.ruoyi.common.storage.MediaResourceUtils;
import com.ruoyi.common.storage.ObjectStorageService;
import com.ruoyi.common.storage.StoredObject;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 腾讯云 COS 通用对象存储实现。
 */
@Service
@ConditionalOnProperty(prefix = "ruoyi.storage", name = "type", havingValue = "cos")
public class CosObjectStorageService implements ObjectStorageService
{
    private static final String STORAGE_TYPE = "cos";
    private static final String TEMPORARY_FILE_CACHE_CONTROL = "private, no-store";

    private final StorageProperties properties;
    private final COSClient cosClient;

    public CosObjectStorageService(StorageProperties properties, COSClient cosClient)
    {
        this.properties = properties;
        this.cosClient = cosClient;
    }

    @Override
    public String getStorageType()
    {
        return STORAGE_TYPE;
    }

    @Override
    public StoredObject store(String objectKey, InputStream inputStream, long contentLength, String contentType)
            throws IOException
    {
        String normalizedKey = MediaResourceUtils.normalizeObjectKey(objectKey);
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(contentLength);
        metadata.setContentType(contentType);
        metadata.setCacheControl(TEMPORARY_FILE_CACHE_CONTROL);
        PutObjectRequest request = new PutObjectRequest(
                properties.getCos().getBucket(), normalizedKey, inputStream, metadata);
        try
        {
            cosClient.putObject(request);
        }
        catch (CosClientException e)
        {
            throw new IOException("COS 上传失败: " + e.getMessage(), e);
        }
        return new StoredObject(normalizedKey, contentLength);
    }

    @Override
    public String generateTemporaryUrl(String objectKey, Duration validity) throws IOException
    {
        String normalizedKey = MediaResourceUtils.normalizeObjectKey(objectKey);
        Date expiration = Date.from(Instant.now().plus(validity));
        GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(
                properties.getCos().getBucket(), normalizedKey, HttpMethodName.GET);
        request.setExpiration(expiration);
        try
        {
            URL url = cosClient.generatePresignedUrl(request);
            return url.toString();
        }
        catch (CosClientException e)
        {
            throw new IOException("生成 COS 临时下载地址失败: " + e.getMessage(), e);
        }
    }

    @Override
    public void delete(String objectKey) throws IOException
    {
        String normalizedKey = MediaResourceUtils.normalizeObjectKey(objectKey);
        try
        {
            cosClient.deleteObject(properties.getCos().getBucket(), normalizedKey);
        }
        catch (CosClientException e)
        {
            throw new IOException("COS 删除失败: " + e.getMessage(), e);
        }
    }
}
