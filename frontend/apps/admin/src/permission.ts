import NProgress from 'nprogress'
import 'nprogress/nprogress.css'
import { ElMessage } from 'element-plus'
import type { RouteRecordRaw } from 'vue-router'
import router, { dynamicRoutes } from './router'
import { useLockStore, usePermissionStore, useSettingsStore, useUserStore } from '@/stores'
import { getToken } from '@shared/utils/auth'
import { isPathMatch } from '@shared/utils/validate'
import { isRelogin } from '@shared/http/request'
import { portalUrl } from '@/utils/appUrls'

NProgress.configure({ showSpinner: false })

const whiteList = ['/login', '/register', '/404', '/401']
const isWhiteList = (path: string) => whiteList.some(pattern => isPathMatch(pattern, path))
let routeSetupInProgress = false

function isPortalOnly(roles: string[]) {
  return roles.length > 0 && roles.every(role => role === 'common' || role === 'ROLE_DEFAULT')
}

router.beforeEach(async to => {
  NProgress.start()
  const token = getToken()

  if (!token) {
    if (isWhiteList(to.path)) return true
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  const userStore = useUserStore()
  const lockStore = useLockStore()
  const settingsStore = useSettingsStore()
  const permissionStore = usePermissionStore()

  if (to.meta?.title) settingsStore.setTitle(String(to.meta.title))

  if (to.path === '/login' || to.path === '/register') {
    return lockStore.isLock ? { path: '/lock' } : true
  }

  if (lockStore.isLock) {
    return to.path === '/lock' ? true : { path: '/lock' }
  }

  if (to.path === '/lock') {
    return { path: '/index', replace: true }
  }

  if (userStore.roles.length === 0) {
    if (routeSetupInProgress) return false
    routeSetupInProgress = true
    isRelogin.show = true
    try {
      await userStore.getInfo()
      if (isPortalOnly(userStore.roles)) {
        window.location.replace(portalUrl('/blog/home'))
        return false
      }
      const { rewriteRoutes, dynamicRoutes: accessibleDynamic } = await permissionStore.generateRoutes()
      ;[...accessibleDynamic, ...rewriteRoutes].forEach(route => router.addRoute(route as unknown as RouteRecordRaw))
      if (!router.hasRoute('AdminCatchAll')) {
        router.addRoute({
          path: '/:pathMatch(.*)*',
          name: 'AdminCatchAll',
          redirect: '/404'
        })
      }
      return { ...to, replace: true }
    } catch (error: any) {
      await userStore.logout()
      ElMessage.error(error?.message || '登录状态已失效，请重新登录')
      return { path: '/login', query: { redirect: to.fullPath } }
    } finally {
      routeSetupInProgress = false
      isRelogin.show = false
    }
  }

  if (isPortalOnly(userStore.roles)) {
    window.location.replace(portalUrl('/blog/home'))
    return false
  }

  return true
})

router.afterEach(() => {
  NProgress.done()
})

export default router
