package com.ruoyi.blog_people_daily.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.blog_people_daily.domain.BlogPeopleMarker;
import com.ruoyi.blog_people_daily.domain.vo.MarkerNoteVO;
import com.ruoyi.blog_people_daily.mapper.BlogPeopleMarkerMapper;
import com.ruoyi.blog_people_daily.service.IBlogPeopleMarkerService;
import com.ruoyi.common.utils.DateUtils;

/**
 * 人民时评正文标记 服务实现
 *
 * @author ruoyi
 */
@Service
public class BlogPeopleMarkerServiceImpl implements IBlogPeopleMarkerService
{
    @Autowired
    private BlogPeopleMarkerMapper markerMapper;

    /**
     * 查询某用户对某模块某文章的标记列表
     */
    @Override
    public List<BlogPeopleMarker> selectMarkerList(String module, Long articleId, Long userId)
    {
        return markerMapper.selectMarkerList(module, articleId, userId);
    }

    /**
     * 新增标记（module 为空时兜底为人民时评）
     */
    @Override
    public int insertMarker(BlogPeopleMarker marker)
    {
        if (marker.getModule() == null || marker.getModule().isEmpty())
        {
            marker.setModule("renmin");
        }
        marker.setCreateTime(DateUtils.getNowDate());
        return markerMapper.insertMarker(marker);
    }

    /**
     * 删除标记（校验归属）
     */
    @Override
    public int deleteMarker(Long id, Long userId)
    {
        return markerMapper.deleteMarker(id, userId);
    }

    /**
     * 查询当前用户全部标记（供我的笔记汇总）
     */
    @Override
    public List<MarkerNoteVO> selectMarkerSummary(Long userId)
    {
        return markerMapper.selectMarkerSummary(userId);
    }
}
