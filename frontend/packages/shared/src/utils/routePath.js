/**
 * Normalize a POSIX-style frontend route path without relying on Node's path module.
 */
export function normalizeRoutePath(input) {
  const source = String(input || '/')
  const segments = source.split('/')
  const normalized = []

  for (const segment of segments) {
    if (!segment || segment === '.') continue
    if (segment === '..') {
      normalized.pop()
      continue
    }
    normalized.push(segment)
  }

  return `/${normalized.join('/')}`
}

export function resolveRoutePath(basePath, routePath) {
  if (!routePath) return normalizeRoutePath(basePath)
  if (String(routePath).startsWith('/')) return normalizeRoutePath(routePath)

  const base = String(basePath || '/').replace(/\/+$/, '')
  return normalizeRoutePath(`${base}/${routePath}`)
}