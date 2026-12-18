package com.ruoyi.framework.storage;

import java.io.IOException;
import java.io.InputStream;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.exception.CosClientException;
import com.qcloud.cos.model.CannedAccessControlList;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.model.PutObjectRequest;
import com.ruoyi.common.storage.MediaResourceUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 腾讯云 COS 图片存储实现。
 */
@Service
@ConditionalOnProperty(prefix = "ruoyi.storage", name = "type", havingValue = "cos")
public class CosImageStorageService extends AbstractImageStorageService
{
    private static final String STORAGE_TYPE = "cos";

    private static final String IMMUTABLE_CACHE_CONTROL = "public, max-age=31536000, immutable";

    private final COSClient cosClient;

    public CosImageStorageService(StorageProperties properties, COSClient cosClient)
    {
        super(properties);
        this.cosClient = cosClient;
    }

    @Override
    protected void writeObject(String objectKey, InputStream inputStream, long contentLength, String contentType)
            throws IOException
    {
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(contentLength);
        metadata.setContentType(contentType);
        metadata.setCacheControl(IMMUTABLE_CACHE_CONTROL);

        PutObjectRequest request = new PutObjectRequest(
                properties.getCos().getBucket(), objectKey, inputStream, metadata);
        if (properties.getCos().isPublicRead())
        {
            request.withCannedAcl(CannedAccessControlList.PublicRead);
        }

        try
        {
            cosClient.putObject(request);
        }
        catch (CosClientException e)
        {
            throw new IOException("COS 上传失败: " + e.getMessage(), e);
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

    @Override
    public String getStorageType()
    {
        return STORAGE_TYPE;
    }

    @Override
    public String resolveTargetUrl(String objectKey)
    {
        String baseUrl = properties.getCos().getPublicBaseUrl().trim();
        while (baseUrl.endsWith("/"))
        {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl + "/" + MediaResourceUtils.encodePath(objectKey);
    }
}
