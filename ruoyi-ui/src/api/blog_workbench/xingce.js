import request from '@/utils/request'

// 行测模块字典列表（[{id, name, sort}]，来自 blog_xingce_module；供筛选 chips 数据驱动，不硬编码）
export function listModules() {
  return request({
    url: '/blog/workbench/xingce/question/modules',
    method: 'get'
  })
}

// 查询行测题目列表（分页；题库管理与按模块刷题共用）
export function listQuestion(query) {
  return request({
    url: '/blog/workbench/xingce/question/list',
    method: 'get',
    params: query
  })
}

// 查询行测真题卷列表（题库管理的「来源卷」筛选项）
export function listPaper(query) {
  return request({
    url: '/blog/workbench/xingce/paper/list',
    method: 'get',
    params: query
  })
}

// 查询资料分析材料详情（资料分析题作答前先读材料）
export function getMaterial(id) {
  return request({
    url: '/blog/workbench/xingce/material/' + id,
    method: 'get'
  })
}

// 提交单题作答：服务端判分 + 落做题记录 + 答错收录错题本
export function submitAnswer(data) {
  return request({
    url: '/blog/workbench/xingce/answer/submit',
    method: 'post',
    data: data
  })
}

// 触发行测真题爬取（后台异步执行；逐题入库题库。申论爬取走 api/blog_workbench/shenlun.js）
export function triggerCrawl(params) {
  return request({
    url: '/blog/workbench/xingce/spider/crawl',
    method: 'post',
    params: params
  })
}
