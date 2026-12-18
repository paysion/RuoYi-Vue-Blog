package com.ruoyi.tool.pdf.provider;

/**
 * WPS 开放平台业务异常。
 */
public class WpsApiException extends RuntimeException
{
    private final Integer code;

    public WpsApiException(Integer code, String message)
    {
        super(message);
        this.code = code;
    }

    public Integer getCode() { return code; }
}
