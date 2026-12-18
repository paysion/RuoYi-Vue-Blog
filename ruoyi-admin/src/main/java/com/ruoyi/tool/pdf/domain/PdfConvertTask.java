package com.ruoyi.tool.pdf.domain;

import java.util.Date;
import lombok.Data;

/**
 * PDF 转换任务。
 */
@Data
public class PdfConvertTask
{
    private Long id;
    private Long userId;
    private String createBy;
    private String originalName;
    private String sourcePath;
    private String sourceToken;
    private Long sourceSize;
    private String wpsTaskId;
    private String targetFormat;
    private String status;
    private Integer progress;
    private Integer wpsStatus;
    private Integer pageBegin;
    private Integer pageEnd;
    private Boolean textUnify;
    private String resultPath;
    private String resultName;
    private Long resultSize;
    private String errorMsg;
    private Date expireTime;
    private Date submittedTime;
    private Date finishTime;
    private Date createTime;
    private Date updateTime;
}
