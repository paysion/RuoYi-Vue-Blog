package com.ruoyi.common.storage;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;

/**
 * 通用对象存储抽象。
 *
 * <p>用于临时上传并由第三方按 URL 下载的文件，例如 WPS 转换的源 PDF。</p>
 */
public interface ObjectStorageService
{
    String getStorageType();

    StoredObject store(String objectKey, InputStream inputStream, long contentLength, String contentType)
            throws IOException;

    String generateTemporaryUrl(String objectKey, Duration validity) throws IOException;

    void delete(String objectKey) throws IOException;
}
