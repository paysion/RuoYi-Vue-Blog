package com.ruoyi.tool.pdf.domain;

import java.util.Date;

/**
 * 转换任务展示对象，不暴露 WPS 任务和内部文件路径。
 */
public class PdfConvertTaskVO
{
    private Long id;
    private String originalName;
    private String targetFormat;
    private String status;
    private Integer progress;
    private Integer pageBegin;
    private Integer pageEnd;
    private Boolean textUnify;
    private Long sourceSize;
    private String resultName;
    private Long resultSize;
    private String errorMsg;
    private Date expireTime;
    private Date createTime;
    private Date finishTime;

    public static PdfConvertTaskVO from(PdfConvertTask task)
    {
        PdfConvertTaskVO vo = new PdfConvertTaskVO();
        vo.id = task.getId();
        vo.originalName = task.getOriginalName();
        vo.targetFormat = task.getTargetFormat();
        vo.status = task.getStatus();
        vo.progress = task.getProgress();
        vo.pageBegin = task.getPageBegin();
        vo.pageEnd = task.getPageEnd();
        vo.textUnify = task.getTextUnify();
        vo.sourceSize = task.getSourceSize();
        vo.resultName = task.getResultName();
        vo.resultSize = task.getResultSize();
        vo.errorMsg = task.getErrorMsg();
        vo.expireTime = task.getExpireTime();
        vo.createTime = task.getCreateTime();
        vo.finishTime = task.getFinishTime();
        return vo;
    }

    public Long getId() { return id; }
    public String getOriginalName() { return originalName; }
    public String getTargetFormat() { return targetFormat; }
    public String getStatus() { return status; }
    public Integer getProgress() { return progress; }
    public Integer getPageBegin() { return pageBegin; }
    public Integer getPageEnd() { return pageEnd; }
    public Boolean getTextUnify() { return textUnify; }
    public Long getSourceSize() { return sourceSize; }
    public String getResultName() { return resultName; }
    public Long getResultSize() { return resultSize; }
    public String getErrorMsg() { return errorMsg; }
    public Date getExpireTime() { return expireTime; }
    public Date getCreateTime() { return createTime; }
    public Date getFinishTime() { return finishTime; }
}
