package com.ruoyi.blog_people_daily.mapper;

import java.util.Date;
import java.util.List;
import com.ruoyi.blog_people_daily.domain.BlogPeopleMarker;
import com.ruoyi.blog_people_daily.domain.vo.MarkerNoteVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 人民时评正文标记 数据层
 *
 * @author ruoyi
 */
@Mapper
public interface BlogPeopleMarkerMapper
{
    /** 查询某用户对某模块某文章的标记列表（按偏移排序） */
    public List<BlogPeopleMarker> selectMarkerList(@Param("module") String module, @Param("articleId") Long articleId, @Param("userId") Long userId);

    /** 新增标记（自增主键回写 id） */
    public int insertMarker(BlogPeopleMarker marker);

    /** 删除标记（校验归属） */
    public int deleteMarker(Long id, Long userId);

    /** 删除过期文章关联的正文标记 */
    public int deleteMarkerByExpiredArticle(Date cutoff);

    /** 查询当前用户全部标记（join 文章标题/发布时间，供我的笔记汇总） */
    public List<MarkerNoteVO> selectMarkerSummary(Long userId);
}
