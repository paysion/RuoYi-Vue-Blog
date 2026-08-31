package com.ruoyi.blog_people_daily.mapper;

import java.util.Date;
import java.util.List;
import com.ruoyi.blog_people_daily.domain.BlogPeopleDaily;
import org.apache.ibatis.annotations.Mapper;

/**
 * 人民日报时评 数据层
 *
 * @author ruoyi
 */
@Mapper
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

    /** 设置归档标记（1归档 0取消归档） */
    public int updateArchived(Long id, String archived);

    /** 按 publish_time 删除过期未归档文章（早于 cutoff） */
    public int deleteExpiredDaily(Date cutoff);
}
