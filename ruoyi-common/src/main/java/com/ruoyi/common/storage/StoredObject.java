package com.ruoyi.common.storage;

/**
 * 已保存的对象存储文件。
 */
public record StoredObject(String objectKey, long size)
{
}
