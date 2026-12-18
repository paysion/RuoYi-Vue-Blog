import axios, { type AxiosRequestConfig } from 'axios'
import { saveAs } from 'file-saver'
import { getToken, refreshTokenCookie } from '../utils/auth'
import errorCode from '../utils/errorCode'
import { blobValidate, tansParams } from '../utils/ruoyi'
import cache from '../utils/cache'

type MessageType = 'success' | 'warning' | 'error' | 'info'

export interface HttpHooks {
  baseURL?: string
  onMessage?: (message: string, type?: MessageType) => void
  onNotify?: (title: string, type?: MessageType) => void
  onSessionExpired?: () => void
  refreshTokenOnSuccess?: boolean
  showLoading?: (text?: string) => unknown
  closeLoading?: (handle: unknown) => void
  onBlocked?: () => void
}

let hooks: HttpHooks = {}
let sessionExpiredHandling = false

export const isRelogin = { show: false }

export function configureHttp(nextHooks: HttpHooks) {
  hooks = { ...hooks, ...nextHooks }
  if (nextHooks.baseURL !== undefined) {
    service.defaults.baseURL = nextHooks.baseURL
  }
}

function message(text: string, type: MessageType = 'error') {
  hooks.onMessage?.(text, type)
}

function showBlockingWarning(text: string) {
  const overlay = document.createElement('div')
  overlay.style.cssText = `
    position: fixed; inset: 0; z-index: 99999; display: flex;
    align-items: center; justify-content: center; cursor: pointer;
    background: linear-gradient(135deg, #ff0000, #800000, #000000);
  `
  const panel = document.createElement('div')
  panel.style.cssText = `
    padding: 40px; text-align: center; color: #fff; border-radius: 20px;
    background: rgba(0, 0, 0, .82); border: 3px solid #f44;
    box-shadow: 0 0 50px rgba(255, 0, 0, .5);
  `
  const title = document.createElement('div')
  title.textContent = text
  title.style.cssText = 'font-size: clamp(24px, 5vw, 48px); font-weight: 700; color: #ff6666;'
  const hint = document.createElement('div')
  hint.textContent = '点击任意位置关闭'
  hint.style.cssText = 'margin-top: 24px; color: rgba(255,255,255,.75);'
  panel.append(title, hint)
  overlay.appendChild(panel)
  document.body.appendChild(overlay)

  const close = () => {
    overlay.remove()
    hooks.onBlocked?.()
  }
  overlay.addEventListener('click', close, { once: true })
  window.setTimeout(() => {
    if (overlay.isConnected) close()
  }, 5000)
}

function handleSessionExpired() {
  if (sessionExpiredHandling) return
  sessionExpiredHandling = true
  isRelogin.show = true
  message('登录状态已过期，请重新登录', 'warning')
  hooks.onSessionExpired?.()
  window.setTimeout(() => {
    sessionExpiredHandling = false
  }, 1000)
}

const service = axios.create({
  timeout: 10000
})

service.interceptors.request.use(config => {
  const headers = config.headers as Record<string, unknown>
  const skipToken = headers.isToken === false
  const skipRepeatSubmit = headers.repeatSubmit === false
  const interval = Number(headers.interval) || 1000

  delete headers.isToken
  delete headers.repeatSubmit
  delete headers.interval

  const token = getToken()
  if (token && !skipToken) {
    config.headers.Authorization = `Bearer ${token}`
  }

  if (config.method === 'get' && config.params) {
    const query = tansParams(config.params)
    config.url = `${config.url}${config.url?.includes('?') ? '&' : '?'}${query}`
    config.params = {}
  }

  if (!skipRepeatSubmit && (config.method === 'post' || config.method === 'put')) {
    const requestObj = {
      url: config.url,
      data: typeof config.data === 'object' ? JSON.stringify(config.data) : config.data,
      time: Date.now()
    }
    const requestText = JSON.stringify(requestObj)
    if (requestText.length < 5 * 1024 * 1024) {
      const previous = cache.session.getJSON('sessionObj')
      if (
        previous &&
        previous.url === requestObj.url &&
        previous.data === requestObj.data &&
        requestObj.time - previous.time < interval
      ) {
        return Promise.reject(new Error('数据正在处理，请勿重复提交'))
      }
      cache.session.setJSON('sessionObj', requestObj)
    }
  }

  return config
})

service.interceptors.response.use(
  response => {
    const code = response.data?.code || 200
    const text = errorCode[code] || response.data?.msg || errorCode.default

    if (response.config.responseType === 'blob' || response.config.responseType === 'arraybuffer') {
      return response.data
    }

    if (response.data?.msg === '你是正版账号吗？你配登吗？') {
      showBlockingWarning(response.data.msg)
      return Promise.reject(new Error(response.data.msg))
    }

    if (code === 401) {
      handleSessionExpired()
      return Promise.reject(new Error('登录状态已过期，请重新登录'))
    }
    if (code === 500) {
      message(text, 'error')
      return Promise.reject(new Error(text))
    }
    if (code === 601) {
      message(text, 'warning')
      return Promise.reject(new Error('error'))
    }
    if (code !== 200) {
      hooks.onNotify?.(text, 'error')
      return Promise.reject(new Error('error'))
    }

    if (hooks.refreshTokenOnSuccess) {
      refreshTokenCookie()
    }
    return response.data
  },
  error => {
    if (error.response?.status === 401) {
      handleSessionExpired()
      return Promise.reject(new Error('登录状态已过期，请重新登录'))
    }
    let text = error?.message || '请求失败'
    if (text === 'Network Error') {
      text = '后端接口连接异常'
    } else if (text.includes('timeout')) {
      text = '系统接口请求超时'
    } else if (text.includes('Request failed with status code')) {
      text = `系统接口${text.slice(-3)}异常`
    }
    message(text, 'error')
    return Promise.reject(error)
  }
)

/**
 * Axios 实例的响应拦截器会直接返回业务数据，因此对外暴露一个与运行时行为一致的泛型函数。
 */
export function request<T = any>(config: AxiosRequestConfig): Promise<T> {
  return service.request(config) as unknown as Promise<T>
}

export async function download(
  url: string,
  params: Record<string, unknown>,
  filename: string,
  config?: AxiosRequestConfig
) {
  const loadingHandle = hooks.showLoading?.('正在下载数据，请稍候')
  try {
    const data = await request<Blob>({
      url,
      method: 'post',
      data: params,
      transformRequest: [value => tansParams(value)],
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      responseType: 'blob',
      ...config
    })
    if (blobValidate(data)) {
      saveAs(new Blob([data]), filename)
    } else {
      const text = typeof data.text === 'function' ? await data.text() : String(data)
      const result = JSON.parse(text)
      message(errorCode[result.code] || result.msg || errorCode.default, 'error')
    }
  } catch (error) {
    console.error(error)
    message('下载文件出现错误，请联系管理员！', 'error')
  } finally {
    if (loadingHandle !== undefined) hooks.closeLoading?.(loadingHandle)
  }
}

export default request
