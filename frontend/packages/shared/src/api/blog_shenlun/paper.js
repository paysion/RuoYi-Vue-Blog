import request from '@shared/http/request'

// 查询申论真题卷列表（可按 province/year 过滤；不含整卷 HTML 大字段）
export function listPaper(query) {
  return request({
    url: '/blog/shenlun/paper/list',
    method: 'get',
    params: query
  })
}

// 查询申论真题卷详情（含整卷 HTML 与参考答案）
export function getPaper(id) {
  return request({
    url: '/blog/shenlun/paper/' + id,
    method: 'get'
  })
}

// ===== 正文标记（复用人民时评存储，module=shenlun_paper，需登录） =====

// 查询当前用户对某试卷的标记列表
export function listMarkers(paperId) {
  return request({
    url: '/blog/shenlun/paper/marker/list/' + paperId,
    method: 'get'
  })
}

// 新增标记（返回带 id 的 marker）
export function addMarker(data) {
  return request({
    url: '/blog/shenlun/paper/marker',
    method: 'post',
    data: data
  })
}

// 删除标记
export function delMarker(id) {
  return request({
    url: '/blog/shenlun/paper/marker/' + id,
    method: 'delete'
  })
}

// ===== 批注（复用人民时评存储，module=shenlun_paper，需登录） =====

// 查询当前用户对某试卷的批注列表
export function listAnnotations(paperId) {
  return request({
    url: '/blog/shenlun/paper/annotation/list/' + paperId,
    method: 'get'
  })
}

// 新增批注（返回带 id 的 annotation）
export function addAnnotation(data) {
  return request({
    url: '/blog/shenlun/paper/annotation',
    method: 'post',
    data: data
  })
}

// 更新批注
export function updateAnnotation(data) {
  return request({
    url: '/blog/shenlun/paper/annotation',
    method: 'put',
    data: data
  })
}

// 删除批注
export function delAnnotation(id) {
  return request({
    url: '/blog/shenlun/paper/annotation/' + id,
    method: 'delete'
  })
}
