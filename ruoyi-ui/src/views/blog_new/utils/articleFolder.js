export const ARTICLE_FOLDER_ICONS = [
  { value: 'el-icon-folder', label: '文件夹' },
  { value: 'el-icon-folder-opened', label: '打开' },
  { value: 'el-icon-document', label: '文档' },
  { value: 'el-icon-document-copy', label: '资料' },
  { value: 'el-icon-notebook-2', label: '笔记' },
  { value: 'el-icon-collection', label: '合集' },
  { value: 'el-icon-data-analysis', label: '分析' },
  { value: 'el-icon-edit-outline', label: '写作' },
  { value: 'el-icon-star-off', label: '收藏' },
  { value: 'el-icon-tickets', label: '清单' }
]

export const ARTICLE_FOLDER_COLORS = [
  { value: '#4a7c74', label: '青瓷' },
  { value: '#3d6b9f', label: '黛蓝' },
  { value: '#b2664d', label: '赭石' },
  { value: '#7a6ba8', label: '藤紫' },
  { value: '#8f7538', label: '秋香' },
  { value: '#68736f', label: '墨灰' }
]

export function flattenArticleFolders(folders, depth = 0, parentPath = [], rows = []) {
  ;(folders || []).forEach(folder => {
    const path = parentPath.concat({ id: folder.id, name: folder.name })
    rows.push({
      ...folder,
      depth,
      path,
      label: depth > 0 ? '- '.repeat(depth) + folder.name : folder.name
    })
    if (folder.children && folder.children.length) {
      flattenArticleFolders(folder.children, depth + 1, path, rows)
    }
  })
  return rows
}

export function folderPathText(row) {
  if (!row || !row.path || !row.path.length) return '未归档'
  return row.path.map(item => item.name).join(' / ')
}

export function folderIconClass(folder) {
  return (folder && folder.icon) || 'el-icon-folder'
}

export function folderColor(folder) {
  return (folder && folder.color) || '#4a7c74'
}
