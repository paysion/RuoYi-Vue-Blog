import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import '@/assets/styles/legacy-element-icons.css'
import '@/assets/styles/index.scss'
import '@shared/styles/markdown-callouts.scss'
import App from './App.vue'
import router from './router'
import { bindPinia, compatStore } from './stores'
import { installLegacyElementIcons } from './plugins/legacyElementIcons'
import { installSvgIcons } from './plugins/svgIcons'
import modal from './plugins/modal'
import './permission'
import { configureHttp } from '@shared/http/request'
import { ElLoading, ElMessage, ElNotification } from 'element-plus'
import { portalAdminUrl } from '@/utils/appUrls'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
bindPinia(pinia)

app.use(ElementPlus, { locale: zhCn })
app.use({
  install(target) {
    installLegacyElementIcons(target)
    installSvgIcons(target)
    target.config.globalProperties.$store = compatStore
    target.config.globalProperties.$modal = modal
  }
})

configureHttp({
  baseURL: import.meta.env.VITE_BASE_API,
  refreshTokenOnSuccess: true,
  onMessage: (message, type = 'error') => ElMessage({ message, type, duration: 2200 }),
  onNotify: (message, type = 'error') => ElNotification({ title: '系统提示', message, type, duration: 3000 }),
  showLoading: text => ElLoading.service({ lock: true, text, background: 'rgba(0, 0, 0, 0.55)' }),
  closeLoading: handle => (handle as { close?: () => void } | undefined)?.close?.(),
  onSessionExpired: () => {
    compatStore.dispatch('FedLogOut').finally(() => {
      const current = router.currentRoute.value.fullPath
      router.replace({ path: '/blog/login', query: { redirect: current } })
    })
  },
  onBlocked: () => {}
})

app.use(router)
app.mount('#app')

console.debug('[portal] 管理端入口:', portalAdminUrl('/'))
