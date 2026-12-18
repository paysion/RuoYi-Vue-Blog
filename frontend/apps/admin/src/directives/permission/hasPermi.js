/**
 * v-hasPermi 操作权限处理
 * Copyright (c) 2019 ruoyi
 */

import store from '@/stores/compat'
import { hasPermission } from '@shared/utils/permission'

export default {
  mounted(el, binding) {
    const { value } = binding
    const permissions = store.getters?.permissions || []

    if (Array.isArray(value) && value.length > 0) {
      if (!hasPermission(permissions, value)) {
        el.parentNode && el.parentNode.removeChild(el)
      }
    } else {
      throw new Error(`请设置操作权限标签值`)
    }
  }
}
