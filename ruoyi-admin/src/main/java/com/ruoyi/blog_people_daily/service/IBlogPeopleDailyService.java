package com.ruoyi.blog_people_daily.service;

import java.util.List;
import com.ruoyi.blog_people_daily.domain.BlogPeopleDaily;

/**
 * 人民日报时评 服务层
 *
 * @author ruoyi
 */
public interface IBlogPeopleDailyService
{
    /** 查询人民日报时评列表 */
    public List<BlogPeopleDaily> selectBlogPeopleDailyList(BlogPeopleDaily query);

    /** 按ID查询人民日报时评（含阅读数+1） */
    public BlogPeopleDaily selectBlogPeopleDailyById(Long id);

    /** 按 source_url 去重新增：已存在返回0，不存在则入库返回1 */
    public int insertIfAbsent(BlogPeopleDaily article);

    /** 月度清理：删除 publish_time 早于本月1号的文章及其标记/批注，返回删除文章数 */
    public int purgeExpired();
}
