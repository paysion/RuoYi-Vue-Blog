package com.ruoyi.blog.article.controller;

import com.ruoyi.blog.article.domain.mail.PasswordResetCodeRequest;
import com.ruoyi.blog.article.domain.mail.PasswordResetRequest;
import com.ruoyi.blog.article.service.PasswordResetService;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.common.utils.StringUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 博客账号密码找回
 */
@RestController
@RequestMapping("/api/auth/password")
@RequiredArgsConstructor
public class PasswordResetController
{
    private final PasswordResetService passwordResetService;

    @Anonymous
    @RateLimiter(key = "blog:password:code:", time = 60, count = 2, limitType = LimitType.IP)
    @PostMapping("/send-code")
    public AjaxResult sendCode(@Valid @RequestBody PasswordResetCodeRequest request)
    {
        passwordResetService.sendCode(request.getEmail());
        return AjaxResult.success("如果该邮箱已绑定账号，验证码将发送至邮箱");
    }

    @Anonymous
    @RateLimiter(key = "blog:password:reset:", time = 600, count = 5, limitType = LimitType.IP)
    @PostMapping("/reset")
    public AjaxResult resetPassword(@Valid @RequestBody PasswordResetRequest request)
    {
        String message = passwordResetService.resetPassword(
                request.getEmail(), request.getCode(), request.getPassword());
        return StringUtils.isEmpty(message) ? AjaxResult.success("密码已重置，请使用新密码登录") : AjaxResult.error(message);
    }
}
