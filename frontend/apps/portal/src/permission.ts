import router from './router'
import { useUserStore } from './stores/user'

let userInfoLoading = false

router.beforeEach(async to => {
  const userStore = useUserStore()
  if (!userStore.token || userStore.roles.length > 0) return true

  if (userInfoLoading) return false
  userInfoLoading = true

  try {
    await userStore.getInfo()
    return true
  } catch {
    userStore.fedLogout()
    if (to.path === '/blog/login') return true
    return { path: '/blog/login', query: { redirect: to.fullPath } }
  } finally {
    userInfoLoading = false
  }
})
