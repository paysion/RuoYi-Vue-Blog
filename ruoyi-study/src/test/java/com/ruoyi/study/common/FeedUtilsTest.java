package com.ruoyi.study.common;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * FeedUtils 单元测试
 */
class FeedUtilsTest
{
    private final FeedUtils feedUtils = new FeedUtils();

    @Test
    void extractEnpContent_shouldExtractParagraphsBetweenMarkers()
    {
        String html = "<div>header</div><!--enpcontent--><p>paragraph 1</p><p>paragraph 2</p>"
                + "<!--/enpcontent--><div>footer ad</div>";
        assertEquals("<p>paragraph 1</p><p>paragraph 2</p>", feedUtils.extractEnpContent(html));
    }

    @Test
    void extractEnpContent_shouldFallbackWhenNoMarker()
    {
        String html = "<p>no marker content</p>";
        assertSame(html, feedUtils.extractEnpContent(html));
    }

    @Test
    void extractEnpContent_shouldFallbackToEndWhenEndMarkerMissing()
    {
        String html = "<div>noise</div><!--enpcontent--><p>body</p><img src='a.jpg'>";
        assertEquals("<p>body</p><img src='a.jpg'>", feedUtils.extractEnpContent(html));
    }

    @Test
    void extractEnpContent_shouldRemoveScriptAndComments()
    {
        String html = "<!--enpcontent--><p>body</p><script>alert('xss')</script><!--/enpcontent-->";
        assertEquals("<p>body</p>", feedUtils.extractEnpContent(html));
    }

    @Test
    void extractEnpContent_shouldHandleWhitespaceInComments()
    {
        String html = "<!-- enpcontent --><p>body</p><!-- /enpcontent -->";
        assertEquals("<p>body</p>", feedUtils.extractEnpContent(html));
    }

    @Test
    void extractEnpContent_shouldFallbackWhenExtractedBodyIsEmpty()
    {
        String html = "<p>real</p><!--enpcontent--><!--/enpcontent-->";
        assertEquals(html, feedUtils.extractEnpContent(html));
    }

    @Test
    void extractEnpContent_shouldHandleNullAndEmpty()
    {
        assertNull(feedUtils.extractEnpContent(null));
        assertEquals("", feedUtils.extractEnpContent(""));
    }
}
