import router from './router'
import store from './store'
import { Message } from 'element-ui'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'
import { getToken } from '@/utils/auth'
import { isPathMatch } from '@/utils/validate'
import { isRelogin } from '@/utils/request'

NProgress.configure({ showSpinner: false })

const whiteList = ['/login', '/register', '/blog', '/blog/**'] // /blog/** 通配覆盖新博客首页/文章/公考全部子路径

const isWhiteList = (path) => {
  return whiteList.some(pattern => isPathMatch(pattern, path))
}

router.beforeEach((to, from, next) => {
  NProgress.start()

  if (getToken()) {
    to.meta.title && store.dispatch('settings/setTitle', to.meta.title)
    const isLock = store.getters.isLock

    /* has token*/
    if (to.path === '/login') {
      // 持 token 时仍放行后台登录页，便于从博客身份切换到 admin（提交后 token 被覆盖）
      // 锁屏状态优先回锁屏页，避免绕过锁屏直接换号
      if (isLock) {
        next({ path: '/lock' })
      } else {
        next()
      }
      NProgress.done()
    } else if (isWhiteList(to.path)) {
      // 博客前台同样是登录态，但不在白名单分支里请求身份会导致
      // roles/permissions/user.id 为空，写作入口和作者校验均无法工作。
      if (to.path.startsWith('/blog') && store.getters.roles.length === 0) {
        isRelogin.show = true
        store.dispatch('GetInfo').then(() => {
          isRelogin.show = false
          next()
        }).catch(err => {
          isRelogin.show = false
          store.dispatch('LogOut').then(() => {
            Message.error(err)
            next({ path: '/blog/home' })
          })
        })
      } else {
        next()
      }
    } else if (isLock && to.path !== '/lock') {
      next({ path: '/lock' })
      NProgress.done()
    } else if (!isLock && to.path === '/lock') {
      // ========== 修复点1：解锁后根据角色跳转 ==========
      const roles = store.getters.roles
      if (roles.includes('common')) {
        next({ path: '/blog', replace: true })  // 普通用户去新博客
      } else {
        next({ path: '/index', replace: true })  // 管理员去后台首页
      }
      NProgress.done()
      // ===========================================
    } else {
      if (store.getters.roles.length === 0) {
        isRelogin.show = true
        // 判断当前用户是否已拉取完user_info信息
        store.dispatch('GetInfo').then(() => {
          isRelogin.show = false
          store.dispatch('GenerateRoutes').then(accessRoutes => {
            router.addRoutes(accessRoutes)

            // ========== 修复点2：首页重定向 ==========
            const roles = store.getters.roles
            if ((to.path === '/' || to.path === '/index') && roles.includes('common')) {
              next({ path: '/blog', replace: true })
              return
            }
            // =========================================

            next({ ...to, replace: true })
          })
        }).catch(err => {
          store.dispatch('LogOut').then(() => {
            Message.error(err)
            next({ path: '/login', query: { redirect: to.fullPath } })
          })
        })
      } else {
        // ========== 修复点3：已有角色时的根路径处理 ==========
        const roles = store.getters.roles
        if ((to.path === '/' || to.path === '/index')) {
          if (roles.includes('common')) {
            next({ path: '/blog', replace: true })
            return
          }
        }
        // =================================================
        next()
      }
    }
  } else {
    // 没有token
    if (isWhiteList(to.path)) {
      next()
    } else {
      next(`/login?redirect=${encodeURIComponent(to.fullPath)}`)
      NProgress.done()
    }
  }
})

router.afterEach(() => {
  NProgress.done()
})
