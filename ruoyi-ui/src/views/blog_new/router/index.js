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
  // 后台「编辑文章」独立页：不挂 Layout → 无侧边栏/导航栏，全屏专注写作，由列表页 window.open 打开
  {
    path: '/blog_manage/article-edit/:id?',
    name: 'BlogArticleEdit',
    hidden: true,
    component: () => import('@/views/blog_article/article/edit.vue'),
    meta: { title: '编辑文章' }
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
      // 模块学习 · 文章详情（纯阅读页，隐藏顶栏）
      {
        path: 'gongkao/:type/:id',
        name: 'GongKaoDetail',
        hidden: true,
        component: () => import('@/views/blog_new/views/GongKaoDetail.vue'),
        meta: { title: '公考文章', roles: ['common'] }
      },
      // 工作台首页（三卡片：博客文章 / 行测申论 / 小说创作）
      {
        path: 'workbench',
        name: 'BlogWorkbenchHome',
        component: () => import('@/views/blog_new/views/WorkbenchHome.vue'),
        meta: { title: '工作台', roles: ['common'] }
      },
      // 公考工作台（左侧菜单 + 右侧内容区）。父级只做布局，实际内容全在子路由。
      // 子路由全部 hidden：菜单由工作台自己的侧栏渲染，不混进若依后台的侧边栏。
      // 与旧版 /blog/gongkao/:type 并存互不影响。
      {
        path: 'workbench/gongkao',
        name: 'BlogWorkbench',
        component: () => import('@/views/blog_new/views/Workbench.vue'),
        meta: { title: '公考工作台', roles: ['common'] },
        redirect: '/blog/workbench/gongkao/today',
        children: [
          {
            path: 'today',
            name: 'WbToday',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/TodayPanel.vue'),
            meta: { title: '今日', roles: ['common'] }
          },
          // ---- 行测 ----
          {
            path: 'xingce/practice',
            name: 'WbPractice',
            hidden: true,
            component: () => import('@/views/blog_new/components/PracticePanel.vue'),
            meta: { title: '刷题', roles: ['common'] }
          },
          {
            path: 'xingce/feynman',
            name: 'WbFeynman',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/FeynmanPanel.vue'),
            meta: { title: '讲台', roles: ['common'], bleed: true }
          },
          {
            path: 'xingce/paper',
            name: 'WbPaper',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/PaperPanel.vue'),
            meta: { title: '套卷模拟', roles: ['common'], bleed: true }
          },
          // ---- 申论 ----
          {
            path: 'shenlun/read',
            name: 'WbRead',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/ShenlunJingduPanel.vue'),
            meta: { title: '真题精读', roles: ['common'], bleed: true }
          },
          {
            path: 'shenlun/write',
            name: 'WbWrite',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/ShenlunWritePanel.vue'),
            meta: { title: '写作与复盘', roles: ['common'] }
          },
          {
            path: 'shenlun/cards',
            name: 'WbCards',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/ShenlunCardsPanel.vue'),
            meta: { title: '素材卡', roles: ['common'] }
          },
          // ---- 数据 ----
          {
            path: 'data/bank',
            name: 'WbBank',
            hidden: true,
            component: () => import('@/views/blog_new/components/QuestionBankPanel.vue'),
            meta: { title: '题库管理', roles: ['common'], underFold: true }
          },
          {
            path: 'data/spider',
            name: 'WbSpider',
            hidden: true,
            component: () => import('@/views/blog_new/components/SpiderPanel.vue'),
            meta: { title: '真题爬取', roles: ['common'], underFold: true }
          },
          {
            path: 'data/kp',
            name: 'WbKp',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/KpAdminPanel.vue'),
            meta: { title: '知识点大纲', roles: ['common'], bleed: true, underFold: true }
          }
        ]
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
