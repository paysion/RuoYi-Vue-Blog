import Cookies from 'js-cookie'

const TokenKey = 'Admin-Token'
const RememberLoginKey = 'Blog-Remember-Login'
const REMEMBER_DAYS = 30

const cookieOptions = () => ({
  path: '/',
  sameSite: 'Lax',
  secure: window.location.protocol === 'https:'
})

export function getToken() {
  return Cookies.get(TokenKey)
}

export function setToken(token, rememberMe = false, persistentBlogLogin = false) {
  const options = cookieOptions()
  if (rememberMe) options.expires = REMEMBER_DAYS
  Cookies.set(TokenKey, token, options)

  if (rememberMe && persistentBlogLogin) {
    Cookies.set(RememberLoginKey, '1', { ...options, expires: REMEMBER_DAYS })
  } else {
    Cookies.remove(RememberLoginKey, cookieOptions())
  }
  return token
}

/**
 * 博客持久登录活跃时滚动续期 Cookie。
 * 后台登录不带该标记，管理员会话仍由服务端 5 小时策略控制。
 */
export function refreshTokenCookie() {
  const token = getToken()
  if (!token || Cookies.get(RememberLoginKey) !== '1') {
    return token
  }
  return setToken(token, true, true)
}

export function removeToken() {
  Cookies.remove(TokenKey, cookieOptions())
  return Cookies.remove(RememberLoginKey, cookieOptions())
}
