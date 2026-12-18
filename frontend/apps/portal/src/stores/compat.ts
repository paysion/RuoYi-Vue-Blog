import type { Pinia } from 'pinia'
import { useUserStore } from './user'
import { useBlogLoginStore } from './blogLogin'

let boundPinia: Pinia | undefined
export function bindPinia(pinia: Pinia) { boundPinia = pinia }

const userStore = () => useUserStore(boundPinia)
const blogLoginStore = () => useBlogLoginStore(boundPinia)

const state = {
  get user() { return userStore() },
  get blogLogin() { return blogLoginStore() }
}

const getters = {
  get token() { return userStore().token },
  get avatar() { return userStore().avatar },
  get id() { return userStore().id },
  get name() { return userStore().name },
  get nickName() { return userStore().nickName },
  get roles() { return userStore().roles },
  get permissions() { return userStore().permissions }
}

function dispatch(type: string, payload?: unknown): Promise<unknown> {
  if (type === 'Login') return Promise.resolve(userStore().login(payload as never))
  if (type === 'GetInfo') return Promise.resolve(userStore().getInfo())
  if (type === 'LogOut') return Promise.resolve(userStore().logout())
  if (type === 'FedLogOut') return Promise.resolve(userStore().fedLogout())
  if (type === 'blogLogin/open') return Promise.resolve(blogLoginStore().open(payload as never))
  if (type === 'blogLogin/close') return Promise.resolve(blogLoginStore().close())
  if (type.startsWith('user/')) {
    const action = type.slice(5)
    const fn = (userStore() as unknown as Record<string, unknown>)[action]
    if (typeof fn === 'function') return Promise.resolve((fn as (...args: unknown[]) => unknown).call(userStore(), payload))
  }
  if (type.startsWith('blogLogin/')) {
    const action = type.slice(10)
    const fn = (blogLoginStore() as unknown as Record<string, unknown>)[action]
    if (typeof fn === 'function') return Promise.resolve((fn as (...args: unknown[]) => unknown).call(blogLoginStore(), payload))
  }
  return Promise.reject(new Error(`未知 action: ${type}`))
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
    case 'SET_VISIBLE': blogLoginStore().$patch({ visible: payload }); return
  }
  console.warn(`未兼容的 store mutation: ${type}`)
}

export const compatStore = { state, getters, dispatch, commit }

export function mapState(map: string[] | Record<string, string | ((state: any) => unknown)>) {
  const entries = Array.isArray(map) ? map.map(key => [key, key] as const) : Object.entries(map)
  return Object.fromEntries(entries.map(([key, value]) => [key, function mappedState(this: any) {
    return typeof value === 'function' ? value.call(this, this.$store.state) : this.$store.state[value]
  }]))
}

export function mapGetters(keys: string[]) {
  return Object.fromEntries(keys.map(key => [key, function mappedGetter(this: any) { return this.$store.getters[key] }]))
}
