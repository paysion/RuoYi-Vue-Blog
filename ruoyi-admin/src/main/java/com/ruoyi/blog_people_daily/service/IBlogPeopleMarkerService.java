package com.ruoyi.blog_people_daily.service;

import java.util.List;
import com.ruoyi.blog_people_daily.domain.BlogPeopleMarker;
import com.ruoyi.blog_people_daily.domain.vo.MarkerNoteVO;

/**
 * 人民时评正文标记 服务层
 *
 * @author ruoyi
 */
public interface IBlogPeopleMarkerService
{
    /** 查询某用户对某模块某文章的标记列表（module：renmin人民时评 / shenlun_paper申论真题） */
    public List<BlogPeopleMarker> selectMarkerList(String module, Long articleId, Long userId);

    /** 新增标记 */
    public int insertMarker(BlogPeopleMarker marker);

    /** 删除标记（校验归属） */
    public int deleteMarker(Long id, Long userId);

    /** 查询当前用户全部标记（join 文章标题/发布时间，供我的笔记汇总） */
    public List<MarkerNoteVO> selectMarkerSummary(Long userId);
}
