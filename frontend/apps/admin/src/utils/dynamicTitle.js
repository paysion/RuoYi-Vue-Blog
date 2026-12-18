import store from '@/stores/compat'

export function useDynamicTitle() {
  const settings = store.state.settings
  document.title = settings.dynamicTitle && settings.title
    ? `${settings.title} - ${import.meta.env.VITE_APP_TITLE || '阿胜の小站 · 管理后台'}`
    : (import.meta.env.VITE_APP_TITLE || '阿胜の小站 · 管理后台')
}
