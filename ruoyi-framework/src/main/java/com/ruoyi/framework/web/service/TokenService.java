package com.ruoyi.framework.web.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.utils.ServletUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.http.UserAgentUtils;
import com.ruoyi.common.utils.ip.AddressUtils;
import com.ruoyi.common.utils.ip.IpUtils;
import com.ruoyi.common.utils.uuid.IdUtils;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

/**
 * token验证处理
 * 
 * @author ruoyi
 */
@Component
public class TokenService
{
    private static final Logger log = LoggerFactory.getLogger(TokenService.class);

    // 令牌自定义标识
    @Value("${token.header}")
    private String header;

    // 令牌秘钥
    @Value("${token.secret}")
    private String secret;

    // 令牌有效期（默认30分钟）
    @Value("${token.expireTime}")
    private int expireTime;

    // 博客用户使用长会话；超级管理员仍沿用 expireTime
    @Value("${token.blogExpireTime:43200}")
    private int blogExpireTime;

    protected static final long MILLIS_SECOND = 1000;

    protected static final long MILLIS_MINUTE = 60 * MILLIS_SECOND;

    private static final Long MILLIS_MINUTE_TWENTY = 20 * 60 * 1000L;

    private static final long MILLIS_HOUR = 60 * MILLIS_MINUTE;

    @Autowired
    private RedisCache redisCache;

    /**
     * 获取用户身份信息
     * 
     * @return 用户信息
     */
    public LoginUser getLoginUser(HttpServletRequest request)
    {
        // 获取请求携带的令牌
        String token = getToken(request);
        if (StringUtils.isNotEmpty(token))
        {
            try
            {
                Claims claims = parseToken(token);
                // 解析对应的权限以及用户信息
                String uuid = (String) claims.get(Constants.LOGIN_USER_KEY);
                String userKey = getTokenKey(uuid);
                LoginUser user = redisCache.getCacheObject(userKey);
                return user;
            }
            catch (Exception e)
            {
                log.error("获取用户信息异常'{}'", e.getMessage());
            }
        }
        return null;
    }

    /**
     * 设置用户身份信息
     */
    public void setLoginUser(LoginUser loginUser)
    {
        if (StringUtils.isNotNull(loginUser) && StringUtils.isNotEmpty(loginUser.getToken()))
        {
            refreshToken(loginUser);
        }
    }

    /**
     * 删除用户身份信息
     */
    public void delLoginUser(String token)
    {
        if (StringUtils.isNotEmpty(token))
        {
            String userKey = getTokenKey(token);
            redisCache.deleteObject(userKey);
        }
    }

    /**
     * 失效指定用户的全部登录会话
     *
     * @param userId 用户ID
     * @return 失效会话数
     */
    public int invalidateUserSessions(Long userId)
    {
        if (userId == null)
        {
            return 0;
        }
        return invalidateUserSessions(Set.of(userId), null);
    }

    /**
     * 失效指定用户的全部登录会话
     *
     * @param userIds 用户ID集合
     * @return 失效会话数
     */
    public int invalidateUserSessions(Collection<Long> userIds)
    {
        if (StringUtils.isEmpty(userIds))
        {
            return 0;
        }
        return invalidateUserSessions(userIds, null);
    }

    /**
     * 失效指定用户的登录会话，可保留当前请求使用的令牌
     *
     * @param userId 用户ID
     * @param exceptToken 需要保留的登录令牌（Redis 中的会话 UUID）
     * @return 失效会话数
     */
    public int invalidateUserSessions(Long userId, String exceptToken)
    {
        if (userId == null)
        {
            return 0;
        }
        return invalidateUserSessions(Set.of(userId), exceptToken);
    }

    /**
     * 失效全部用户的登录会话（菜单权限定义等全局权限数据变更后使用）
     *
     * @return 失效会话数
     */
    public int invalidateAllUserSessions()
    {
        return invalidateUserSessions((Set<Long>) null, null);
    }

    private int invalidateUserSessions(Collection<Long> userIds, String exceptToken)
    {
        Set<Long> targetUserIds = userIds == null ? null
                : userIds.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        if (targetUserIds != null && targetUserIds.isEmpty())
        {
            return 0;
        }

        Collection<String> keys = redisCache.keys(CacheConstants.LOGIN_TOKEN_KEY + "*");
        if (StringUtils.isEmpty(keys))
        {
            return 0;
        }

        List<String> expiredKeys = new ArrayList<>();
        for (String key : keys)
        {
            LoginUser loginUser = redisCache.getCacheObject(key);
            if (loginUser == null)
            {
                continue;
            }
            if (targetUserIds != null && !targetUserIds.contains(loginUser.getUserId()))
            {
                continue;
            }
            if (StringUtils.isNotEmpty(exceptToken) && exceptToken.equals(loginUser.getToken()))
            {
                continue;
            }
            expiredKeys.add(key);
        }
        if (!expiredKeys.isEmpty())
        {
            redisCache.deleteObject(expiredKeys);
            log.info("已失效 {} 个登录会话，目标用户数：{}", expiredKeys.size(),
                    targetUserIds == null ? "all" : targetUserIds.size());
        }
        return expiredKeys.size();
    }

    /**
     * 创建令牌
     * 
     * @param loginUser 用户信息
     * @return 令牌
     */
    public String createToken(LoginUser loginUser)
    {
        String token = IdUtils.fastUUID();
        loginUser.setToken(token);
        setUserAgent(loginUser);
        refreshToken(loginUser);

        Map<String, Object> claims = new HashMap<>();
        claims.put(Constants.LOGIN_USER_KEY, token);
        claims.put(Constants.JWT_USERNAME, loginUser.getUsername());
        return createToken(claims);
    }

    /**
     * 验证令牌有效期；临近过期或长期会话活跃满一小时时自动刷新缓存
     *
     * @param loginUser 登录信息
     */
    public void verifyToken(LoginUser loginUser)
    {
        long expireTime = loginUser.getExpireTime();
        long currentTime = System.currentTimeMillis();
        int effectiveExpireTime = resolveExpireTime(loginUser);
        boolean longSession = effectiveExpireTime == blogExpireTime;
        long loginTime = loginUser.getLoginTime() == null ? 0L : loginUser.getLoginTime();
        boolean periodicRefresh = longSession && currentTime - loginTime >= MILLIS_HOUR;
        if (expireTime - currentTime <= MILLIS_MINUTE_TWENTY || periodicRefresh)
        {
            refreshToken(loginUser);
        }
    }

    /**
     * 刷新令牌有效期
     * 
     * @param loginUser 登录信息
     */
    public void refreshToken(LoginUser loginUser)
    {
        int effectiveExpireTime = resolveExpireTime(loginUser);
        loginUser.setLoginTime(System.currentTimeMillis());
        loginUser.setExpireTime(loginUser.getLoginTime() + effectiveExpireTime * MILLIS_MINUTE);
        // 根据uuid将loginUser缓存
        String userKey = getTokenKey(loginUser.getToken());
        redisCache.setCacheObject(userKey, loginUser, effectiveExpireTime, TimeUnit.MINUTES);
    }

    /**
     * 博客前台用户（含普通、作者、编辑角色）采用可滑动续期的长期会话，
     * 超级管理员保持较短有效期。
     */
    private int resolveExpireTime(LoginUser loginUser)
    {
        if (loginUser != null && loginUser.getUser() != null
                && loginUser.getUser().getRoles() != null
                && !loginUser.getUser().getRoles().isEmpty())
        {
            for (SysRole role : loginUser.getUser().getRoles())
            {
                if (role != null && UserConstants.ROLE_NORMAL.equals(role.getStatus())
                        && Constants.SUPER_ADMIN.equals(role.getRoleKey()))
                {
                    return expireTime;
                }
            }
            return blogExpireTime;
        }
        return expireTime;
    }

    /**
     * 设置用户代理信息
     * 
     * @param loginUser 登录信息
     */
    public void setUserAgent(LoginUser loginUser)
    {
        String userAgent = ServletUtils.getRequest().getHeader("User-Agent");
        String ip = IpUtils.getIpAddr();
        loginUser.setIpaddr(ip);
        loginUser.setLoginLocation(AddressUtils.getRealAddressByIP(ip));
        loginUser.setBrowser(UserAgentUtils.getBrowser(userAgent));
        loginUser.setOs(UserAgentUtils.getOperatingSystem(userAgent));
    }

    /**
     * 从数据声明生成令牌
     *
     * @param claims 数据声明
     * @return 令牌
     */
    private String createToken(Map<String, Object> claims)
    {
        String token = Jwts.builder()
                .setClaims(claims)
                .signWith(SignatureAlgorithm.HS512, secret).compact();
        return token;
    }

    /**
     * 从令牌中获取数据声明
     *
     * @param token 令牌
     * @return 数据声明
     */
    private Claims parseToken(String token)
    {
        return Jwts.parser()
                .setSigningKey(secret)
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * 从令牌中获取用户名
     *
     * @param token 令牌
     * @return 用户名
     */
    public String getUsernameFromToken(String token)
    {
        Claims claims = parseToken(token);
        return claims.getSubject();
    }

    /**
     * 获取请求token
     *
     * @param request
     * @return token
     */
    private String getToken(HttpServletRequest request)
    {
        String token = request.getHeader(header);
        if (StringUtils.isNotEmpty(token) && token.startsWith(Constants.TOKEN_PREFIX))
        {
            token = token.replace(Constants.TOKEN_PREFIX, "");
        }
        return token;
    }

    private String getTokenKey(String uuid)
    {
        return CacheConstants.LOGIN_TOKEN_KEY + uuid;
    }
}
