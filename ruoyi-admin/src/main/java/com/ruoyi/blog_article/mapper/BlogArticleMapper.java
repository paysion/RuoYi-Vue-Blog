package com.ruoyi.blog_article.mapper;

import com.ruoyi.blog_article.domain.BlogArticle;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.util.List;
import java.util.Map;

@Mapper
public interface BlogArticleMapper {

    // ==================== XML 方法（BlogArticleMapper.xml） ====================
    BlogArticle selectBlogArticleById(Long id);
    List<BlogArticle> selectBlogArticleList(BlogArticle blogArticle);

    /**
     * 插入文章
     * @param blogArticle
     * @return
     */
    int insertBlogArticle(BlogArticle blogArticle);
    int updateBlogArticle(BlogArticle blogArticle);
    int deleteBlogArticleById(Long id);
    int deleteBlogArticleByIds(@Param("ids") Long[] ids);

    /**
     * 分页查询文章
     * @param status
     * @param category
     * @return
     */
    List<BlogArticle> selectArticlePage(@Param("status") String status, @Param("category") String category);

    @Select("<script>" +
            "SELECT a.*, u.nick_name as author_name, u.avatar as author_avatar " +
            "FROM blog_article a LEFT JOIN sys_user u ON a.user_id = u.user_id " +
            "WHERE a.del_flag = '0' AND a.user_id = #{userId} " +
            "<if test='status != null'> AND a.status = #{status} </if>" +
            "ORDER BY a.create_time DESC" +
            "</script>")
    List<BlogArticle> selectUserArticles(@Param("userId") Long userId, @Param("status") String status);

    @Select("SELECT a.*, u.nick_name as author_name, u.avatar as author_avatar " +
            "FROM blog_article a LEFT JOIN sys_user u ON a.user_id = u.user_id " +
            "WHERE a.id = #{id} AND a.del_flag = '0'")
    BlogArticle selectArticleWithAuthor(@Param("id") Long id);

    @Select("SELECT COUNT(*) as total_count, SUM(view_count) as total_view, " +
            "SUM(like_count) as total_like, " +
            "SUM(CASE WHEN status = '1' THEN 1 ELSE 0 END) as draft_count " +
            "FROM blog_article WHERE user_id = #{userId}")
    Map<String, Object> selectStatistics(@Param("userId") Long userId);

    @Update("UPDATE blog_article SET view_count = view_count + 1 WHERE id = #{id}")
    int incrementViewCount(@Param("id") Long id);

    @Update("UPDATE blog_article SET like_count = like_count + 1 WHERE id = #{id}")
    int incrementLikeCount(@Param("id") Long id);

    @Update("<script>UPDATE blog_article SET del_flag = '2' WHERE del_flag = '0' " +
            "AND id IN <foreach item='id' collection='ids' open='(' separator=',' close=')'>#{id}</foreach> " +
            "AND user_id = #{userId}</script>")
    int softDeleteByIds(@Param("ids") Long[] ids, @Param("userId") Long userId);

    @Update("UPDATE blog_article SET comment_count = #{count} WHERE id = #{id}")
    int updateCommentCount(@Param("id") Long id, @Param("count") Long count);
}
