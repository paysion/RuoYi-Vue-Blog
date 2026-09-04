package com.ruoyi.blog_people_daily.provider;

import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import com.ruoyi.blog_people_daily.domain.PeopleProperties;

/**
 * Provider 共用 HTTP 抓取器：UTF-8 解码 + 连接/读取超时。
 *
 * <p>默认按 UTF-8 解码（人民网/半月谈均 UTF-8）；取字节再解码，避免 RestTemplate
 * StringHttpMessageConverter 默认 ISO-8859-1 带来的中文乱码。
 *
 * @author ruoyi
 */
@Component
public class ProviderHttp
{
    private static final Logger log = LoggerFactory.getLogger(ProviderHttp.class);

    private final RestTemplate restTemplate;

    public ProviderHttp(PeopleProperties peopleProperties)
    {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(peopleProperties.getConnectTimeout());
        factory.setReadTimeout(peopleProperties.getReadTimeout());
        this.restTemplate = new RestTemplate(factory);
    }

    /**
     * GET 抓取页面正文，按 UTF-8 解码
     *
     * @param url 目标 URL
     * @return 页面 HTML 字符串
     * @throws RuntimeException 网络失败/超时/非 2xx 时抛出，由调用方决定重试/降级
     */
    public String get(String url)
    {
        byte[] bytes = restTemplate.getForObject(url, byte[].class);
        return new String(bytes, StandardCharsets.UTF_8);
    }
}