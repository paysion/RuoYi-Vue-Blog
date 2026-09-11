package com.ruoyi.blog_people_daily.mapper;

import java.util.Date;
import java.util.List;
import com.ruoyi.blog_people_daily.domain.BlogPeopleAnnotation;
import com.ruoyi.blog_people_daily.domain.vo.AnnotationNoteVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;


/**
 * 人民时评批注 数据层
 *
 * @author ruoyi
 */
@Mapper
public interface BlogPeopleAnnotationMapper
{
    /** 查询某用户对某模块某文章的批注列表（按 sort_order） */
    public List<BlogPeopleAnnotation> selectAnnotationList(@Param("module") String module, @Param("articleId") Long articleId, @Param("userId") Long userId);

    /** 新增批注（自增主键回写 id） */
    public int insertAnnotation(BlogPeopleAnnotation annotation);

    /** 更新批注（校验归属） */
    public int updateAnnotation(BlogPeopleAnnotation annotation);

    /** 删除批注（校验归属） */
    public int deleteAnnotation(Long id, Long userId);

    /** 删除过期文章关联的批注 */
    public int deleteAnnotationByExpiredArticle(Date cutoff);

    /** 查询当前用户全部批注（join 文章标题/发布时间，供我的笔记汇总） */
    public List<AnnotationNoteVO> selectAnnotationSummary(Long userId);
}
