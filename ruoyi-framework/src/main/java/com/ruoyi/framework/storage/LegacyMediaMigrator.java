package com.ruoyi.framework.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcOperations;

import com.ruoyi.common.storage.ImageFileValidator;
import com.ruoyi.common.storage.ImageStorageService;
import com.ruoyi.common.storage.MediaResourceUtils;
import com.ruoyi.common.storage.StoredImage;

/**
 * 将数据库中的旧 {@code /profile/...} 图片引用迁移为 {@code /media/legacy/...}。
 *
 * <p>迁移只做两件事：把本地文件上传到当前图片存储（通常为 COS），并精确替换数据库中的旧路径。
 * 不删除本地文件，找不到文件或图片校验失败时保留原引用并记录告警，重复执行是幂等的。</p>
 */
public class LegacyMediaMigrator
{
    private static final Logger log = LoggerFactory.getLogger(LegacyMediaMigrator.class);

    /** 匹配 /profile/... 以及带协议和主机的完整地址，例如 http://localhost:8086/profile/...。 */
    private static final Pattern PROFILE_REFERENCE = Pattern.compile(
            "(?:(?:https?:)?//[^/\\s\"'<>()]+)?/profile/([^\\s\"'<>()\\\\?#]+)");

    private static final int MAX_WARNINGS = 30;

    private static final List<ColumnRef> COLUMNS = List.of(
            new ColumnRef("blog_article", "content"),
            new ColumnRef("blog_article", "cover"),
            new ColumnRef("sys_user", "avatar"),
            new ColumnRef("blog_comment", "content"),
            new ColumnRef("blog_people_daily", "content"),
            new ColumnRef("blog_people_annotation", "content"),
            new ColumnRef("blog_shenlun_article", "content"),
            new ColumnRef("blog_shenlun_material", "content"),
            new ColumnRef("blog_shenlun_paper", "content_html"),
            new ColumnRef("blog_shenlun_paper", "material_html"),
            new ColumnRef("blog_shenlun_paper", "question_html"),
            new ColumnRef("blog_shenlun_paper", "answer_html"),
            new ColumnRef("blog_xingce_material", "content"),
            new ColumnRef("blog_xingce_question", "stem"),
            new ColumnRef("blog_xingce_question", "options"),
            new ColumnRef("blog_xingce_question", "analysis"),
            new ColumnRef("blog_xingce_material_card", "content"),
            new ColumnRef("blog_xingce_material_card", "content_json"),
            new ColumnRef("blog_xingce_feynman_card", "my_explanation"),
            new ColumnRef("blog_xingce_feynman_card", "stuck_points"),
            new ColumnRef("blog_xingce_feynman_card", "second_explanation"),
            new ColumnRef("blog_xingce_feynman_review", "explanation_html"),
            new ColumnRef("blog_xingce_feynman_review", "stuck_points"));

    private final JdbcOperations jdbcOperations;

    private final ImageStorageService imageStorageService;

    private final Path profileRoot;

    private final boolean apply;

    private final Map<String, UploadedFile> uploadedFiles = new HashMap<>();

    private final MigrationStats stats = new MigrationStats();

    private int warningCount;

    public LegacyMediaMigrator(JdbcOperations jdbcOperations, ImageStorageService imageStorageService,
            Path profileRoot, boolean apply)
    {
        this.jdbcOperations = jdbcOperations;
        this.imageStorageService = imageStorageService;
        this.profileRoot = profileRoot.toAbsolutePath().normalize();
        this.apply = apply;
    }

    public MigrationStats migrate()
    {
        for (ColumnRef column : COLUMNS)
        {
            migrateColumn(column);
        }
        return stats;
    }

    private void migrateColumn(ColumnRef column)
    {
        List<RowValue> rows;
        String selectSql = "SELECT `id`, `" + column.column() + "` AS value FROM `" + column.table()
                + "` WHERE `" + column.column() + "` LIKE '%/profile/%'";
        try
        {
            rows = jdbcOperations.query(selectSql,
                    (rs, rowNum) -> new RowValue(rs.getLong("id"), rs.getString("value")));
        }
        catch (DataAccessException e)
        {
            // 表或列不存在时（例如精简数据库）不阻断其他列迁移。
            warn("扫描 " + column.table() + "." + column.column() + " 失败：" + e.getMessage());
            return;
        }

        for (RowValue row : rows)
        {
            migrateRowValue(column, row);
        }
    }

    private void migrateRowValue(ColumnRef column, RowValue row)
    {
        String original = row.value();
        if (original == null || original.indexOf("/profile/") < 0)
        {
            return;
        }

        Matcher matcher = PROFILE_REFERENCE.matcher(original);
        StringBuffer updated = new StringBuffer();
        boolean changed = false;

        while (matcher.find())
        {
            stats.references++;
            String replacement = migrateReference(matcher.group(1));
            if (replacement == null)
            {
                matcher.appendReplacement(updated, Matcher.quoteReplacement(matcher.group(0)));
                continue;
            }
            matcher.appendReplacement(updated, Matcher.quoteReplacement(replacement));
            changed = true;
        }
        matcher.appendTail(updated);

        if (!changed)
        {
            return;
        }

        stats.changedCells++;
        if (!apply)
        {
            return;
        }

        try
        {
            String updateSql = "UPDATE `" + column.table() + "` SET `" + column.column() + "` = ? WHERE `id` = ?";
            int updatedRows = jdbcOperations.update(updateSql, updated.toString(), row.id());
            if (updatedRows > 0)
            {
                stats.updatedRows++;
            }
        }
        catch (DataAccessException e)
        {
            warn("更新 " + column.table() + "." + column.column() + " id=" + row.id() + " 失败：" + e.getMessage());
        }
    }

    /**
     * 处理单个旧文件引用。
     *
     * @return 新的 /media/... 地址；文件缺失或校验失败时返回 null（保留原引用）
     */
    private String migrateReference(String rawRelativePath)
    {
        String normalizedRelativePath;
        try
        {
            normalizedRelativePath = MediaResourceUtils.normalizeObjectKey(
                    MediaResourceUtils.decodePath(rawRelativePath));
        }
        catch (IllegalArgumentException e)
        {
            warn("非法的历史图片路径 /profile/" + rawRelativePath);
            return null;
        }

        UploadedFile uploaded = uploadedFiles.get(normalizedRelativePath);
        if (uploaded != null)
        {
            return uploaded.publicPath();
        }

        Path localFile = profileRoot.resolve(normalizedRelativePath).normalize();
        if (!localFile.startsWith(profileRoot))
        {
            warn("历史图片路径越界 /profile/" + rawRelativePath);
            return null;
        }
        if (!Files.isRegularFile(localFile))
        {
            stats.missingFiles++;
            warn("本地图片不存在，保留原引用 /profile/" + normalizedRelativePath + "（" + localFile + "）");
            return null;
        }

        String contentType;
        try
        {
            contentType = ImageFileValidator.validatePathAndGetContentType(localFile);
        }
        catch (IllegalArgumentException | IOException e)
        {
            stats.invalidFiles++;
            warn("图片校验失败，保留原引用 /profile/" + normalizedRelativePath + "：" + e.getMessage());
            return null;
        }

        String migratedKey = MediaResourceUtils.buildMigratedKey(normalizedRelativePath);
        String publicPath = MediaResourceUtils.PUBLIC_PREFIX + MediaResourceUtils.encodePath(migratedKey);

        if (!apply)
        {
            uploadedFiles.put(normalizedRelativePath, new UploadedFile(migratedKey, publicPath));
            stats.migratableFiles++;
            return publicPath;
        }

        try (InputStream inputStream = Files.newInputStream(localFile))
        {
            StoredImage storedImage = imageStorageService.store(
                    migratedKey, inputStream, Files.size(localFile), contentType);
            UploadedFile result = new UploadedFile(storedImage.objectKey(), storedImage.publicPath());
            uploadedFiles.put(normalizedRelativePath, result);
            stats.migratedFiles++;
            return result.publicPath();
        }
        catch (IOException e)
        {
            warn("上传图片失败 /profile/" + normalizedRelativePath + "：" + e.getMessage());
            return null;
        }
    }

    private void warn(String message)
    {
        warningCount++;
        if (warningCount <= MAX_WARNINGS)
        {
            log.warn("[媒体迁移] {}", message);
        }
    }

    public int getWarningCount()
    {
        return warningCount;
    }

    private record ColumnRef(String table, String column)
    {
    }

    private record RowValue(long id, String value)
    {
    }

    private record UploadedFile(String objectKey, String publicPath)
    {
    }

    public static class MigrationStats
    {
        private int references;

        private int changedCells;

        private int migratableFiles;

        private int migratedFiles;

        private int missingFiles;

        private int invalidFiles;

        private int updatedRows;

        public int getReferences()
        {
            return references;
        }

        public int getChangedCells()
        {
            return changedCells;
        }

        public int getMigratableFiles()
        {
            return migratableFiles;
        }

        public int getMigratedFiles()
        {
            return migratedFiles;
        }

        public int getMissingFiles()
        {
            return missingFiles;
        }

        public int getInvalidFiles()
        {
            return invalidFiles;
        }

        public int getUpdatedRows()
        {
            return updatedRows;
        }
    }
}
