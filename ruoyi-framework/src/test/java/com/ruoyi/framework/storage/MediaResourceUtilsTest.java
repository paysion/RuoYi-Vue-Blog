package com.ruoyi.framework.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.ruoyi.common.storage.MediaResourceUtils;

class MediaResourceUtilsTest
{
    @Test
    void toPublicPathShouldKeepAsciiPath()
    {
        assertThat(MediaResourceUtils.toPublicPath("blog/article/2026/12/18/a.png"))
                .isEqualTo("/media/blog/article/2026/12/18/a.png");
    }

    @Test
    void toPublicPathShouldEncodeChineseAndSpaces()
    {
        assertThat(MediaResourceUtils.toPublicPath("blog/中文 图片.png"))
                .isEqualTo("/media/blog/%E4%B8%AD%E6%96%87%20%E5%9B%BE%E7%89%87.png");
    }

    @Test
    void extractManagedObjectKeyShouldSupportPublicPathAndAbsoluteUrl()
    {
        assertThat(MediaResourceUtils.extractManagedObjectKey("/media/blog/a.png"))
                .isEqualTo("blog/a.png");
        assertThat(MediaResourceUtils.extractManagedObjectKey(
                "https://pasion-blog-1304846545.cos.ap-shanghai.myqcloud.com/media/blog/a.png?imageMogr2/thumbnail/100x"))
                .isEqualTo("blog/a.png");
        assertThat(MediaResourceUtils.extractManagedObjectKey("/profile/upload/a.png")).isNull();
    }

    @Test
    void normalizeObjectKeyShouldRejectTraversal()
    {
        assertThatThrownBy(() -> MediaResourceUtils.normalizeObjectKey("blog/../secret.png"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> MediaResourceUtils.normalizeObjectKey("   "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void buildMigratedKeyShouldUseLegacyPrefix()
    {
        assertThat(MediaResourceUtils.buildMigratedKey("upload/2026/07/22/a.jpg"))
                .isEqualTo("legacy/upload/2026/07/22/a.jpg");
    }

    @Test
    void decodePathShouldPreservePlusSign()
    {
        assertThat(MediaResourceUtils.decodePath("a+b%20c.png")).isEqualTo("a+b c.png");
    }
}
