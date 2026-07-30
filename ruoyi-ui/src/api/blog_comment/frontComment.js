import request from '@/utils/request'

// 获取文章评论列表
export function listComments(articleId, pageNum = 1, pageSize = 10) {
  return request({
    url: '/blog/comment/list/' + articleId,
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

// 获取某分类下最新评论（文章列表右侧卡片用）
export function listLatestComments(categoryId, limit = 8) {
  return request({
    url: '/blog/comment/latest/' + categoryId,
    method: 'get',
    params: { limit }
  })
}
