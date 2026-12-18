import type { Pinia } from 'pinia'
import { useAppStore } from './app'
import { useLockStore } from './lock'
import { useDictStore } from './dict'
import { useSettingsStore } from './settings'
import { useUserStore } from './user'
import { usePermissionStore } from './permission'
import { useTagsViewStore } from './tagsView'

let boundPinia: Pinia | undefined

export function bindPinia(pinia: Pinia) {
  boundPinia = pinia
}

const appStore = () => useAppStore(boundPinia)
const lockStore = () => useLockStore(boundPinia)
const dictStore = () => useDictStore(boundPinia)
const settingsStore = () => useSettingsStore(boundPinia)
const userStore = () => useUserStore(boundPinia)
const permissionStore = () => usePermissionStore(boundPinia)
const tagsViewStore = () => useTagsViewStore(boundPinia)

const state = {
  get app() { return appStore() },
  get lock() { return lockStore() },
  get dict() { return dictStore() },
  get settings() { return settingsStore() },
  get user() { return userStore() },
  get permission() { return permissionStore() },
  get tagsView() { return tagsViewStore() }
}

const getters = {
  get sidebar() { return appStore().sidebar },
  get size() { return appStore().size },
  get device() { return appStore().device },
  get dict() { return dictStore().dict },
  get isLock() { return lockStore().isLock },
  get lockPath() { return lockStore().lockPath },
  get visitedViews() { return tagsViewStore().visitedViews },
  get cachedViews() { return tagsViewStore().cachedViews },
  get token() { return userStore().token },
  get avatar() { return userStore().avatar },
  get id() { return userStore().id },
  get name() { return userStore().name },
  get nickName() { return userStore().nickName },
  get roles() { return userStore().roles },
  get permissions() { return userStore().permissions },
  get permission_routes() { return permissionStore().routes },
  get topbarRouters() { return permissionStore().topbarRouters },
  get defaultRoutes() { return permissionStore().defaultRoutes },
  get sidebarRouters() { return permissionStore().sidebarRouters }
}

function dispatch(type: string, payload?: unknown): Promise<unknown> {
  const namespaced = type.startsWith('app/') || type.startsWith('lock/') || type.startsWith('dict/') ||
    type.startsWith('settings/') || type.startsWith('tagsView/') || type.startsWith('permission/') || type.startsWith('user/')

  if (namespaced) {
    const separator = type.indexOf('/')
    const namespace = type.slice(0, separator)
    const action = type.slice(separator + 1)
    const target = namespace === 'app' ? appStore()
      : namespace === 'lock' ? lockStore()
      : namespace === 'dict' ? dictStore()
      : namespace === 'settings' ? settingsStore()
      : namespace === 'tagsView' ? tagsViewStore()
      : namespace === 'permission' ? permissionStore()
      : userStore()
    const fn = (target as unknown as Record<string, unknown>)[action]
    if (typeof fn === 'function') {
      return Promise.resolve((fn as (...args: unknown[]) => unknown).call(target, payload))
    }
    return Promise.reject(new Error(`未知 action: ${type}`))
  }

  switch (type) {
    case 'Login': return Promise.resolve(userStore().login(payload as never))
    case 'GetInfo': return Promise.resolve(userStore().getInfo())
    case 'LogOut': return Promise.resolve(userStore().logout())
    case 'FedLogOut': return Promise.resolve(userStore().fedLogout())
    case 'GenerateRoutes': return Promise.resolve(permissionStore().generateRoutes())
    default: return Promise.reject(new Error(`未知 action: ${type}`))
  }
}

function commit(type: string, payload?: any) {
  const user = userStore()
  switch (type) {
    case 'SET_TOKEN': user.$patch({ token: payload }); return
    case 'SET_ID': user.$patch({ id: payload }); return
    case 'SET_NAME': user.$patch({ name: payload }); return
    case 'SET_NICK_NAME': user.$patch({ nickName: payload }); return
    case 'SET_AVATAR': user.$patch({ avatar: payload }); return
    case 'SET_ROLES': user.$patch({ roles: payload }); return
    case 'SET_PERMISSIONS': user.$patch({ permissions: payload }); return
    case 'SET_SIDEBAR_ROUTERS': permissionStore().setSidebarRouters(payload); return
  }

  if (type.includes('/')) {
    const [namespace, mutation] = type.split('/')
    const target = namespace === 'app' ? appStore()
      : namespace === 'lock' ? lockStore()
      : namespace === 'dict' ? dictStore()
      : namespace === 'settings' ? settingsStore()
      : namespace === 'tagsView' ? tagsViewStore()
      : namespace === 'permission' ? permissionStore()
      : userStore()
    const camel = mutation.toLowerCase().replace(/_([a-z])/g, (_, char) => char.toUpperCase())
    const fn = (target as unknown as Record<string, unknown>)[camel]
    if (typeof fn === 'function') return (fn as (...args: unknown[]) => unknown).call(target, payload)
  }
  console.warn(`未兼容的 store mutation: ${type}`)
}

export const compatStore = { state, getters, dispatch, commit }
export default compatStore

function normalizeMap(map: string[] | Record<string, string | ((state: any) => unknown)>) {
  if (Array.isArray(map)) {
    return map.map(key => [key, key] as const)
  }
  return Object.entries(map)
}

function mapStateImpl(namespaceOrMap: string | string[] | Record<string, string | ((state: any) => unknown)>, maybeMap?: string[] | Record<string, string | ((state: any) => unknown)>) {
  const namespace = typeof namespaceOrMap === 'string' ? namespaceOrMap : ''
  const map = (typeof namespaceOrMap === 'string' ? maybeMap : namespaceOrMap) as string[] | Record<string, string | ((state: any) => unknown)>
  return Object.fromEntries(normalizeMap(map).map(([key, value]) => [
    key,
    function mappedState(this: any) {
      const source = namespace ? this.$store.state[namespace] : this.$store.state
      return typeof value === 'function' ? value.call(this, source) : source[value]
    }
  ]))
}

function mapGettersImpl(namespaceOrMap: string | string[], maybeMap?: string[]) {
  const namespace = typeof namespaceOrMap === 'string' ? namespaceOrMap : ''
  const map = (typeof namespaceOrMap === 'string' ? maybeMap : namespaceOrMap) as string[]
  return Object.fromEntries(map.map(key => [
    key,
    function mappedGetter(this: any) {
      const value = namespace ? this.$store.state[namespace]?.[key] : this.$store.getters[key]
      return value
    }
  ]))
}

function mapActionsImpl(namespaceOrMap: string | string[], maybeMap?: string[] | Record<string, string>) {
  const namespace = typeof namespaceOrMap === 'string' ? namespaceOrMap : ''
  const map = (typeof namespaceOrMap === 'string' ? maybeMap : namespaceOrMap) as string[] | Record<string, string>
  const entries = Array.isArray(map) ? map.map(key => [key, key] as const) : Object.entries(map)
  return Object.fromEntries(entries.map(([key, action]) => [
    key,
    function mappedAction(this: any, payload?: unknown) {
      return this.$store.dispatch(namespace ? `${namespace}/${action}` : action, payload)
    }
  ]))
}

function mapMutationsImpl(namespaceOrMap: string | string[], maybeMap?: string[] | Record<string, string>) {
  const namespace = typeof namespaceOrMap === 'string' ? namespaceOrMap : ''
  const map = (typeof namespaceOrMap === 'string' ? maybeMap : namespaceOrMap) as string[] | Record<string, string>
  const entries = Array.isArray(map) ? map.map(key => [key, key] as const) : Object.entries(map)
  return Object.fromEntries(entries.map(([key, mutation]) => [
    key,
    function mappedMutation(this: any, payload?: unknown) {
      return this.$store.commit(namespace ? `${namespace}/${mutation}` : mutation, payload)
    }
  ]))
}

export const mapState = mapStateImpl as any
export const mapGetters = mapGettersImpl as any
export const mapActions = mapActionsImpl as any
export const mapMutations = mapMutationsImpl as any
