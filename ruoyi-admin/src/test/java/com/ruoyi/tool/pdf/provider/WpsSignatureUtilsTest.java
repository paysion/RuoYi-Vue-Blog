package com.ruoyi.tool.pdf.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WpsSignatureUtilsTest
{
    private static final String DATE = "Tue, 1 Jan 2030 00:00:00 GMT";
    private static final String CONTENT_MD5 = "900150983cd24fb0d6963f7d28e17f72";

    @Test
    void shouldCalculateMd5Hex()
    {
        assertEquals(CONTENT_MD5, WpsSignatureUtils.md5Hex("abc"));
    }

    @Test
    void shouldCalculateSha1Hex()
    {
        assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d",
                WpsSignatureUtils.sha1Hex("abc"));
    }

    @Test
    void shouldBuildDeterministicWps2Authorization()
    {
        assertEquals("WPS-2:test-app:ef5226410edfc3ffac1590290e35c7be215bcacd",
                WpsSignatureUtils.authorization(
                        "test-app", "secret", CONTENT_MD5, "application/json", DATE));
    }
}
