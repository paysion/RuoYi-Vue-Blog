import request from '@shared/http/request'

// 获取文章评论列表
export function listComments(articleId, pageNum = 1, pageSize = 10) {
  return request({
    url: '/blog/comment/list/' + articleId,
    method: 'get',
    params: { pageNum, pageSize }
  })
}

// 获取某条评论下的回复
export function listChildComments(parentId, pageNum = 1, pageSize = 20) {
  return request({
    url: '/blog/comment/children/' + parentId,
    method: 'get',
    params: { pageNum, pageSize }
  })
}

// 发表评论
export function addComment(data) {
  return request({
    url: '/blog/comment/add',
    method: 'post',
    data: data
  })
}

// 删除自己的评论（管理员可删除任意评论）
export function delComment(commentId) {
  return request({
    url: '/blog/comment/delete/' + commentId,
    method: 'delete'
  })
}

// 点赞评论
export function likeComment(commentId) {
  return request({
    url: '/blog/comment/like/' + commentId,
    method: 'post'
  })
}

// 获取某分类下最新评论（文章列表右侧卡片用）
export function listLatestComments(categoryId, limit = 8) {
  return request({
    url: '/blog/comment/latest/' + categoryId,
    method: 'get',
    params: { limit }
  })
}
