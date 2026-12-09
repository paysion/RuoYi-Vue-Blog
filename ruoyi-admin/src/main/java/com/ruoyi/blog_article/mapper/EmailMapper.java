package com.ruoyi.blog_article.mapper;

import com.ruoyi.common.core.domain.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface EmailMapper {
    // 统计该邮箱是否存在
    @Select("SELECT COUNT(*) FROM sys_user WHERE email = #{email}")
    int countByEmail(String email);

    // 查询邮箱绑定的有效账号
    @Select("SELECT user_id, user_name, email FROM sys_user WHERE email = #{email} AND del_flag = '0' LIMIT 1")
    SysUser findByEmail(String email);
}
