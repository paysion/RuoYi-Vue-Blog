package com.ruoyi.blog_people_daily.mapper;

import java.util.Date;
import java.util.List;
import com.ruoyi.blog_people_daily.domain.BlogPeopleDaily;

/**
 * 人民日报时评 数据层
 *
 * @author ruoyi
 */
public interface BlogPeopleDailyMapper
{
    /** 查询人民日报时评列表（按 publish_time 倒序） */
    public List<BlogPeopleDaily> selectBlogPeopleDailyList(BlogPeopleDaily query);

    /** 按ID查询人民日报时评 */
    public BlogPeopleDaily selectBlogPeopleDailyById(Long id);

    /** 按 source_url 统计（去重预检） */
    public int selectCountBySourceUrl(String sourceUrl);

    /** 新增人民日报时评（自增主键回写 id） */
    public int insertBlogPeopleDaily(BlogPeopleDaily article);

    /** 阅读数 +1 */
    public int incrViewCount(Long id);

    /** 按 publish_time 删除过期文章（早于 cutoff） */
    public int deleteExpiredDaily(Date cutoff);
}
