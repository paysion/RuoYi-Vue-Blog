package com.ruoyi.blog_people_daily.domain.vo;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 我的笔记汇总（批注按 tag 分组 + 标记按 mark_type 分组）
 *
 * @author ruoyi
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class NoteSummaryVO
{
    /** 批注分组（按语义标签） */
    private List<AnnotationGroup> annotations;

    /** 标记分组（按标记类型） */
    private List<MarkerGroup> markers;

    /** 批注分组 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AnnotationGroup
    {
        /** 语义标签 */
        private String tag;

        /** 该标签下的批注 */
        private List<AnnotationNoteVO> items;
    }

    /** 标记分组 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class MarkerGroup
    {
        /** 标记类型 */
        private String markType;

        /** 该类型下的标记 */
        private List<MarkerNoteVO> items;
    }
}
