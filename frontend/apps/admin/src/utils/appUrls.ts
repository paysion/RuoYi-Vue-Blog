const rawPortalBase = import.meta.env.VITE_PORTAL_BASE || '/'

function joinUrl(base: string, path: string) {
  const cleanBase = base.replace(/\/+$/, '')
  const cleanPath = path.startsWith('/') ? path : `/${path}`
  return `${cleanBase}${cleanPath}` || cleanPath
}

export function portalUrl(path = '/blog/home') {
  return joinUrl(rawPortalBase, path)
}

export function getPortalOrigin() {
  if (typeof window === 'undefined') return ''
  try {
    return new URL(rawPortalBase, window.location.origin).origin
  } catch {
    return window.location.origin
  }
}

export function adminRouteUrl(router: { resolve: (location: unknown) => { href: string } }, location: unknown) {
  return router.resolve(location).href
}
