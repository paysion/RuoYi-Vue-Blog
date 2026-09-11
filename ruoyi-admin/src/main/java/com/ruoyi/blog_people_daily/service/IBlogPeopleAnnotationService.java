package com.ruoyi.blog_people_daily.service;

import java.util.List;
import com.ruoyi.blog_people_daily.domain.BlogPeopleAnnotation;
import com.ruoyi.blog_people_daily.domain.vo.AnnotationNoteVO;

/**
 * 人民时评批注 服务层
 *
 * @author ruoyi
 */
public interface IBlogPeopleAnnotationService
{
    /** 查询某用户对某模块某文章的批注列表（module：renmin人民时评 / shenlun_paper申论真题） */
    public List<BlogPeopleAnnotation> selectAnnotationList(String module, Long articleId, Long userId);

    /** 新增批注 */
    public int insertAnnotation(BlogPeopleAnnotation annotation);

    /** 更新批注（校验归属） */
    public int updateAnnotation(BlogPeopleAnnotation annotation);

    /** 删除批注（校验归属） */
    public int deleteAnnotation(Long id, Long userId);

    /** 查询当前用户全部批注（join 文章标题/发布时间，供我的笔记汇总） */
    public List<AnnotationNoteVO> selectAnnotationSummary(Long userId);
}
