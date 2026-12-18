package com.ruoyi.tool.pdf.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import com.ruoyi.common.config.RuoYiConfig;

/**
 * 本地 PDF 转换结果与临时文件存储。
 */
@Service
public class LocalPdfConvertStorageService implements PdfConvertStorageService
{
    private static final DateTimeFormatter DATE_PATH = DateTimeFormatter.ofPattern("yyyy/MM/dd");
    private static final Pattern UNSAFE_FILENAME = Pattern.compile("[\\\\/:*?\"<>|\\p{Cntrl}]+");

    @Override
    public StoredPdfFile storeResult(Path tempFile, Long userId, String originalName) throws IOException
    {
        String objectKey = buildKey("result", userId, "docx");
        Path target = resolve(objectKey);
        Files.createDirectories(target.getParent());
        Files.move(tempFile, target, StandardCopyOption.REPLACE_EXISTING);
        return new StoredPdfFile(objectKey, Files.size(target));
    }

    @Override
    public Path createTempFile() throws IOException
    {
        Path tempDir = root().resolve("tmp");
        Files.createDirectories(tempDir);
        return Files.createTempFile(tempDir, "convert-", ".docx");
    }

    @Override
    public Path resolve(String objectKey)
    {
        if (objectKey == null || objectKey.isBlank() || objectKey.contains(".."))
        {
            throw new IllegalArgumentException("转换文件路径非法");
        }
        Path base = root();
        Path target = base.resolve(objectKey.replace('\\', '/')).normalize();
        if (!target.startsWith(base))
        {
            throw new IllegalArgumentException("转换文件路径非法");
        }
        return target;
    }

    @Override
    public void delete(String objectKey)
    {
        if (objectKey == null || objectKey.isBlank())
        {
            return;
        }
        try
        {
            Files.deleteIfExists(resolve(objectKey));
        }
        catch (Exception ignored)
        {
            // 清理失败不阻断状态更新，后续定时清理会再次尝试。
        }
    }

    public static String resultName(String originalName)
    {
        String name = originalName == null ? "document.pdf" : originalName.trim();
        String lowerName = name.toLowerCase(Locale.ROOT);
        int dot = lowerName.endsWith(".pdf") ? name.length() - 4 : -1;
        String base = dot > 0 ? name.substring(0, dot) : (dot == 0 ? "" : name);
        base = UNSAFE_FILENAME.matcher(base).replaceAll("-").trim();
        if (base.isBlank())
        {
            base = "document";
        }
        if (base.length() > 100)
        {
            base = base.substring(0, 100);
        }
        return base + ".docx";
    }

    static String buildKey(String kind, Long userId, String extension)
    {
        long user = userId == null ? 0L : userId;
        return kind + "/" + user + "/" + LocalDate.now().format(DATE_PATH)
                + "/" + UUID.randomUUID().toString().replace("-", "") + "." + extension;
    }

    private Path root()
    {
        Path profile = Paths.get(RuoYiConfig.getProfile()).toAbsolutePath().normalize();
        return profile.resolve("tool/pdf-convert").normalize();
    }
}
