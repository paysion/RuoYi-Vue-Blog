/**
 * 行测题面数据的展示层工具
 *
 * 库里两种字段形状需要在这里归一化：
 *   1. stem / material.content 是 HTML 片段（爬虫原样落库），表格里预览必须先剥标签；
 *   2. options 是 JSON 数组字符串，且每项自带字母前缀（如 "A、5514亿元"），
 *      直接渲染会和模板里的字母徽章重复成「A A、5514亿元」。
 */

/** 模块 tag 的配色轮换，与原型 .tag.blue/.coral/.lav/.gray 对应（色值由 SCSS 定义） */
export const TAG_CLASSES = ['blue', 'coral', 'lav', 'gray']

/** 模块中文名 → 题型中文名 */
export const QUESTION_TYPE_TEXT = {
  single: '单选',
  material: '资料分析'
}

/**
 * 剥离 HTML 标签，用于题干预览与纯文本场景
 * 只处理爬虫题面里实际会出现的实体，不做完整 HTML 解析
 *
 * @param {String} html 原始 HTML 片段
 * @returns {String} 纯文本
 */
export function stripHtml(html) {
  if (!html) {
    return ''
  }
  return String(html)
    .replace(/<[^>]*>/g, '')
    .replace(/&nbsp;/g, ' ')
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/&quot;/g, '"')
    .replace(/&#39;/g, "'")
    .replace(/&amp;/g, '&')
    .replace(/\s+/g, ' ')
    .trim()
}

/**
 * 解析 options（JSON 数组字符串）为 [{ letter, text }]
 *
 * 字母取数组下标而非文本前缀：库里每项都是 "A、xxx" 形式，用前缀会导致
 * 模板的字母徽章与文本重复。脏数据（非 JSON）按行切分兜底，不炸页面。
 *
 * @param {String} raw 原始 options 字段
 * @returns {Array<{letter: String, text: String}>}
 */
export function parseOptions(raw) {
  if (!raw) {
    return []
  }
  let arr
  try {
    arr = JSON.parse(raw)
  } catch (e) {
    arr = String(raw).split(/\r?\n/)
  }
  if (!Array.isArray(arr)) {
    arr = [String(arr)]
  }
  return arr
    .filter(item => item !== null && item !== undefined && String(item).trim() !== '')
    .map((item, index) => ({
      letter: String.fromCharCode(65 + index),
      // 剥掉 "A、" / "A." / "A)" / "A：" 等前缀，保留正文
      text: String(item).replace(/^[A-Da-d]\s*[、.．)）:：]\s*/, '').trim()
    }))
}

/**
 * 模块名 → tag class，按模块在列表中的下标轮换，稳定且不依赖字符串哈希
 *
 * @param {Array<String>} modules 模块列表
 * @param {String} name 模块名
 * @returns {String} tag class 后缀
 */
export function moduleTagClass(modules, name) {
  const index = (modules || []).indexOf(name)
  return TAG_CLASSES[index < 0 ? 0 : index % TAG_CLASSES.length]
}

/**
 * 题型英文枚举 → 中文展示名
 *
 * @param {String} type question_type 值
 * @returns {String} 中文名
 */
export function questionTypeText(type) {
  return QUESTION_TYPE_TEXT[type] || type || '—'
}
