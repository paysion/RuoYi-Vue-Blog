package com.ruoyi.blog.article.service;

import com.ruoyi.blog.article.mapper.EmailMapper;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.web.service.TokenService;
import com.ruoyi.system.service.ISysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 博客用户通过绑定邮箱找回密码
 */
@Service
@RequiredArgsConstructor
public class PasswordResetService
{
    private static final int PASSWORD_MIN_LENGTH = 6;
    private static final int PASSWORD_MAX_LENGTH = 20;

    private final EmailMapper emailMapper;
    private final IMailServiceService mailService;
    private final ISysUserService userService;
    private final TokenService tokenService;

    /**
     * 发送成功率不暴露邮箱是否已注册，避免账号枚举。
     */
    public void sendCode(String email)
    {
        String normalizedEmail = normalizeEmail(email);
        SysUser user = emailMapper.findByEmail(normalizedEmail);
        if (user != null)
        {
            mailService.sendPasswordResetCode(normalizedEmail, user.getUserName());
        }
    }

    /**
     * @return 成功返回空串，失败返回可直接展示给用户的提示
     */
    public String resetPassword(String email, String code, String password)
    {
        String passwordError = validatePassword(password);
        if (StringUtils.isNotEmpty(passwordError))
        {
            return passwordError;
        }

        String normalizedEmail = normalizeEmail(email);
        SysUser user = emailMapper.findByEmail(normalizedEmail);
        if (user == null || !mailService.verifyPasswordResetCode(normalizedEmail, code))
        {
            return "验证码错误或已过期";
        }

        String encryptedPassword = SecurityUtils.encryptPassword(password);
        int rows = userService.resetUserPwd(user.getUserId(), encryptedPassword);
        if (rows > 0)
        {
            tokenService.invalidateUserSessions(user.getUserId());
            return "";
        }
        return "密码重置失败，请稍后重试";
    }

    private String validatePassword(String password)
    {
        if (StringUtils.isEmpty(password))
        {
            return "新密码不能为空";
        }
        if (password.length() < PASSWORD_MIN_LENGTH || password.length() > PASSWORD_MAX_LENGTH)
        {
            return "密码长度必须在6到20个字符之间";
        }
        if (password.matches(".*[<>\"'|\\\\].*"))
        {
            return "密码不能包含 < > \" ' | \\ 等特殊字符";
        }
        return "";
    }

    private String normalizeEmail(String email)
    {
        return email == null ? "" : email.trim().toLowerCase();
    }
}
