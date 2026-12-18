package com.ruoyi.tool.pdf.provider;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Locale;

/**
 * WPS-2 请求签名工具。
 */
public final class WpsSignatureUtils
{
    private static final DateTimeFormatter RFC_1123_GMT =
            DateTimeFormatter.RFC_1123_DATE_TIME.withLocale(Locale.US).withZone(ZoneOffset.UTC);

    private WpsSignatureUtils() { }

    public static String date(Instant instant)
    {
        return RFC_1123_GMT.format(instant);
    }

    public static String md5Hex(byte[] content)
    {
        return digestHex("MD5", content);
    }

    public static String md5Hex(String content)
    {
        return md5Hex(content.getBytes(StandardCharsets.UTF_8));
    }

    public static String authorization(String appId, String appSecret,
            String contentMd5, String contentType, String date)
    {
        String source = appSecret + contentMd5 + contentType + date;
        return "WPS-2:" + appId + ":" + sha1Hex(source);
    }

    public static String sha1Hex(String content)
    {
        return digestHex("SHA-1", content.getBytes(StandardCharsets.UTF_8));
    }

    private static String digestHex(String algorithm, byte[] content)
    {
        try
        {
            MessageDigest digest = MessageDigest.getInstance(algorithm);
            return HexFormat.of().formatHex(digest.digest(content));
        }
        catch (NoSuchAlgorithmException e)
        {
            throw new IllegalStateException("当前 JVM 不支持 " + algorithm, e);
        }
    }
}
