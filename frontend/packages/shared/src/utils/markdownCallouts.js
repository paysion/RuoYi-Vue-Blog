const CALLOUT_DEFINITIONS = {
  question: {
    label: '题目',
    collapsible: false,
    placeholder: '在此输入题目、选项和解析'
  },
  answer: {
    label: '答案与解析',
    collapsible: true,
    placeholder: '在此输入答案与解析'
  },
  tip: {
    label: 'tips',
    collapsible: false,
    placeholder: '在此输入提示内容'
  },
  warning: {
    label: 'warning',
    collapsible: false,
    placeholder: '在此输入需要注意的内容'
  },
  note: {
    label: 'note',
    collapsible: false,
    placeholder: '在此输入补充说明'
  },
  example: {
    label: '示例',
    collapsible: false,
    placeholder: '在此输入示例内容'
  }
}

export const CALLOUT_TYPES = Object.keys(CALLOUT_DEFINITIONS)

export function getCalloutDefinition(type) {
  const normalizedType = String(type || '').trim().toLowerCase()
  if (CALLOUT_DEFINITIONS[normalizedType]) {
    return {
      type: normalizedType,
      ...CALLOUT_DEFINITIONS[normalizedType]
    }
  }
  return {
    type: 'note',
    label: normalizedType || CALLOUT_DEFINITIONS.note.label,
    collapsible: false,
    placeholder: CALLOUT_DEFINITIONS.note.placeholder,
    unknown: true
  }
}

export function escapeCalloutHtml(value) {
  return String(value || '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

export function renderCalloutOpen(type, title = '') {
  const definition = getCalloutDefinition(type)
  const label = escapeCalloutHtml(title.trim() || definition.label)
  const baseClass = `markdown-callout markdown-callout--${definition.type}`

  if (definition.collapsible) {
    return `<details class="${baseClass}">\n<summary class="markdown-callout__summary">\n<span class="markdown-callout__label">${label}</span>\n</summary>\n<div class="markdown-callout__body">\n`
  }

  return `<div class="${baseClass}">\n<div class="markdown-callout__header">\n<span class="markdown-callout__label">${label}</span>\n</div>\n<div class="markdown-callout__body">\n`
}

export function renderCalloutClose(type) {
  return getCalloutDefinition(type).collapsible
    ? '</div>\n</details>\n'
    : '</div>\n</div>\n'
}

export function renderCallout(type, title, bodyHtml) {
  return `${renderCalloutOpen(type, title)}${bodyHtml}${renderCalloutClose(type)}`
}
