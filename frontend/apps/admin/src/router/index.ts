import { createRouter, createWebHistory } from 'vue-router'
import Layout from '@/layouts/index.vue'

const viewModules = import.meta.glob('../views/**/*.vue')

const viewAliases: Record<string, string> = {
  'blog_article': 'blog/article',
  'blog_comment': 'blog/comment',
  'blog_ai': 'blog/ai',
  'blog_people_daily': 'study/people',
  'learning': 'study/learning'
}

function normalizeViewPath(view: string) {
  const clean = view.replace(/^\/+/, '').replace(/\.vue$/, '')
  const slash = clean.indexOf('/')
  const first = slash >= 0 ? clean.slice(0, slash) : clean
  const rest = slash >= 0 ? clean.slice(slash + 1) : ''
  const prefix = viewAliases[first]
  return prefix ? `${prefix}/${rest}`.replace(/\/$/, '') : clean
}

export function loadView(view: string) {
  const normalized = normalizeViewPath(view)
  const candidates = [
    `../views/${normalized}.vue`,
    `../views/${normalized}/index.vue`
  ]
  const loader = candidates.map(path => viewModules[path]).find(Boolean)
  if (!loader) {
    console.warn(`[router] 未找到菜单组件: ${view} -> ${normalized}`)
    return () => import('@/views/error/404.vue')
  }
  return loader
}

export const constantRoutes: any[] = [
  {
    path: '/redirect',
    component: Layout,
    hidden: true,
    children: [
      {
        path: '/redirect/:path(.*)',
        component: () => import('@/views/redirect.vue')
      }
    ]
  },
  {
    path: '/login',
    component: () => import('@/views/login.vue'),
    hidden: true
  },
  {
    path: '/register',
    component: () => import('@/views/register.vue'),
    hidden: true
  },
  {
    path: '/404',
    component: () => import('@/views/error/404.vue'),
    hidden: true
  },
  {
    path: '/401',
    component: () => import('@/views/error/401.vue'),
    hidden: true
  },
  {
    path: '/',
    component: Layout,
    redirect: '/index',
    children: [
      {
        path: 'index',
        component: () => import('@/views/index.vue'),
        name: 'Index',
        meta: { title: '首页', icon: 'dashboard', affix: true }
      },
      {
        path: 'learning',
        component: () => import('@/views/study/learning/index.vue'),
        name: 'AdminLearning',
        hidden: true,
        meta: { title: '学习中心', icon: 'education' }
      }
    ]
  },
  {
    path: '/lock',
    component: () => import('@/views/lock.vue'),
    hidden: true,
    meta: { title: '锁定屏幕' }
  },
  {
    path: '/user',
    component: Layout,
    hidden: true,
    redirect: '/user/profile',
    children: [
      {
        path: 'profile',
        component: () => import('@/views/system/user/profile/index.vue'),
        name: 'Profile',
        meta: { title: '个人中心', icon: 'user' }
      }
    ]
  },
  {
    path: '/blog-manage/articles/create',
    name: 'BlogArticleCreate',
    hidden: true,
    component: () => import('@/views/blog/article/article/edit.vue'),
    meta: { title: '新建文章' }
  },
  {
    path: '/blog-manage/articles/:id/edit',
    name: 'BlogArticleEdit',
    hidden: true,
    component: () => import('@/views/blog/article/article/edit.vue'),
    meta: { title: '编辑文章' }
  },
  {
    path: '/tool/migrate',
    hidden: true,
    redirect: '/article_tool/migration'
  }
]

export const dynamicRoutes: any[] = [
  {
    path: '/system/user-auth',
    component: Layout,
    hidden: true,
    permissions: ['system:user:edit'],
    children: [
      {
        path: 'role/:userId(\\d+)',
        component: () => import('@/views/system/user/authRole.vue'),
        name: 'AuthRole',
        meta: { title: '分配角色', activeMenu: '/system/user' }
      }
    ]
  },
  {
    path: '/system/role-auth',
    component: Layout,
    hidden: true,
    permissions: ['system:role:edit'],
    children: [
      {
        path: 'user/:roleId(\\d+)',
        component: () => import('@/views/system/role/authUser.vue'),
        name: 'AuthUser',
        meta: { title: '分配用户', activeMenu: '/system/role' }
      }
    ]
  },
  {
    path: '/system/dict-data',
    component: Layout,
    hidden: true,
    permissions: ['system:dict:list'],
    children: [
      {
        path: 'index/:dictId(\\d+)',
        component: () => import('@/views/system/dict/data.vue'),
        name: 'Data',
        meta: { title: '字典数据', activeMenu: '/system/dict' }
      }
    ]
  },
  {
    path: '/monitor/job-log',
    component: Layout,
    hidden: true,
    permissions: ['monitor:job:list'],
    children: [
      {
        path: 'index/:jobId(\\d+)',
        component: () => import('@/views/monitor/job/log.vue'),
        name: 'JobLog',
        meta: { title: '调度日志', activeMenu: '/monitor/job' }
      }
    ]
  },
  {
    path: '/tool/gen-edit',
    component: Layout,
    hidden: true,
    permissions: ['tool:gen:edit'],
    children: [
      {
        path: 'index/:tableId(\\d+)',
        component: () => import('@/views/tool/gen/editTable.vue'),
        name: 'GenEdit',
        meta: { title: '修改生成配置', activeMenu: '/tool/gen' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  scrollBehavior: () => ({ top: 0 }),
  routes: constantRoutes
})

const originalPush = router.push.bind(router)
const originalReplace = router.replace.bind(router)
router.push = ((location: any) => originalPush(location).catch(error => error)) as typeof router.push
router.replace = ((location: any) => originalReplace(location).catch(error => error)) as typeof router.replace

export default router
