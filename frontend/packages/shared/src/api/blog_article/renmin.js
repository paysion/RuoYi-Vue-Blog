import request from '@shared/http/request'

// 查询人民时评列表
export function listRenmin(query) {
  return request({
    url: '/blog/renmin/list',
    method: 'get',
    params: query
  })
}

// 查询人民时评详情
export function getRenmin(id) {
  return request({
    url: '/blog/renmin/' + id,
    method: 'get'
  })
}

// 手动抓取最新人民时评（今天）
export function fetchRenmin() {
  return request({
    url: '/blog/renmin/fetch',
    method: 'post',
    timeout: 20000
  })
}

// 归档文章
export function archiveRenmin(id) {
  return request({
    url: '/blog/renmin/archive/' + id,
    method: 'post'
  })
}

// 取消归档文章
export function unarchiveRenmin(id) {
  return request({
    url: '/blog/renmin/unarchive/' + id,
    method: 'post'
  })
}

// 我的笔记汇总（批注按 tag 分组 + 标记按 mark_type 分组）
export function getRenminNoteSummary() {
  return request({
    url: '/blog/renmin/note/summary',
    method: 'get'
  })
}

// ===== 正文标记 =====
export function listMarkers(articleId) {
  return request({
    url: '/blog/renmin/marker/list/' + articleId,
    method: 'get'
  })
}
export function addMarker(data) {
  return request({
    url: '/blog/renmin/marker',
    method: 'post',
    data: data
  })
}
export function delMarker(id) {
  return request({
    url: '/blog/renmin/marker/' + id,
    method: 'delete'
  })
}

// ===== 批注 =====
export function listAnnotations(articleId) {
  return request({
    url: '/blog/renmin/annotation/list/' + articleId,
    method: 'get'
  })
}
export function addAnnotation(data) {
  return request({
    url: '/blog/renmin/annotation',
    method: 'post',
    data: data
  })
}
export function updateAnnotation(data) {
  return request({
    url: '/blog/renmin/annotation',
    method: 'put',
    data: data
  })
}
export function delAnnotation(id) {
  return request({
    url: '/blog/renmin/annotation/' + id,
    method: 'delete'
  })
}
