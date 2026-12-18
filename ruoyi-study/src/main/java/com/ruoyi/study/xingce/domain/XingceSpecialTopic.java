package com.ruoyi.study.xingce.domain;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 行测专项专题对象 blog_xingce_special_topic
 *
 * 专题元数据与模块展示信息放在同一张字典表里，前台可按考点直接渲染，
 * 题量由题目表动态统计，避免导入后统计值与真实数据不一致。
 *
 * @author ruoyi
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class XingceSpecialTopic implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 专题ID（英文 slug） */
    private String id;

    /** 模块标识（politics/common/verbal/math/judgment/data） */
    private String moduleKey;

    /** 模块名称 */
    private String moduleName;

    /** 模块简称 */
    private String moduleShort;

    /** 模块说明 */
    private String moduleDescription;

    /** 模块主色 */
    private String accent;

    /** 模块浅底色 */
    private String tint;

    /** 模块图标 */
    private String icon;

    /** 模块展示顺序 */
    private Integer moduleSort;

    /** 专题名称（同时用于题卡中的题型标签） */
    private String name;

    /** 专题简介 */
    private String description;

    /** 专题标签（竖线分隔） */
    private String tags;

    /** 专题展示顺序 */
    private Integer sort;

    /** 当前专题收录题量 */
    private Long questionCount;
}
