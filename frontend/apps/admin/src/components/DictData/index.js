import { ref } from 'vue'
import store from '@/stores/compat'
import DataDict from '@/utils/dict'
import { getDicts } from '@shared/api/system/dict/data'

const pendingDictRequests = new Map()

function findCachedDict(type) {
  try {
    return store.getters.dict?.find(item => item.key === type)?.value ?? null
  } catch {
    return null
  }
}

function loadDict(type) {
  const cached = findCachedDict(type)
  if (cached) return Promise.resolve(cached)

  const pending = pendingDictRequests.get(type)
  if (pending) return pending

  const task = getDicts(type)
    .then(res => {
      const data = res.data || []
      store.dispatch('dict/setDict', { key: type, value: data })
      return data
    })
    .finally(() => pendingDictRequests.delete(type))

  pendingDictRequests.set(type, task)
  return task
}

export function useDict(...types) {
  const result = {}
  types.forEach(type => {
    const data = ref([])
    result[type] = data

    const cached = findCachedDict(type)
    if (cached) {
      data.value = cached
      return
    }

    loadDict(type).then(items => {
      data.value = items
    }).catch(() => {})
  })
  return result
}

function install(app) {
  app.use(DataDict, {
    metas: {
      '*': {
        labelField: 'dictLabel',
        valueField: 'dictValue',
        request(dictMeta) {
          return loadDict(dictMeta.type)
        }
      }
    }
  })
  app.config.globalProperties.useDict = useDict
}

export default { install }
