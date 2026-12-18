import request from '@shared/http/request'

// ===== 行测素材卡 =====
// 与资料分析题附属材料（xingce.js 的 getMaterial）区分：
// 这里保存用户自己整理的公式、口诀、易错点和任意行列速记表。

export function listMaterialCard(query) {
  return request({
    url: '/blog/workbench/xingce/card/list',
    method: 'get',
    params: query
  })
}

export function getMaterialCard(id) {
  return request({
    url: '/blog/workbench/xingce/card/' + id,
    method: 'get'
  })
}

export function addMaterialCard(data) {
  return request({
    url: '/blog/workbench/xingce/card',
    method: 'post',
    data: data
  })
}

export function updateMaterialCard(data) {
  return request({
    url: '/blog/workbench/xingce/card',
    method: 'put',
    data: data
  })
}

export function reviewMaterialCard(id) {
  return request({
    url: '/blog/workbench/xingce/card/' + id + '/review',
    method: 'post'
  })
}

export function delMaterialCard(ids) {
  return request({
    url: '/blog/workbench/xingce/card/' + ids,
    method: 'delete'
  })
}
