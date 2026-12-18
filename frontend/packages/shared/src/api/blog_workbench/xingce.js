import request from '@shared/http/request'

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

// 单题详情。讲台从错题进入时用它把题目显示出来（错误答案与解析由前端折叠，逼用户先自己讲）
export function getQuestion(id) {
  return request({
    url: '/blog/workbench/xingce/question/' + id,
    method: 'get'
  })
}

// 维护题目答案与解析（admin/editor）
export function updateQuestion(data) {
  return request({
    url: '/blog/workbench/xingce/question',
    method: 'put',
    data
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

// 套卷批量交卷：一次事务判分全卷。data 形状 { paperId, answers:[{questionId, userAnswer}] }
// 135 题逐题提交会产生 135 个事务，套卷必须走这个接口；空题不会落记录也不会进错题本
export function submitPaper(data) {
  return request({
    url: '/blog/workbench/xingce/answer/submit-batch',
    method: 'post',
    data: data
  })
}

// 查询作答记录（套卷断点续考）。answer_record 上带 mode 与 paperId，所以作答状态可完整重建
export function listPaperRecords(query) {
  return request({
    url: '/blog/workbench/xingce/answer/records',
    method: 'get',
    params: query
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
