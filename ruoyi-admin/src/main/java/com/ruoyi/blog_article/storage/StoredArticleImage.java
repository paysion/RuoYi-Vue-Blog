package com.ruoyi.blog_article.storage;

/**
 * 文章图片存储结果。objectKey 不包含域名，可在后续迁移到 OSS 时继续复用。
 */
public record StoredArticleImage(String storageType, String objectKey, String url)
{
}
