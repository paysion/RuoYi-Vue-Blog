package com.ruoyi.web.controller.common;

import java.net.URI;
import java.time.Duration;
import com.ruoyi.common.storage.ImageStorageService;
import com.ruoyi.common.storage.MediaResourceUtils;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * 博客媒体资源统一入口。
 *
 * <p>该入口只负责临时跳转到当前存储实现，数据库和文章正文始终保存 /media/&lt;objectKey&gt;。</p>
 */
@RestController
public class MediaController
{
    private final ImageStorageService imageStorageService;

    public MediaController(ImageStorageService imageStorageService)
    {
        this.imageStorageService = imageStorageService;
    }

    @GetMapping("/media/{*objectKey}")
    public ResponseEntity<Void> media(@PathVariable("objectKey") String objectKey)
    {
        try
        {
            String normalizedKey = MediaResourceUtils.normalizeObjectKey(MediaResourceUtils.decodePath(objectKey));
            String target = imageStorageService.resolveTargetUrl(normalizedKey);
            URI location = URI.create(target);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(location)
                    .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
                    .build();
        }
        catch (IllegalArgumentException e)
        {
            return ResponseEntity.badRequest().build();
        }
    }
}
