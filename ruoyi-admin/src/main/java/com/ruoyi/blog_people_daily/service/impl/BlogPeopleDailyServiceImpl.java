package com.ruoyi.blog_people_daily.service.impl;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.blog_people_daily.domain.BlogPeopleDaily;
import com.ruoyi.blog_people_daily.mapper.BlogPeopleAnnotationMapper;
import com.ruoyi.blog_people_daily.mapper.BlogPeopleDailyMapper;
import com.ruoyi.blog_people_daily.mapper.BlogPeopleMarkerMapper;
import com.ruoyi.blog_people_daily.service.IBlogPeopleDailyService;
import com.ruoyi.common.utils.DateUtils;

/**
 * 人民日报时评 服务实现
 *
 * @author ruoyi
 */
@Service
public class BlogPeopleDailyServiceImpl implements IBlogPeopleDailyService
{
    private static final Logger log = LoggerFactory.getLogger(BlogPeopleDailyServiceImpl.class);

    @Autowired
    private BlogPeopleDailyMapper blogPeopleDailyMapper;

    @Autowired
    private BlogPeopleMarkerMapper markerMapper;

    @Autowired
    private BlogPeopleAnnotationMapper annotationMapper;

    /**
     * 查询人民日报时评列表
     */
    @Override
    public List<BlogPeopleDaily> selectBlogPeopleDailyList(BlogPeopleDaily query)
    {
        return blogPeopleDailyMapper.selectBlogPeopleDailyList(query);
    }

    /**
     * 按ID查询人民日报时评（阅读数+1）
     */
    @Override
    public BlogPeopleDaily selectBlogPeopleDailyById(Long id)
    {
        blogPeopleDailyMapper.incrViewCount(id);
        return blogPeopleDailyMapper.selectBlogPeopleDailyById(id);
    }

    /**
     * 按 source_url 去重新增：预检 + 唯一索引兜底
     */
    @Override
    public int insertIfAbsent(BlogPeopleDaily article)
    {
        if (blogPeopleDailyMapper.selectCountBySourceUrl(article.getSourceUrl()) > 0)
        {
            return 0;
        }
        article.setFetchTime(DateUtils.getNowDate());
        article.setCreateTime(DateUtils.getNowDate());
        return blogPeopleDailyMapper.insertBlogPeopleDaily(article);
    }

    /**
     * 归档文章（永久保留，不受过期清理影响）
     */
    @Override
    public int archiveDaily(Long id)
    {
        return blogPeopleDailyMapper.updateArchived(id, "1");
    }

    /**
     * 取消归档文章
     */
    @Override
    public int unarchiveDaily(Long id)
    {
        return blogPeopleDailyMapper.updateArchived(id, "0");
    }

    /**
     * 过期清理：删除 publish_time 早于一年前且未归档的文章及其标记/批注，返回删除文章数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int purgeExpired()
    {
        // 一年前同一天 00:00（publish_time 为 NULL 的行不会被清，当前 RSS 稳定带 pubDate，暂不处理）
        Date cutoff = DateUtils.toDate(LocalDate.now().minusYears(1));
        int markers = markerMapper.deleteMarkerByExpiredArticle(cutoff);
        int annotations = annotationMapper.deleteAnnotationByExpiredArticle(cutoff);
        int daily = blogPeopleDailyMapper.deleteExpiredDaily(cutoff);
        log.info("[人民时评] 过期清理完成：marker={}, annotation={}, daily={}, cutoff={}",
                markers, annotations, daily, DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, cutoff));
        return daily;
    }
}
