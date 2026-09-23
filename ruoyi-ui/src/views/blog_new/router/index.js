/**
 * 云烟博客模块路由配置
 * 使用方法：在若依主路由文件中导入此配置
 *
 * 示例：
 * import blogNewRouter from '@/views/blog_new/router'
 *
 * // 在动态路由中添加
 * const router = new Router({
 *   routes: [
 *     ...constantRoutes,
 *     ...blogNewRouter  // 添加云烟博客路由
 *   ]
 * })
 */

const blogNewRouter = [
  {
    path: '/tool/migrate',
    component: () => import('@/views/tool/migrate/index'),
    hidden: true
  },
  {
    path: '/blog',
    component: () => import('@/views/blog_new/index.vue'),
    meta: { title: '云烟博客', roles: ['common'] },
    children: [
      {
        path: '',
        redirect: '/blog/home'
      },
      {
        path: 'home',
        name: 'BlogHome',
        component: () => import('@/views/blog_new/views/BlogHome.vue'),
        meta: { title: '首页', roles: ['common'] }
      },
      // 博客前台登录页（/blog/login 已被 permission.js 的 /blog/** 白名单放行）
      {
        path: 'login',
        name: 'BlogLogin',
        component: () => import('@/views/blog_new/views/BlogLogin.vue'),
        meta: { title: '登录', roles: ['common'] }
      },
      {
        path: 'profile',
        name: 'UserProfile',
        component: () => import('@/views/blog_new/views/UserProfile.vue'),
        meta: { title: '个人主页', roles: ['common'] }
      },

      // 动态路由参数
      {
        path: 'gongkao/:type',
        name: 'GongKao',
        component: () => import('@/views/blog_new/views/GongKao.vue'),
        meta: { title: '公考', roles: ['common'] }
      },
      // 工作台首页（三卡片：博客文章 / 行测申论 / 小说创作）
      {
        path: 'workbench',
        name: 'BlogWorkbenchHome',
        component: () => import('@/views/blog_new/views/WorkbenchHome.vue'),
        meta: { title: '工作台', roles: ['common'] }
      },
      // 公考工作台（题库 / 刷题 / 判分），与旧版 /blog/gongkao/:type 并存互不影响
      {
        path: 'workbench/gongkao',
        name: 'BlogWorkbench',
        component: () => import('@/views/blog_new/views/Workbench.vue'),
        meta: { title: '公考工作台', roles: ['common'] }
      },
      {
        path: 'article/:id',
        name: 'BlogArticle',
        component: () => import('@/views/blog_new/views/BlogArticle.vue'),
        meta: { title: '文章详情', roles: ['common'] },
        hidden: true
      },
      {
        path: 'renmin',
        name: 'RenMinList',
        component: () => import('@/views/blog_new/views/RenMinList.vue'),
        meta: { title: '人民时评', roles: ['common'] }
      },
      {
        path: 'renmin/notes',
        name: 'RenMinNotes',
        component: () => import('@/views/blog_new/views/RenMinNotes.vue'),
        meta: { title: '时评笔记', roles: ['common'] }
      },
      {
        path: 'renmin/:id',
        name: 'RenMinArticle',
        hidden: true,
        component: () => import('@/views/blog_new/views/RenMinArticle.vue'),
        meta: { title: '人民时评', roles: ['common'] }
      },
      // 申论 · 往年真题（列表 + 三栏阅读）
      {
        path: 'shenlun/zhenti',
        name: 'ShenlunZhenti',
        component: () => import('@/views/blog_new/views/ShenlunZhenti.vue'),
        meta: { title: '往年真题', roles: ['common'] }
      },
      {
        path: 'shenlun/zhenti/:id',
        name: 'ShenlunZhentiDetail',
        hidden: true,
        component: () => import('@/views/blog_new/views/ShenlunZhentiDetail.vue'),
        meta: { title: '真题阅读', roles: ['common'] }
      },
      // 行测 · 往年真题（列表 + 阅卷）
      {
        path: 'xingce/zhenti',
        name: 'XingceZhenti',
        component: () => import('@/views/blog_new/views/XingceZhenti.vue'),
        meta: { title: '往年真题', roles: ['common'] }
      },
      {
        path: 'xingce/zhenti/:id',
        name: 'XingceZhentiDetail',
        hidden: true,
        component: () => import('@/views/blog_new/views/XingceZhentiDetail.vue'),
        meta: { title: '真题阅卷', roles: ['common'] }
      },
    ]
  },
  // 旧版 /cloud-smoke 路径兼容：老收藏/历史链接自动跳转到 /blog 对应页
  {
    path: '/cloud-smoke',
    redirect: '/blog'
  },
  {
    path: '/cloud-smoke/:pathMatch(.*)',
    redirect: to => `/blog/${to.params.pathMatch}`
  }
]

export default blogNewRouter
