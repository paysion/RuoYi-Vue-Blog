import request from '@/utils/request'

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
