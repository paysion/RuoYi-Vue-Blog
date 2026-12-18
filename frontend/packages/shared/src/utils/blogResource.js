/**
 * Resolve a backend resource URL without duplicating VITE_BASE_API.
 */
export function resolveResourceUrl(value) {
  if (!value) return ''

  const url = String(value).trim()
  if (!url) return ''

  if (/^(?:https?:)?\/\//i.test(url) || /^(?:data|blob):/i.test(url)) {
    return url
  }

  const baseApi = String(import.meta.env?.VITE_BASE_API || '').replace(/\/+$/, '')
  if (!baseApi) return url

  if (url === baseApi || url.startsWith(`${baseApi}/`)) {
    return url
  }

  if (url.startsWith('/')) {
    // /profile/**、/media/** 由后端提供；其余绝对路径视为前端静态资源。
    return url.startsWith('/profile/') || url.startsWith('/media/') ? `${baseApi}${url}` : url
  }

  return `${baseApi}/${url}`
}
