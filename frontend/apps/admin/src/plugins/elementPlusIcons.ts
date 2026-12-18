import type { App } from 'vue'
import { Delete, Download, Edit, Plus, Refresh, Search, Sort } from '@element-plus/icons-vue'

const icons = { Delete, Download, Edit, Plus, Refresh, Search, Sort }

export function installElementPlusIcons(app: App) {
  Object.entries(icons).forEach(([name, component]) => {
    app.component(name, component)
  })
}
