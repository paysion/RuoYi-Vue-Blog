package com.ruoyi.ai_chat.service.impl;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.ai_chat.domain.AiConfigProperties;
import com.ruoyi.ai_chat.service.IAiChatSessionService;
import com.ruoyi.common.utils.DateUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import com.ruoyi.ai_chat.mapper.AiChatMessageMapper;
import com.ruoyi.ai_chat.domain.AiChatMessage;

@Service
@RequiredArgsConstructor
public class AiChatMessageServiceImpl implements IAiChatSessionService.IAiChatMessageService
{
    private final AiChatMessageMapper aiChatMessageMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final AiConfigProperties aiConfig;

    @Override
    public AiChatMessage selectAiChatMessageByMessageId(Long messageId) {
        return aiChatMessageMapper.selectAiChatMessageByMessageId(messageId);
    }

    @Override
    public List<AiChatMessage> selectAiChatMessageList(AiChatMessage aiChatMessage) {
        return aiChatMessageMapper.selectAiChatMessageList(aiChatMessage);
    }

    @Override
    public int insertAiChatMessage(AiChatMessage aiChatMessage) {
        aiChatMessage.setCreateTime(DateUtils.getNowDate());
        return aiChatMessageMapper.insertAiChatMessage(aiChatMessage);
    }

    @Override
    public int updateAiChatMessage(AiChatMessage aiChatMessage) {
        return aiChatMessageMapper.updateAiChatMessage(aiChatMessage);
    }

    @Override
    public int deleteAiChatMessageByMessageIds(Long[] messageIds) {
        return aiChatMessageMapper.deleteAiChatMessageByMessageIds(messageIds);
    }

    @Override
    public int deleteAiChatMessageByMessageId(Long messageId) {
        return aiChatMessageMapper.deleteAiChatMessageByMessageId(messageId);
    }

    @Override
    public AiChatMessage saveAiChat(Long sessionid, long userid, String role, String content, int tokens) {
        AiChatMessage aiChatMessage = new AiChatMessage();
        aiChatMessage.setSessionId(sessionid);
        aiChatMessage.setUserId(userid);
        aiChatMessage.setRole(role);
        aiChatMessage.setContent(content);
        aiChatMessage.setTokens(tokens);
        aiChatMessage.setCreateTime(DateUtils.getNowDate());
        aiChatMessageMapper.insertAiChatMessage(aiChatMessage);
        return aiChatMessage;
    }

    @Override
    public List<AiChatMessage> getSessionChat(Long sessionId, Long userId) {
        return aiChatMessageMapper.selectBySessionAndUser(sessionId, userId);
    }

    @Override
    public void loadChatHistoryToRedis(Long userId, Long sessionId) {
        String key = String.format("ChatAI:user:%s:session:%s", userId, sessionId);
        if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(key))) {
            return;
        }
        List<AiChatMessage> messages = getSessionChat(sessionId, userId);
        if (messages == null || messages.isEmpty()) {
            return;
        }
        messages.sort(Comparator.comparing(AiChatMessage::getCreateTime));
        List<String> jsonList = messages.stream()
                .map(JSON::toJSONString)
                .collect(Collectors.toList());
        int ttlHours = aiConfig.getCache().getChatHistoryTtlHours();
        stringRedisTemplate.opsForList().rightPushAll(key, jsonList);
        stringRedisTemplate.expire(key, ttlHours, TimeUnit.HOURS);
    }

    public void saveChatMessage(Long userId, Long sessionId, String question,
                                 String answer, Integer status) {
        AiChatMessage msg = saveAiChat(sessionId, userId, question, answer, status);
        String key = String.format("ChatAI:user:%s:session:%s", userId, sessionId);
        stringRedisTemplate.opsForList().rightPush(key, JSON.toJSONString(msg));
        int ttlHours = aiConfig.getCache().getChatHistoryTtlHours();
        stringRedisTemplate.expire(key, ttlHours, TimeUnit.HOURS);
    }
}
