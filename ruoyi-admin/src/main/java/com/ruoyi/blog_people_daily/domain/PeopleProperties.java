package com.ruoyi.blog_people_daily.domain;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 人民时评抓取配置属性
 * 对应 application.yml 中的 people 配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "people")
public class PeopleProperties
{
    private Rss rss = new Rss();

    @Data
    public static class Rss
    {
        /** RSSHub RSS 地址 */
        private String url = "https://rsshub.app/people/comment";
        /** 连接超时（毫秒） */
        private int connectTimeout = 5000;
        /** 读取超时（毫秒） */
        private int readTimeout = 15000;
        /** 来源名 */
        private String source = "人民日报";
        /** 只保留的版别前缀（如 "05版"），标题以此开头才入库 */
        private String edition = "05版";
    }
}
