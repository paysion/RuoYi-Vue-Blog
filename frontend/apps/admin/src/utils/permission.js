import store from '@/stores/compat'
import { hasPermission } from '@shared/utils/permission'

/**
 * 字符权限校验
 * @param {Array} value 校验值
 * @returns {Boolean}
 */
export function checkPermi(value) {
  if (Array.isArray(value) && value.length > 0) {
    const permissions = store.getters?.permissions || []
    return hasPermission(permissions, value)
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
  if (value && value instanceof Array && value.length > 0) {
    const roles = store.getters && store.getters.roles
    const permissionRoles = value
    const super_admin = "admin"

    const hasRole = roles.some(role => {
      return super_admin === role || permissionRoles.includes(role)
    })

    return hasRole

  } else {
    console.error(`need roles! Like checkRole="['admin','editor']"`)
    return false
  }
}
