package com.ruoyi.study.xingce.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.study.xingce.domain.XingceSpecialQuestion;
import com.ruoyi.study.xingce.domain.XingceSpecialTopic;
import com.ruoyi.study.xingce.mapper.XingceSpecialMapper;
import com.ruoyi.study.xingce.service.IXingceSpecialService;

/**
 * 行测专项专题资料库服务实现
 *
 * @author ruoyi
 */
@Service
public class XingceSpecialServiceImpl implements IXingceSpecialService
{
    @Autowired
    private XingceSpecialMapper xingceSpecialMapper;

    @Override
    public Map<String, Object> selectSpecialOverview()
    {
        List<XingceSpecialTopic> topics = xingceSpecialMapper.selectSpecialTopicList();
        Map<String, Map<String, Object>> moduleMap = new LinkedHashMap<>();
        for (XingceSpecialTopic topic : topics)
        {
            Map<String, Object> module = moduleMap.get(topic.getModuleKey());
            if (module == null)
            {
                module = new LinkedHashMap<>();
                module.put("id", topic.getModuleKey());
                module.put("name", topic.getModuleName());
                module.put("shortName", topic.getModuleShort());
                module.put("description", topic.getModuleDescription());
                module.put("accent", topic.getAccent());
                module.put("tint", topic.getTint());
                module.put("icon", topic.getIcon());
                module.put("sort", topic.getModuleSort());
                module.put("total", 0L);
                module.put("topicCount", 0);
                module.put("topics", new ArrayList<XingceSpecialTopic>());
                moduleMap.put(topic.getModuleKey(), module);
            }
            @SuppressWarnings("unchecked")
            List<XingceSpecialTopic> moduleTopics = (List<XingceSpecialTopic>) module.get("topics");
            moduleTopics.add(topic);
            module.put("total", ((Number) module.get("total")).longValue()
                    + (topic.getQuestionCount() == null ? 0L : topic.getQuestionCount()));
            module.put("topicCount", ((Number) module.get("topicCount")).intValue() + 1);
        }

        List<String> years = xingceSpecialMapper.selectSpecialYears();
        String yearRange = years.isEmpty() ? "" : years.get(0) + "–" + years.get(years.size() - 1);
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("papers", xingceSpecialMapper.countSpecialPapers());
        stats.put("questions", xingceSpecialMapper.countSpecialQuestions());
        stats.put("modules", moduleMap.size());
        stats.put("topics", topics.size());
        stats.put("years", yearRange);
        stats.put("yearOptions", years);

        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("stats", stats);
        overview.put("modules", new ArrayList<>(moduleMap.values()));
        overview.put("topics", topics);
        return overview;
    }

    @Override
    public XingceSpecialTopic selectSpecialTopicById(String id)
    {
        return xingceSpecialMapper.selectSpecialTopicById(id);
    }

    @Override
    public List<XingceSpecialTopic> selectSpecialTopicList()
    {
        return xingceSpecialMapper.selectSpecialTopicList();
    }

    @Override
    public List<XingceSpecialQuestion> selectSpecialQuestionList(String topicId, String keyword, String year, String region)
    {
        return xingceSpecialMapper.selectSpecialQuestionList(topicId, normalize(keyword), normalize(year), normalize(region));
    }

    @Override
    public List<String> selectSpecialYears(String topicId)
    {
        return xingceSpecialMapper.selectSpecialYearsByTopic(topicId);
    }

    @Override
    public List<String> selectSpecialRegions(String topicId)
    {
        return xingceSpecialMapper.selectSpecialRegionsByTopic(topicId);
    }

    @Override
    public List<XingceSpecialQuestion> searchSpecialQuestions(String keyword, int limit)
    {
        String normalized = normalize(keyword);
        if (StringUtils.isEmpty(normalized))
        {
            return new ArrayList<>();
        }
        int safeLimit = Math.max(1, Math.min(limit, 50));
        return xingceSpecialMapper.selectSpecialSearchMatches(normalized, safeLimit);
    }

    private String normalize(String value)
    {
        return value == null ? null : value.trim();
    }
}
