import { defineStore } from 'pinia'
import { ElMessageBox } from 'element-plus'
import router from '@/router'
import { getInfo, login, logout } from '@shared/api/login'
import { getToken, removeToken, setToken } from '@shared/utils/auth'
import { resolveResourceUrl } from '@shared/utils/blogResource'
import defaultAvatar from '@/assets/images/profile.jpg'

function resetProfile(state: {
  id: string | number
  name: string
  nickName: string
  avatar: string
  roles: string[]
  permissions: string[]
}) {
  state.id = ''
  state.name = ''
  state.nickName = ''
  state.avatar = ''
  state.roles = []
  state.permissions = []
}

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
      setToken(response.token, userInfo.rememberMe, false)
      this.token = response.token
    },
    async getInfo() {
      const response = await getInfo()
      const user = response.user || {}
      const avatar = user.avatar ? resolveResourceUrl(user.avatar) : defaultAvatar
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
      this.avatar = avatar

      if (response.isDefaultModifyPwd) {
        ElMessageBox.confirm('您的密码还是初始密码，请修改密码！', '安全提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => router.push({ name: 'Profile', query: { activeTab: 'resetPwd' } })).catch(() => {})
      } else if (response.isPasswordExpired) {
        ElMessageBox.confirm('您的密码已过期，请尽快修改密码！', '安全提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => router.push({ name: 'Profile', query: { activeTab: 'resetPwd' } })).catch(() => {})
      }
      return response
    },
    async logout() {
      try {
        await logout()
      } catch {
        // 服务端会话失效也必须清理本地状态。
      }
      this.token = ''
      removeToken()
      resetProfile(this)
    },
    fedLogout() {
      this.token = ''
      removeToken()
      resetProfile(this)
    }
  }
})
