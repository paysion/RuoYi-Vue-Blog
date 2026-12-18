package com.ruoyi.framework.storage;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.storage.ImageStorageService;

/**
 * 旧图片迁移入口。
 *
 * <p>默认关闭。需要迁移时显式设置 {@code RUOYI_MEDIA_MIGRATION_ENABLED=true}：
 * 先保持 {@code RUOYI_MEDIA_MIGRATION_APPLY=false} 演练，确认日志中的可迁移数量和缺失文件后再开启
 * {@code RUOYI_MEDIA_MIGRATION_APPLY=true} 真正上传并回写数据库。迁移完成后应关闭该开关。</p>
 */
@Component
@ConditionalOnProperty(prefix = "ruoyi.storage.migration", name = "enabled", havingValue = "true")
public class MediaMigrationRunner implements ApplicationRunner
{
    private static final Logger log = LoggerFactory.getLogger(MediaMigrationRunner.class);

    private final DataSource dataSource;

    private final ImageStorageService imageStorageService;

    private final StorageProperties storageProperties;

    public MediaMigrationRunner(DataSource dataSource, ImageStorageService imageStorageService,
            StorageProperties storageProperties)
    {
        this.dataSource = dataSource;
        this.imageStorageService = imageStorageService;
        this.storageProperties = storageProperties;
    }

    @Override
    public void run(ApplicationArguments args)
    {
        boolean apply = storageProperties.getMigration().isApply();
        String storageType = imageStorageService.getStorageType();
        String profile = RuoYiConfig.getProfile();
        log.info("[媒体迁移] 启动：storageType={}，apply={}，profile={}", storageType, apply, profile);

        if (apply && !"cos".equalsIgnoreCase(storageType))
        {
            log.error("[媒体迁移] 只允许在图片存储为 cos 时执行写库迁移，当前 storageType={}，已跳过。", storageType);
            return;
        }

        if (profile == null || profile.isBlank())
        {
            log.error("[媒体迁移] ruoyi.profile 未配置，无法定位本地图片目录，已跳过。");
            return;
        }

        Path profileRoot = Paths.get(profile).toAbsolutePath().normalize();
        if (!Files.isDirectory(profileRoot))
        {
            log.error("[媒体迁移] 本地图片目录不存在：{}，已跳过。请确认 RUOYI_PROFILE 指向原上传目录。", profileRoot);
            return;
        }

        LegacyMediaMigrator migrator = new LegacyMediaMigrator(
                new JdbcTemplate(dataSource), imageStorageService, profileRoot, apply);
        LegacyMediaMigrator.MigrationStats stats = migrator.migrate();

        if (apply)
        {
            log.info("[媒体迁移] 执行完成（已写库）：扫描引用 {} 处，上传文件 {} 个，更新行 {} 行，影响字段 {} 个；"
                            + "文件缺失 {} 个，校验失败 {} 个，告警 {} 条。",
                    stats.getReferences(), stats.getMigratedFiles(), stats.getUpdatedRows(), stats.getChangedCells(),
                    stats.getMissingFiles(), stats.getInvalidFiles(), migrator.getWarningCount());
        }
        else
        {
            log.info("[媒体迁移] 演练完成（未写库）：扫描引用 {} 处，可迁移引用 {} 处，可迁移文件 {} 个；"
                            + "文件缺失 {} 个，校验失败 {} 个，告警 {} 条。"
                            + "确认无误后将 RUOYI_MEDIA_MIGRATION_APPLY 设为 true 再执行，完成后关闭迁移开关。",
                    stats.getReferences(), stats.getChangedCells(), stats.getMigratableFiles(),
                    stats.getMissingFiles(), stats.getInvalidFiles(), migrator.getWarningCount());
        }
    }
}
