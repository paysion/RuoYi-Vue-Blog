import request from '@shared/http/request'

// 查询博客分类列表
export function listCategory(query) {
  return request({
    url: '/blog_article/category/list',
    method: 'get',
    params: query
  })
}

// 查询博客分类下拉树
export function treeSelect() {
  return request({
    url: '/blog_article/category/treeSelect',
    method: 'get'
  })
}

// 根据code获取分类子树
export function getCategoryTreeByCode(code) {
  return request({
    url: '/blog_article/category/treeByCode/' + code,
    method: 'get'
  })
}

// 查询博客分类详细
export function getCategory(id) {
  return request({
    url: '/blog_article/category/' + id,
    method: 'get'
  })
}

// 新增博客分类
export function addCategory(data) {
  return request({
    url: '/blog_article/category',
    method: 'post',
    data: data
  })
}

// 修改博客分类
export function updateCategory(data) {
  return request({
    url: '/blog_article/category',
    method: 'put',
    data: data
  })
}

// 删除博客分类
export function delCategory(id) {
  return request({
    url: '/blog_article/category/' + id,
    method: 'delete'
  })
}
