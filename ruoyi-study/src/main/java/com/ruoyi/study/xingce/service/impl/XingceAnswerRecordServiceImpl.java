package com.ruoyi.study.xingce.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.study.xingce.mapper.XingceAnswerRecordMapper;
import com.ruoyi.study.xingce.mapper.XingceModuleMapper;
import com.ruoyi.study.xingce.mapper.XingcePaperQuestionMapper;
import com.ruoyi.study.xingce.mapper.XingceQuestionMapper;
import com.ruoyi.study.xingce.mapper.XingceWrongBookMapper;
import com.ruoyi.study.xingce.domain.XingceAnswerRecord;
import com.ruoyi.study.xingce.domain.XingceModule;
import com.ruoyi.study.xingce.domain.XingcePaperSubmit;
import com.ruoyi.study.xingce.domain.XingceQuestion;
import com.ruoyi.study.xingce.service.IXingceAnswerRecordService;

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

    @Autowired
    private XingcePaperQuestionMapper xingcePaperQuestionMapper;

    @Autowired
    private XingceModuleMapper xingceModuleMapper;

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

        // 2) 答错才收录错题本（原子 upsert，已有则错误次数 +1）。
        //    空题不算 —— 它是「没做」而不是「答错了」。单题模式前端强制选择所以混不进来，
        //    但套卷交卷会有几十道跳过的题，收进去会让错题本瞬间膨胀并失去意义。
        if (!isCorrect && !mine.isEmpty())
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

    /**
     * 套卷批量交卷：一次事务判定全卷、批量落库、答错（且非空题）收录错题本
     *
     * @param submit 交卷入参
     * @param userId 当前登录用户ID
     * @return 判分汇总 + 逐题明细
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> submitPaper(XingcePaperSubmit submit, Long userId)
    {
        if (submit == null || submit.getPaperId() == null)
        {
            throw new ServiceException("缺少套卷ID");
        }
        List<XingceAnswerRecord> answers = submit.getAnswers();
        if (answers == null || answers.isEmpty())
        {
            throw new ServiceException("没有可提交的作答");
        }

        // 先取套卷内全部题目，用于校验「提交的题确实属于这张卷」以及按模块聚合。
        List<XingceQuestion> paperQuestions =
                xingcePaperQuestionMapper.selectQuestionListByPaperId(submit.getPaperId());
        if (paperQuestions == null || paperQuestions.isEmpty())
        {
            throw new ServiceException("套卷不存在或没有题目");
        }
        Map<Long, XingceQuestion> paperQuestionMap = new LinkedHashMap<>();
        Map<Long, ModuleScore> moduleScores = new LinkedHashMap<>();
        Map<Long, XingceModule> moduleMap = new HashMap<>();
        for (XingceModule module : xingceModuleMapper.selectXingceModuleList())
        {
            moduleMap.put(module.getId(), module);
        }
        for (XingceQuestion question : paperQuestions)
        {
            if (question == null || question.getId() == null)
            {
                continue;
            }
            paperQuestionMap.put(question.getId(), question);
            Long moduleId = question.getModuleId() == null ? 0L : question.getModuleId();
            XingceModule module = moduleMap.get(moduleId);
            int weight = module == null || module.getScoreWeight() == null
                    ? 10 : Math.max(0, module.getScoreWeight());
            moduleScores.computeIfAbsent(moduleId, ignored ->
                    new ModuleScore(moduleId,
                            module == null ? "未分类" : module.getName(),
                            weight));
        }
        if (paperQuestionMap.isEmpty())
        {
            throw new ServiceException("套卷没有有效题目");
        }

        // 重复题目会让统计分母和错题本都失真，直接在落库前拒绝。
        Set<Long> submittedQuestionIds = new HashSet<>();
        for (XingceAnswerRecord item : answers)
        {
            if (item == null || item.getQuestionId() == null)
            {
                continue;
            }
            if (!submittedQuestionIds.add(item.getQuestionId()))
            {
                throw new ServiceException("作答中存在重复题目");
            }
            if (!paperQuestionMap.containsKey(item.getQuestionId()))
            {
                throw new ServiceException("作答包含不属于当前套卷的题目");
            }
        }
        if (submittedQuestionIds.isEmpty())
        {
            throw new ServiceException("作答里没有有效的题目ID");
        }

        Date now = DateUtils.getNowDate();
        List<XingceAnswerRecord> records = new ArrayList<>();
        List<Map<String, Object>> details = new ArrayList<>();
        // 错题本按题目去重：客户端若把同一题传重了，不该 upsert 两次错误次数
        Set<Long> wrongQuestionIds = new LinkedHashSet<>();
        int valid = 0;
        int blank = 0;
        int rightCount = 0;

        for (XingceAnswerRecord item : answers)
        {
            if (item == null || item.getQuestionId() == null)
            {
                continue;
            }
            XingceQuestion question = paperQuestionMap.get(item.getQuestionId());
            valid++;
            String mine = normalize(item.getUserAnswer());
            if (mine.isEmpty())
            {
                // 空题不落记录：它是「没做」而不是「做错了」。
                // 写一条 isCorrect=0 的记录会把它算进正确率的分母 ——
                // 一次跳过 60 题的套卷会把自己的正确率压到失真。
                // 未作答就应该是「没有记录」，断点续考也不需要恢复「空」。
                blank++;
                continue;
            }
            boolean isCorrect = mine.equals(normalize(question.getAnswer()));

            XingceAnswerRecord record = new XingceAnswerRecord();
            record.setQuestionId(question.getId());
            record.setUserId(userId);
            record.setUserAnswer(mine);
            record.setIsCorrect(isCorrect ? "1" : "0");
            record.setMode("paper");
            record.setPaperId(submit.getPaperId());
            record.setCreateTime(now);
            records.add(record);

            if (isCorrect)
            {
                rightCount++;
            }
            else
            {
                wrongQuestionIds.add(question.getId());
            }

            Long moduleId = question.getModuleId() == null ? 0L : question.getModuleId();
            moduleScores.computeIfAbsent(moduleId,
                    ignored -> new ModuleScore(moduleId, question.getModuleName(), 10))
                    .record(isCorrect);

            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("questionId", question.getId());
            detail.put("userAnswer", mine);
            detail.put("isCorrect", isCorrect ? "1" : "0");
            detail.put("answer", question.getAnswer());
            details.add(detail);
        }

        if (valid == 0)
        {
            throw new ServiceException("作答里没有有效的题目");
        }
        // 全卷跳过时 records 为空，不能调批量插入（会生成空 values 的非法 SQL）
        if (!records.isEmpty())
        {
            xingceAnswerRecordMapper.batchInsertXingceAnswerRecord(records);
        }
        // 错题本逐条原子 upsert（无批量 upsert，一张卷的错题通常几十条）
        for (Long questionId : wrongQuestionIds)
        {
            xingceWrongBookMapper.insertOrIncrementWrongBook(questionId, userId, now);
        }

        int answered = records.size();
        int wrongCount = wrongQuestionIds.size();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("paperId", submit.getPaperId());
        result.put("total", paperQuestionMap.size());
        result.put("answered", answered);
        result.put("rightCount", rightCount);
        result.put("wrongCount", wrongCount);
        result.put("blankCount", Math.max(0, paperQuestionMap.size() - answered));

        List<Map<String, Object>> moduleDetails = new ArrayList<>();
        double weightedSum = 0D;
        int activeWeight = 0;
        for (ModuleScore moduleScore : moduleScores.values())
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("moduleId", moduleScore.moduleId);
            item.put("moduleName", moduleScore.moduleName);
            item.put("weight", moduleScore.weight);
            item.put("answered", moduleScore.answered);
            item.put("rightCount", moduleScore.rightCount);
            item.put("wrongCount", moduleScore.wrongCount);
            item.put("accuracy", moduleScore.accuracy());
            moduleDetails.add(item);

            if (moduleScore.answered > 0 && moduleScore.weight > 0)
            {
                weightedSum += (moduleScore.rightCount * 1D / moduleScore.answered) * moduleScore.weight;
                activeWeight += moduleScore.weight;
            }
        }
        float weightedScore = activeWeight == 0
                ? 0F
                : Math.round(weightedSum * 1000D / activeWeight) / 10F;
        float rawScore = answered == 0
                ? 0F
                : Math.round(rightCount * 1000D / answered) / 10F;

        result.put("score", weightedScore);
        result.put("rawScore", rawScore);
        result.put("activeWeight", activeWeight);
        result.put("moduleDetails", moduleDetails);
        result.put("scoreBasis", "按各模块已作答题目的正确率与模块相对权重计算，未作答题目不计入正确率");
        result.put("officialScore", false);
        result.put("list", details);
        return result;
    }

    /**
     * 作答归一化：null 安全 + 去空白 + 转大写
     *
     * @param value 原始作答
     * @return 归一化后的作答（可能为空串）
     */
    private String normalize(String value)
    {
        return value == null ? "" : value.trim().toUpperCase();
    }

    /**
     * 套卷评分过程中的模块聚合值。
     */
    private static class ModuleScore
    {
        private final Long moduleId;
        private final String moduleName;
        private final int weight;
        private int answered;
        private int rightCount;
        private int wrongCount;

        private ModuleScore(Long moduleId, String moduleName, int weight)
        {
            this.moduleId = moduleId;
            this.moduleName = StringUtils.isEmpty(moduleName) ? "未分类" : moduleName;
            this.weight = weight;
        }

        private void record(boolean correct)
        {
            answered++;
            if (correct)
            {
                rightCount++;
            }
            else
            {
                wrongCount++;
            }
        }

        private float accuracy()
        {
            return answered == 0
                    ? 0F
                    : Math.round(rightCount * 1000D / answered) / 10F;
        }
    }
}
