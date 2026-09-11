package com.ruoyi.blog_xingce.service.impl;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.blog_xingce.mapper.XingceAnswerRecordMapper;
import com.ruoyi.blog_xingce.mapper.XingceQuestionMapper;
import com.ruoyi.blog_xingce.mapper.XingceWrongBookMapper;
import com.ruoyi.blog_xingce.domain.XingceAnswerRecord;
import com.ruoyi.blog_xingce.domain.XingceQuestion;
import com.ruoyi.blog_xingce.service.IXingceAnswerRecordService;

/**
 * 行测做题记录Service业务层处理
 *
 * @author ruoyi
 * @date 2026-09-08
 */
@Service
public class XingceAnswerRecordServiceImpl implements IXingceAnswerRecordService
{
    @Autowired
    private XingceAnswerRecordMapper xingceAnswerRecordMapper;

    @Autowired
    private XingceQuestionMapper xingceQuestionMapper;

    @Autowired
    private XingceWrongBookMapper xingceWrongBookMapper;

    /**
     * 查询行测做题记录列表
     *
     * @param xingceAnswerRecord 记录
     * @return 记录集合
     */
    @Override
    public List<XingceAnswerRecord> selectXingceAnswerRecordList(XingceAnswerRecord xingceAnswerRecord)
    {
        return xingceAnswerRecordMapper.selectXingceAnswerRecordList(xingceAnswerRecord);
    }

    /**
     * 新增行测做题记录
     *
     * @param xingceAnswerRecord 记录
     * @return 结果
     */
    @Override
    public int insertXingceAnswerRecord(XingceAnswerRecord xingceAnswerRecord)
    {
        xingceAnswerRecord.setCreateTime(DateUtils.getNowDate());
        return xingceAnswerRecordMapper.insertXingceAnswerRecord(xingceAnswerRecord);
    }

    /**
     * 批量新增行测做题记录
     *
     * @param list 记录集合
     * @return 结果
     */
    @Override
    public int batchInsertXingceAnswerRecord(List<XingceAnswerRecord> list)
    {
        return xingceAnswerRecordMapper.batchInsertXingceAnswerRecord(list);
    }

    /**
     * 提交单题作答：服务端判分，写做题记录，答错则收录错题本
     *
     * 一次用户动作会写两张表（answer_record 必写，wrong_book 答错时写），
     * 所以必须放在同一事务里：否则记录写成功而错题本写失败时，
     * 用户看到报错重试会再落一条记录，统计与错题本永久不一致。
     *
     * @param questionId 题目ID
     * @param userAnswer 用户作答（A/B/C/D）
     * @param mode       作答模式（practice/paper/daily/wrong），空则按 practice 处理
     * @param paperId    套卷ID（刷题模式传 null）
     * @param userId     当前登录用户ID
     * @return 判分结果（isCorrect / answer / analysis）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> submitAnswer(Long questionId, String userAnswer, String mode, Long paperId, Long userId)
    {
        XingceQuestion question = xingceQuestionMapper.selectXingceQuestionById(questionId);
        if (question == null)
        {
            throw new ServiceException("题目不存在");
        }

        String mine = userAnswer == null ? "" : userAnswer.trim().toUpperCase();
        String right = question.getAnswer() == null ? "" : question.getAnswer().trim().toUpperCase();
        boolean isCorrect = !mine.isEmpty() && mine.equals(right);
        Date now = DateUtils.getNowDate();

        // 1) 做题记录（追加式统计源，练习模式允许同一题重复作答）
        XingceAnswerRecord record = new XingceAnswerRecord();
        record.setQuestionId(questionId);
        // userId 与 isCorrect 一律取服务端结果，忽略请求体里的同名字段
        record.setUserId(userId);
        record.setUserAnswer(mine);
        record.setIsCorrect(isCorrect ? "1" : "0");
        record.setMode(StringUtils.isEmpty(mode) ? "practice" : mode);
        record.setPaperId(paperId);
        // insertXingceAnswerRecord 的 XML 带 <if test="createTime != null">，必须显式赋值
        record.setCreateTime(now);
        xingceAnswerRecordMapper.insertXingceAnswerRecord(record);

        // 2) 答错才收录错题本（原子 upsert，已有则错误次数 +1）
        if (!isCorrect)
        {
            xingceWrongBookMapper.insertOrIncrementWrongBook(questionId, userId, now);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("questionId", questionId);
        result.put("userAnswer", mine);
        result.put("isCorrect", isCorrect ? "1" : "0");
        result.put("answer", question.getAnswer());
        result.put("analysis", question.getAnalysis());
        return result;
    }
}