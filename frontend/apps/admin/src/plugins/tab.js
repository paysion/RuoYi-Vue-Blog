import store from '@/stores/compat'
import router from '@/router'

export default {
  refreshPage(obj) {
    const currentRoute = router.currentRoute.value
    const { path, query, matched } = currentRoute
    if (path.startsWith('/redirect/')) return Promise.resolve()
    let target = obj
    if (target === undefined) {
      matched.forEach(record => {
        if (record.components && record.components.default && record.components.default.name) {
          if (!['Layout', 'ParentView'].includes(record.components.default.name)) {
            target = { name: record.components.default.name, path, query }
          }
        }
      })
    }
    return store.dispatch('tagsView/delCachedView', target).then(() => {
      router.replace({ path: `/redirect${target.path}`, query: target.query })
    })
  },
  closeOpenPage(obj) {
    store.dispatch('tagsView/delView', router.currentRoute.value)
    if (obj !== undefined) return router.push(obj)
  },
  closePage(obj) {
    if (obj === undefined) {
      return store.dispatch('tagsView/delView', router.currentRoute.value).then(({ visitedViews }) => {
        const latestView = visitedViews.slice(-1)[0]
        return latestView ? router.push(latestView.fullPath) : router.push('/')
      })
    }
    return store.dispatch('tagsView/delView', obj)
  },
  closeAllPage() {
    return store.dispatch('tagsView/delAllViews')
  },
  closeLeftPage(obj) {
    return store.dispatch('tagsView/delLeftTags', obj || router.currentRoute.value)
  },
  closeRightPage(obj) {
    return store.dispatch('tagsView/delRightTags', obj || router.currentRoute.value)
  },
  closeOtherPage(obj) {
    return store.dispatch('tagsView/delOthersViews', obj || router.currentRoute.value)
  },
  openPage(title, url, params) {
    const obj = { path: url, meta: { title } }
    store.dispatch('tagsView/addView', obj)
    return router.push({ path: url, query: params })
  },
  updatePage(obj) {
    return store.dispatch('tagsView/updateVisitedView', obj)
  }
}
