import { reactive } from 'vue'
import Dict from './Dict'
import { mergeOptions } from './DictOptions'

export default {
  install(app, options = {}) {
    mergeOptions(options)
    app.mixin({
      data() {
        if (!this.$options || this.$options.dicts === undefined || this.$options.dicts === null) return {}
        const dict = reactive(new Dict())
        dict.owner = this
        return { dict }
      },
      created() {
        if (!(this.dict instanceof Dict)) return
        options.onCreated?.(this.dict)
        this.dict.init(this.$options.dicts).then(() => {
          options.onReady?.(this.dict)
          this.$nextTick(() => {
            this.$emit('dictReady', this.dict)
            if (this.$options.methods?.onDictReady instanceof Function) {
              this.$options.methods.onDictReady.call(this, this.dict)
            }
          })
        })
      }
    })
  }
}
