import request from '@shared/http/request'
import { ElMessage } from 'element-plus'

const baseURL = import.meta.env.VITE_BASE_API || ''

function saveBlob(blob, filename) {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename || 'download'
  document.body.appendChild(link)
  link.click()
  link.remove()
  URL.revokeObjectURL(url)
}

async function getBlob(url, fallbackName) {
  const data = await request({ url, method: 'get', responseType: 'blob' })
  saveBlob(data instanceof Blob ? data : new Blob([data]), fallbackName)
}

export default {
  name(name, isDelete = true) {
    return getBlob(`${baseURL}/common/download?fileName=${encodeURIComponent(name)}&delete=${isDelete}`, name)
  },
  resource(resource) {
    const name = String(resource).split('/').pop() || 'download'
    return getBlob(`${baseURL}/common/download/resource?resource=${encodeURIComponent(resource)}`, name)
  },
  zip(url, name) {
    return getBlob(`${baseURL}${url}`, name)
  },
  saveAs(blob, name) {
    saveBlob(blob, name)
  },
  printErrMsg(data) {
    ElMessage.error(data?.msg || '下载文件出现错误，请联系管理员！')
  }
}
