package com.ruoyi.framework.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.storage.StoredImage;

class LocalImageStorageServiceTest
{
    private static final byte[] PNG_BYTES = new byte[] {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
    };

    @TempDir
    Path tempDir;

    private String originalProfile;

    private StorageProperties properties;

    private LocalImageStorageService storageService;

    @BeforeEach
    void setUp()
    {
        originalProfile = RuoYiConfig.getProfile();
        new RuoYiConfig().setProfile(tempDir.toString());
        properties = new StorageProperties();
        storageService = new LocalImageStorageService(properties);
    }

    @AfterEach
    void tearDown()
    {
        new RuoYiConfig().setProfile(originalProfile);
    }

    @Test
    void storeShouldWriteValidImageAndReturnMediaPath() throws Exception
    {
        MockMultipartFile file = new MockMultipartFile(
                "file", "Photo.PNG", "image/png", PNG_BYTES);

        StoredImage stored = storageService.store(file, "blog/article");

        assertThat(stored.storageType()).isEqualTo("local");
        assertThat(stored.objectKey()).startsWith("blog/article/").endsWith(".png");
        assertThat(stored.publicPath()).isEqualTo("/media/" + stored.objectKey());
        assertThat(Files.exists(tempDir.resolve(stored.objectKey()))).isTrue();
        assertThat(storageService.resolveTargetUrl(stored.objectKey()))
                .isEqualTo("/profile/" + stored.objectKey());
    }

    @Test
    void storeShouldRejectNonImageContentWithImageExtension() throws Exception
    {
        MockMultipartFile file = new MockMultipartFile(
                "file", "fake.png", "image/png", "not an image".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> storageService.store(file, "blog/article"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("图片内容");
    }

    @Test
    void storeShouldRejectOversizedImage() throws Exception
    {
        properties.setMaxImageSize(8);
        MockMultipartFile file = new MockMultipartFile(
                "file", "big.png", "image/png", PNG_BYTES);

        assertThatThrownBy(() -> storageService.store(file, "blog/article"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void storeWithObjectKeyShouldWriteAndDeleteFile() throws Exception
    {
        StoredImage stored = storageService.store(
                "legacy/upload/中文 图.png", new ByteArrayInputStream(PNG_BYTES), PNG_BYTES.length, "image/png");

        assertThat(stored.objectKey()).isEqualTo("legacy/upload/中文 图.png");
        assertThat(stored.publicPath()).isEqualTo("/media/legacy/upload/中文%20图.png");
        assertThat(storageService.resolveTargetUrl(stored.objectKey()))
                .isEqualTo("/profile/legacy/upload/%E4%B8%AD%E6%96%87%20%E5%9B%BE.png");

        Path localFile = tempDir.resolve("legacy/upload/中文 图.png");
        assertThat(Files.exists(localFile)).isTrue();

        storageService.delete(stored.objectKey());
        assertThat(Files.exists(localFile)).isFalse();
    }

    @Test
    void storeShouldRejectTraversalObjectKey() throws Exception
    {
        assertThatThrownBy(() -> storageService.store(
                "../escaping.png", new ByteArrayInputStream(PNG_BYTES), PNG_BYTES.length, "image/png"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void storeWithObjectKeyShouldRejectNonImageBytes()
    {
        byte[] fake = "not an image".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> storageService.store(
                "legacy/upload/fake.png", new ByteArrayInputStream(fake), fake.length, "image/png"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("图片内容");
    }

    @Test
    void storeWithObjectKeyShouldRejectUnsupportedExtension()
    {
        assertThatThrownBy(() -> storageService.store(
                "legacy/upload/vector.svg", new ByteArrayInputStream(PNG_BYTES), PNG_BYTES.length,
                "image/svg+xml"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("仅支持");
    }

    @Test
    void storeWithTitleShouldUseReadableTitleTimestampAndShortSuffix() throws Exception
    {
        MockMultipartFile file = new MockMultipartFile(
                "file", "image.png", "image/png", PNG_BYTES);

        StoredImage stored = storageService.store(file, "blog/article", "盐水/浓度问题");

        assertThat(stored.objectKey()).matches(
                "blog/article/\\d{4}/\\d{2}/\\d{2}/盐水-浓度问题-\\d{8}-\\d{6}-\\d{3}-[0-9a-f]{4}\\.png");
        assertThat(stored.publicPath()).startsWith("/media/blog/article/")
                .contains("盐水-浓度问题-");
        assertThat(Files.exists(tempDir.resolve(stored.objectKey()))).isTrue();
    }

    @Test
    void storeWithBlankTitleShouldFallbackToDefaultName() throws Exception
    {
        MockMultipartFile file = new MockMultipartFile(
                "file", "image.png", "image/png", PNG_BYTES);

        StoredImage stored = storageService.store(file, "blog/article", "  ");

        assertThat(stored.objectKey()).matches(
                "blog/article/\\d{4}/\\d{2}/\\d{2}/未命名-\\d{8}-\\d{6}-\\d{3}-[0-9a-f]{4}\\.png");
    }
}
