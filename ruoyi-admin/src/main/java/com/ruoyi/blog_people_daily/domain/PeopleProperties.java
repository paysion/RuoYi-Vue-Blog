package com.ruoyi.blog_people_daily.domain;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 官媒栏目抓取配置属性
 * 对应 application.yml 中的 people 配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "people")
public class PeopleProperties
{
    /** 抓取连接超时（毫秒） */
    private int connectTimeout = 5000;

    /** 抓取读取超时（毫秒） */
    private int readTimeout = 15000;
}