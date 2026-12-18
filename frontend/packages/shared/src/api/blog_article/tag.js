import request from '@shared/http/request'

// 查询博客标签列表
export function listTag(query) {
  return request({
    url: '/blog_article/tag/list',
    method: 'get',
    params: query
  })
}

// 查询全部博客标签（不分页）
export function listAllTag() {
  return request({
    url: '/blog_article/tag/listAll',
    method: 'get'
  })
}

// 查询博客标签详细
export function getTag(id) {
  return request({
    url: '/blog_article/tag/' + id,
    method: 'get'
  })
}

// 新增博客标签
export function addTag(data) {
  return request({
    url: '/blog_article/tag',
    method: 'post',
    data: data
  })
}

// 修改博客标签
export function updateTag(data) {
  return request({
    url: '/blog_article/tag',
    method: 'put',
    data: data
  })
}

// 删除博客标签
export function delTag(id) {
  return request({
    url: '/blog_article/tag/' + id,
    method: 'delete'
  })
}
