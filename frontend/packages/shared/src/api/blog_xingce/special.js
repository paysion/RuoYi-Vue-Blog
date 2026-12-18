import request from '@shared/http/request'

// 行测专项专题资料库：专题总览（统计、模块、专题）
export function getSpecialOverview() {
  return request({
    url: '/blog/xingce/special/overview',
    method: 'get'
  })
}

// 专题题目列表（分页；支持关键词、年份、地区筛选）
export function getSpecialQuestions(topicId, query) {
  return request({
    url: '/blog/xingce/special/topics/' + encodeURIComponent(topicId) + '/questions',
    method: 'get',
    params: query
  })
}

// 首页关键词检索：命中题目摘要（每个专题最多一条）
export function searchSpecialQuestions(keyword) {
  return request({
    url: '/blog/xingce/special/search',
    method: 'get',
    params: { keyword, limit: 22 }
  })
}
