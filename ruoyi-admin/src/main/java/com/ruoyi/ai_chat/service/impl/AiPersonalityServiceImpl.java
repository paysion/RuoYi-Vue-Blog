package com.ruoyi.ai_chat.service.impl;

import java.util.*;
import java.util.concurrent.TimeUnit;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.ai_chat.domain.AiConfigProperties;
import com.ruoyi.ai_chat.service.*;
import com.ruoyi.common.utils.DateUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import com.ruoyi.ai_chat.mapper.AiPersonalityMapper;
import com.ruoyi.ai_chat.domain.AiPersonality;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiPersonalityServiceImpl implements IAiPersonalityService
{
    private final AiPersonalityMapper aiPersonalityMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final AiConfigProperties aiConfig;

    @Override
    public void loadPersonalityToRedis(Long userId) {
        String key = "personality:user:" + userId;
        if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(key))) {
            return;
        }
        AiPersonality personality = aiPersonalityMapper.selectActiveByUserId(userId);
        if (personality == null) {
            personality = aiPersonalityMapper.selectDefault();
        }
        if (personality != null) {
            int ttlHours = aiConfig.getCache().getPersonalityTtlHours();
            stringRedisTemplate.opsForValue().set(key, JSON.toJSONString(personality),
                    ttlHours, TimeUnit.HOURS);
        }
    }

    @Override
    public AiPersonality selectAiPersonalityByPersonalityId(Long personalityId) {
        return aiPersonalityMapper.selectAiPersonalityByPersonalityId(personalityId);
    }

    @Override
    public List<AiPersonality> selectAiPersonalityList(AiPersonality aiPersonality) {
        return aiPersonalityMapper.selectAiPersonalityList(aiPersonality);
    }

    @Override
    public int insertAiPersonality(AiPersonality aiPersonality) {
        aiPersonality.setCreateTime(DateUtils.getNowDate());
        return aiPersonalityMapper.insertAiPersonality(aiPersonality);
    }

    @Override
    public int updateAiPersonality(AiPersonality aiPersonality) {
        aiPersonality.setUpdateTime(DateUtils.getNowDate());
        return aiPersonalityMapper.updateAiPersonality(aiPersonality);
    }

    @Override
    public int deleteAiPersonalityByPersonalityIds(Long[] personalityIds) {
        return aiPersonalityMapper.deleteAiPersonalityByPersonalityIds(personalityIds);
    }

    @Override
    public int deleteAiPersonalityByPersonalityId(Long personalityId) {
        return aiPersonalityMapper.deleteAiPersonalityByPersonalityId(personalityId);
    }
}
