package com.ruoyi.framework.storage;

import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.http.HttpProtocol;
import com.qcloud.cos.region.Region;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * COS 客户端配置。
 */
@Configuration
@ConditionalOnProperty(prefix = "ruoyi.storage", name = "type", havingValue = "cos")
public class CosClientConfig
{
    @Bean(destroyMethod = "shutdown")
    public COSClient cosClient(StorageProperties properties)
    {
        properties.validateCosConfiguration();
        StorageProperties.Cos cos = properties.getCos();

        COSCredentials credentials = new BasicCOSCredentials(cos.getSecretId(), cos.getSecretKey());
        ClientConfig clientConfig = new ClientConfig(new Region(cos.getRegion()));
        clientConfig.setHttpProtocol(HttpProtocol.https);
        clientConfig.setConnectionRequestTimeout(5000);
        clientConfig.setConnectionTimeout(5000);
        clientConfig.setSocketTimeout(30000);
        clientConfig.setMaxErrorRetry(2);
        clientConfig.setMaxConnectionsCount(50);
        return new COSClient(credentials, clientConfig);
    }
}
