package com.ruoyi.blog.article.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户公开资料 VO（个人主页资料卡）
 *
 * @author ruoyi
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserProfileVO {

    /** 登录账号 */
    private String userName;

    /** 用户昵称 */
    private String nickName;

    /** 头像 */
    private String avatar;

    /** 用户性别（0男 1女 2未知） */
    private String sex;

    /** 用户邮箱 */
    private String email;

    /** 手机号码 */
    private String phonenumber;

    /** 个人简介（复用 sys_user.remark） */
    private String remark;
}