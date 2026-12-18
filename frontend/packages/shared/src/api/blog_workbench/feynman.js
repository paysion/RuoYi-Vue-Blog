import request from '@shared/http/request'

/**
 * 讲台 · 费曼卡片接口
 *
 * 注意：byKp 查不到卡片时，RuoYi 的 AjaxResult.success(null) 会**省略 data 字段**
 * （不是返回 data:null），所以调用方必须用 `res.data || null` 判断，不要用 `'data' in res`。
 */

// 待讲队列：due（今日到期）/ undone（未完成）/ pendingWrong（待讲清的错题）+ 两个总数
export function getFeynmanQueue() {
  return request({
    url: '/blog/workbench/xingce/feynman/queue',
    method: 'get'
  })
}

// 按知识点取卡：无卡时 data 缺省（视为 null），前端据此决定「建新卡」还是「进复习」
export function getCardByKp(kpId) {
  return request({
    url: '/blog/workbench/xingce/feynman/byKp/' + kpId,
    method: 'get'
  })
}

// 卡片详情：含关联题目、复习时间线、知识点路径、逾期天数
export function getCard(cardId) {
  return request({
    url: '/blog/workbench/xingce/feynman/' + cardId,
    method: 'get'
  })
}

// 新建卡片（服务端会写入时间线首行并计算 nextReviewTime）
export function addCard(data) {
  return request({
    url: '/blog/workbench/xingce/feynman',
    method: 'post',
    data: data
  })
}

// 编辑卡片（修正内容，不追加复习记录）
export function updateCard(data) {
  return request({
    url: '/blog/workbench/xingce/feynman',
    method: 'put',
    data: data
  })
}

// 复习一次：追加时间线一行并重算排期
export function reviewCard(cardId, data) {
  return request({
    url: '/blog/workbench/xingce/feynman/' + cardId + '/review',
    method: 'post',
    data: data
  })
}

// 删除卡片（连同复习时间线）
export function delCard(ids) {
  return request({
    url: '/blog/workbench/xingce/feynman/' + ids,
    method: 'delete'
  })
}
