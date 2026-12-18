package com.ruoyi.common.utils;

import java.util.Collection;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.util.PatternMatchUtils;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;

/**
 * 安全服务工具类
 * 
 * @author ruoyi
 */
public class SecurityUtils
{

    /**
     * 用户ID
     **/
    public static Long getUserId()
    {
        try
        {
            return getLoginUser().getUserId();
        }
        catch (Exception e)
        {
            throw new ServiceException("获取用户ID异常", HttpStatus.UNAUTHORIZED);
        }
    }

    /**
     * 获取部门ID
     **/
    public static Long getDeptId()
    {
        try
        {
            return getLoginUser().getDeptId();
        }
        catch (Exception e)
        {
            throw new ServiceException("获取部门ID异常", HttpStatus.UNAUTHORIZED);
        }
    }

    /**
     * 获取用户账户
     **/
    public static String getUsername()
    {
        try
        {
            return getLoginUser().getUsername();
        }
        catch (Exception e)
        {
            throw new ServiceException("获取用户账户异常", HttpStatus.UNAUTHORIZED);
        }
    }

    /**
     * 获取用户
     **/
    public static LoginUser getLoginUser()
    {
        try
        {
            return (LoginUser) getAuthentication().getPrincipal();
        }
        catch (Exception e)
        {
            throw new ServiceException("获取用户信息异常", HttpStatus.UNAUTHORIZED);
        }
    }

    /**
     * 获取Authentication
     */
    public static Authentication getAuthentication()
    {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    /**
     * 生成BCryptPasswordEncoder密码
     *
     * @param password 密码
     * @return 加密字符串
     */
    public static String encryptPassword(String password)
    {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        return passwordEncoder.encode(password);
    }

    /**
     * 判断密码是否相同
     *
     * @param rawPassword 真实密码
     * @param encodedPassword 加密后字符
     * @return 结果
     */
    public static boolean matchesPassword(String rawPassword, String encodedPassword)
    {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }

    /**
     * 是否为管理员
     * 
     * @return 结果
     */
    public static boolean isAdmin()
    {
        return isAdmin(getUserId());
    }

    /**
     * 是否为管理员
     * 
     * @param userId 用户ID
     * @return 结果
     */
    public static boolean isAdmin(Long userId)
    {
        return userId != null && 1L == userId;
    }

    /**
     * 验证用户是否具备某权限
     *
     * @param permission 权限字符串
     * @return 用户是否具备某权限
     */
    public static boolean hasPermi(String permission)
    {
        return hasPermi(getLoginUser().getPermissions(), permission);
    }

    /**
     * 判断是否包含权限。
     * 权限匹配统一支持 *:*:*、段级通配符（如 blog:article:*）以及精确匹配。
     *
     * @param authorities 权限列表
     * @param permission 权限字符串
     * @return 用户是否具备某权限
     */
    public static boolean hasPermi(Collection<String> authorities, String permission)
    {
        if (StringUtils.isEmpty(authorities) || StringUtils.isEmpty(permission))
        {
            return false;
        }
        String requiredPermission = permission.trim();
        return authorities.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .anyMatch(x -> Constants.ALL_PERMISSION.equals(x)
                        || PatternMatchUtils.simpleMatch(x, requiredPermission));
    }

    /**
     * 验证用户是否拥有某个已启用角色
     *
     * @param role 角色标识
     * @return 用户是否具备某角色
     */
    public static boolean hasRole(String role)
    {
        if (StringUtils.isEmpty(role))
        {
            return false;
        }
        LoginUser loginUser = getLoginUser();
        if (loginUser == null || loginUser.getUser() == null
                || StringUtils.isEmpty(loginUser.getUser().getRoles()))
        {
            return false;
        }
        Collection<String> roles = loginUser.getUser().getRoles().stream()
                .filter(sysRole -> sysRole != null
                        && UserConstants.ROLE_NORMAL.equals(sysRole.getStatus()))
                .map(SysRole::getRoleKey)
                .collect(Collectors.toSet());
        return hasRole(roles, role);
    }

    /**
     * 判断角色集合是否包含目标角色
     *
     * @param roles 角色标识集合
     * @param role 角色标识
     * @return 用户是否具备某角色
     */
    public static boolean hasRole(Collection<String> roles, String role)
    {
        if (StringUtils.isEmpty(roles) || StringUtils.isEmpty(role))
        {
            return false;
        }
        String requiredRole = role.trim();
        return roles.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .anyMatch(x -> Constants.SUPER_ADMIN.equals(x)
                        || PatternMatchUtils.simpleMatch(x, requiredRole));
    }

}
