import {
  ElLoading as Loading,
  ElMessage as Message,
  ElMessageBox as MessageBox,
  ElNotification as Notification
} from 'element-plus'

let loadingInstance: ReturnType<typeof Loading.service> | undefined

export default {
  msg(content: string) {
    Message.info(content)
  },
  msgError(content: string) {
    Message.error(content)
  },
  msgSuccess(content: string) {
    Message.success(content)
  },
  msgWarning(content: string) {
    Message.warning(content)
  },
  alert(content: string) {
    return MessageBox.alert(content, '系统提示')
  },
  alertError(content: string) {
    return MessageBox.alert(content, '系统提示', { type: 'error' })
  },
  alertSuccess(content: string) {
    return MessageBox.alert(content, '系统提示', { type: 'success' })
  },
  alertWarning(content: string) {
    return MessageBox.alert(content, '系统提示', { type: 'warning' })
  },
  notify(content: string) {
    Notification.info(content)
  },
  notifyError(content: string) {
    Notification.error(content)
  },
  notifySuccess(content: string) {
    Notification.success(content)
  },
  notifyWarning(content: string) {
    Notification.warning(content)
  },
  confirm(content: string) {
    return MessageBox.confirm(content, '系统提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  },
  prompt(content: string) {
    return MessageBox.prompt(content, '系统提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  },
  loading(content?: string) {
    loadingInstance = Loading.service({
      lock: true,
      text: content,
      background: 'rgba(0, 0, 0, 0.7)'
    })
  },
  closeLoading() {
    loadingInstance?.close()
    loadingInstance = undefined
  }
}
