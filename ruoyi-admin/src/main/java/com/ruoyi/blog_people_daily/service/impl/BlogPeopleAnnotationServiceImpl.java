package com.ruoyi.blog_people_daily.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.blog_people_daily.domain.BlogPeopleAnnotation;
import com.ruoyi.blog_people_daily.domain.vo.AnnotationNoteVO;
import com.ruoyi.blog_people_daily.mapper.BlogPeopleAnnotationMapper;
import com.ruoyi.blog_people_daily.service.IBlogPeopleAnnotationService;
import com.ruoyi.common.utils.DateUtils;

/**
 * 人民时评批注 服务实现
 *
 * @author ruoyi
 */
@Service
public class BlogPeopleAnnotationServiceImpl implements IBlogPeopleAnnotationService
{
    @Autowired
    private BlogPeopleAnnotationMapper annotationMapper;

    /**
     * 查询某用户对某文章的批注列表
     */
    @Override
    public List<BlogPeopleAnnotation> selectAnnotationList(Long articleId, Long userId)
    {
        return annotationMapper.selectAnnotationList(articleId, userId);
    }

    /**
     * 新增批注
     */
    @Override
    public int insertAnnotation(BlogPeopleAnnotation annotation)
    {
        annotation.setCreateTime(DateUtils.getNowDate());
        return annotationMapper.insertAnnotation(annotation);
    }

    /**
     * 更新批注（校验归属）
     */
    @Override
    public int updateAnnotation(BlogPeopleAnnotation annotation)
    {
        annotation.setUpdateTime(DateUtils.getNowDate());
        return annotationMapper.updateAnnotation(annotation);
    }

    /**
     * 删除批注（校验归属）
     */
    @Override
    public int deleteAnnotation(Long id, Long userId)
    {
        return annotationMapper.deleteAnnotation(id, userId);
    }

    /**
     * 查询当前用户全部批注（供我的笔记汇总）
     */
    @Override
    public List<AnnotationNoteVO> selectAnnotationSummary(Long userId)
    {
        return annotationMapper.selectAnnotationSummary(userId);
    }
}
