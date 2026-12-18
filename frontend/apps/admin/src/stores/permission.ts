import { defineStore } from 'pinia'
import { hasPermission } from '@shared/utils/permission'
import Layout from '@/layouts/index.vue'
import ParentView from '@/components/ParentView/index.vue'
import InnerLink from '@/layouts/components/InnerLink/index.vue'
import { getRouters } from '@shared/api/menu'
import { constantRoutes, dynamicRoutes, loadView } from '@/router'
import { useUserStore } from './user'

interface BackendRoute {
  path: string
  component?: string | object | (() => Promise<unknown>)
  hidden?: boolean
  redirect?: string | object | (() => unknown)
  children?: BackendRoute[]
  permissions?: string[]
  roles?: string[]
  meta?: Record<string, unknown>
  [key: string]: unknown
}

function cloneRoutes(routes: BackendRoute[]): BackendRoute[] {
  return routes.map(route => {
    const cloned: BackendRoute = { ...route }
    if (route.children) cloned.children = cloneRoutes(route.children)
    if (route.meta) cloned.meta = { ...route.meta }
    return cloned
  })
}

function filterAsyncRouter(routes: BackendRoute[], _lastRouter: BackendRoute | false = false, type = false): BackendRoute[] {
  return routes.filter(route => {
    if (type && route.children) {
      route.children = filterChildren(route.children)
    }
    if (route.component) {
      if (route.component === 'Layout') {
        route.component = Layout
      } else if (route.component === 'ParentView') {
        route.component = ParentView
      } else if (route.component === 'InnerLink') {
        route.component = InnerLink
      } else {
        route.component = loadView(String(route.component))
      }
    }
    if (route.children && route.children.length) {
      route.children = filterAsyncRouter(route.children, route, type)
    } else {
      delete route.children
      delete route.redirect
    }
    return true
  })
}

function filterChildren(childrenMap: BackendRoute[], lastRouter: BackendRoute | null = null): BackendRoute[] {
  let children: BackendRoute[] = []
  childrenMap.forEach(route => {
    route.path = lastRouter ? `${lastRouter.path}/${route.path}` : route.path
    if (route.children?.length && route.component === 'ParentView') {
      children = children.concat(filterChildren(route.children, route))
    } else {
      children.push(route)
    }
  })
  return children
}

function hasRoutePermission(required: string[], user: ReturnType<typeof useUserStore>) {
  return hasPermission(user.permissions, required)
}

function hasRole(required: string[], user: ReturnType<typeof useUserStore>) {
  return user.roles.some(role => role === 'admin' || required.includes(role))
}

export function filterDynamicRoutes(routes: BackendRoute[]): BackendRoute[] {
  const user = useUserStore()
  return routes.filter(route => {
    if (route.permissions) return hasRoutePermission(route.permissions, user)
    if (route.roles) return hasRole(route.roles, user)
    return false
  })
}

export const usePermissionStore = defineStore('permission', {
  state: () => ({
    routes: [] as BackendRoute[],
    addRoutes: [] as BackendRoute[],
    defaultRoutes: [] as BackendRoute[],
    topbarRouters: [] as BackendRoute[],
    sidebarRouters: [] as BackendRoute[]
  }),
  actions: {
    async generateRoutes() {
      const response = await getRouters()
      const menuData = response.data || []
      const sidebarRoutes = filterAsyncRouter(cloneRoutes(menuData))
      const rewriteRoutes = filterAsyncRouter(cloneRoutes(menuData), false, true)

      this.addRoutes = rewriteRoutes
      this.routes = constantRoutes.concat(rewriteRoutes)
      this.sidebarRouters = constantRoutes.concat(sidebarRoutes)
      this.defaultRoutes = constantRoutes.concat(sidebarRoutes)
      this.topbarRouters = sidebarRoutes
      return { rewriteRoutes, dynamicRoutes: filterDynamicRoutes(cloneRoutes(dynamicRoutes)) }
    },
    setSidebarRouters(routes: BackendRoute[]) {
      this.sidebarRouters = routes
    }
  }
})
