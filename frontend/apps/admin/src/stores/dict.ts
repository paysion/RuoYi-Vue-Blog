import { defineStore } from 'pinia'

export const useDictStore = defineStore('dict', {
  state: () => ({
    dict: [] as Array<{ key: string | null; value: unknown }>
  }),
  actions: {
    setDict(data: { key: string | null; value: unknown }) {
      if (data?.key !== null && data?.key !== '') {
        const index = this.dict.findIndex(item => item.key === data.key)
        if (index >= 0) {
          this.dict[index].value = data.value
        } else {
          this.dict.push({ key: data.key, value: data.value })
        }
      }
    },
    removeDict(key: string) {
      const index = this.dict.findIndex(item => item.key === key)
      if (index >= 0) this.dict.splice(index, 1)
    },
    cleanDict() {
      this.dict = []
    }
  }
})
