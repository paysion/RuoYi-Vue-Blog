package com.ruoyi.common.storage;

import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 媒体资源路径工具。
 *
 * <p>数据库和文章正文只保存 {@code /media/&lt;objectKey&gt;}，不保存 COS 临时域名。</p>
 */
public final class MediaResourceUtils
{
    public static final String PUBLIC_PREFIX = "/media/";

    public static final String LEGACY_PREFIX = "/profile/";

    public static final String MIGRATED_KEY_PREFIX = "legacy/";

    /** 上传文件名中标题的最大长度（按 Unicode 码点计） */
    public static final int MAX_FILENAME_TITLE_LENGTH = 40;

    /** 标题为空或清理后为空时的默认文件名前缀 */
    public static final String DEFAULT_FILENAME_TITLE = "未命名";

    private static final Pattern UNSAFE_FILENAME_CHARS = Pattern.compile("[^\\p{L}\\p{N}\\p{M}_-]+");

    private MediaResourceUtils()
    {
    }

    public static String normalizeObjectKey(String objectKey)
    {
        if (objectKey == null)
        {
            throw new IllegalArgumentException("媒体对象路径不能为空");
        }

        String value = objectKey.trim().replace('\\', '/');
        while (value.startsWith("/"))
        {
            value = value.substring(1);
        }
        if (value.isBlank())
        {
            throw new IllegalArgumentException("媒体对象路径不能为空");
        }

        List<String> segments = new ArrayList<>();
        for (String segment : value.split("/"))
        {
            if (segment.isEmpty())
            {
                continue;
            }
            if (".".equals(segment) || "..".equals(segment))
            {
                throw new IllegalArgumentException("媒体对象路径非法");
            }
            for (int i = 0; i < segment.length(); i++)
            {
                if (Character.isISOControl(segment.charAt(i)))
                {
                    throw new IllegalArgumentException("媒体对象路径非法");
                }
            }
            segments.add(segment);
        }
        if (segments.isEmpty())
        {
            throw new IllegalArgumentException("媒体对象路径不能为空");
        }
        return String.join("/", segments);
    }

    /**
     * 将用户填写的标题清理为可安全用于文件名的前缀。
     *
     * <p>保留中文、字母、数字、组合符号、下划线和连字符，其它字符替换为连字符；
     * 超长标题按码点截断到 {@value #MAX_FILENAME_TITLE_LENGTH} 个字符。</p>
     */
    public static String sanitizeFileBaseName(String title)
    {
        String normalized = title == null ? "" : title.trim();
        String safeTitle = UNSAFE_FILENAME_CHARS.matcher(normalized).replaceAll("-");
        safeTitle = safeTitle.replaceAll("^-+|-+$", "");

        int codePointCount = safeTitle.codePointCount(0, safeTitle.length());
        if (codePointCount > MAX_FILENAME_TITLE_LENGTH)
        {
            int endIndex = safeTitle.offsetByCodePoints(0, MAX_FILENAME_TITLE_LENGTH);
            safeTitle = safeTitle.substring(0, endIndex).replaceAll("-+$", "");
        }
        return safeTitle.isBlank() ? DEFAULT_FILENAME_TITLE : safeTitle;
    }

    /**
     * 生成写入数据库/Markdown 的 /media/... 路径。
     *
     * <p>中文等字母保持可读，只对空格、百分号及 URL 保留字符做百分号编码，
     * 这样正文里仍能直接看出图片标题，同时不会破坏链接。</p>
     */
    public static String toPublicPath(String objectKey)
    {
        return PUBLIC_PREFIX + encodeReadablePath(objectKey);
    }

    private static String encodeReadablePath(String objectKey)
    {
        String normalized = normalizeObjectKey(objectKey);
        String[] segments = normalized.split("/");
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < segments.length; i++)
        {
            if (i > 0)
            {
                builder.append('/');
            }
            appendReadableSegment(builder, segments[i]);
        }
        return builder.toString();
    }

    private static void appendReadableSegment(StringBuilder builder, String segment)
    {
        int index = 0;
        while (index < segment.length())
        {
            int codePoint = segment.codePointAt(index);
            if (isReadablePathCodePoint(codePoint))
            {
                builder.appendCodePoint(codePoint);
            }
            else
            {
                byte[] bytes = new String(Character.toChars(codePoint)).getBytes(StandardCharsets.UTF_8);
                for (byte value : bytes)
                {
                    builder.append('%');
                    builder.append(Character.toUpperCase(Character.forDigit((value >> 4) & 0xF, 16)));
                    builder.append(Character.toUpperCase(Character.forDigit(value & 0xF, 16)));
                }
            }
            index += Character.charCount(codePoint);
        }
    }

    private static boolean isReadablePathCodePoint(int codePoint)
    {
        if (Character.isLetterOrDigit(codePoint))
        {
            return true;
        }
        int type = Character.getType(codePoint);
        if (type == Character.NON_SPACING_MARK || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK)
        {
            return true;
        }
        return codePoint == '-' || codePoint == '_' || codePoint == '.' || codePoint == '~';
    }

    public static String buildMigratedKey(String legacyRelativePath)
    {
        String relativePath = normalizeObjectKey(legacyRelativePath);
        return normalizeObjectKey(MIGRATED_KEY_PREFIX + relativePath);
    }

    /**
     * 从数据库保存的路径或完整 URL 中提取 /media/ 下的对象 key。
     *
     * @return 非受管路径返回 null
     */
    public static String extractManagedObjectKey(String value)
    {
        if (value == null || value.isBlank())
        {
            return null;
        }

        String path = extractPath(value.trim());
        if (path == null || !path.startsWith(PUBLIC_PREFIX))
        {
            return null;
        }

        String rawKey = path.substring(PUBLIC_PREFIX.length());
        return normalizeObjectKey(decodePath(rawKey));
    }

    public static String decodePath(String value)
    {
        if (value == null || value.indexOf('%') < 0)
        {
            return value;
        }
        try
        {
            // URLDecoder 会把 + 当成空格，路径中的 + 需要先转义。
            return URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8);
        }
        catch (IllegalArgumentException e)
        {
            return value;
        }
    }

    public static String encodePath(String objectKey)
    {
        String normalized = normalizeObjectKey(objectKey);
        String[] segments = normalized.split("/");
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < segments.length; i++)
        {
            if (i > 0)
            {
                builder.append('/');
            }
            builder.append(URLEncoder.encode(segments[i], StandardCharsets.UTF_8).replace("+", "%20"));
        }
        return builder.toString();
    }

    private static String extractPath(String value)
    {
        String path = value;
        try
        {
            if (value.startsWith("http://") || value.startsWith("https://") || value.startsWith("/"))
            {
                path = URI.create(value).getPath();
            }
        }
        catch (IllegalArgumentException e)
        {
            // 某些历史数据可能包含未编码的空格或中文，退回到手工截断查询参数。
            path = value;
        }

        int queryIndex = path.indexOf('?');
        if (queryIndex >= 0)
        {
            path = path.substring(0, queryIndex);
        }
        int fragmentIndex = path.indexOf('#');
        if (fragmentIndex >= 0)
        {
            path = path.substring(0, fragmentIndex);
        }
        return path;
    }
}
