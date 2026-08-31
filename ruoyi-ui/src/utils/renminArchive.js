/**
 * 人民时评 归档/取消归档 的确认文案与分级提示
 * 只负责生成文案/分级，不带 UI 逻辑（$confirm / toast 由调用方执行）
 */

/**
 * 取 publishTime 的本地日期 yyyy-MM-dd；解析失败返回 ''
 * @param {*} publishTime 数据库 publish_time（可能带 T 或时间）
 */
function articleDateStr(publishTime) {
  if (publishTime == null) return ''
  const t = String(publishTime).replace('T', ' ').slice(0, 10)
  return /^\d{4}-\d{2}-\d{2}$/.test(t) ? t : ''
}

/**
 * 归　档：统一确认文案
 * @param {string} title 展示用标题（列表/详情各自的可见标题）
 */
export function archiveConfirmText(title) {
  return `确定要将文章《${title}》归档吗？归档后可在「查看归档」中查看。`
}

/**
 * 取消归档：按文章年龄分级返回确认配置
 * @param {string}  title 展示用标题
 * @param {*}      publishTime 文章出版时间
 * @returns {{ message: string, type: 'warning'|'error', date: string, riskDelete: boolean }}
 */
export function unarchiveConfirm(title, publishTime) {
  const date = articleDateStr(publishTime)

  // 无日期兜底
  if (!date) {
    return { message: `确定要取消归档《${title}》吗？`, type: 'warning', date: '', riskDelete: false }
  }

  const now = new Date()
  const nowMid = new Date(now.getFullYear(), now.getMonth(), now.getDate())
  const [y, mo, d] = date.split('-').map(Number)
  const pub = new Date(y, mo - 1, d)

  // 超过一年：会被月度清理永久删除（含批注/标记），强警告
  const oneYearAgo = new Date(now.getFullYear() - 1, now.getMonth(), now.getDate())
  const isOlderThanOneYear = pub.getTime() < oneYearAgo.getTime()
  if (isOlderThanOneYear) {
    return {
      message: `《${title}》发布于 ${date}，已超过一年。取消归档后，它将在每月清理任务中被永久删除，您在该文的批注与标记也会一并丢失且无法恢复。确定要继续吗？`,
      type: 'error', date, riskDelete: true
    }
  }

  // 今天：回到今日时评
  if (pub.getTime() === nowMid.getTime()) {
    return { message: `确定要取消归档《${title}》吗？`, type: 'warning', date, riskDelete: false }
  }

  // 非今天但一年内：指明回到哪个日期
  return {
    message: `确定要取消归档《${title}》吗？它发布于 ${date}，取消后将于该日期的「今日时评」中显示。`,
    type: 'warning', date, riskDelete: false
  }
}
