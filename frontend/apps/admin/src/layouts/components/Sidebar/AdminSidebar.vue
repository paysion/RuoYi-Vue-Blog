<template>
  <aside class="admin-sidebar" :class="{ 'is-collapse': isCollapse }">
    <router-link class="admin-brand" to="/index">
      <span class="brand-mark">S</span>
      <span v-show="!isCollapse" class="brand-copy">
        <strong>阿胜の小站</strong>
        <small>CONTENT STUDIO</small>
      </span>
    </router-link>

    <el-scrollbar class="admin-menu-scroll" wrap-class="admin-menu-wrap">
      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        :collapse-transition="false"
        :unique-opened="true"
        background-color="transparent"
        text-color="#c8d8d2"
        active-text-color="#ffffff"
        mode="vertical"
        class="admin-menu"
      >
        <el-menu-item index="/index" class="admin-menu-item" @click="go('/index')">
          <i class="el-icon-s-grid admin-menu-icon"></i>
          <template #title><span>内容总览</span></template>
        </el-menu-item>

        <div v-show="!isCollapse" class="admin-menu-section">内容运营</div>
        <el-menu-item
          v-if="hasSidebarRoute('/blog_manage/article') && canReadArticles"
          index="/blog_manage/article"
          class="admin-menu-item"
          @click="go('/blog_manage/article')"
        >
          <i class="el-icon-document admin-menu-icon"></i>
          <template #title><span>文章管理</span></template>
          <span v-if="articleCount !== null" class="admin-nav-count">{{ articleCount }}</span>
        </el-menu-item>
        <el-menu-item
          v-if="hasSidebarRoute('/blog_manage/comment') && canReadComments"
          index="/blog_manage/comment"
          class="admin-menu-item"
          @click="go('/blog_manage/comment')"
        >
          <i class="el-icon-chat-line-square admin-menu-icon"></i>
          <template #title><span>评论审核</span></template>
          <span v-if="pendingCommentCount > 0" class="admin-nav-count is-warning">{{ pendingCommentCount }}</span>
        </el-menu-item>
        <el-menu-item v-if="hasSidebarRoute('/blog_manage/draft')" index="/blog_manage/draft" class="admin-menu-item" @click="go('/blog_manage/draft')">
          <i class="el-icon-edit-outline admin-menu-icon"></i>
          <template #title><span>草稿箱</span></template>
        </el-menu-item>
        <el-menu-item index="/learning" class="admin-menu-item" @click="go('/learning')">
          <i class="el-icon-reading admin-menu-icon"></i>
          <template #title><span>学习中心</span></template>
        </el-menu-item>

        <div v-show="!isCollapse" class="admin-menu-section">资产与工具</div>
        <el-menu-item v-if="hasSidebarRoute('/blog_manage/category')" index="/blog_manage/category" class="admin-menu-item" @click="go('/blog_manage/category')">
          <i class="el-icon-folder-opened admin-menu-icon"></i>
          <template #title><span>分类管理</span></template>
        </el-menu-item>
        <el-menu-item v-if="hasSidebarRoute('/blog_manage/tag')" index="/blog_manage/tag" class="admin-menu-item" @click="go('/blog_manage/tag')">
          <i class="el-icon-price-tag admin-menu-icon"></i>
          <template #title><span>标签管理</span></template>
        </el-menu-item>
        <el-menu-item v-if="hasSidebarRoute('/blog_manage/blog_people_daily/source') && canReadPeopleSource" index="/blog_manage/blog_people_daily/source" class="admin-menu-item" @click="go('/blog_manage/blog_people_daily/source')">
          <i class="el-icon-connection admin-menu-icon"></i>
          <template #title><span>订阅源</span></template>
        </el-menu-item>
        <el-menu-item v-if="hasSidebarRoute('/blog_manage/ai-config') && canReadAiConfig" index="/blog_manage/ai-config" class="admin-menu-item" @click="go('/blog_manage/ai-config')">
          <i class="el-icon-magic-stick admin-menu-icon"></i>
          <template #title><span>AI 助手</span></template>
        </el-menu-item>
        <el-menu-item v-if="hasSidebarRoute('/article_tool/migration')" index="/article_tool/migration" class="admin-menu-item" @click="go('/article_tool/migration')">
          <i class="el-icon-upload2 admin-menu-icon"></i>
          <template #title><span>导入与迁移</span></template>
        </el-menu-item>

        <template v-if="systemRoutes.length">
          <div v-show="!isCollapse" class="admin-menu-section">系统设置</div>
          <el-sub-menu
            v-for="route in systemRoutes"
            :key="route.path"
            :index="route.path"
            teleported
            class="admin-system-menu"
          >
            <template #title>
              <i :class="systemIcon(route.path)" class="admin-menu-icon"></i>
              <span>{{ route.meta && route.meta.title }}</span>
            </template>
            <sidebar-item
              v-for="child in visibleChildren(route)"
              :key="child.path"
              :item="child"
              :base-path="systemChildBasePath(route.path, child.path)"
              class="admin-system-child"
            />
          </el-sub-menu>
        </template>
      </el-menu>
    </el-scrollbar>

    <div v-show="!isCollapse" class="admin-sidebar-footer">
      <a :href="portalHomeUrl" class="site-entry" target="_blank" rel="noopener">
        <span class="site-entry-icon"><i class="el-icon-top-right"></i></span>
        <span><strong>访问博客前台</strong><small>查看读者看到的内容</small></span>
      </a>
    </div>
  </aside>
</template>

<script>
import { mapGetters, mapState } from '@/stores/compat'
import { portalUrl } from '@/utils/appUrls'
import { resolveRoutePath } from '@shared/utils/routePath'
import SidebarItem from './SidebarItem.vue'
import { listManageArticle } from '@shared/api/blog_article/article'
import { listComment } from '@shared/api/blog_comment/comment'

export default {
  name: 'AdminSidebarView',
  components: { SidebarItem },
  data() {
    return {
      articleCount: null,
      pendingCommentCount: 0
    }
  },
  computed: {
    ...mapState(['settings']),
    ...mapGetters(['sidebarRouters', 'sidebar']),
    activeMenu() {
      return (this.$route.meta && this.$route.meta.activeMenu) || this.$route.path
    },
    isCollapse() {
      return !this.sidebar.opened
    },
    canReadArticles() {
      return this.$auth.hasPermi('blog_article:article:query')
    },
    canReadComments() {
      return this.$auth.hasPermi('blog_comment:comment:list')
    },
    canReadPeopleSource() {
      return this.$auth.hasPermi('blog_people_daily:source:list')
    },
    canReadAiConfig() {
      return this.$auth.hasPermi('blog_ai:config:query')
    },
    portalHomeUrl() {
      return portalUrl('/blog/home')
    },
    sidebarRoutePaths() {
      const paths = new Set()
      const collect = (routes, basePath = '') => {
        for (const route of routes || []) {
          if (!route || route.hidden) continue
          const fullPath = resolveRoutePath(basePath, route.path)
          paths.add(fullPath)
          if (route.children?.length) {
            collect(route.children, fullPath)
          }
        }
      }
      collect(this.sidebarRouters)
      return paths
    },
    systemRoutes() {
      const roots = ['/system', '/monitor', '/tool']
      return this.sidebarRouters.filter(route => roots.includes(route.path) && !route.hidden)
    }
  },
  created() {
    this.loadNavigationCounts()
  },
  methods: {
    go(path) {
      if (this.$route.path !== path) {
        this.$router.push(path).catch(() => {})
      }
      if (this.$store.state.app.device === 'mobile') {
        this.$store.dispatch('app/closeSideBar', { withoutAnimation: false })
      }
    },
    visibleChildren(route) {
      return (route.children || []).filter(child => !child.hidden)
    },
    hasSidebarRoute(path) {
      return this.sidebarRoutePaths.has(path)
    },
    systemChildBasePath(parentPath, childPath) {
      return resolveRoutePath(parentPath, childPath)
    },
    systemIcon(path) {
      if (path === '/monitor') return 'el-icon-monitor'
      if (path === '/tool') return 'el-icon-s-tools'
      return 'el-icon-setting'
    },
    loadNavigationCounts() {
      if (this.canReadArticles) {
        listManageArticle({ pageNum: 1, pageSize: 1, status: '' }).then(res => {
          this.articleCount = res.total || 0
        }).catch(() => {})
      }
      if (this.canReadComments) {
        listComment({ pageNum: 1, pageSize: 1, status: '3' }).then(res => {
          this.pendingCommentCount = res.total || 0
        }).catch(() => {})
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.admin-sidebar {
  display: flex;
  flex-direction: column;
  width: 252px;
  height: 100%;
  overflow: hidden;
  background:
    radial-gradient(circle at 10% 0%, rgba(123, 169, 151, 0.16), transparent 32%),
    #173f35;
  color: #d9e7e2;
}

.admin-brand {
  display: flex;
  align-items: center;
  justify-content: flex-start;
  gap: 11px;
  height: 68px;
  padding: 0 20px;
  flex-shrink: 0;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.brand-mark {
  display: grid;
  width: 36px;
  height: 36px;
  box-sizing: border-box;
  flex-shrink: 0;
  place-items: center;
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: 9px;
  background: #f5f1e8;
  color: #173f35;
  font-family: "Avenir Next", Avenir, "Segoe UI", sans-serif;
  font-size: 20px;
  font-weight: 800;
}

.admin-sidebar.is-collapse {
  .admin-brand {
    justify-content: center;
    gap: 0;
    padding: 0;
  }
}

.brand-copy {
  min-width: 0;
  strong,
  small {
    display: block;
    white-space: nowrap;
  }
  strong {
    color: #fff;
    font-size: 15px;
    line-height: 1.2;
    letter-spacing: 1px;
  }
  small {
    margin-top: 4px;
    color: #92aca3;
    font-size: 9px;
    letter-spacing: 2.2px;
  }
}

.admin-menu-scroll {
  flex: 1;
  min-height: 0;

  :deep(.admin-menu-wrap) {
    overflow-x: hidden;
  }
}

.admin-menu {
  width: 100% !important;
  border-right: 0;
  padding: 10px 12px 22px;
}

.admin-menu-section {
  padding: 20px 13px 8px;
  color: #78958b;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 2px;
}

#app .admin-sidebar .admin-menu-item,
:deep(.admin-system-menu > .el-sub-menu__title) {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: flex-start !important;
  height: 42px !important;
  line-height: 42px !important;
  margin: 2px 0;
  padding: 0 13px !important;
  border-radius: 8px;
  color: #c8d8d2 !important;
  font-size: 13px;
  text-align: left;
  transition: background 0.16s ease, color 0.16s ease;
}

#app .admin-sidebar .admin-menu-item > span:not(.admin-nav-count) {
  flex: 0 1 auto;
  min-width: 0;
  text-align: left;
}

#app .admin-sidebar .admin-menu-item:hover,
:deep(.admin-system-menu > .el-sub-menu__title:hover) {
  background: rgba(255, 255, 255, 0.07) !important;
  color: #fff !important;
}

#app .admin-sidebar .admin-menu-item.is-active {
  background: rgba(255, 255, 255, 0.12) !important;
  color: #fff !important;
  font-weight: 600;

  &::before {
    content: "";
    position: absolute;
    top: 11px;
    left: 0;
    width: 3px;
    height: 20px;
    border-radius: 0 3px 3px 0;
    background: #d49a6a;
  }
}

.admin-menu-icon {
  flex: 0 0 20px;
  width: 20px;
  margin-right: 12px !important;
  color: #a9bfb7;
  font-size: 17px;
  text-align: center;
}

#app .admin-sidebar .admin-menu-item.is-active .admin-menu-icon {
  color: #f0c59d;
}

.admin-nav-count {
  position: absolute;
  right: 13px;
  min-width: 22px;
  height: 20px;
  margin-left: 0;
  padding: 0 6px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.1);
  color: #d6e4df;
  font-size: 10px;
  line-height: 20px;
  text-align: center;

  &.is-warning {
    background: rgba(212, 154, 106, 0.2);
    color: #f0c59d;
  }
}

:deep(.admin-system-menu .el-menu) {
  background: #12352d !important;
}

:deep(.admin-system-menu .nest-menu .el-menu-item) {
  min-width: 0 !important;
  height: 38px !important;
  line-height: 38px !important;
  padding-left: 46px !important;
  border-radius: 7px;
  background: transparent !important;
  color: #9eb4ac !important;
  font-size: 12px;

  &:hover,
  &.is-active {
    background: rgba(255, 255, 255, 0.07) !important;
    color: #fff !important;
  }

  .svg-icon {
    display: none;
  }
}

.admin-sidebar-footer {
  flex-shrink: 0;
  padding: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.site-entry {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 54px;
  padding: 10px 12px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.05);
  color: #d8e6e1;
  transition: background 0.16s ease;

  &:hover {
    background: rgba(255, 255, 255, 0.09);
    color: #fff;
  }

  strong,
  small {
    display: block;
  }
  strong {
    font-size: 12px;
    font-weight: 600;
  }
  small {
    margin-top: 3px;
    color: #8fa9a0;
    font-size: 10px;
  }
}

.site-entry-icon {
  display: grid;
  width: 30px;
  height: 30px;
  flex-shrink: 0;
  place-items: center;
  border-radius: 7px;
  background: rgba(255, 255, 255, 0.08);
  color: #f0c59d;
}

:deep(.el-menu--collapse) {
  width: 72px !important;
  padding: 10px 10px 22px;

  .admin-menu-item,
  .admin-system-menu > .el-sub-menu__title {
    justify-content: center;
    padding: 0 !important;
  }

  .admin-menu-icon {
    margin: 0 !important;
  }

  .admin-nav-count {
    position: absolute;
    top: 4px;
    right: 4px;
    min-width: 14px;
    height: 14px;
    padding: 0 3px;
    font-size: 8px;
    line-height: 14px;
  }
}

@media (max-width: 992px) {
  .admin-sidebar {
    width: 252px;
  }
}
</style>
