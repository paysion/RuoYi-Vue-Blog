/**
 * 判断已授予权限是否匹配目标权限。
 * 与后端 SecurityUtils.hasPermi 保持一致：支持 *:*:*、* 通配和精确匹配。
 */
export function matchesPermission(grantedPermission, requiredPermission) {
  if (typeof grantedPermission !== 'string' || typeof requiredPermission !== 'string') {
    return false
  }
  const granted = grantedPermission.trim()
  const required = requiredPermission.trim()
  if (!granted || !required) {
    return false
  }
  if (granted === '*:*:*') {
    return true
  }
  if (!granted.includes('*')) {
    return granted === required
  }
  const pattern = granted
    .split('*')
    .map(part => part.replace(/[.+?^${}()|[\]\\]/g, '\\$&'))
    .join('.*')
  return new RegExp(`^${pattern}$`).test(required)
}

/**
 * 判断权限集合中是否至少有一项匹配目标权限集合。
 */
export function hasPermission(permissions, requiredPermissions) {
  if (!Array.isArray(permissions) || !Array.isArray(requiredPermissions)
    || permissions.length === 0 || requiredPermissions.length === 0) {
    return false
  }
  return permissions.some(granted => requiredPermissions.some(
    required => matchesPermission(granted, required)
  ))
}
