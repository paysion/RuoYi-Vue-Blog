package com.ruoyi.blog_people_daily.provider;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import static org.junit.jupiter.api.Assertions.*;
import com.ruoyi.blog_people_daily.domain.PeopleProperties;
import com.ruoyi.utils.FeedUtils;

/**
 * Provider 实时冒烟测试：直连官方页面，验证解析逻辑产出正确条目。
 * 仅手动执行（mvn -o -pl ruoyi-admin test -Dtest=PeopleProviderSmokeTest），不参与常规构建。
 */
class PeopleProviderSmokeTest
{
    private final ProviderHttp http = new ProviderHttp(new PeopleProperties());
    private final FeedUtils feedUtils = new FeedUtils();

    @Test
    @Timeout(90)
    void peopleShiPing_shouldResolveCommentEdition()
    {
        PeopleShiPingProvider p = new PeopleShiPingProvider(http, feedUtils);
        List<NormalizedEntry> entries = p.resolve();
        assertFalse(entries.isEmpty(), "人民日报评论版应解析出文章");
        for (NormalizedEntry e : entries)
        {
            assertFalse(e.getTitle().isEmpty(), "标题不应为空");
            assertTrue(e.getSourceUrl().contains("paper.people.com.cn"), "链接应为数字报: " + e.getSourceUrl());
            assertFalse(e.getContent() == null || e.getContent().isEmpty(), "正文不应为空: " + e.getTitle());
            assertNotNull(e.getPublishTime(), "发布时间不应为空");
            assertEquals("人民日报", e.getSource());
            assertEquals("评论", e.getColumn());
        }
    }

    @Test
    @Timeout(90)
    void banYueTan_shouldResolveCommentCategory()
    {
        BanYueTanProvider p = new BanYueTanProvider(http, feedUtils);
        List<NormalizedEntry> entries = p.resolve();
        assertFalse(entries.isEmpty(), "半月谈评论栏目应解析出文章");
        for (NormalizedEntry e : entries)
        {
            assertFalse(e.getTitle().isEmpty(), "标题不应为空");
            assertTrue(e.getSourceUrl().contains("banyuetan.org"), "链接应为半月谈: " + e.getSourceUrl());
            assertFalse(e.getContent() == null || e.getContent().isEmpty(), "正文不应为空: " + e.getTitle());
            assertEquals("半月谈", e.getSource());
        }
    }
}