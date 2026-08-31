package com.ruoyi.blog_people_daily.controller;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.blog_people_daily.domain.vo.AnnotationNoteVO;
import com.ruoyi.blog_people_daily.domain.vo.MarkerNoteVO;
import com.ruoyi.blog_people_daily.domain.vo.NoteSummaryVO;
import com.ruoyi.blog_people_daily.service.IBlogPeopleAnnotationService;
import com.ruoyi.blog_people_daily.service.IBlogPeopleMarkerService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 人民时评 我的笔记 前台接口（登录可见，按 user 私有汇总）
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/blog/renmin/note")
public class BlogFrontPeopleNoteController extends BaseController
{
    /** 批注语义标签固定顺序（与图例一致） */
    private static final List<String> TAG_ORDER = Arrays.asList("point", "issue", "evidence", "reason", "meaning", "quote");

    /** 标记类型固定顺序 */
    private static final List<String> MARK_TYPE_ORDER = Arrays.asList(
            "bold", "underline", "wavy",
            "highlight-point", "highlight-issue", "highlight-evidence",
            "highlight-reason", "highlight-meaning", "highlight-quote");

    @Autowired
    private IBlogPeopleAnnotationService annotationService;

    @Autowired
    private IBlogPeopleMarkerService markerService;

    /**
     * 我的笔记汇总：当前用户的批注（按 tag 分组）+ 标记（按 mark_type 分组）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/summary")
    public AjaxResult summary()
    {
        Long userId = SecurityUtils.getUserId();
        List<AnnotationNoteVO> annotations = annotationService.selectAnnotationSummary(userId);
        List<MarkerNoteVO> markers = markerService.selectMarkerSummary(userId);

        NoteSummaryVO vo = new NoteSummaryVO();
        vo.setAnnotations(groupAnnotations(annotations));
        vo.setMarkers(groupMarkers(markers));
        return success(vo);
    }

    /**
     * 批注按 tag 分组（保持图例顺序，跳过空组）
     */
    private List<NoteSummaryVO.AnnotationGroup> groupAnnotations(List<AnnotationNoteVO> list)
    {
        Map<String, List<AnnotationNoteVO>> byTag = new LinkedHashMap<>();
        for (String tag : TAG_ORDER)
        {
            byTag.put(tag, new ArrayList<>());
        }
        for (AnnotationNoteVO item : list)
        {
            String tag = item.getTag() == null ? "quote" : item.getTag();
            byTag.computeIfAbsent(tag, k -> new ArrayList<>()).add(item);
        }
        List<NoteSummaryVO.AnnotationGroup> groups = new ArrayList<>();
        for (Map.Entry<String, List<AnnotationNoteVO>> e : byTag.entrySet())
        {
            if (e.getValue().isEmpty())
            {
                continue;
            }
            groups.add(new NoteSummaryVO.AnnotationGroup(e.getKey(), e.getValue()));
        }
        return groups;
    }

    /**
     * 标记按 mark_type 分组（保持固定顺序，跳过空组）
     */
    private List<NoteSummaryVO.MarkerGroup> groupMarkers(List<MarkerNoteVO> list)
    {
        Map<String, List<MarkerNoteVO>> byType = new LinkedHashMap<>();
        for (String type : MARK_TYPE_ORDER)
        {
            byType.put(type, new ArrayList<>());
        }
        for (MarkerNoteVO item : list)
        {
            String type = item.getMarkType() == null ? "highlight-quote" : item.getMarkType();
            byType.computeIfAbsent(type, k -> new ArrayList<>()).add(item);
        }
        List<NoteSummaryVO.MarkerGroup> groups = new ArrayList<>();
        for (Map.Entry<String, List<MarkerNoteVO>> e : byType.entrySet())
        {
            if (e.getValue().isEmpty())
            {
                continue;
            }
            groups.add(new NoteSummaryVO.MarkerGroup(e.getKey(), e.getValue()));
        }
        return groups;
    }
}
