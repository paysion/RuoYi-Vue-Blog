package com.ruoyi.framework.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class StoragePropertiesTest
{
    @Test
    void defaultsShouldPointToExpectedCosBucket()
    {
        StorageProperties properties = new StorageProperties();

        assertThat(properties.getType()).isEqualTo("local");
        assertThat(properties.getCos().getBucket()).isEqualTo("pasion-blog-1304846545");
        assertThat(properties.getCos().getRegion()).isEqualTo("ap-shanghai");
        assertThat(properties.getCos().getPublicBaseUrl())
                .isEqualTo("https://pasion-blog-1304846545.cos.ap-shanghai.myqcloud.com");
    }

    @Test
    void validateCosConfigurationShouldListMissingSecrets()
    {
        StorageProperties properties = new StorageProperties();

        assertThatThrownBy(properties::validateCosConfiguration)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("COS_SECRET_ID")
                .hasMessageContaining("COS_SECRET_KEY");
    }

    @Test
    void validateCosConfigurationShouldRejectInvalidBaseUrl()
    {
        StorageProperties properties = new StorageProperties();
        properties.getCos().setSecretId("id");
        properties.getCos().setSecretKey("key");
        properties.getCos().setPublicBaseUrl("pasion-blog.example.com");

        assertThatThrownBy(properties::validateCosConfiguration)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("COS_PUBLIC_BASE_URL");
    }

    @Test
    void validateCosConfigurationShouldPassWithCompleteConfig()
    {
        StorageProperties properties = new StorageProperties();
        properties.getCos().setSecretId("id");
        properties.getCos().setSecretKey("key");

        assertThatCode(properties::validateCosConfiguration).doesNotThrowAnyException();
    }
}
