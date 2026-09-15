import request from '@/utils/request'

// 查询行测真题卷列表（可按 year 过滤；不含题目）
export function listPaper(query) {
  return request({
    url: '/blog/xingce/paper/list',
    method: 'get',
    params: query
  })
}

// 查询行测真题卷详情（卷信息 + 按题号排序的整卷题目，含答案/解析与资料分析材料）
export function getPaperQuestions(id) {
  return request({
    url: '/blog/xingce/paper/' + id + '/questions',
    method: 'get'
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