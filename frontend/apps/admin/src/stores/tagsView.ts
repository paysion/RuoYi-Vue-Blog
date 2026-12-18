import { defineStore } from 'pinia'
import cache from '@shared/utils/cache'
import { useSettingsStore } from './settings'

const PERSIST_KEY = 'tags-view-visited'

function saveVisitedViews(views: any[]) {
  if (!useSettingsStore().tagsViewPersist) return
  const toSave = views
    .filter(view => !(view.meta && view.meta.affix))
    .map(view => ({
      path: view.path,
      fullPath: view.fullPath,
      name: view.name,
      title: view.title,
      query: view.query,
      meta: view.meta
    }))
  cache.local.setJSON(PERSIST_KEY, toSave)
}

function clearVisitedViews() {
  cache.local.remove(PERSIST_KEY)
}

export const useTagsViewStore = defineStore('tagsView', {
  state: () => ({
    visitedViews: [] as any[],
    cachedViews: [] as string[],
    iframeViews: [] as any[]
  }),
  actions: {
    addIframeView(view: any) {
      if (this.iframeViews.some(item => item.path === view.path)) return
      this.iframeViews.push({ ...view, title: view.meta?.title || 'no-name' })
    },
    addVisitedView(view: any) {
      if (this.visitedViews.some(item => item.path === view.path)) return
      this.visitedViews.push({ ...view, title: view.meta?.title || 'no-name' })
      saveVisitedViews(this.visitedViews)
    },
    addAffixView(view: any) {
      if (this.visitedViews.some(item => item.path === view.path)) return
      this.visitedViews.unshift({ ...view, title: view.meta?.title || 'no-name' })
    },
    addCachedView(view: any) {
      if (!view.name || this.cachedViews.includes(view.name)) return
      if (view.meta && !view.meta.noCache) this.cachedViews.push(view.name)
    },
    addView(view: any) {
      this.addVisitedView(view)
      this.addCachedView(view)
    },
    delVisitedView(view: any) {
      const index = this.visitedViews.findIndex(item => item.path === view.path)
      if (index >= 0) this.visitedViews.splice(index, 1)
      this.iframeViews = this.iframeViews.filter(item => item.path !== view.path)
      saveVisitedViews(this.visitedViews)
      return [...this.visitedViews]
    },
    delIframeView(view: any) {
      this.iframeViews = this.iframeViews.filter(item => item.path !== view.path)
      return [...this.iframeViews]
    },
    delCachedView(view: any) {
      const index = this.cachedViews.indexOf(view.name)
      if (index > -1) this.cachedViews.splice(index, 1)
      return [...this.cachedViews]
    },
    delView(view: any) {
      this.delVisitedView(view)
      this.delCachedView(view)
      return { visitedViews: [...this.visitedViews], cachedViews: [...this.cachedViews] }
    },
    delOthersVisitedViews(view: any) {
      this.visitedViews = this.visitedViews.filter(item => item.meta?.affix || item.path === view.path)
      this.iframeViews = this.iframeViews.filter(item => item.path === view.path)
      saveVisitedViews(this.visitedViews)
      return [...this.visitedViews]
    },
    delOthersCachedViews(view: any) {
      const index = this.cachedViews.indexOf(view.name)
      this.cachedViews = index > -1 ? this.cachedViews.slice(index, index + 1) : []
      return [...this.cachedViews]
    },
    delOthersViews(view: any) {
      this.delOthersVisitedViews(view)
      this.delOthersCachedViews(view)
      return { visitedViews: [...this.visitedViews], cachedViews: [...this.cachedViews] }
    },
    delAllVisitedViews() {
      this.visitedViews = this.visitedViews.filter(tag => tag.meta?.affix)
      this.iframeViews = []
      clearVisitedViews()
      return [...this.visitedViews]
    },
    delAllCachedViews() {
      this.cachedViews = []
      return [...this.cachedViews]
    },
    delAllViews() {
      this.delAllVisitedViews()
      this.delAllCachedViews()
      return { visitedViews: [...this.visitedViews], cachedViews: [...this.cachedViews] }
    },
    updateVisitedView(view: any) {
      const current = this.visitedViews.find(item => item.path === view.path)
      if (current) Object.assign(current, view)
    },
    delRightTags(view: any) {
      const index = this.visitedViews.findIndex(item => item.path === view.path)
      if (index === -1) return [...this.visitedViews]
      this.visitedViews = this.visitedViews.filter((item, idx) => idx <= index || !!item.meta?.affix)
      this.cachedViews = this.cachedViews.filter(name => this.visitedViews.some(item => item.name === name))
      saveVisitedViews(this.visitedViews)
      return [...this.visitedViews]
    },
    delLeftTags(view: any) {
      const index = this.visitedViews.findIndex(item => item.path === view.path)
      if (index === -1) return [...this.visitedViews]
      this.visitedViews = this.visitedViews.filter((item, idx) => idx >= index || !!item.meta?.affix)
      this.cachedViews = this.cachedViews.filter(name => this.visitedViews.some(item => item.name === name))
      saveVisitedViews(this.visitedViews)
      return [...this.visitedViews]
    },
    loadPersistedViews() {
      const views = cache.local.getJSON(PERSIST_KEY) || []
      views.forEach((view: any) => this.addVisitedView(view))
    }
  }
})
