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

const moduleListRouteBySubject = {
  xingce: 'XingceModuleList',
  shenlun: 'ShenlunModuleList'
}

const moduleDetailRouteBySubject = {
  xingce: 'XingceModuleArticleDetail',
  shenlun: 'ShenlunModuleArticleDetail'
}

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
        meta: { title: '登录', roles: ['common'], hideNavbar: true }
      },
      {
        path: 'profile',
        name: 'UserProfile',
        component: () => import('@/views/blog_new/views/UserProfile.vue'),
        meta: { title: '个人主页', roles: ['common'], section: 'profile' }
      },

      // 技术频道：聚合技术分类下的文章
      {
        path: 'tech',
        name: 'TechArticleList',
        component: () => import('@/views/blog_new/views/tech/TechArticleList.vue'),
        meta: { title: '技术笔记', roles: ['common'], section: 'tech' }
      },

      // 行测、申论 · 模块知识文章列表
      {
        path: 'xingce/modules',
        name: 'XingceModuleList',
        component: () => import('@/views/blog_new/views/module/ModuleArticleList.vue'),
        props: { subject: 'xingce' },
        meta: { title: '行测模块知识', roles: ['common'], section: 'xingce' }
      },
      {
        path: 'xingce/modules/:articleId',
        name: 'XingceModuleArticleDetail',
        hidden: true,
        component: () => import('@/views/blog_new/views/module/ModuleArticleDetail.vue'),
        props: route => ({ subject: 'xingce', articleId: route.params.articleId }),
        meta: { title: '行测模块知识文章', roles: ['common'], section: 'xingce', hideNavbar: true }
      },
      {
        path: 'shenlun/modules',
        name: 'ShenlunModuleList',
        component: () => import('@/views/blog_new/views/module/ModuleArticleList.vue'),
        props: { subject: 'shenlun' },
        meta: { title: '申论模块知识', roles: ['common'], section: 'shenlun' }
      },
      {
        path: 'shenlun/modules/:articleId',
        name: 'ShenlunModuleArticleDetail',
        hidden: true,
        component: () => import('@/views/blog_new/views/module/ModuleArticleDetail.vue'),
        props: route => ({ subject: 'shenlun', articleId: route.params.articleId }),
        meta: { title: '申论模块知识文章', roles: ['common'], section: 'shenlun', hideNavbar: true }
      },
      // 工作台首页（三卡片：博客文章 / 行测申论 / 小说创作）
      {
        path: 'workbench',
        name: 'WorkbenchHome',
        component: () => import('@/views/blog_new/views/workbench/WorkbenchHome.vue'),
        meta: { title: '工作台', roles: ['common'], section: 'workbench', hideNavbar: true }
      },
      // 博客文章工作台：总览 / 文章库 / 草稿箱 / 内容结构
      {
        path: 'workbench/blog',
        name: 'BlogWorkbench',
        component: () => import('@/views/blog_new/views/workbench/BlogWorkbench.vue'),
        meta: { title: '博客文章工作台', roles: ['common'], section: 'workbench', hideNavbar: true },
        redirect: '/blog/workbench/blog/overview',
        children: [
          {
            path: 'overview',
            name: 'BlogWorkbenchOverview',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/BlogWorkspacePanel.vue'),
            meta: { title: '博客文章总览', roles: ['common'], workspaceView: 'overview' }
          },
          {
            path: 'articles',
            name: 'BlogWorkbenchArticles',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/BlogWorkspacePanel.vue'),
            meta: { title: '文章库', roles: ['common'], workspaceView: 'articles' }
          },
          {
            path: 'drafts',
            name: 'BlogWorkbenchDrafts',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/BlogWorkspacePanel.vue'),
            meta: { title: '草稿箱', roles: ['common'], workspaceView: 'drafts' }
          },
          {
            path: 'taxonomy',
            name: 'BlogWorkbenchTaxonomy',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/BlogWorkspacePanel.vue'),
            meta: { title: '内容结构', roles: ['common'], workspaceView: 'taxonomy' }
          }
        ]
      },
      // 公考工作台（左侧菜单 + 右侧内容区）。父级只做布局，实际内容全在子路由。
      // 子路由全部 hidden：菜单由工作台自己的侧栏渲染，不混进若依后台的侧边栏。
      {
        path: 'workbench/gongkao',
        name: 'GongkaoWorkbench',
        component: () => import('@/views/blog_new/views/workbench/GongkaoWorkbench.vue'),
        meta: { title: '公考工作台', roles: ['common'], section: 'workbench', hideNavbar: true },
        redirect: '/blog/workbench/gongkao/today',
        children: [
          {
            path: 'today',
            name: 'GongkaoWorkbenchToday',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/TodayPanel.vue'),
            meta: { title: '今日', roles: ['common'] }
          },
          // ---- 行测 ----
          {
            path: 'xingce/practice',
            name: 'GongkaoWorkbenchPractice',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/PracticePanel.vue'),
            meta: { title: '刷题', roles: ['common'] }
          },
          {
            path: 'xingce/feynman',
            name: 'GongkaoWorkbenchFeynman',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/FeynmanPanel.vue'),
            meta: { title: '讲台', roles: ['common'], bleed: true }
          },
          {
            path: 'xingce/paper',
            name: 'GongkaoWorkbenchPaper',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/PaperPanel.vue'),
            meta: { title: '套卷模拟', roles: ['common'], bleed: true }
          },
          // ---- 申论 ----
          {
            path: 'shenlun/read',
            name: 'GongkaoWorkbenchRead',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/ShenlunJingduPanel.vue'),
            meta: { title: '真题精读', roles: ['common'], bleed: true }
          },
          {
            path: 'shenlun/write',
            name: 'GongkaoWorkbenchWrite',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/ShenlunWritePanel.vue'),
            meta: { title: '写作与复盘', roles: ['common'] }
          },
          {
            path: 'shenlun/cards',
            name: 'GongkaoWorkbenchCards',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/ShenlunCardsPanel.vue'),
            meta: { title: '素材卡', roles: ['common'] }
          },
          // ---- 数据 ----
          {
            path: 'data/knowledge',
            name: 'GongkaoWorkbenchKnowledge',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/KnowledgeAdminPanel.vue'),
            meta: { title: '模块知识管理', roles: ['common'], underFold: true, knowledgeAdmin: true }
          },
          {
            path: 'data/bank',
            name: 'GongkaoWorkbenchBank',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/QuestionBankPanel.vue'),
            meta: { title: '题库管理', roles: ['common'], underFold: true, contentAdmin: true }
          },
          {
            path: 'data/spider',
            name: 'GongkaoWorkbenchSpider',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/SpiderPanel.vue'),
            meta: { title: '真题爬取', roles: ['common'], underFold: true, contentAdmin: true }
          },
          {
            path: 'data/kp',
            name: 'GongkaoWorkbenchKp',
            hidden: true,
            component: () => import('@/views/blog_new/views/workbench/KpAdminPanel.vue'),
            meta: { title: '知识点大纲', roles: ['common'], bleed: true, underFold: true }
          }
        ]
      },
      {
        path: 'article/:id',
        name: 'BlogArticleDetail',
        component: () => import('@/views/blog_new/views/BlogArticleDetail.vue'),
        meta: { title: '文章详情', roles: ['common'] },
        hidden: true
      },
      {
        path: 'renmin',
        name: 'RenminReviewList',
        component: () => import('@/views/blog_new/views/renmin/RenminReviewList.vue'),
        meta: { title: '人民时评', roles: ['common'], section: 'shenlun' }
      },
      {
        path: 'renmin/notes',
        name: 'RenminReviewNotes',
        component: () => import('@/views/blog_new/views/renmin/RenminReviewNotes.vue'),
        meta: { title: '时评笔记', roles: ['common'], section: 'shenlun' }
      },
      {
        path: 'renmin/:id',
        name: 'RenminReviewDetail',
        hidden: true,
        component: () => import('@/views/blog_new/views/renmin/RenminReviewDetail.vue'),
        meta: { title: '人民时评', roles: ['common'], section: 'shenlun', hideNavbar: true }
      },
      // 行测、申论 · 往年真题
      {
        path: 'xingce/papers',
        name: 'XingcePaperList',
        component: () => import('@/views/blog_new/views/xingce/XingcePaperList.vue'),
        meta: { title: '行测往年真题', roles: ['common'], section: 'xingce' }
      },
      {
        path: 'xingce/papers/:paperId',
        name: 'XingcePaperDetail',
        hidden: true,
        component: () => import('@/views/blog_new/views/xingce/XingcePaperDetail.vue'),
        meta: { title: '行测真题阅卷', roles: ['common'], section: 'xingce', hideNavbar: true }
      },
      {
        path: 'shenlun/papers',
        name: 'ShenlunPaperList',
        component: () => import('@/views/blog_new/views/shenlun/ShenlunPaperList.vue'),
        meta: { title: '申论往年真题', roles: ['common'], section: 'shenlun' }
      },
      {
        path: 'shenlun/papers/:paperId',
        name: 'ShenlunPaperDetail',
        hidden: true,
        component: () => import('@/views/blog_new/views/shenlun/ShenlunPaperDetail.vue'),
        meta: { title: '申论真题阅读', roles: ['common'], section: 'shenlun', hideNavbar: true }
      },

      // 旧地址兼容：模块知识和往年真题统一重定向到新 URL
      {
        path: 'gongkao/:subject',
        hidden: true,
        redirect: to => {
          const name = moduleListRouteBySubject[to.params.subject]
          return name ? { name } : '/blog/home'
        }
      },
      {
        path: 'gongkao/:subject/:articleId',
        hidden: true,
        redirect: to => {
          const name = moduleDetailRouteBySubject[to.params.subject]
          return name ? { name, params: { articleId: to.params.articleId } } : '/blog/home'
        }
      },
      {
        path: 'xingce/zhenti',
        hidden: true,
        redirect: { name: 'XingcePaperList' }
      },
      {
        path: 'xingce/zhenti/:paperId',
        hidden: true,
        redirect: to => ({ name: 'XingcePaperDetail', params: { paperId: to.params.paperId } })
      },
      {
        path: 'shenlun/zhenti',
        hidden: true,
        redirect: { name: 'ShenlunPaperList' }
      },
      {
        path: 'shenlun/zhenti/:paperId',
        hidden: true,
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

export default blogNewRouter
