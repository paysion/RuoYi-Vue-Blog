package com.ruoyi.blog_shenlun.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.ruoyi.common.core.domain.BaseEntity;

import java.util.Date;

/**
 * 申论素材对象 blog_shenlun_material
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ShenlunMaterial extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 素材ID */
    private Long id;

    /** 素材标题 */
    private String title;

    /** 素材内容（HTML） */
    private String content;

    /** 标签（逗号分隔） */
    private String tags;

    /** 来源 */
    private String source;

    /** 发布日期 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date pubDate;
}