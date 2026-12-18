package com.ruoyi.framework.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.storage.MediaResourceUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 本地图片存储实现，作为开发环境和 COS 异常时的回退方案。
 */
@Service
@ConditionalOnProperty(prefix = "ruoyi.storage", name = "type", havingValue = "local", matchIfMissing = true)
public class LocalImageStorageService extends AbstractImageStorageService
{
    private static final String STORAGE_TYPE = "local";

    public LocalImageStorageService(StorageProperties properties)
    {
        super(properties);
    }

    @Override
    protected void writeObject(String objectKey, InputStream inputStream, long contentLength, String contentType)
            throws IOException
    {
        Path profileRoot = getProfileRoot();
        Path target = resolvePath(profileRoot, objectKey);
        Path tempFile = null;
        try
        {
            Files.createDirectories(target.getParent());
            tempFile = Files.createTempFile(target.getParent(), ".upload-", ".tmp");
            Files.copy(inputStream, tempFile, StandardCopyOption.REPLACE_EXISTING);
            try
            {
                Files.move(tempFile, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            }
            catch (AtomicMoveNotSupportedException e)
            {
                Files.move(tempFile, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        finally
        {
            if (tempFile != null)
            {
                Files.deleteIfExists(tempFile);
            }
        }
    }

    @Override
    public void delete(String objectKey) throws IOException
    {
        Path target = resolvePath(getProfileRoot(), MediaResourceUtils.normalizeObjectKey(objectKey));
        Files.deleteIfExists(target);
    }

    @Override
    public String getStorageType()
    {
        return STORAGE_TYPE;
    }

    @Override
    public String resolveTargetUrl(String objectKey)
    {
        String normalizedKey = MediaResourceUtils.normalizeObjectKey(objectKey);
        return Constants.RESOURCE_PREFIX + "/" + MediaResourceUtils.encodePath(normalizedKey);
    }

    private Path getProfileRoot()
    {
        String profile = RuoYiConfig.getProfile();
        if (profile == null || profile.isBlank())
        {
            throw new IllegalStateException("ruoyi.profile 未配置");
        }
        return Paths.get(profile).toAbsolutePath().normalize();
    }

    private Path resolvePath(Path profileRoot, String objectKey)
    {
        Path target = profileRoot.resolve(objectKey).normalize();
        if (!target.startsWith(profileRoot))
        {
            throw new IllegalArgumentException("图片对象路径非法");
        }
        return target;
    }
}
