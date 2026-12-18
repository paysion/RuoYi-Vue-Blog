import request from '@shared/http/request'

// 查询博客评论列表
export function listComment(query) {
  return request({
    url: '/blog_comment/comment/list',
    method: 'get',
    params: query
  })
}

// 查询博客评论详细
export function getComment(id) {
  return request({
    url: '/blog_comment/comment/' + id,
    method: 'get'
  })
}

// 新增博客评论
export function addComment(data) {
  return request({
    url: '/blog_comment/comment',
    method: 'post',
    data: data
  })
}

// 修改博客评论
export function updateComment(data) {
  return request({
    url: '/blog_comment/comment',
    method: 'put',
    data: data
  })
}

// 删除博客评论
export function delComment(id) {
  return request({
    url: '/blog_comment/comment/' + id,
    method: 'delete'
  })
}
