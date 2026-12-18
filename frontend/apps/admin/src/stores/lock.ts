import { defineStore } from 'pinia'

const LOCK_KEY = 'screen-lock'
const LOCK_PATH_KEY = 'screen-lock-path'

function readLock(): boolean {
  try {
    return JSON.parse(localStorage.getItem(LOCK_KEY) || 'false')
  } catch {
    return false
  }
}

export const useLockStore = defineStore('lock', {
  state: () => ({
    isLock: readLock(),
    lockPath: localStorage.getItem(LOCK_PATH_KEY) || '/index'
  }),
  actions: {
    lockScreen(currentPath = '/index') {
      this.lockPath = currentPath
      this.isLock = true
      localStorage.setItem(LOCK_PATH_KEY, currentPath)
      localStorage.setItem(LOCK_KEY, 'true')
    },
    unlockScreen() {
      this.isLock = false
      this.lockPath = '/index'
      localStorage.setItem(LOCK_PATH_KEY, '/index')
      localStorage.setItem(LOCK_KEY, 'false')
    }
  }
})
