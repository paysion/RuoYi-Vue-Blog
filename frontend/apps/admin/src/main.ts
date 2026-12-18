import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import '@/assets/styles/legacy-element-icons.css'
import '@/assets/styles/index.scss'
import '@/assets/styles/ruoyi.scss'
import App from './App.vue'
import router from './router'
import './permission'
import { bindPinia, compatStore } from '@/stores/compat'
import { configureHttp, download } from '@shared/http/request'
import { getDicts } from '@shared/api/system/dict/data'
import { getConfigKey } from '@shared/api/system/config'
import {
  addDateRange,
  handleTree,
  parseTime,
  resetForm,
  selectDictLabel,
  selectDictLabels
} from '@shared/utils/ruoyi'
import { ElLoading, ElMessage, ElNotification } from 'element-plus'
import Pagination from '@/components/Pagination/index.vue'
import RightToolbar from '@/components/RightToolbar/index.vue'
import Editor from '@/components/Editor/index.vue'
import FileUpload from '@/components/FileUpload/index.vue'
import ImageUpload from '@/components/ImageUpload/index.vue'
import ImagePreview from '@/components/ImagePreview/index.vue'
import DictTag from '@/components/DictTag/index.vue'
import DictData from '@/components/DictData/index.js'
import directives from '@/directives'
import plugins from '@/plugins'
import { installLegacyElementIcons } from '@/plugins/legacyElementIcons'
import { installSvgIcons } from '@/plugins/svgIcons'
import { installElementPlusIcons } from '@/plugins/elementPlusIcons'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
bindPinia(pinia)
app.config.globalProperties.$store = compatStore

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
      router.replace({ path: '/login', query: { redirect: current } })
    })
  },
  onBlocked: () => {}
})

app.use(ElementPlus, { locale: zhCn, size: 'default' })
app.use(directives)
app.use(plugins)
app.use(DictData)
app.use({
  install(target) {
    installLegacyElementIcons(target)
    installSvgIcons(target)
    installElementPlusIcons(target)
  }
})

app.config.globalProperties.getDicts = getDicts
app.config.globalProperties.getConfigKey = getConfigKey
app.config.globalProperties.parseTime = parseTime
app.config.globalProperties.resetForm = resetForm
app.config.globalProperties.addDateRange = addDateRange
app.config.globalProperties.selectDictLabel = selectDictLabel
app.config.globalProperties.selectDictLabels = selectDictLabels
app.config.globalProperties.download = download
app.config.globalProperties.handleTree = handleTree

app.component('DictTag', DictTag)
app.component('Pagination', Pagination)
app.component('RightToolbar', RightToolbar)
app.component('Editor', Editor)
app.component('FileUpload', FileUpload)
app.component('ImageUpload', ImageUpload)
app.component('ImagePreview', ImagePreview)

app.use(router)
app.mount('#app')
