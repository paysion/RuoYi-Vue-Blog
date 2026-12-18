package com.ruoyi.study.xingce.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.study.xingce.domain.XingceSpecialQuestion;
import com.ruoyi.study.xingce.domain.XingceSpecialTopic;

/**
 * 行测专项专题资料库 Mapper
 *
 * @author ruoyi
 */
@Mapper
public interface XingceSpecialMapper
{
    /** 查询全部专题（按模块、专题顺序） */
    List<XingceSpecialTopic> selectSpecialTopicList();

    /** 按ID查询专题 */
    XingceSpecialTopic selectSpecialTopicById(@Param("id") String id);

    /** 按专题及筛选条件查询题目（PageHelper 物理分页） */
    List<XingceSpecialQuestion> selectSpecialQuestionList(@Param("topicId") String topicId,
                                                         @Param("keyword") String keyword,
                                                         @Param("year") String year,
                                                         @Param("region") String region);

    /** 查询某专题可选年份 */
    List<String> selectSpecialYearsByTopic(@Param("topicId") String topicId);

    /** 查询某专题可选地区 */
    List<String> selectSpecialRegionsByTopic(@Param("topicId") String topicId);

    /** 全库关键词命中：每个专题只取一条代表题，用于专题卡片摘要 */
    List<XingceSpecialQuestion> selectSpecialSearchMatches(@Param("keyword") String keyword,
                                                          @Param("limit") int limit);

    /** 全库收录试卷数 */
    int countSpecialPapers();

    /** 全库收录题目数 */
    int countSpecialQuestions();

    /** 全库年份列表 */
    List<String> selectSpecialYears();
}
