package com.ruoyi.study.xingce.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.study.xingce.domain.XingceSpecialQuestion;
import com.ruoyi.study.xingce.domain.XingceSpecialTopic;

/**
 * 行测专项专题资料库服务层
 *
 * @author ruoyi
 */
public interface IXingceSpecialService
{
    /** 专题库首页总览：统计 + 模块分组 + 专题列表 */
    Map<String, Object> selectSpecialOverview();

    /** 按ID查询专题 */
    XingceSpecialTopic selectSpecialTopicById(String id);

    /** 查询全部专题 */
    List<XingceSpecialTopic> selectSpecialTopicList();

    /** 按专题查询题目 */
    List<XingceSpecialQuestion> selectSpecialQuestionList(String topicId, String keyword, String year, String region);

    /** 某专题可选年份 */
    List<String> selectSpecialYears(String topicId);

    /** 某专题可选地区 */
    List<String> selectSpecialRegions(String topicId);

    /** 首页关键词检索命中的代表题（每个专题最多一条） */
    List<XingceSpecialQuestion> searchSpecialQuestions(String keyword, int limit);
}
