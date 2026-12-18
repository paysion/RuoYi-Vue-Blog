package com.ruoyi.common.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import org.apache.commons.io.FilenameUtils;
import org.springframework.web.multipart.MultipartFile;

/**
 * 图片文件校验工具。
 */
public final class ImageFileValidator
{
    public static final long DEFAULT_MAX_SIZE = 8L * 1024 * 1024;

    private static final Set<String> SUPPORTED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "bmp", "webp");

    private ImageFileValidator()
    {
    }

    public static String validateAndGetExtension(MultipartFile file, long maxSize) throws IOException
    {
        if (file == null || file.isEmpty())
        {
            throw new IllegalArgumentException("图片不能为空");
        }
        if (maxSize > 0 && file.getSize() > maxSize)
        {
            throw new IllegalArgumentException("图片不能超过 " + (maxSize / 1024 / 1024) + " MB");
        }

        String contentType = file.getContentType();
        if (contentType != null && !contentType.isBlank()
                && !contentType.toLowerCase(Locale.ROOT).startsWith("image/")
                && !"application/octet-stream".equalsIgnoreCase(contentType))
        {
            throw new IllegalArgumentException("仅支持图片文件");
        }

        String extension = getExtension(file.getOriginalFilename());
        if (!SUPPORTED_EXTENSIONS.contains(extension))
        {
            throw new IllegalArgumentException("仅支持 JPG、PNG、GIF、BMP、WEBP 图片");
        }

        try (InputStream inputStream = file.getInputStream())
        {
            if (!hasValidSignature(inputStream.readNBytes(12), extension))
            {
                throw new IllegalArgumentException("图片内容与文件类型不匹配");
            }
        }
        return extension;
    }

    public static String validatePathAndGetContentType(Path file) throws IOException
    {
        if (file == null || !Files.isRegularFile(file))
        {
            throw new IllegalArgumentException("图片文件不存在");
        }
        String extension = getExtension(file.getFileName().toString());
        if (!SUPPORTED_EXTENSIONS.contains(extension))
        {
            throw new IllegalArgumentException("不支持的图片格式");
        }
        try (InputStream inputStream = Files.newInputStream(file))
        {
            if (!hasValidSignature(inputStream.readNBytes(12), extension))
            {
                throw new IllegalArgumentException("图片内容与文件类型不匹配");
            }
        }
        return getContentType(extension);
    }

    public static boolean isSupportedImageFilename(String filename)
    {
        return SUPPORTED_EXTENSIONS.contains(getExtension(filename));
    }

    public static boolean isSupportedExtension(String extension)
    {
        return extension != null && SUPPORTED_EXTENSIONS.contains(extension.toLowerCase(Locale.ROOT));
    }

    /**
     * 校验图片字节头与扩展名是否一致，不通过时抛出 {@link IllegalArgumentException}。
     */
    public static void validateSignature(byte[] header, String extension)
    {
        if (header == null || !hasValidSignature(header, extension))
        {
            throw new IllegalArgumentException("图片内容与文件类型不匹配");
        }
    }

    public static String getExtension(String filename)
    {
        if (filename == null)
        {
            return "";
        }
        return FilenameUtils.getExtension(filename).toLowerCase(Locale.ROOT);
    }

    public static String getContentType(String extension)
    {
        return switch (extension == null ? "" : extension.toLowerCase(Locale.ROOT))
        {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "gif" -> "image/gif";
            case "bmp" -> "image/bmp";
            case "webp" -> "image/webp";
            default -> null;
        };
    }

    private static boolean hasValidSignature(byte[] header, String extension)
    {
        if (header == null || extension == null)
        {
            return false;
        }
        return switch (extension.toLowerCase(Locale.ROOT))
        {
            case "jpg", "jpeg" -> startsWith(header, 0xFF, 0xD8, 0xFF);
            case "png" -> startsWith(header, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A);
            case "gif" -> startsWithAscii(header, "GIF87a") || startsWithAscii(header, "GIF89a");
            case "bmp" -> startsWithAscii(header, "BM");
            case "webp" -> startsWithAscii(header, "RIFF") && startsWithAsciiAt(header, 8, "WEBP");
            default -> false;
        };
    }

    private static boolean startsWith(byte[] source, int... expected)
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

    private static boolean startsWithAscii(byte[] source, String expected)
    {
        return startsWithAsciiAt(source, 0, expected);
    }

    private static boolean startsWithAsciiAt(byte[] source, int offset, String expected)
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
