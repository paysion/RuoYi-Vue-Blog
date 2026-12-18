package com.ruoyi.common.storage;

/**
 * 图片存储结果。
 *
 * <p>objectKey 是对象存储中的稳定路径，publicPath 是对外暴露的域名无关路径。</p>
 */
public record StoredImage(String storageType, String objectKey, String publicPath)
{
}
