package com.ruoyi.common.storage;

import java.io.IOException;
import java.io.InputStream;
import org.springframework.web.multipart.MultipartFile;

/**
 * 图片存储抽象。
 *
 * <p>业务数据只保存 {@link #getPublicPath(String)} 返回的域名无关路径，具体访问地址由存储实现解析。</p>
 */
public interface ImageStorageService
{
    StoredImage store(MultipartFile file, String keyPrefix) throws IOException;

    /**
     * 按“可读标题 + 时间戳 + 短随机后缀”生成对象 key 并保存图片。
     *
     * <p>用于文章正文图片等需要从文件名辨认内容的场景；标题会清理非法文件名字符。</p>
     */
    StoredImage store(MultipartFile file, String keyPrefix, String title) throws IOException;

    StoredImage store(String objectKey, InputStream inputStream, long contentLength, String contentType)
            throws IOException;

    void delete(String objectKey) throws IOException;

    String getStorageType();

    default String getPublicPath(String objectKey)
    {
        return MediaResourceUtils.toPublicPath(objectKey);
    }

    /**
     * 解析当前存储方式下的实际访问地址，供媒体跳转入口使用。
     */
    String resolveTargetUrl(String objectKey);
}
