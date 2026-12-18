import { defineStore } from 'pinia'

export const useBlogLoginStore = defineStore('blogLogin', {
  state: () => ({
    visible: false,
    redirect: '',
    fallbackOnClose: ''
  }),
  actions: {
    open(payload: { redirect?: string; fallbackOnClose?: string } = {}) {
      this.redirect = payload.redirect || ''
      this.fallbackOnClose = payload.fallbackOnClose || ''
      this.visible = true
    },
    close() {
      this.visible = false
    }
  }
})
