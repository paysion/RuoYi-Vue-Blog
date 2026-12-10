package com.ruoyi.blog_article.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import com.ruoyi.common.config.RuoYiConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalArticleImageStorageServiceTest
{
    private static final byte[] ONE_PIXEL_PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=");

    @TempDir
    Path tempDir;

    @Test
    void blankTitleFallsBackToDefault()
    {
        assertEquals("未命名", LocalArticleImageStorageService.sanitizeTitle(null));
        assertEquals("未命名", LocalArticleImageStorageService.sanitizeTitle("   "));
        assertEquals("未命名", LocalArticleImageStorageService.sanitizeTitle("///"));
    }

    @Test
    void keepsChineseAndRemovesUnsafeFilenameCharacters()
    {
        assertEquals("盐水-浓度-问题",
                LocalArticleImageStorageService.sanitizeTitle(" 盐水/浓度:问题?* "));
    }

    @Test
    void truncatesLongTitleByCodePoint()
    {
        String title = "盐".repeat(50);

        assertEquals(40, LocalArticleImageStorageService.sanitizeTitle(title).length());
    }

    @Test
    void storesImageWithReadableTitleTimestampAndRandomSuffix() throws IOException
    {
        RuoYiConfig config = new RuoYiConfig();
        config.setProfile(tempDir.toString());
        LocalArticleImageStorageService storageService = new LocalArticleImageStorageService();
        ReflectionTestUtils.setField(storageService, "localRoot", "blog_article");
        MockMultipartFile file = new MockMultipartFile(
                "file", "image.png", "image/png", ONE_PIXEL_PNG);

        StoredArticleImage storedImage = storageService.store(file, "盐水/浓度问题");

        assertTrue(storedImage.objectKey().matches(
                "blog_article/\\d{4}/\\d{2}/\\d{2}/盐水-浓度问题-\\d{8}-\\d{6}-\\d{3}-[0-9a-f]{4}\\.png"));
        assertTrue(Files.exists(tempDir.resolve(storedImage.objectKey())));
        assertTrue(storedImage.url().startsWith("/profile/blog_article/"));
    }
}
