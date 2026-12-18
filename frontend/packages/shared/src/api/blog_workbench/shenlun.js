import request from '@shared/http/request'

// 触发申论真题爬取（后台异步执行；整卷入库「往年真题」blog_shenlun_paper）
export function triggerShenlunCrawl(params) {
  return request({
    url: '/blog/workbench/shenlun/spider/crawl',
    method: 'post',
    params: params
  })
}

// ===== 申论文章（范文 / 练习稿 / 复盘笔记，靠 articleType 区分）=====
// 写作与复盘页写稿存 practice、复盘存 review，用 paperId + questionNo 关联到具体某套卷的某道题

export function listArticle(query) {
  return request({
    url: '/blog/workbench/shenlun/article/list',
    method: 'get',
    params: query
  })
}

export function getArticle(id) {
  return request({
    url: '/blog/workbench/shenlun/article/' + id,
    method: 'get'
  })
}

export function addArticle(data) {
  return request({
    url: '/blog/workbench/shenlun/article',
    method: 'post',
    data: data
  })
}

export function updateArticle(data) {
  return request({
    url: '/blog/workbench/shenlun/article',
    method: 'put',
    data: data
  })
}

export function delArticle(ids) {
  return request({
    url: '/blog/workbench/shenlun/article/' + ids,
    method: 'delete'
  })
}

// ===== 申论素材卡 =====
// 类别用 tags 承载（预置一组考公高频话题，不做自由输入）

export function listMaterial(query) {
  return request({
    url: '/blog/workbench/shenlun/material/list',
    method: 'get',
    params: query
  })
}

export function getMaterial(id) {
  return request({
    url: '/blog/workbench/shenlun/material/' + id,
    method: 'get'
  })
}

export function addMaterial(data) {
  return request({
    url: '/blog/workbench/shenlun/material',
    method: 'post',
    data: data
  })
}

export function updateMaterial(data) {
  return request({
    url: '/blog/workbench/shenlun/material',
    method: 'put',
    data: data
  })
}

export function delMaterial(ids) {
  return request({
    url: '/blog/workbench/shenlun/material/' + ids,
    method: 'delete'
  })
}

// 抽卡复习一次：复习次数 +1、刷新最近复习时间（不做间隔调度 —— 素材卡的目的是「还能不能想起来」）
export function reviewMaterial(id) {
  return request({
    url: '/blog/workbench/shenlun/material/' + id + '/review',
    method: 'post'
  })
}
