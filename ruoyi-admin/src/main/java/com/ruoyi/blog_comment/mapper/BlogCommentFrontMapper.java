package com.ruoyi.blog_comment.mapper;

import com.ruoyi.blog_comment.domain.BlogFrontComment;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface BlogCommentFrontMapper {

    @Insert("INSERT INTO blog_comment(id, article_id, user_id, parent_id, reply_to_user_id, content, like_count, status, create_time, update_time) " +
            "VALUES(#{id}, #{articleId}, #{userId}, #{parentId}, #{replyToUserId}, #{content}, #{likeCount}, #{status}, #{createTime}, #{updateTime})")
    int insert(BlogFrontComment comment);

    @Select("SELECT * FROM blog_comment WHERE id = #{id}")
    BlogFrontComment selectById(@Param("id") String id);

    @Update("UPDATE blog_comment SET like_count = #{likeCount}, status = #{status}, update_time = #{updateTime} WHERE id = #{id}")
    int updateById(BlogFrontComment comment);

    @Select("SELECT COUNT(*) FROM blog_comment WHERE article_id = #{articleId} AND parent_id = #{parentId} AND status = #{status}")
    Long countByCondition(@Param("articleId") Long articleId, @Param("parentId") String parentId, @Param("status") String status);

    @Select("SELECT COUNT(*) FROM blog_comment WHERE article_id = #{articleId} AND status != #{status}")
    Long countByArticleIdExcludeStatus(@Param("articleId") Long articleId, @Param("status") String status);

    @Update("UPDATE blog_comment SET status = #{status}, update_time = NOW() WHERE parent_id = #{parentId} AND status != '2'")
    int updateStatusByParentId(@Param("parentId") String parentId, @Param("status") String status);

    @Select("SELECT c.*, u.user_name as user_name, u.avatar as user_avatar, " +
            "COALESCE(t.reply_count, 0) as reply_count " +
            "FROM blog_comment c " +
            "LEFT JOIN sys_user u ON c.user_id = u.user_id " +
            "LEFT JOIN ( " +
            "   SELECT parent_id, COUNT(*) as reply_count " +
            "   FROM blog_comment " +
            "   WHERE status = '0' AND parent_id != '0' " +
            "   GROUP BY parent_id " +
            ") t ON c.id = t.parent_id " +
            "WHERE c.article_id = #{articleId} AND c.parent_id = '0' AND c.status = '0' " +
            "ORDER BY c.create_time DESC " +
            "LIMIT #{offset}, #{limit}")
    List<BlogFrontComment> selectTopLevelComments(@Param("articleId") Long articleId,
                                                  @Param("offset") Integer offset,
                                                  @Param("limit") Integer limit);

    @Select("SELECT c.*, u.user_name as user_name, u.avatar as user_avatar, " +
            "ru.user_name as reply_to_user_name " +
            "FROM blog_comment c " +
            "LEFT JOIN sys_user u ON c.user_id = u.user_id " +
            "LEFT JOIN sys_user ru ON c.reply_to_user_id = ru.user_id " +
            "WHERE c.parent_id = #{parentId} AND c.status = '0' " +
            "ORDER BY c.create_time ASC " +
            "LIMIT #{offset}, #{pageSize}")
    List<BlogFrontComment> selectChildCommentsByParentId(@Param("parentId") String parentId,
                                                         @Param("offset") int offset,
                                                         @Param("pageSize") int pageSize);

    @Select("SELECT c.*, u.user_name as user_name, u.avatar as user_avatar, " +
            "a.title as article_title " +
            "FROM blog_comment c " +
            "INNER JOIN blog_article a ON c.article_id = a.id " +
            "LEFT JOIN sys_user u ON c.user_id = u.user_id " +
            "WHERE a.category_id = #{categoryId} AND c.status = '0' " +
            "ORDER BY c.create_time DESC " +
            "LIMIT #{limit}")
    List<BlogFrontComment> selectLatestByCategoryId(@Param("categoryId") Long categoryId,
                                                    @Param("limit") int limit);
}
