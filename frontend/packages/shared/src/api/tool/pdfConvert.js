import request from '@shared/http/request'

// 提交 PDF 转 Word 任务
export function submitPdfConvert(data) {
  return request({
    url: '/tool/pdf-convert/tasks',
    method: 'post',
    data,
    timeout: 120000,
    headers: { repeatSubmit: false }
  })
}

// 查询当前用户的转换记录
export function listPdfConvertTasks(status) {
  return request({
    url: '/tool/pdf-convert/tasks',
    method: 'get',
    params: status ? { status } : {}
  })
}

// 查询任务详情
export function getPdfConvertTask(id) {
  return request({
    url: '/tool/pdf-convert/tasks/' + id,
    method: 'get'
  })
}

// 下载转换结果
export function downloadPdfConvertTask(id) {
  return request({
    url: '/tool/pdf-convert/tasks/' + id + '/download',
    method: 'get',
    responseType: 'blob',
    timeout: 120000
  })
}

// 删除转换记录
export function deletePdfConvertTask(id) {
  return request({
    url: '/tool/pdf-convert/tasks/' + id,
    method: 'delete'
  })
}

// 查询服务配置和可用状态
export function getPdfConvertConfig() {
  return request({
    url: '/tool/pdf-convert/config',
    method: 'get'
  })
}
