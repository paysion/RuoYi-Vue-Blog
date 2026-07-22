package com.ruoyi.ai_chat.service.impl;

import java.util.Date;
import java.util.List;

import com.ruoyi.common.utils.DateUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.ruoyi.ai_chat.mapper.AiChatSessionMapper;
import com.ruoyi.ai_chat.domain.AiChatSession;
import com.ruoyi.ai_chat.service.IAiChatSessionService;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AiChatSessionServiceImpl implements IAiChatSessionService
{
    private final AiChatSessionMapper aiChatSessionMapper;

    @Override
    public AiChatSession selectAiChatSessionBySessionId(Long sessionId) {
        return aiChatSessionMapper.selectAiChatSessionBySessionId(sessionId);
    }

    @Override
    public List<AiChatSession> selectAiChatSessionList(AiChatSession aiChatSession) {
        return aiChatSessionMapper.selectAiChatSessionList(aiChatSession);
    }

    @Override
    public int insertAiChatSession(AiChatSession aiChatSession) {
        aiChatSession.setCreateTime(DateUtils.getNowDate());
        return aiChatSessionMapper.insertAiChatSession(aiChatSession);
    }

    @Override
    public int updateAiChatSession(AiChatSession aiChatSession) {
        aiChatSession.setUpdateTime(DateUtils.getNowDate());
        return aiChatSessionMapper.updateAiChatSession(aiChatSession);
    }

    @Override
    public int deleteAiChatSessionBySessionIds(Long[] sessionIds) {
        return aiChatSessionMapper.deleteAiChatSessionBySessionIds(sessionIds);
    }

    @Override
    public int deleteAiChatSessionBySessionId(Long sessionId) {
        return aiChatSessionMapper.deleteAiChatSessionBySessionId(sessionId);
    }

    @Override
    public AiChatSession saveSession(Long userId, String question) {
        Long personalityId = aiChatSessionMapper.selectPersonalityIdByUserId(userId);
        AiChatSession session = new AiChatSession();
        session.setUserId(userId);
        session.setSessionName(question.length() > 50 ? question.substring(0, 10) : question);
        session.setPersonalityId(personalityId);
        session.setCreateTime(DateUtils.getNowDate());
        aiChatSessionMapper.insertAiChatSession(session);
        return session;
    }

    @Override
    public List<AiChatSession> getSession(Long userId) {
        return aiChatSessionMapper.selectAiChatSessionList(new AiChatSession() {{
            setUserId(userId);
            setStatus("0");
        }});
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean softDeleteSession(Long sessionId, Long userId) {
        AiChatSession session = aiChatSessionMapper.selectAiChatSessionBySessionId(sessionId);
        if (session == null || !session.getUserId().equals(userId)) {
            return false;
        }
        session.setStatus("1");
        session.setUpdateTime(new Date());
        return aiChatSessionMapper.updateAiChatSession(session) > 0;
    }
}
