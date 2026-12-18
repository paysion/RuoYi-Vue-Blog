package com.ruoyi.framework.storage;

import java.util.ArrayList;
import java.util.List;
import com.ruoyi.common.storage.ImageFileValidator;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 文件存储配置。
 */
@Component
@ConfigurationProperties(prefix = "ruoyi.storage")
public class StorageProperties
{
    /** local 或 cos */
    private String type = "local";

    /** 单张图片最大大小，单位字节 */
    private long maxImageSize = ImageFileValidator.DEFAULT_MAX_SIZE;

    private Cos cos = new Cos();

    private Migration migration = new Migration();

    public String getType()
    {
        return type;
    }

    public void setType(String type)
    {
        this.type = type;
    }

    public long getMaxImageSize()
    {
        return maxImageSize;
    }

    public void setMaxImageSize(long maxImageSize)
    {
        this.maxImageSize = maxImageSize;
    }

    public Cos getCos()
    {
        return cos;
    }

    public void setCos(Cos cos)
    {
        this.cos = cos;
    }

    public Migration getMigration()
    {
        return migration;
    }

    public void setMigration(Migration migration)
    {
        this.migration = migration;
    }

    /**
     * 校验 COS 必填配置，缺失时直接阻止应用启动，避免静默切回本地存储。
     */
    public void validateCosConfiguration()
    {
        List<String> missing = new ArrayList<>();
        if (isBlank(cos.getSecretId()))
        {
            missing.add("COS_SECRET_ID");
        }
        if (isBlank(cos.getSecretKey()))
        {
            missing.add("COS_SECRET_KEY");
        }
        if (isBlank(cos.getBucket()))
        {
            missing.add("COS_BUCKET");
        }
        if (isBlank(cos.getRegion()))
        {
            missing.add("COS_REGION");
        }
        if (isBlank(cos.getPublicBaseUrl()))
        {
            missing.add("COS_PUBLIC_BASE_URL");
        }
        if (!missing.isEmpty())
        {
            throw new IllegalStateException("COS 存储配置不完整，缺少环境变量: " + String.join(", ", missing));
        }

        String baseUrl = cos.getPublicBaseUrl().trim().toLowerCase();
        if (!baseUrl.startsWith("http://") && !baseUrl.startsWith("https://"))
        {
            throw new IllegalStateException("COS_PUBLIC_BASE_URL 必须以 http:// 或 https:// 开头");
        }
    }

    private boolean isBlank(String value)
    {
        return value == null || value.isBlank();
    }

    public static class Cos
    {
        private String bucket = "pasion-blog-1304846545";

        private String region = "ap-shanghai";

        private String secretId;

        private String secretKey;

        private String publicBaseUrl = "https://pasion-blog-1304846545.cos.ap-shanghai.myqcloud.com";

        /** 博客图片默认公开读；接入私有桶 + CDN 时可关闭 */
        private boolean publicRead = true;

        public String getBucket()
        {
            return bucket;
        }

        public void setBucket(String bucket)
        {
            this.bucket = bucket;
        }

        public String getRegion()
        {
            return region;
        }

        public void setRegion(String region)
        {
            this.region = region;
        }

        public String getSecretId()
        {
            return secretId;
        }

        public void setSecretId(String secretId)
        {
            this.secretId = secretId;
        }

        public String getSecretKey()
        {
            return secretKey;
        }

        public void setSecretKey(String secretKey)
        {
            this.secretKey = secretKey;
        }

        public String getPublicBaseUrl()
        {
            return publicBaseUrl;
        }

        public void setPublicBaseUrl(String publicBaseUrl)
        {
            this.publicBaseUrl = publicBaseUrl;
        }

        public boolean isPublicRead()
        {
            return publicRead;
        }

        public void setPublicRead(boolean publicRead)
        {
            this.publicRead = publicRead;
        }
    }

    public static class Migration
    {
        private boolean enabled;

        private boolean apply;

        public boolean isEnabled()
        {
            return enabled;
        }

        public void setEnabled(boolean enabled)
        {
            this.enabled = enabled;
        }

        public boolean isApply()
        {
            return apply;
        }

        public void setApply(boolean apply)
        {
            this.apply = apply;
        }
    }
}
