package com.ruoyi.study.xingce.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.study.xingce.domain.XingceAnswerRecord;
import com.ruoyi.study.xingce.domain.XingcePaperSubmit;

/**
 * 行测做题记录 服务层
 *
 * @author ruoyi
 * @date 2026-09-08
 */
public interface IXingceAnswerRecordService
{
    /**
     * 查询行测做题记录列表
     *
     * @param xingceAnswerRecord 记录
     * @return 记录集合
     */
    public List<XingceAnswerRecord> selectXingceAnswerRecordList(XingceAnswerRecord xingceAnswerRecord);

    /**
     * 新增行测做题记录
     *
     * @param xingceAnswerRecord 记录
     * @return 结果
     */
    public int insertXingceAnswerRecord(XingceAnswerRecord xingceAnswerRecord);

    /**
     * 批量新增行测做题记录
     *
     * @param list 记录集合
     * @return 结果
     */
    public int batchInsertXingceAnswerRecord(List<XingceAnswerRecord> list);

    /**
     * 提交单题作答：服务端判分，写做题记录，答错则收录错题本
     * 判分以服务端读取的题目为准，忽略调用方传入的任何 isCorrect / userId
     *
     * @param questionId 题目ID
     * @param userAnswer 用户作答（A/B/C/D）
     * @param mode       作答模式（practice/paper/daily/wrong），空则按 practice 处理
     * @param paperId    套卷ID（刷题模式传 null）
     * @param userId     当前登录用户ID
     * @return 判分结果（isCorrect / answer / analysis）
     */
    public Map<String, Object> submitAnswer(Long questionId, String userAnswer, String mode, Long paperId, Long userId);

    /**
     * 套卷批量交卷：一次事务内判分全部作答、批量落库、答错（且非空题）收录错题本
     *
     * 与单题提交的区别除了批量化，还有一条关键规则：
     * **未作答的题（userAnswer 为空）不进错题本** —— 它是「没做」而不是「答错了」，
     * 一次交卷会有几十道跳过的题，收进错题本会让它瞬间膨胀并失去意义。
     *
     * @param submit 交卷入参（paperId + 逐题作答）
     * @param userId 当前登录用户ID
     * @return 判分汇总：total / answered / rightCount / wrongCount / score（百分制参考分）+ 逐题 list
     */
    public Map<String, Object> submitPaper(XingcePaperSubmit submit, Long userId);
}