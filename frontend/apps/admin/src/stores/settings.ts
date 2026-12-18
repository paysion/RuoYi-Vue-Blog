import { defineStore } from 'pinia'

interface LayoutSetting {
  theme?: string
  sideTheme?: string
  navType?: number
  tagsView?: boolean
  tagsViewPersist?: boolean
  tagsIcon?: boolean
  fixedHeader?: boolean
  sidebarLogo?: boolean
  dynamicTitle?: boolean
  footerVisible?: boolean
  footerContent?: string
}

function readLayoutSetting(): LayoutSetting {
  try {
    return JSON.parse(localStorage.getItem('layout-setting') || '{}') || {}
  } catch {
    return {}
  }
}

const storageSetting = readLayoutSetting()
const defaultTitle = import.meta.env.VITE_APP_TITLE || '阿胜の小站'

export const useSettingsStore = defineStore('settings', {
  state: () => ({
    title: '',
    theme: storageSetting.theme || '#2F6F5E',
    sideTheme: storageSetting.sideTheme || 'theme-dark',
    showSettings: true,
    navType: storageSetting.navType === undefined ? 1 : storageSetting.navType,
    tagsView: storageSetting.tagsView === undefined ? false : storageSetting.tagsView,
    tagsViewPersist: storageSetting.tagsViewPersist === undefined ? false : storageSetting.tagsViewPersist,
    tagsIcon: storageSetting.tagsIcon === undefined ? false : storageSetting.tagsIcon,
    fixedHeader: storageSetting.fixedHeader === undefined ? true : storageSetting.fixedHeader,
    sidebarLogo: storageSetting.sidebarLogo === undefined ? true : storageSetting.sidebarLogo,
    dynamicTitle: storageSetting.dynamicTitle === undefined ? false : storageSetting.dynamicTitle,
    footerVisible: storageSetting.footerVisible === undefined ? false : storageSetting.footerVisible,
    footerContent: storageSetting.footerContent || 'Copyright © 2018-2026 RuoYi. All Rights Reserved.'
  }),
  actions: {
    changeSetting(data: { key: keyof ReturnType<typeof useSettingsStore> extends never ? never : string; value: unknown }) {
      if (data && data.key in this.$state) {
        ;(this.$state as Record<string, unknown>)[data.key] = data.value
      }
    },
    setTitle(title: string) {
      this.title = title
      document.title = this.dynamicTitle && title ? `${title} - ${defaultTitle}` : defaultTitle
    }
  }
})
