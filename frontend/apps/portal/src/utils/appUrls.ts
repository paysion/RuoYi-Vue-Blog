const rawAdminBase = import.meta.env.VITE_ADMIN_BASE || '/admin/'

function joinUrl(base: string, path: string) {
  const cleanBase = base.replace(/\/+$/, '')
  const cleanPath = path.startsWith('/') ? path : `/${path}`
  return `${cleanBase}${cleanPath}` || cleanPath
}

export function portalAdminUrl(path = '/') {
  return joinUrl(rawAdminBase, path)
}

export function getAdminOrigin() {
  if (typeof window === 'undefined') return ''
  try {
    return new URL(rawAdminBase, window.location.origin).origin
  } catch {
    return window.location.origin
  }
}

export function isAdminOrigin(origin: string) {
  return origin === getAdminOrigin()
}
