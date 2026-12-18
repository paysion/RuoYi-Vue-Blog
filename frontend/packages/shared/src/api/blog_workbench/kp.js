import request from '@shared/http/request'

/**
 * 知识点树接口（讲台左栏「知识树」页签 + 数据区「知识点大纲维护」）
 */

// 知识点树。每个节点带 nodeStatus（none/draft/stuck/review/mastered），父节点取子节点聚合
export function getKpTree(module) {
  return request({
    url: '/blog/workbench/xingce/kp/tree',
    method: 'get',
    params: { module: module }
  })
}

// 知识点列表（扁平，不带卡片状态）
export function listKp(query) {
  return request({
    url: '/blog/workbench/xingce/kp/list',
    method: 'get',
    params: query
  })
}

export function getKp(id) {
  return request({
    url: '/blog/workbench/xingce/kp/' + id,
    method: 'get'
  })
}

export function addKp(data) {
  return request({
    url: '/blog/workbench/xingce/kp',
    method: 'post',
    data: data
  })
}

export function updateKp(data) {
  return request({
    url: '/blog/workbench/xingce/kp',
    method: 'put',
    data: data
  })
}

// 删除知识点：有子节点或已被费曼卡引用时服务端会拒绝
export function delKp(ids) {
  return request({
    url: '/blog/workbench/xingce/kp/' + ids,
    method: 'delete'
  })
}

// 某知识点下已挂的题目（带题干）
export function listLinkedQuestions(kpId) {
  return request({
    url: '/blog/workbench/xingce/kp/' + kpId + '/questions',
    method: 'get'
  })
}

// 批量挂题（幂等，重复挂载返回 0）
export function linkQuestions(kpId, questionIds) {
  return request({
    url: '/blog/workbench/xingce/kp/' + kpId + '/link',
    method: 'post',
    data: questionIds
  })
}

// 解除挂载
export function unlinkQuestions(kpId, questionIds) {
  return request({
    url: '/blog/workbench/xingce/kp/' + kpId + '/link',
    method: 'delete',
    data: questionIds
  })
}
