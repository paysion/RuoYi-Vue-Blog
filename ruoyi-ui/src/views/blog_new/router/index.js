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
    path: '/cloud-smoke',
    component: () => import('@/views/blog_new/index.vue'),
    meta: { title: '云烟博客', roles: ['common'] },
    children: [
      {
        path: '',
        redirect: '/cloud-smoke/home'
      },
      {
        path: 'home',
        name: 'CloudSmokeHome',
        component: () => import('@/views/blog_new/views/CloudSmokeHome.vue'),
        meta: { title: '首页', roles: ['common'] }
      },
      {
        path: 'profile',
        name: 'CloudSmokeUserProfile',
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
      {
        path: 'article/:id',
        name: 'CloudSmokeArticle',
        component: () => import('@/views/blog_new/views/CloudSmokeArticle.vue'),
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
    ]
  }
]

export default blogNewRouter
