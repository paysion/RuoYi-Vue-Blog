import request from '@shared/http/request'

// 查询订阅源列表
export function listSource(query) {
  return request({
    url: '/blog_people_daily/source/list',
    method: 'get',
    params: query
  })
}

// 查询订阅源详细
export function getSource(id) {
  return request({
    url: '/blog_people_daily/source/' + id,
    method: 'get'
  })
}

// 修改订阅源（备注/排序）
export function updateSource(data) {
  return request({
    url: '/blog_people_daily/source',
    method: 'put',
    data: data
  })
}

// 修改订阅源启停状态
export function changeSourceStatus(id, status) {
  return request({
    url: '/blog_people_daily/source/changeStatus/' + id + '/' + status,
    method: 'put'
  })
}