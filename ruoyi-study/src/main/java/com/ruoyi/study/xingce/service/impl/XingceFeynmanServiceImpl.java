package com.ruoyi.study.xingce.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.study.xingce.domain.XingceFeynmanCard;
import com.ruoyi.study.xingce.domain.XingceFeynmanReview;
import com.ruoyi.study.xingce.domain.XingceKnowledgePoint;
import com.ruoyi.study.xingce.domain.XingceQuestion;
import com.ruoyi.study.xingce.domain.XingceQuestionKp;
import com.ruoyi.study.xingce.domain.XingceWrongBook;
import com.ruoyi.study.xingce.mapper.XingceFeynmanCardMapper;
import com.ruoyi.study.xingce.mapper.XingceFeynmanReviewMapper;
import com.ruoyi.study.xingce.mapper.XingceKnowledgePointMapper;
import com.ruoyi.study.xingce.mapper.XingceQuestionKpMapper;
import com.ruoyi.study.xingce.mapper.XingceQuestionMapper;
import com.ruoyi.study.xingce.mapper.XingceWrongBookMapper;
import com.ruoyi.study.xingce.service.FeynmanScheduler;
import com.ruoyi.study.xingce.service.IXingceFeynmanService;

/**
 * 费曼学习卡片 服务实现
 *
 * @author ruoyi
 * @date 2026-09-23
 */
@Service
public class XingceFeynmanServiceImpl implements IXingceFeynmanService
{
    /** 队列每组的返回条数上限。界面只显示前几条 + 「还有 N 张」，不必把几百条塞进响应 */
    private static final int QUEUE_LIMIT = 20;

    /** 一张卡最多展示几道关联题（讲台是讲思路的地方，不是题海） */
    private static final int RELATED_QUESTION_LIMIT = 3;

    /** 毫秒/天 */
    private static final long MILLIS_PER_DAY = 24L * 60 * 60 * 1000;

    /** 掌握度达到该值及以上，视同「讲清了」，需要二次复述做支撑 */
    private static final int MASTERY_NEED_SECOND_EXPLANATION = 4;

    @Autowired
    private XingceFeynmanCardMapper feynmanCardMapper;

    @Autowired
    private XingceFeynmanReviewMapper feynmanReviewMapper;

    @Autowired
    private XingceKnowledgePointMapper knowledgePointMapper;

    @Autowired
    private XingceQuestionKpMapper questionKpMapper;

    @Autowired
    private XingceQuestionMapper questionMapper;

    @Autowired
    private XingceWrongBookMapper wrongBookMapper;

    /**
     * 查询讲台左栏「待讲」队列
     *
     * @param userId 当前登录用户
     * @return 三组队列 + 两个总数
     */
    @Override
    public Map<String, Object> selectQueue(Long userId)
    {
        Map<String, Object> queue = new LinkedHashMap<>();
        queue.put("due", feynmanCardMapper.selectDueCards(userId, QUEUE_LIMIT));
        queue.put("dueTotal", feynmanCardMapper.countDueCards(userId));
        queue.put("undone", feynmanCardMapper.selectUndoneCards(userId));

        // 待讲清的错题 = 错题中 且 还没建过卡。已建卡的错题在「今日到期」里，不在这里重复出现
        XingceWrongBook wrongQuery = new XingceWrongBook();
        wrongQuery.setUserId(userId);
        wrongQuery.setStatus("0");
        List<XingceWrongBook> wrongList = wrongBookMapper.selectWrongListWithQuestion(wrongQuery);
        List<XingceWrongBook> pending = wrongList.stream()
                .filter(w -> !Boolean.TRUE.equals(w.getHasCard()))
                .limit(QUEUE_LIMIT)
                .collect(Collectors.toList());
        queue.put("pendingWrong", pending);
        queue.put("pendingWrongTotal", wrongBookMapper.countWrongWithoutCard(userId));
        return queue;
    }

    /**
     * 查询卡片详情
     *
     * @param cardId 卡片ID
     * @param userId 当前登录用户
     * @return 卡片详情
     */
    @Override
    public XingceFeynmanCard selectCardDetail(Long cardId, Long userId)
    {
        XingceFeynmanCard card = feynmanCardMapper.selectXingceFeynmanCardById(cardId);
        if (card == null)
        {
            throw new ServiceException("卡片不存在或已被删除");
        }
        if (!userId.equals(card.getUserId()))
        {
            throw new ServiceException("无权查看他人的卡片");
        }
        return enrich(card);
    }

    /**
     * 按知识点查询当前用户的卡片
     *
     * @param knowledgePointId 知识点ID
     * @param userId 当前登录用户
     * @return 卡片详情或 null
     */
    @Override
    public XingceFeynmanCard selectCardByKp(Long knowledgePointId, Long userId)
    {
        XingceFeynmanCard card = feynmanCardMapper.selectByKpAndUser(knowledgePointId, userId);
        return card == null ? null : enrich(card);
    }

    /**
     * 新建卡片
     *
     * @param card 卡片
     * @param userId 当前登录用户
     * @return 保存后的卡片详情
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public XingceFeynmanCard saveCard(XingceFeynmanCard card, Long userId)
    {
        if (card.getKnowledgePointId() == null)
        {
            throw new ServiceException("请先选择这题考的是哪个知识点");
        }
        // ① 复述是硬门槛，② 卡壳点与 ③ 二次复述可空
        if (StringUtils.isEmpty(card.getMyExplanation()))
        {
            throw new ServiceException("第一次复述不能为空 —— 先用自己的话讲一遍，哪怕讲得不好");
        }
        XingceKnowledgePoint kp = assertLeaf(card.getKnowledgePointId());
        if (feynmanCardMapper.selectByKpAndUser(card.getKnowledgePointId(), userId) != null)
        {
            throw new ServiceException("「" + kp.getName() + "」已有卡片，请直接打开它复习，不要重复建卡");
        }

        String status = StringUtils.isEmpty(card.getStatus()) ? XingceFeynmanCard.STATUS_DRAFT : card.getStatus();
        int mastery = FeynmanScheduler.clampMastery(card.getMasteryLevel());
        validateExplanation(status, mastery, card.getSecondExplanation());

        Date now = DateUtils.getNowDate();
        card.setUserId(userId);
        card.setTitle(StringUtils.isEmpty(card.getTitle()) ? kp.getName() : card.getTitle());
        card.setStatus(status);
        card.setMasteryLevel(mastery);
        card.setSource(StringUtils.isEmpty(card.getSource()) ? XingceFeynmanCard.SOURCE_MANUAL : card.getSource());
        // 首次复述是基线；如果用户第一次就完成了二次复述，两次表达都应进入时间线。
        int reviewCount = StringUtils.isEmpty(card.getSecondExplanation()) ? 1 : 2;
        card.setReviewCount(reviewCount);
        card.setLastReviewTime(now);
        card.setNextReviewTime(FeynmanScheduler.nextReviewTime(status, mastery, card.getReviewCount(), now));
        card.setCreateTime(now);
        card.setUpdateTime(now);
        feynmanCardMapper.insertXingceFeynmanCard(card);

        insertReviewRow(card.getId(), userId, card.getMyExplanation(), card.getStuckPoints(),
                card.getStuckTags(), mastery, status, now);
        if (!StringUtils.isEmpty(card.getSecondExplanation()))
        {
            insertReviewRow(card.getId(), userId, card.getSecondExplanation(), card.getStuckPoints(),
                    card.getStuckTags(), mastery, status, now);
        }

        // 错题触发的卡：顺手把触发题挂到该知识点下，讲台下次就能拿它练兵
        if (XingceFeynmanCard.SOURCE_WRONG_BOOK.equals(card.getSource()) && card.getSourceQuestionId() != null)
        {
            XingceQuestionKp link = new XingceQuestionKp();
            link.setQuestionId(card.getSourceQuestionId());
            link.setKnowledgePointId(card.getKnowledgePointId());
            questionKpMapper.insertXingceQuestionKp(link);
        }
        return enrich(feynmanCardMapper.selectXingceFeynmanCardById(card.getId()));
    }

    /**
     * 修改卡片（不追加复习记录）
     *
     * @param card 卡片
     * @param userId 当前登录用户
     * @return 保存后的卡片详情
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public XingceFeynmanCard updateCard(XingceFeynmanCard card, Long userId)
    {
        XingceFeynmanCard existing = assertOwnedCard(card.getId(), userId);

        String status = StringUtils.isEmpty(card.getStatus()) ? existing.getStatus() : card.getStatus();
        int mastery = card.getMasteryLevel() == null
                ? FeynmanScheduler.clampMastery(existing.getMasteryLevel())
                : FeynmanScheduler.clampMastery(card.getMasteryLevel());
        String secondExplanation = StringUtils.isEmpty(card.getSecondExplanation())
                ? existing.getSecondExplanation() : card.getSecondExplanation();
        validateExplanation(status, mastery, secondExplanation);

        String myExplanation = StringUtils.isEmpty(card.getMyExplanation())
                ? existing.getMyExplanation() : card.getMyExplanation();
        if (StringUtils.isEmpty(myExplanation))
        {
            throw new ServiceException("第一次复述不能为空");
        }
        Date now = DateUtils.getNowDate();
        card.setUserId(userId);
        card.setTitle(StringUtils.isEmpty(card.getTitle()) ? existing.getTitle() : card.getTitle());
        card.setMyExplanation(myExplanation);
        card.setStatus(status);
        card.setMasteryLevel(mastery);
        card.setStuckPoints(card.getStuckPoints() == null ? existing.getStuckPoints() : card.getStuckPoints());
        card.setStuckTags(card.getStuckTags() == null ? existing.getStuckTags() : card.getStuckTags());
        card.setSecondExplanation(secondExplanation);
        // reviewCount 不因「编辑」而增加，它记录的是复习动作的次数
        card.setReviewCount(existing.getReviewCount());
        card.setLastReviewTime(existing.getLastReviewTime());
        // 修正错别字或补充说明不应无故推迟复习；只有状态/掌握度变化时才重排。
        boolean scheduleChanged = !status.equals(existing.getStatus())
                || mastery != FeynmanScheduler.clampMastery(existing.getMasteryLevel());
        card.setNextReviewTime(scheduleChanged
                ? FeynmanScheduler.nextReviewTime(status, mastery, existing.getReviewCount(), now)
                : existing.getNextReviewTime());
        card.setUpdateTime(now);
        feynmanCardMapper.updateXingceFeynmanCard(card);
        return enrich(feynmanCardMapper.selectXingceFeynmanCardById(card.getId()));
    }

    /**
     * 复习一次
     *
     * @param cardId 卡片ID
     * @param body 本次复习内容
     * @param userId 当前登录用户
     * @return 保存后的卡片详情
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public XingceFeynmanCard reviewCard(Long cardId, XingceFeynmanCard body, Long userId)
    {
        XingceFeynmanCard existing = assertOwnedCard(cardId, userId);

        String status = StringUtils.isEmpty(body.getStatus()) ? existing.getStatus() : body.getStatus();
        int mastery = FeynmanScheduler.clampMastery(body.getMasteryLevel());
        validateExplanation(status, mastery, body.getSecondExplanation());

        Date now = DateUtils.getNowDate();
        int reviewCount = (existing.getReviewCount() == null ? 0 : existing.getReviewCount()) + 1;

        // 本次复述写入时间线；卡片上的 secondExplanation 只保留最近一次，供列表展示
        insertReviewRow(cardId, userId, body.getSecondExplanation(), body.getStuckPoints(),
                body.getStuckTags(), mastery, status, now);

        XingceFeynmanCard update = new XingceFeynmanCard();
        update.setId(cardId);
        update.setTitle(existing.getTitle());
        update.setMyExplanation(existing.getMyExplanation());
        update.setSecondExplanation(body.getSecondExplanation());
        update.setStuckPoints(body.getStuckPoints());
        update.setStuckTags(body.getStuckTags());
        update.setStatus(status);
        update.setMasteryLevel(mastery);
        update.setReviewCount(reviewCount);
        update.setLastReviewTime(now);
        update.setNextReviewTime(FeynmanScheduler.nextReviewTime(status, mastery, reviewCount, now));
        update.setUpdateTime(now);
        feynmanCardMapper.updateXingceFeynmanCard(update);
        return enrich(feynmanCardMapper.selectXingceFeynmanCardById(cardId));
    }

    /**
     * 批量删除卡片（连同复习时间线）
     *
     * @param ids 需要删除的主键集合
     * @param userId 当前登录用户
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteByIds(Long[] ids, Long userId)
    {
        if (ids == null || ids.length == 0)
        {
            return 0;
        }
        for (Long id : ids)
        {
            assertOwnedCard(id, userId);
        }
        feynmanReviewMapper.deleteByCardIds(ids);
        return feynmanCardMapper.deleteXingceFeynmanCardByIds(ids);
    }

    // ==================== 私有方法 ====================

    /**
     * 补齐卡片详情：关联题目、复习时间线、知识点路径、逾期天数
     *
     * @param card 卡片
     * @return 补齐后的卡片
     */
    private XingceFeynmanCard enrich(XingceFeynmanCard card)
    {
        if (card == null)
        {
            return null;
        }
        card.setQuestions(questionMapper.selectQuestionsByKpId(
                card.getKnowledgePointId(), card.getSourceQuestionId(), RELATED_QUESTION_LIMIT));
        card.setReviewHistory(feynmanReviewMapper.selectReviewListByCardId(card.getId()));
        card.setKpPath(buildKpPath(card.getKnowledgePointId()));
        card.setOverdueDays(calcOverdueDays(card.getNextReviewTime()));
        return card;
    }

    /**
     * 拼知识点路径（如「判断推理 / 逻辑判断 / 削弱加强」）
     *
     * 知识点表只有 63 行公共大纲，一次全取在内存里拼路径，比在 SQL 里 find_in_set 自连接更省事也更清晰。
     *
     * @param kpId 知识点ID
     * @return 路径字符串；找不到节点返回 null
     */
    private String buildKpPath(Long kpId)
    {
        if (kpId == null)
        {
            return null;
        }
        List<XingceKnowledgePoint> all =
                knowledgePointMapper.selectXingceKnowledgePointList(new XingceKnowledgePoint());
        Map<Long, XingceKnowledgePoint> byId = all.stream()
                .collect(Collectors.toMap(XingceKnowledgePoint::getId, Function.identity(), (a, b) -> a));
        XingceKnowledgePoint node = byId.get(kpId);
        if (node == null)
        {
            return null;
        }
        List<String> names = new ArrayList<>();
        for (String idStr : node.getAncestors().split(","))
        {
            if ("0".equals(idStr) || idStr.isEmpty())
            {
                continue;
            }
            XingceKnowledgePoint parent = byId.get(Long.valueOf(idStr));
            if (parent != null)
            {
                names.add(parent.getName());
            }
        }
        names.add(node.getName());
        return String.join(" / ", names);
    }

    /**
     * 计算逾期天数（未逾期或未排期返回 0 / null）
     *
     * @param nextReviewTime 下次复习时间
     * @return 逾期天数
     */
    private Integer calcOverdueDays(Date nextReviewTime)
    {
        if (nextReviewTime == null)
        {
            return null;
        }
        long diff = System.currentTimeMillis() - nextReviewTime.getTime();
        return diff <= 0 ? 0 : (int) (diff / MILLIS_PER_DAY);
    }

    /**
     * 写入一行复习时间线
     *
     * @param cardId 卡片ID
     * @param userId 用户ID
     * @param explanationHtml 本次复述
     * @param stuckPoints 本次卡壳点
     * @param masteryLevel 本次掌握度
     * @param status 本次结束时的状态
     * @param reviewTime 复习时间
     */
    private void insertReviewRow(Long cardId, Long userId, String explanationHtml, String stuckPoints,
                                 String stuckTags, Integer masteryLevel, String status, Date reviewTime)
    {
        XingceFeynmanReview review = new XingceFeynmanReview();
        review.setCardId(cardId);
        review.setUserId(userId);
        review.setExplanationHtml(explanationHtml);
        review.setStuckPoints(stuckPoints);
        review.setStuckTags(stuckTags);
        review.setMasteryLevel(masteryLevel);
        review.setStatus(status);
        review.setReviewTime(reviewTime);
        feynmanReviewMapper.insertXingceFeynmanReview(review);
    }

    /**
     * 防自欺校验
     *
     * 说「讲清了」必须有二次复述做支撑，否则就是在骗自己。
     * 注意「卡壳」刻意不受此约束 —— 卡壳本身就是承认没讲完，逼它写二次复述反而会让人不敢标卡壳。
     *
     * @param status 状态
     * @param masteryLevel 掌握度
     * @param secondExplanation 二次复述
     */
    private void validateExplanation(String status, Integer masteryLevel, String secondExplanation)
    {
        boolean needSecond = XingceFeynmanCard.STATUS_MASTERED.equals(status)
                || (masteryLevel != null && masteryLevel >= MASTERY_NEED_SECOND_EXPLANATION);
        if (needSecond && StringUtils.isEmpty(secondExplanation))
        {
            throw new ServiceException("选「已掌握」或掌握度 4 分以上前，请先完成第 3 步的二次复述");
        }
    }

    /**
     * 校验目标知识点存在且是叶子（只有叶子可以建卡）
     *
     * @param knowledgePointId 知识点ID
     * @return 知识点
     */
    private XingceKnowledgePoint assertLeaf(Long knowledgePointId)
    {
        XingceKnowledgePoint kp = knowledgePointMapper.selectXingceKnowledgePointById(knowledgePointId);
        if (kp == null)
        {
            throw new ServiceException("知识点不存在");
        }
        if (knowledgePointMapper.countChildrenByParentId(knowledgePointId) > 0)
        {
            throw new ServiceException("「" + kp.getName() + "」是父节点，请选择具体的知识点（叶子节点）再建卡");
        }
        return kp;
    }

    /**
     * 校验卡片存在且属于当前用户
     *
     * @param cardId 卡片ID
     * @param userId 当前登录用户
     * @return 已有卡片
     */
    private XingceFeynmanCard assertOwnedCard(Long cardId, Long userId)
    {
        if (cardId == null)
        {
            throw new ServiceException("缺少卡片ID");
        }
        XingceFeynmanCard existing = feynmanCardMapper.selectXingceFeynmanCardById(cardId);
        if (existing == null)
        {
            throw new ServiceException("卡片不存在或已被删除");
        }
        if (!userId.equals(existing.getUserId()))
        {
            throw new ServiceException("无权操作他人的卡片");
        }
        return existing;
    }
}
