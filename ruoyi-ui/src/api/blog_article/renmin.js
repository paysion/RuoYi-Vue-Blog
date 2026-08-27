import request from '@/utils/request'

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
