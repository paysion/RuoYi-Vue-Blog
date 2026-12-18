import store from '@/stores'

/**
 * 字符权限校验
 * @param {Array} value 校验值
 * @returns {Boolean}
 */
export function checkPermi(value) {
  if (Array.isArray(value) && value.length > 0) {
    const permissions = store.getters?.permissions || []
    const allPermission = '*:*:*'
    return permissions.some(permission => allPermission === permission || value.includes(permission))
  }
  console.error("need permissions! Like checkPermi=\"['system:user:add','system:user:edit']\"")
  return false
}

/**
 * 角色权限校验
 * @param {Array} value 校验值
 * @returns {Boolean}
 */
export function checkRole(value) {
  if (Array.isArray(value) && value.length > 0) {
    const roles = store.getters?.roles || []
    const superAdmin = 'admin'
    return roles.some(role => superAdmin === role || value.includes(role))
  }
  console.error("need roles! Like checkRole=\"['admin','editor']\"")
  return false
}
