import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

const moduleListRouteBySubject = {
  xingce: 'XingceModuleList',
  shenlun: 'ShenlunModuleList'
}

const portalRoutes: RouteRecordRaw[] = [
  {
    path: '/blog',
    component: () => import('@/layouts/BlogLayout.vue'),
    meta: { title: '云烟博客', roles: ['common'] },
    children: [
      {
        path: '',
        redirect: '/blog/home'
      },
      {
        path: 'home',
        name: 'BlogHome',
        component: () => import('@/views/home/index.vue'),
        meta: { title: '首页', roles: ['common'] }
      },
      {
        path: 'search',
        name: 'BlogSearch',
        component: () => import('@/views/search/index.vue'),
        meta: { title: '搜索', roles: ['common'] }
      },
      // 博客前台登录页（/blog/login 已被 permission.js 的 /blog/** 白名单放行）
      {
        path: 'login',
        name: 'BlogLogin',
        component: () => import('@/views/auth/index.vue'),
        meta: { title: '登录', roles: ['common'], hideNavbar: true }
      },
      {
        path: 'profile',
        name: 'UserProfile',
        component: () => import('@/views/profile/index.vue'),
        meta: { title: '个人主页', roles: ['common'], section: 'profile' }
      },
      {
        path: 'notifications',
        name: 'BlogNotifications',
        component: () => import('@/views/notifications/index.vue'),
        meta: { title: '通知中心', roles: ['common'], section: 'profile' }
      },

      // 技术频道：聚合技术分类下的文章
      {
        path: 'tech',
        name: 'TechArticleList',
        component: () => import('@/views/tech/TechArticleList.vue'),
        meta: { title: '技术笔记', roles: ['common'], section: 'tech' }
      },

      // 行测、申论 · 模块知识文章列表
      {
        path: 'xingce/modules',
        name: 'XingceModuleList',
        component: () => import('@/views/module/ModuleArticleList.vue'),
        props: { subject: 'xingce' },
        meta: { title: '行测模块知识', roles: ['common'], section: 'xingce' }
      },
      {
        path: 'shenlun/modules',
        name: 'ShenlunModuleList',
        component: () => import('@/views/module/ModuleArticleList.vue'),
        props: { subject: 'shenlun' },
        meta: { title: '申论模块知识', roles: ['common'], section: 'shenlun' }
      },
      // 工作台首页（三卡片：博客文章 / 行测申论 / 小说创作）
      {
        path: 'workbench',
        name: 'WorkbenchHome',
        component: () => import('@/views/workbench/WorkbenchHome.vue'),
        meta: { title: '工作台', roles: ['common'], section: 'workbench', hideNavbar: true }
      },
      // 博客文章工作台：总览 / 文章库 / 草稿箱 / 内容结构
      {
        path: 'workbench/blog',
        name: 'BlogWorkbench',
        component: () => import('@/views/workbench/BlogWorkbench.vue'),
        meta: { title: '博客文章工作台', roles: ['common'], section: 'workbench', hideNavbar: true },
        redirect: '/blog/workbench/blog/overview',
        children: [
          {
            path: 'overview',
            name: 'BlogWorkbenchOverview',
            component: () => import('@/views/workbench/BlogWorkspacePanel.vue'),
            meta: { title: '博客文章总览', roles: ['common'], workspaceView: 'overview' }
          },
          {
            path: 'articles',
            name: 'BlogWorkbenchArticles',
            component: () => import('@/views/workbench/BlogWorkspacePanel.vue'),
            meta: { title: '文章库', roles: ['common'], workspaceView: 'articles' }
          },
          {
            path: 'drafts',
            name: 'BlogWorkbenchDrafts',
            component: () => import('@/views/workbench/BlogWorkspacePanel.vue'),
            meta: { title: '草稿箱', roles: ['common'], workspaceView: 'drafts' }
          },
          {
            path: 'taxonomy',
            name: 'BlogWorkbenchTaxonomy',
            component: () => import('@/views/workbench/BlogWorkspacePanel.vue'),
            meta: { title: '内容结构', roles: ['common'], workspaceView: 'taxonomy' }
          }
        ]
      },
      // 公考工作台（左侧菜单 + 右侧内容区）。父级只做布局，实际内容全在子路由。
      // 子路由全部 hidden：菜单由工作台自己的侧栏渲染，不混进若依后台的侧边栏。
      {
        path: 'workbench/gongkao',
        name: 'GongkaoWorkbench',
        component: () => import('@/views/workbench/GongkaoWorkbench.vue'),
        meta: { title: '公考工作台', roles: ['common'], section: 'workbench', hideNavbar: true },
        redirect: '/blog/workbench/gongkao/today',
        children: [
          {
            path: 'today',
            name: 'GongkaoWorkbenchToday',
            component: () => import('@/views/workbench/TodayPanel.vue'),
            meta: { title: '今日', roles: ['common'] }
          },
          // ---- 行测 ----
          {
            path: 'xingce/practice',
            name: 'GongkaoWorkbenchPractice',
            component: () => import('@/views/workbench/PracticePanel.vue'),
            meta: { title: '刷题', roles: ['common'] }
          },
          {
            path: 'xingce/feynman',
            name: 'GongkaoWorkbenchFeynman',
            component: () => import('@/views/workbench/FeynmanPanel.vue'),
            meta: { title: '讲台', roles: ['common'], bleed: true }
          },
          {
            path: 'xingce/paper',
            name: 'GongkaoWorkbenchPaper',
            component: () => import('@/views/workbench/PaperPanel.vue'),
            meta: { title: '套卷模拟', roles: ['common'], bleed: true }
          },
          {
            path: 'xingce/cards',
            name: 'GongkaoWorkbenchXingceCards',
            component: () => import('@/views/workbench/XingceCardsPanel.vue'),
            meta: { title: '行测素材卡', roles: ['common'] }
          },
          // ---- 申论 ----
          {
            path: 'shenlun/read',
            name: 'GongkaoWorkbenchRead',
            component: () => import('@/views/workbench/ShenlunJingduPanel.vue'),
            meta: { title: '真题精读', roles: ['common'], bleed: true }
          },
          {
            path: 'shenlun/write',
            name: 'GongkaoWorkbenchWrite',
            component: () => import('@/views/workbench/ShenlunWritePanel.vue'),
            meta: { title: '写作与复盘', roles: ['common'] }
          },
          {
            path: 'shenlun/cards',
            name: 'GongkaoWorkbenchCards',
            component: () => import('@/views/workbench/ShenlunCardsPanel.vue'),
            meta: { title: '素材卡', roles: ['common'] }
          },
          // ---- 数据 ----
          {
            path: 'data/knowledge',
            name: 'GongkaoWorkbenchKnowledge',
            component: () => import('@/views/workbench/KnowledgeAdminPanel.vue'),
            meta: { title: '模块知识管理', roles: ['common'], underFold: true, knowledgeAdmin: true }
          },
          {
            path: 'data/bank',
            name: 'GongkaoWorkbenchBank',
            component: () => import('@/views/workbench/QuestionBankPanel.vue'),
            meta: { title: '题库管理', roles: ['common'], underFold: true, contentAdmin: true }
          },
          {
            path: 'data/spider',
            name: 'GongkaoWorkbenchSpider',
            component: () => import('@/views/workbench/SpiderPanel.vue'),
            meta: { title: '真题爬取', roles: ['common'], underFold: true, contentAdmin: true }
          },
          {
            path: 'data/kp',
            name: 'GongkaoWorkbenchKp',
            component: () => import('@/views/workbench/KpAdminPanel.vue'),
            meta: { title: '知识点大纲', roles: ['common'], bleed: true, underFold: true }
          }
        ]
      },
      {
        path: 'article/:id',
        name: 'ArticleDetail',
        component: () => import('@/views/article/ArticleDetail.vue'),
        props: route => ({ articleId: route.params.id }),
        meta: { title: '文章详情', roles: ['common'], hideNavbar: true },
      },
      {
        path: 'renmin',
        name: 'RenminReviewList',
        component: () => import('@/views/renmin/RenminReviewList.vue'),
        meta: { title: '人民时评', roles: ['common'], section: 'shenlun' }
      },
      {
        path: 'renmin/notes',
        name: 'RenminReviewNotes',
        component: () => import('@/views/renmin/RenminReviewNotes.vue'),
        meta: { title: '时评笔记', roles: ['common'], section: 'shenlun' }
      },
      {
        path: 'renmin/:id',
        name: 'RenminReviewDetail',
        component: () => import('@/views/renmin/RenminReviewDetail.vue'),
        meta: { title: '人民时评', roles: ['common'], section: 'shenlun', hideNavbar: true }
      },
      // 行测、申论 · 往年真题
      // 行测 · 专项专题资料库（纯查阅型题库，独立于往年真题）
      {
        path: 'xingce/specials',
        name: 'XingceSpecialList',
        component: () => import('@/views/xingce/XingceSpecialList.vue'),
        meta: { title: '行测专项专题', roles: ['common'], section: 'xingce' }
      },
      {
        path: 'xingce/specials/:topicId',
        name: 'XingceSpecialTopic',
        component: () => import('@/views/xingce/XingceSpecialTopic.vue'),
        meta: { title: '行测专项专题', roles: ['common'], section: 'xingce' }
      },
      // 行测、申论 · 往年真题
      {
        path: 'xingce/papers',
        name: 'XingcePaperList',
        component: () => import('@/views/xingce/XingcePaperList.vue'),
        meta: { title: '行测往年真题', roles: ['common'], section: 'xingce' }
      },
      {
        path: 'xingce/papers/:paperId',
        name: 'XingcePaperDetail',
        component: () => import('@/views/xingce/XingcePaperDetail.vue'),
        meta: { title: '行测真题阅卷', roles: ['common'], section: 'xingce', hideNavbar: true }
      },
      {
        path: 'shenlun/papers',
        name: 'ShenlunPaperList',
        component: () => import('@/views/shenlun/ShenlunPaperList.vue'),
        meta: { title: '申论往年真题', roles: ['common'], section: 'shenlun' }
      },
      {
        path: 'shenlun/papers/:paperId',
        name: 'ShenlunPaperDetail',
        component: () => import('@/views/shenlun/ShenlunPaperDetail.vue'),
        meta: { title: '申论真题阅读', roles: ['common'], section: 'shenlun', hideNavbar: true }
      },

      // 旧地址兼容：模块知识和往年真题统一重定向到新 URL
      {
        path: 'gongkao/:subject',
        redirect: to => {
          const subject = Array.isArray(to.params.subject) ? to.params.subject[0] : to.params.subject
          const name = subject ? moduleListRouteBySubject[subject] : undefined
          return name ? { name } : '/blog/home'
        }
      },
      {
        path: 'gongkao/:subject/:articleId',
        redirect: to => {
          const isModuleSubject = to.params.subject === 'xingce' || to.params.subject === 'shenlun'
          return isModuleSubject
            ? { name: 'ArticleDetail', params: { id: to.params.articleId } }
            : '/blog/home'
        }
      },
      {
        path: 'xingce/zhenti',
        redirect: { name: 'XingcePaperList' }
      },
      {
        path: 'xingce/zhenti/:paperId',
        redirect: to => ({ name: 'XingcePaperDetail', params: { paperId: to.params.paperId } })
      },
      {
        path: 'shenlun/zhenti',
        redirect: { name: 'ShenlunPaperList' }
      },
      {
        path: 'shenlun/zhenti/:paperId',
        redirect: to => ({ name: 'ShenlunPaperDetail', params: { paperId: to.params.paperId } })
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

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    { path: '/', redirect: '/blog/home' },
    ...portalRoutes,
    { path: '/:pathMatch(.*)*', redirect: '/blog/home' }
  ]
})

export default router
