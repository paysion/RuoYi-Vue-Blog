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
    // /profile/** is served by the backend; other absolute paths are frontend assets.
    return url.startsWith('/profile/') ? `${baseApi}${url}` : url
  }

  return `${baseApi}/${url}`
}
