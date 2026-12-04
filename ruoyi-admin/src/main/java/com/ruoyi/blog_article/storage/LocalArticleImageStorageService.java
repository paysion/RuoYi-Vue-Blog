package com.ruoyi.blog_article.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 本地文章图片存储实现。
 */
@Service
@ConditionalOnProperty(prefix = "ruoyi.article-image", name = "storage-type", havingValue = "local", matchIfMissing = true)
public class LocalArticleImageStorageService implements ArticleImageStorageService
{
    private static final String STORAGE_TYPE = "local";
    private static final long MAX_IMAGE_SIZE = 8 * 1024 * 1024L;

    @Value("${ruoyi.article-image.local-root:blog_article}")
    private String localRoot;

    @Override
    public StoredArticleImage store(MultipartFile file) throws IOException
    {
        if (file == null || file.isEmpty())
        {
            throw new IllegalArgumentException("图片不能为空");
        }
        if (file.getSize() > MAX_IMAGE_SIZE)
        {
            throw new IllegalArgumentException("图片不能超过 8 MB");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/"))
        {
            throw new IllegalArgumentException("仅支持图片文件");
        }
        if (!hasValidImageSignature(file))
        {
            throw new IllegalArgumentException("图片内容与文件类型不匹配");
        }

        String relativeUrl;
        try
        {
            relativeUrl = FileUploadUtils.upload(
                    getStorageRoot().toString(), file, MimeTypeUtils.IMAGE_EXTENSION, true).replace('\\', '/');
        }
        catch (Exception e)
        {
            throw new IOException("图片保存失败: " + e.getMessage(), e);
        }
        String resourcePrefix = Constants.RESOURCE_PREFIX + "/";
        if (!relativeUrl.startsWith(resourcePrefix))
        {
            throw new IOException("图片存储路径异常");
        }

        String objectKey = relativeUrl.substring(resourcePrefix.length());
        return new StoredArticleImage(STORAGE_TYPE, objectKey, relativeUrl);
    }

    @Override
    public void delete(String objectKey) throws IOException
    {
        Path target = resolveObjectPath(objectKey);
        Files.deleteIfExists(target);
    }

    @Override
    public String getPublicUrl(String objectKey)
    {
        String normalizedKey = normalizeObjectKey(objectKey);
        return Constants.RESOURCE_PREFIX + "/" + normalizedKey;
    }

    private Path getStorageRoot()
    {
        Path profileRoot = Paths.get(RuoYiConfig.getProfile()).toAbsolutePath().normalize();
        String rootName = localRoot == null || localRoot.isBlank() ? "blog_article" : localRoot;
        Path storageRoot = profileRoot.resolve(rootName).normalize();
        if (!storageRoot.startsWith(profileRoot))
        {
            throw new IllegalStateException("文章图片存储目录配置非法");
        }
        return storageRoot;
    }

    private Path resolveObjectPath(String objectKey)
    {
        String normalizedKey = normalizeObjectKey(objectKey);
        Path profileRoot = Paths.get(RuoYiConfig.getProfile()).toAbsolutePath().normalize();
        Path target = profileRoot.resolve(normalizedKey).normalize();
        if (!target.startsWith(getStorageRoot()))
        {
            throw new IllegalArgumentException("图片对象路径非法");
        }
        return target;
    }

    private String normalizeObjectKey(String objectKey)
    {
        if (objectKey == null || objectKey.isBlank())
        {
            throw new IllegalArgumentException("图片对象路径不能为空");
        }
        String normalizedKey = objectKey.replace('\\', '/');
        while (normalizedKey.startsWith("/"))
        {
            normalizedKey = normalizedKey.substring(1);
        }
        if (normalizedKey.isBlank() || normalizedKey.contains(".."))
        {
            throw new IllegalArgumentException("图片对象路径非法");
        }
        return normalizedKey;
    }

    private boolean hasValidImageSignature(MultipartFile file) throws IOException
    {
        byte[] header = file.getInputStream().readNBytes(12);
        String extension = FileUploadUtils.getExtension(file).toLowerCase(Locale.ROOT);
        return switch (extension)
        {
            case "jpg", "jpeg" -> startsWith(header, 0xFF, 0xD8, 0xFF);
            case "png" -> startsWith(header, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A);
            case "gif" -> startsWithAscii(header, "GIF87a") || startsWithAscii(header, "GIF89a");
            case "bmp" -> startsWithAscii(header, "BM");
            case "webp" -> startsWithAscii(header, "RIFF") && startsWithAsciiAt(header, 8, "WEBP");
            default -> false;
        };
    }

    private boolean startsWith(byte[] source, int... expected)
    {
        if (source.length < expected.length)
        {
            return false;
        }
        for (int i = 0; i < expected.length; i++)
        {
            if ((source[i] & 0xFF) != expected[i])
            {
                return false;
            }
        }
        return true;
    }

    private boolean startsWithAscii(byte[] source, String expected)
    {
        return startsWithAsciiAt(source, 0, expected);
    }

    private boolean startsWithAsciiAt(byte[] source, int offset, String expected)
    {
        if (source.length < offset + expected.length())
        {
            return false;
        }
        for (int i = 0; i < expected.length(); i++)
        {
            if ((source[offset + i] & 0xFF) != expected.charAt(i))
            {
                return false;
            }
        }
        return true;
    }
}
