const RECENT_SEARCHES_KEY = 'ruoyi-blog:recent-searches'
export const MAX_RECENT_SEARCHES = 6

/**
 * 将文本按关键词切分为普通片段与命中片段，供模板安全渲染（不拼接 HTML）。
 */
export function splitHighlight(text, keyword) {
  const source = text == null ? '' : String(text)
  const term = keyword == null ? '' : String(keyword).trim()
  if (!source || !term) {
    return source ? [{ text: source, match: false }] : []
  }

  const lowerSource = source.toLowerCase()
  const lowerTerm = term.toLowerCase()
  const segments = []
  let cursor = 0

  while (cursor < source.length) {
    const index = lowerSource.indexOf(lowerTerm, cursor)
    if (index < 0) {
      segments.push({ text: source.slice(cursor), match: false })
      break
    }
    if (index > cursor) {
      segments.push({ text: source.slice(cursor, index), match: false })
    }
    segments.push({ text: source.slice(index, index + term.length), match: true })
    cursor = index + term.length
  }

  return segments
}

export function getRecentSearches() {
  if (typeof window === 'undefined') return []
  try {
    const parsed = JSON.parse(window.localStorage.getItem(RECENT_SEARCHES_KEY) || '[]')
    if (!Array.isArray(parsed)) return []
    const seen = new Set()
    return parsed
      .map(item => String(item || '').trim())
      .filter(item => {
        if (!item) return false
        const key = item.toLowerCase()
        if (seen.has(key)) return false
        seen.add(key)
        return true
      })
      .slice(0, MAX_RECENT_SEARCHES)
  } catch (error) {
    return []
  }
}

export function addRecentSearch(keyword) {
  const value = String(keyword || '').trim()
  if (!value || typeof window === 'undefined') return getRecentSearches()

  const next = [
    value,
    ...getRecentSearches().filter(item => item.toLowerCase() !== value.toLowerCase())
  ].slice(0, MAX_RECENT_SEARCHES)

  try {
    window.localStorage.setItem(RECENT_SEARCHES_KEY, JSON.stringify(next))
  } catch (error) {
    // 浏览器禁用 localStorage 时不影响搜索主流程
  }
  return next
}

export function clearRecentSearches() {
  if (typeof window !== 'undefined') {
    try {
      window.localStorage.removeItem(RECENT_SEARCHES_KEY)
    } catch (error) {
      // 忽略存储不可用
    }
  }
  return []
}