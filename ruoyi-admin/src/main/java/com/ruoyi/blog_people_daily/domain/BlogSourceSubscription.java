package com.ruoyi.blog_people_daily.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 订阅源对象 blog_source_subscription
 *
 * <p>多源时评抓取（人民时评/半月谈…）的启停订阅元数据。来源本体仍由 {@code Provider}
 * 代码定义；本表仅记录「哪些来源被启用、展示名、备注、排序」，并随代码的 Provider 集合
 * 自动同步（缺省启用，即加即生效）。
 *
 * @author ruoyi
 * @date 2026-09-03
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BlogSourceSubscription extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 订阅源ID */
    private Long id;

    /** 来源唯一键（对应 Provider.sourceKey()，稳定不可变） */
    @Excel(name = "来源标识")
    private String sourceKey;

    /** 来源展示名（对应 Provider.sourceName()） */
    @Excel(name = "来源名称")
    private String sourceName;

    /** 状态（0正常/启用 1停用） */
    @Excel(name = "状态", readConverterExp = "0=启用,1=停用")
    private String status;

    /** 显示顺序 */
    @Excel(name = "排序")
    private Long sort;

    /** 备注（如停用原因） */
    @Excel(name = "备注")
    private String remark;

    @Override
    public String toString()
    {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
                .append("id", getId())
                .append("sourceKey", getSourceKey())
                .append("sourceName", getSourceName())
                .append("status", getStatus())
                .append("sort", getSort())
                .append("remark", getRemark())
                .append("createTime", getCreateTime())
                .append("updateTime", getUpdateTime())
                .toString();
    }
}