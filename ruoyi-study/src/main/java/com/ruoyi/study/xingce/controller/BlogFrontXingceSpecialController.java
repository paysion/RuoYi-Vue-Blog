package com.ruoyi.study.xingce.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.study.xingce.domain.XingceSpecialQuestion;
import com.ruoyi.study.xingce.domain.XingceSpecialTopic;
import com.ruoyi.study.xingce.service.IXingceSpecialService;

/**
 * 行测专项专题资料库 前台接口（免登录）
 *
 * 定位是查阅型题库/资料库：不提供作答提交、判分、计时与进度回写；
 * 题目答案与官方解析随题目返回，由前端默认折叠、单题展开。
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/blog/xingce/special")
public class BlogFrontXingceSpecialController extends BaseController
{
    @Autowired
    private IXingceSpecialService xingceSpecialService;

    /**
     * 专题库总览：72套/8418题等统计、6大模块和22个专题
     */
    @Anonymous
    @GetMapping("/overview")
    public AjaxResult overview()
    {
        return success(xingceSpecialService.selectSpecialOverview());
    }

    /**
     * 首页关键词检索：返回命中的专题及一条代表题摘要
     */
    @Anonymous
    @GetMapping("/search")
    public AjaxResult search(@RequestParam(defaultValue = "") String keyword,
                             @RequestParam(defaultValue = "22") Integer limit)
    {
        List<XingceSpecialQuestion> rows = xingceSpecialService.searchSpecialQuestions(keyword, limit == null ? 22 : limit);
        List<Map<String, Object>> compactRows = new ArrayList<>();
        for (XingceSpecialQuestion row : rows)
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", row.getId());
            item.put("topicId", row.getTopicId());
            item.put("topicName", row.getTopicName());
            item.put("year", row.getYear());
            item.put("region", row.getRegion());
            item.put("paperTitle", row.getPaperTitle());
            item.put("stem", row.getStem());
            compactRows.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", compactRows);
        return AjaxResult.success(result);
    }

    /**
     * 某专题题目列表（分页），返回年份/地区筛选项、同模块专题与总题数
     */
    @Anonymous
    @GetMapping("/topics/{topicId}/questions")
    public AjaxResult topicQuestions(@PathVariable String topicId,
                                     @RequestParam(defaultValue = "") String keyword,
                                     @RequestParam(defaultValue = "") String year,
                                     @RequestParam(defaultValue = "") String region,
                                     @RequestParam(defaultValue = "1") Integer pageNum,
                                     @RequestParam(defaultValue = "10") Integer pageSize)
    {
        XingceSpecialTopic topic = xingceSpecialService.selectSpecialTopicById(topicId);
        if (topic == null)
        {
            return error("专题不存在");
        }

        int safePageNum = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int safePageSize = pageSize == null ? 10 : Math.max(1, Math.min(pageSize, 30));
        PageHelper.startPage(safePageNum, safePageSize);
        List<XingceSpecialQuestion> list = xingceSpecialService.selectSpecialQuestionList(
                topicId, keyword, year, region);
        PageInfo<XingceSpecialQuestion> page = new PageInfo<>(list);

        List<XingceSpecialTopic> siblings = new ArrayList<>();
        for (XingceSpecialTopic item : xingceSpecialService.selectSpecialTopicList())
        {
            if (topic.getModuleKey() != null && topic.getModuleKey().equals(item.getModuleKey()))
            {
                siblings.add(item);
            }
        }

        List<String> years = xingceSpecialService.selectSpecialYears(topicId);
        List<String> regions = xingceSpecialService.selectSpecialRegions(topicId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("topic", topic);
        result.put("siblings", siblings);
        result.put("filters", buildFilters(years, regions));
        result.put("rows", page.getList());
        result.put("total", page.getTotal());
        result.put("pageNum", page.getPageNum());
        result.put("pageSize", page.getPageSize());
        result.put("pages", page.getPages());
        return AjaxResult.success(result);
    }

    private Map<String, Object> buildFilters(List<String> years, List<String> regions)
    {
        Map<String, Object> filters = new LinkedHashMap<>();
        filters.put("years", years);
        filters.put("regions", regions);
        return filters;
    }
}
