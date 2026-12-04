import DOMPurify from 'dompurify'
import katex from 'katex'
import { marked } from 'marked'
import 'katex/dist/katex.min.css'

const escapeHtml = text => String(text)
  .replace(/&/g, '&amp;')
  .replace(/</g, '&lt;')
  .replace(/>/g, '&gt;')
  .replace(/"/g, '&quot;')
  .replace(/'/g, '&#39;')

function renderFormula(formula, displayMode) {
  const source = (formula || '').trim()
  if (!source) return ''

  try {
    return katex.renderToString(source, {
      displayMode,
      throwOnError: false,
      strict: 'ignore',
      trust: false,
      output: 'htmlAndMathml',
      errorColor: '#c0392b'
    })
  } catch (e) {
    return `<span class="katex-error" title="${escapeHtml(e.message || '公式渲染失败')}">${escapeHtml(source)}</span>`
  }
}

const mathBlockExtension = {
  name: 'mathBlock',
  level: 'block',
  start(src) {
    const match = /(?:^|\n)[ \t]{0,3}(?=\$\$|\\\[)/.exec(src)
    return match ? match.index + match[0].length : undefined
  },
  tokenizer(src) {
    const match = /^ {0,3}\$\$(?!\$)\s*([\s\S]*?)\s*\$\$[ \t]*(?:\n+|$)/.exec(src) ||
      /^ {0,3}\\\[\s*([\s\S]*?)\s*\\\][ \t]*(?:\n+|$)/.exec(src)
    if (!match || !match[1].trim()) return

    return {
      type: 'mathBlock',
      raw: match[0],
      text: match[1]
    }
  },
  renderer(token) {
    return `<div class="math-block">${renderFormula(token.text, true)}</div>\n`
  }
}

const mathInlineExtension = {
  name: 'mathInline',
  level: 'inline',
  start(src) {
    const positions = [src.indexOf('$'), src.indexOf('\\(')].filter(index => index >= 0)
    return positions.length ? Math.min(...positions) : undefined
  },
  tokenizer(src) {
    const dollarMatch = /^\$(?![\s$])((?:\\.|[^$\n])+?)\$(?![\d$])/.exec(src)
    const bracketMatch = /^\\\(((?:\\.|[^\\\n])+?)\\\)/.exec(src)
    const match = dollarMatch || bracketMatch
    if (!match || !match[1].trim() || /\s$/.test(match[1])) return

    return {
      type: 'mathInline',
      raw: match[0],
      text: match[1]
    }
  },
  renderer(token) {
    return renderFormula(token.text, false)
  }
}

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
marked.use({ extensions: [mathBlockExtension, mathInlineExtension, highlightExtension] })

const purifyConfig = {
  USE_PROFILES: { html: true, mathMl: true },
  ADD_ATTR: ['style', 'aria-hidden', 'xmlns']
}

function optimizeMarkdownImages(html) {
  if (typeof document === 'undefined') {
    return html
  }
  const container = document.createElement('div')
  container.innerHTML = html
  container.querySelectorAll('img').forEach(image => {
    image.setAttribute('loading', 'lazy')
    image.setAttribute('decoding', 'async')
    if (!image.hasAttribute('alt')) {
      image.setAttribute('alt', '')
    }
  })
  return container.innerHTML
}

/**
 * 统一渲染 Markdown 正文，支持高亮、行内公式和块级公式。
 */
export function renderMarkdown(source) {
  if (!source) return ''
  return optimizeMarkdownImages(DOMPurify.sanitize(marked.parse(source), purifyConfig))
}

export { marked }
