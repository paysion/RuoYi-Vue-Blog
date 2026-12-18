import { defineStore } from 'pinia'
import { getInfo, login, logout } from '@shared/api/login'
import { getToken, removeToken, setToken } from '@shared/utils/auth'
import { resolveResourceUrl } from '@shared/utils/blogResource'

const defaultAvatar = 'data:image/svg+xml;charset=UTF-8,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 viewBox=%220 0 64 64%22%3E%3Crect width=%2264%22 height=%2264%22 rx=%2232%22 fill=%22%23dfece7%22/%3E%3Ccircle cx=%2232%22 cy=%2225%22 r=%2211%22 fill=%22%237ba7a0%22/%3E%3Cpath d=%22M12 58c3-13 11-19 20-19s17 6 20 19%22 fill=%22%237ba7a0%22/%3E%3C/svg%3E'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken() || '',
    id: '' as string | number,
    name: '',
    nickName: '',
    avatar: '',
    roles: [] as string[],
    permissions: [] as string[]
  }),
  getters: {
    isLoggedIn: state => !!state.token
  },
  actions: {
    async login(userInfo: {
      username: string
      password: string
      code?: string
      uuid?: string
      rememberMe?: boolean
    }) {
      const response = await login(
        userInfo.username.trim(),
        userInfo.password,
        userInfo.code,
        userInfo.uuid,
        userInfo.rememberMe
      )
      setToken(response.token, userInfo.rememberMe, true)
      this.token = response.token
    },
    async getInfo() {
      const response = await getInfo()
      const user = response.user || {}
      if (Array.isArray(response.roles) && response.roles.length > 0) {
        this.roles = response.roles
        this.permissions = response.permissions || []
      } else {
        this.roles = ['ROLE_DEFAULT']
        this.permissions = []
      }
      this.id = user.userId
      this.name = user.userName
      this.nickName = user.nickName
      this.avatar = user.avatar ? resolveResourceUrl(user.avatar) : defaultAvatar
      return response
    },
    async logout() {
      try {
        await logout()
      } catch {
        // 忽略失效会话的退出请求错误，本地状态始终清理。
      }
      this.token = ''
      this.id = ''
      this.name = ''
      this.nickName = ''
      this.avatar = ''
      this.roles = []
      this.permissions = []
      removeToken()
    },
    fedLogout() {
      this.token = ''
      this.id = ''
      this.name = ''
      this.nickName = ''
      this.avatar = ''
      this.roles = []
      this.permissions = []
      removeToken()
    }
  }
})
