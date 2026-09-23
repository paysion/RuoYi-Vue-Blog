/**
 * 博客前台登录弹窗状态
 *
 * 弹窗实例只在博客布局 blog_new/index.vue 挂载一次，
 * 任意博客页面通过 dispatch('blogLogin/open', payload) 唤起它。
 */
const blogLogin = {
  namespaced: true,
  state: {
    // 弹窗是否可见
    visible: false,
    // 登录成功后的落点（'' = 停在当前页）
    redirect: '',
    // 未登录直接关闭弹窗时的落点（'' = 不动；需登录的整页传 '/blog/home'）
    fallbackOnClose: ''
  },
  mutations: {
    SET_VISIBLE(state, visible) {
      state.visible = visible
    },
    SET_REDIRECT(state, redirect) {
      state.redirect = redirect || ''
    },
    SET_FALLBACK_ON_CLOSE(state, path) {
      state.fallbackOnClose = path || ''
    }
  },
  actions: {
    // 打开登录弹窗
    open({ commit }, payload) {
      const { redirect = '', fallbackOnClose = '' } = payload || {}
      commit('SET_REDIRECT', redirect)
      commit('SET_FALLBACK_ON_CLOSE', fallbackOnClose)
      commit('SET_VISIBLE', true)
    },
    // 关闭登录弹窗
    close({ commit }) {
      commit('SET_VISIBLE', false)
    }
  }
}

export default blogLogin
