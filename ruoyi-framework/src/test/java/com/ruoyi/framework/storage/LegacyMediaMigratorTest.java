package com.ruoyi.framework.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentMatchers;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;

import com.ruoyi.common.storage.ImageStorageService;
import com.ruoyi.common.storage.StoredImage;

class LegacyMediaMigratorTest
{
    private static final byte[] PNG_BYTES = new byte[] {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
    };

    @TempDir
    Path tempDir;

    private final Map<String, TestRow> rows = new HashMap<>();

    private JdbcOperations jdbcOperations;

    private ImageStorageService imageStorageService;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() throws Exception
    {
        jdbcOperations = mock(JdbcOperations.class);
        imageStorageService = mock(ImageStorageService.class);
        when(imageStorageService.getStorageType()).thenReturn("cos");

        when(jdbcOperations.query(anyString(), ArgumentMatchers.<RowMapper<Object>>any()))
                .thenAnswer(invocation -> {
                    String sql = invocation.getArgument(0);
                    RowMapper<Object> mapper = invocation.getArgument(1);
                    for (Map.Entry<String, TestRow> entry : rows.entrySet())
                    {
                        String[] parts = entry.getKey().split("\\.");
                        if (sql.contains("FROM `" + parts[0] + "`")
                                && sql.contains("`" + parts[1] + "` AS value"))
                        {
                            ResultSet rs = mock(ResultSet.class);
                            when(rs.getLong("id")).thenReturn(entry.getValue().id());
                            when(rs.getString("value")).thenReturn(entry.getValue().value());
                            return List.of(mapper.mapRow(rs, 0));
                        }
                    }
                    return List.of();
                });
        when(jdbcOperations.update(anyString(), any(Object[].class))).thenReturn(1);
    }

    @Test
    void applyShouldUploadAndRewriteReference() throws Exception
    {
        writePng("blog_xingce/1/a.png");
        rows.put("blog_article.content",
                new TestRow(1L, "<p><img src=\"/profile/blog_xingce/1/a.png\"></p>"));
        when(imageStorageService.store(eq("legacy/blog_xingce/1/a.png"),
                any(InputStream.class), eq((long) PNG_BYTES.length), eq("image/png")))
                .thenReturn(new StoredImage("cos", "legacy/blog_xingce/1/a.png",
                        "/media/legacy/blog_xingce/1/a.png"));

        LegacyMediaMigrator.MigrationStats stats = new LegacyMediaMigrator(
                jdbcOperations, imageStorageService, tempDir, true).migrate();

        assertThat(stats.getReferences()).isEqualTo(1);
        assertThat(stats.getChangedCells()).isEqualTo(1);
        assertThat(stats.getMigratedFiles()).isEqualTo(1);
        assertThat(stats.getUpdatedRows()).isEqualTo(1);
        verify(imageStorageService).store(eq("legacy/blog_xingce/1/a.png"),
                any(InputStream.class), eq((long) PNG_BYTES.length), eq("image/png"));
        verify(jdbcOperations).update(
                eq("UPDATE `blog_article` SET `content` = ? WHERE `id` = ?"),
                eq("<p><img src=\"/media/legacy/blog_xingce/1/a.png\"></p>"),
                eq(1L));
    }

    @Test
    void dryRunShouldNotUploadOrUpdateDatabase() throws Exception
    {
        writePng("blog_xingce/1/a.png");
        rows.put("blog_article.content",
                new TestRow(1L, "<p><img src=\"/profile/blog_xingce/1/a.png\"></p>"));

        LegacyMediaMigrator.MigrationStats stats = new LegacyMediaMigrator(
                jdbcOperations, imageStorageService, tempDir, false).migrate();

        assertThat(stats.getChangedCells()).isEqualTo(1);
        assertThat(stats.getMigratableFiles()).isEqualTo(1);
        assertThat(stats.getMigratedFiles()).isZero();
        assertThat(stats.getUpdatedRows()).isZero();
        verify(imageStorageService, never()).store(anyString(), any(InputStream.class), anyLong(), anyString());
        verify(jdbcOperations, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void missingLocalFileShouldKeepOriginalReference() throws Exception
    {
        rows.put("blog_article.content",
                new TestRow(1L, "<p><img src=\"/profile/blog_xingce/1/missing.png\"></p>"));

        LegacyMediaMigrator.MigrationStats stats = new LegacyMediaMigrator(
                jdbcOperations, imageStorageService, tempDir, true).migrate();

        assertThat(stats.getMissingFiles()).isEqualTo(1);
        assertThat(stats.getChangedCells()).isZero();
        verify(imageStorageService, never()).store(anyString(), any(InputStream.class), anyLong(), anyString());
        verify(jdbcOperations, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void duplicateReferenceShouldBeUploadedOnlyOnce() throws Exception
    {
        writePng("blog_xingce/1/a.png");
        rows.put("blog_article.content", new TestRow(1L,
                "<img src=\"/profile/blog_xingce/1/a.png\"><img src=\"/profile/blog_xingce/1/a.png\">"));
        when(imageStorageService.store(eq("legacy/blog_xingce/1/a.png"),
                any(InputStream.class), eq((long) PNG_BYTES.length), eq("image/png")))
                .thenReturn(new StoredImage("cos", "legacy/blog_xingce/1/a.png",
                        "/media/legacy/blog_xingce/1/a.png"));

        LegacyMediaMigrator.MigrationStats stats = new LegacyMediaMigrator(
                jdbcOperations, imageStorageService, tempDir, true).migrate();

        assertThat(stats.getReferences()).isEqualTo(2);
        assertThat(stats.getMigratedFiles()).isEqualTo(1);
        verify(imageStorageService, times(1)).store(eq("legacy/blog_xingce/1/a.png"),
                any(InputStream.class), eq((long) PNG_BYTES.length), eq("image/png"));
        verify(jdbcOperations).update(
                eq("UPDATE `blog_article` SET `content` = ? WHERE `id` = ?"),
                eq("<img src=\"/media/legacy/blog_xingce/1/a.png\"><img src=\"/media/legacy/blog_xingce/1/a.png\">"),
                eq(1L));
    }

    @Test
    void fullUrlAndEncodedChinesePathShouldBeRewritten() throws Exception
    {
        Path file = tempDir.resolve("blog_xingce/1/图.png");
        Files.createDirectories(file.getParent());
        Files.write(file, PNG_BYTES);
        rows.put("blog_article.content", new TestRow(1L,
                "![图](http://localhost:8086/profile/blog_xingce/1/%E5%9B%BE.png)"));
        when(imageStorageService.store(eq("legacy/blog_xingce/1/图.png"),
                any(InputStream.class), eq((long) PNG_BYTES.length), eq("image/png")))
                .thenReturn(new StoredImage("cos", "legacy/blog_xingce/1/图.png",
                        "/media/legacy/blog_xingce/1/%E5%9B%BE.png"));

        LegacyMediaMigrator.MigrationStats stats = new LegacyMediaMigrator(
                jdbcOperations, imageStorageService, tempDir, true).migrate();

        assertThat(stats.getUpdatedRows()).isEqualTo(1);
        verify(jdbcOperations).update(
                eq("UPDATE `blog_article` SET `content` = ? WHERE `id` = ?"),
                eq("![图](/media/legacy/blog_xingce/1/%E5%9B%BE.png)"),
                eq(1L));
    }

    @Test
    void migrationRunnerShouldRefuseApplyWhenStorageIsLocal() throws Exception
    {
        StorageProperties properties = new StorageProperties();
        properties.getMigration().setApply(true);
        when(imageStorageService.getStorageType()).thenReturn("local");
        MediaMigrationRunner runner = new MediaMigrationRunner(
                mock(javax.sql.DataSource.class), imageStorageService, properties);

        runner.run(null);

        verify(imageStorageService, never()).store(anyString(), any(InputStream.class), anyLong(), anyString());
    }

    private void writePng(String relativePath) throws Exception
    {
        Path file = tempDir.resolve(relativePath);
        Files.createDirectories(file.getParent());
        Files.write(file, PNG_BYTES);
    }

    private record TestRow(long id, String value)
    {
    }
}
