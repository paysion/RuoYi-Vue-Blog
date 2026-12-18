package com.ruoyi.study.xingce.domain;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 行测专项专题题目对象 blog_xingce_special_question
 *
 * 与旧题库独立：qid 是原题库信息字段，不要求唯一；同题可随不同原卷重复收录。
 * options 保存 JSON 对象（无选项的判断题存空对象）；material 字段由联表回填。
 *
 * @author ruoyi
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class XingceSpecialQuestion implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 专题题目主键 */
    private Long id;

    /** 所属专题ID */
    private String topicId;

    /** 所属专题/题型名称 */
    private String topicName;

    /** 所属模块标识 */
    private String moduleKey;

    /** 年份 */
    private String year;

    /** 地区 */
    private String region;

    /** 原试卷标题 */
    private String paperTitle;

    /** 原始 qid（重复出现是正常现象） */
    private String qid;

    /** 原题号 */
    private Integer questionNo;

    /** 题目形态（single单选 / multi多选 / judge判断） */
    private String questionKind;

    /** 题干（纯文本或 HTML） */
    private String stem;

    /** 选项 JSON 对象 */
    private String options;

    /** 答案（保留原始字母） */
    private String answer;

    /** 官方解析（纯文本或 HTML） */
    private String explanation;

    /** 配套材料ID */
    private Long materialId;

    /** 配套材料标题（联表回填） */
    private String materialTitle;

    /** 配套材料正文（联表回填，纯文本或 HTML） */
    private String materialContent;

    /** 来源 Markdown 文件（仅用于排查与重导） */
    private String sourceFile;
}
