import { mergeRecursive } from '@shared/utils/ruoyi'
import DictMeta from './DictMeta'
import DictData from './DictData'

const DEFAULT_DICT_OPTIONS = { types: [] }

export default class Dict {
  constructor() {
    this.owner = null
    this.label = {}
    this.type = {}
  }

  init(options) {
    if (Array.isArray(options)) options = { types: options }
    const opts = mergeRecursive(DEFAULT_DICT_OPTIONS, options || {})
    if (opts.types === undefined) throw new Error('need dict types')
    const tasks = []
    this._dictMetas = opts.types.map(type => DictMeta.parse(type))
    this._dictMetas.forEach(dictMeta => {
      const type = dictMeta.type
      this.label[type] = {}
      this.type[type] = []
      if (!dictMeta.lazy) tasks.push(loadDict(this, dictMeta))
    })
    return Promise.all(tasks)
  }

  reloadDict(type) {
    const dictMeta = this._dictMetas.find(item => item.type === type)
    if (dictMeta === undefined) return Promise.reject(`the dict meta of ${type} was not found`)
    return loadDict(this, dictMeta)
  }
}

function loadDict(dict, dictMeta) {
  return dictMeta.request(dictMeta).then(response => {
    const type = dictMeta.type
    let items = dictMeta.responseConverter(response, dictMeta)
    if (!Array.isArray(items)) {
      console.error('the return of responseConverter must be Array.<DictData>')
      items = []
    } else if (items.filter(item => item instanceof DictData).length !== items.length) {
      console.error('the type of elements in dicts must be DictData')
      items = []
    }
    dict.type[type].splice(0, Number.MAX_SAFE_INTEGER, ...items)
    items.forEach(item => {
      dict.label[type][item.value] = item.label
    })
    return items
  })
}
