import request from '@shared/http/request'

// 批量迁移文章
export function migrateArticles(data) {
  return request({
    url: '/blog/article/migrate',
    method: 'post',
    data: data
  })
}

// 查询博客文章列表
export function listArticle(query) {
  return request({
    url: '/blog/article/list',
    method: 'get',
    params: query
  })
}

// 公开文章搜索：标题、摘要、正文与标签，仅返回已发布文章
export function searchArticles(query) {
  return request({
    url: '/blog/article/search',
    method: 'get',
    params: query
  })
}

// 后台文章列表（可按 status 筛选：'' 全部 / '0' 已发布 / '1' 草稿）；前台用的是上面的 listArticle
export function listManageArticle(query) {
  return request({
    url: '/blog/article/manage/list',
    method: 'get',
    params: query
  })
}

// 查询当前作者的私有文章文件夹树
export function getArticleFolderTree() {
  return request({
    url: '/blog/article/folder/tree',
    method: 'get'
  })
}

// 新增私有文章文件夹
export function addArticleFolder(data) {
  return request({
    url: '/blog/article/folder',
    method: 'post',
    data: data
  })
}

// 修改私有文章文件夹
export function updateArticleFolder(data) {
  return request({
    url: '/blog/article/folder',
    method: 'put',
    data: data
  })
}

// 删除私有文章文件夹
export function deleteArticleFolder(id) {
  return request({
    url: '/blog/article/folder/' + id,
    method: 'delete'
  })
}

// 查询博客文章详细
export function getArticle(id) {
  return request({
    url: '/blog/article/detail/' + id,
    method: 'get'
  })
}

// 首页内容流：最新 / 热门文章与最新评论
export function getHomeFeed(params) {
  return request({
    url: '/blog/article/home',
    method: 'get',
    params
  })
}

// 当前用户对文章的点赞、收藏状态
export function getArticleInteraction(id) {
  return request({
    url: '/blog/article/interaction/' + id,
    method: 'get'
  })
}

// 切换点赞
export function toggleArticleLike(id) {
  return request({
    url: '/blog/article/toggleLike/' + id,
    method: 'put'
  })
}

// 切换收藏
export function toggleArticleFavorite(id) {
  return request({
    url: '/blog/article/toggleFavorite/' + id,
    method: 'put'
  })
}

// 我的收藏
export function listFavoriteArticles(query) {
  return request({
    url: '/blog/article/favorites',
    method: 'get',
    params: query
  })
}

// 后台编辑用：读取单篇文章（不增加浏览量，且能看到草稿）
export function getArticleForEdit(id) {
  return request({
    url: '/blog/article/edit/' + id,
    method: 'get'
  })
}

// 新增博客文章
export function addArticle(data) {
  return request({
    url: '/blog/article/save',
    method: 'post',
    data: data
  })
}

// 修改博客文章
export function updateArticle(data) {
  return request({
    url: '/blog/article/update',
    method: 'put',
    data: data
  })
}

// 上传文章正文图片
export function uploadArticleImage(data) {
  return request({
    url: '/blog/article/upload',
    method: 'post',
    headers: { 'Content-Type': 'multipart/form-data' },
    data: data
  })
}

// 删除博客文章
export function delArticle(id) {
  return request({
    url: '/blog/article/delete/' + id,
    method: 'delete'
  })
}

// ===== 兼容门户端仍在使用的历史命名 =====
export const getArticleDetail = getArticle
export const saveArticle = addArticle
export const deleteArticle = delArticle
export const likeArticle = toggleArticleLike

export function getStatistics() {
  return request({ url: '/blog/article/statistics', method: 'get' })
}

export function getUserProfile() {
  return request({ url: '/blog/article/profile', method: 'get' })
}

export function updateUserProfile(data) {
  return request({ url: '/blog/article/profile', method: 'put', data })
}

export function getMyArticles(query) {
  return request({ url: '/blog/article/my', method: 'get', params: query })
}

export function moveArticles(data) {
  return request({ url: '/blog/article/move', method: 'put', data })
}

export function getComments(articleId, query) {
  return request({ url: `/blog/comment/list/${articleId}`, method: 'get', params: query })
}

export function addComment(data) {
  return request({ url: '/blog/comment/add', method: 'post', data })
}

export function getUserStats(userId) {
  return request({ url: '/blog/user/stats', method: 'get', params: { userId } })
}
