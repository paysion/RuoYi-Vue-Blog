import request from '@/utils/request'

// 查询API接口文档列表
export function listApiDoc(query) {
  return request({
    url: '/apiDoc/doc/list',
    method: 'get',
    params: query
  })
}

// 查询API接口文档详细
export function getApiDoc(id) {
  return request({
    url: '/apiDoc/doc/' + id,
    method: 'get'
  })
}