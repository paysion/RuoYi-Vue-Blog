import request from '@/utils/request'

// 查询行测真题卷列表（可按 year 过滤；不含题目）
export function listPaper(query) {
  return request({
    url: '/blog/xingce/paper/list',
    method: 'get',
    params: query
  })
}

// 查询行测真题卷详情（卷信息 + 按题号排序的整卷题目，含资料分析材料）
//
// withAnswer 不传时后端默认为 true（「往年真题」阅卷浏览页需要答案）；
// **套卷模拟作答必须显式传 false** —— 这个接口是免登录的，带答案意味着答案就在浏览器里，
// 作答就成了走形式。
export function getPaperQuestions(id, withAnswer) {
  return request({
    url: '/blog/xingce/paper/' + id + '/questions',
    method: 'get',
    params: withAnswer === undefined ? {} : { withAnswer: withAnswer }
  })
}

// ===== 批注（复用人民时评存储，module=xingce_paper，需登录） =====

// 查询当前用户对某试卷的批注列表
export function listAnnotations(paperId) {
  return request({
    url: '/blog/xingce/paper/annotation/list/' + paperId,
    method: 'get'
  })
}

// 新增批注（返回带 id 的 annotation）
export function addAnnotation(data) {
  return request({
    url: '/blog/xingce/paper/annotation',
    method: 'post',
    data: data
  })
}

// 更新批注
export function updateAnnotation(data) {
  return request({
    url: '/blog/xingce/paper/annotation',
    method: 'put',
    data: data
  })
}

// 删除批注
export function delAnnotation(id) {
  return request({
    url: '/blog/xingce/paper/annotation/' + id,
    method: 'delete'
  })
}