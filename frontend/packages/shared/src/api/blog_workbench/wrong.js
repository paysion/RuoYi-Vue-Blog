import request from '@shared/http/request'

/**
 * 错题本接口
 *
 * 错题的写入发生在判分时（/blog/workbench/xingce/answer/submit 答错自动收录），
 * 这里只有读与状态流转。错题不单独占工作台菜单，它服务于「今日」第②块和讲台左栏「待讲清的错题」。
 */

// 错题列表（联题目表带出题干/选项/答案/解析/模块名，以及 hasCard 是否已建费曼卡）
export function listWrong(query) {
  return request({
    url: '/blog/workbench/xingce/wrong/list',
    method: 'get',
    params: query
  })
}

// 状态流转（1=已掌握，0=放回错题中）
export function updateWrongStatus(id, status) {
  return request({
    url: '/blog/workbench/xingce/wrong/' + id,
    method: 'put',
    data: { status: status }
  })
}

// 移出错题本
export function delWrong(ids) {
  return request({
    url: '/blog/workbench/xingce/wrong/' + ids,
    method: 'delete'
  })
}
