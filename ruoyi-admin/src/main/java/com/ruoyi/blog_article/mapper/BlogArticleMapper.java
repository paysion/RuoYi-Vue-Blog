package com.ruoyi.blog_article.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.blog_article.domain.BlogArticle;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;
import java.util.Map;

@Mapper
public interface BlogArticleMapper extends BaseMapper<BlogArticle> {

    // ==================== 若依 XML 方法（BlogArticleMapper.xml） ====================
    BlogArticle selectBlogArticleById(Long id);
    List<BlogArticle> selectBlogArticleList(BlogArticle blogArticle);
    int insertBlogArticle(BlogArticle blogArticle);
    int updateBlogArticle(BlogArticle blogArticle);
    int deleteBlogArticleById(Long id);
    int deleteBlogArticleByIds(Long[] ids);

    // ==================== 注解方法（原 BlogFrontMapper） ====================
    @Select("<script>" +
            "SELECT a.*, u.nick_name as author_name, u.avatar as author_avatar " +
            "FROM blog_article a LEFT JOIN sys_user u ON a.user_id = u.user_id " +
            "WHERE a.del_flag = '0' " +
            "<if test='status != null'> AND a.status = 0 </if>" +
            "<if test='category != null'> AND a.category = #{category} </if>" +
            "ORDER BY a.create_time DESC" +
            "</script>")
    IPage<BlogArticle> selectArticlePage(IPage<BlogArticle> page, @Param("status") String status, @Param("category") String category);

    @Select("<script>" +
            "SELECT a.*, u.nick_name as author_name, u.avatar as author_avatar " +
            "FROM blog_article a LEFT JOIN sys_user u ON a.user_id = u.user_id " +
            "WHERE a.del_flag = '0' AND a.user_id = #{userId} " +
            "<if test='status != null'> AND a.status = #{status} </if>" +
            "ORDER BY a.create_time DESC" +
            "</script>")
    IPage<BlogArticle> selectUserArticles(IPage<BlogArticle> page, @Param("userId") Long userId, @Param("status") String status);

    @Select("SELECT a.*, u.nick_name as author_name, u.avatar as author_avatar " +
            "FROM blog_article a LEFT JOIN sys_user u ON a.user_id = u.user_id " +
            "WHERE a.id = #{id} AND a.del_flag = '0'")
    BlogArticle selectArticleWithAuthor(@Param("id") Long id);

    @Select("SELECT COUNT(*) as total_count, SUM(view_count) as total_view, " +
            "SUM(like_count) as total_like, " +
            "SUM(CASE WHEN status = '1' THEN 1 ELSE 0 END) as draft_count " +
            "FROM blog_article WHERE user_id = #{userId}")
    Map<String, Object> selectStatistics(@Param("userId") Long userId);
}
