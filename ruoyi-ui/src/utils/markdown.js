import { marked } from 'marked'

/**
 * 自定义 marked 扩展：支持 ==高亮文本== 语法
 * 将 ==text== 渲染为 <mark>text</mark>
 */
const highlightExtension = {
  name: 'highlight',
  level: 'inline',
  start(src) {
    const idx = src.indexOf('==')
    if (idx === -1) return -1
    // 确保 == == 之间有实际内容
    const end = src.indexOf('==', idx + 2)
    return end > idx + 2 ? idx : -1
  },
  tokenizer(src) {
    const rule = /^==([^=\n]+)==/
    const match = rule.exec(src)
    if (match) {
      return {
        type: 'highlight',
        raw: match[0],
        text: match[1]
      }
    }
  },
  renderer(token) {
    return `<mark>${token.text}</mark>`
  }
}

// 注册扩展（全局生效）
marked.use({ extensions: [highlightExtension] })

export { marked }
