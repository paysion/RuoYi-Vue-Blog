import request from '@shared/http/request'

/**
 * 工作台「今日」页的补充接口
 *
 * 行动清单（待复习 / 待讲清）走 feynman.js 的 getFeynmanQueue；
 * 这里只有「③ 接着上次」与「④ 进度统计」两块。
 */

// 接着上次刷（行测侧）：hasRecord 为 false 表示还没做过题
export function getTodayResume() {
  return request({
    url: '/blog/workbench/xingce/today/resume',
    method: 'get'
  })
}

// 学习统计：今日/本周题量与正确率、连续天数、已掌握知识点数、各模块正确率
export function getTodayStats() {
  return request({
    url: '/blog/workbench/xingce/today/stats',
    method: 'get'
  })
}
