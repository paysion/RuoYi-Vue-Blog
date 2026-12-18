package com.ruoyi.blog.article.storage;

import java.io.IOException;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文章图片存储抽象。当前使用本地实现，后续可增加 OSS 实现。
 */
public interface ArticleImageStorageService
{
    StoredArticleImage store(MultipartFile file, String title) throws IOException;

    void delete(String objectKey) throws IOException;

    String getPublicUrl(String objectKey);
}
