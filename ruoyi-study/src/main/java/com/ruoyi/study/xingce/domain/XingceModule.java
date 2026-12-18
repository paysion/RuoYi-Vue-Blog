package com.ruoyi.study.xingce.domain;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 行测模块字典对象 blog_xingce_module
 *
 * 固定字典：常识/言语/数量/判断/资料/政治，种子数据初始化，不做管理端维护。
 * 题目表（blog_xingce_question）通过 module_id 关联本表，下期知识点树同样引用本表。
 *
 * @author ruoyi
 * @date 2026-09-15
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class XingceModule implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 模块ID */
    private Long id;

    /** 模块名称（常识/言语/数量/判断/资料/政治） */
    private String name;

    /** 排序号（工作台模块 chips 显示顺序） */
    private Integer sort;

    /** 模块相对权重（用于套卷模块加权参考分，不冒充官方计分） */
    private Integer scoreWeight;
}
