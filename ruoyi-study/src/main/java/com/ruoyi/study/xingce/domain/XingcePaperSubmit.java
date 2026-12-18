package com.ruoyi.study.xingce.domain;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 套卷批量交卷入参（body 形状：{paperId, answers:[{questionId, userAnswer}]}）
 *
 * 套卷 135 题不能逐题发请求：135 个 HTTP + 135 个事务，中途关闭还会留下半截数据。
 * 服务端一次事务批处理，返回逐题判分。
 *
 * 请求体里的 userId / isCorrect / mode 一律忽略，由服务端按套卷场景覆写。
 *
 * @author ruoyi
 * @date 2026-09-24
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class XingcePaperSubmit extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 套卷ID */
    private Long paperId;

    /** 逐题作答（未作答的题也要传，userAnswer 留空表示跳过） */
    private List<XingceAnswerRecord> answers;
}
