<template>
  <div class="workbench-page" :class="{ 'sidebar-collapsed': sidebarCollapsed }">
    <!-- ==================== 左侧菜单栏 ==================== -->
    <aside class="wb-sidebar">
      <div class="sb-header">
        <div
          class="sb-logo"
          :title="sidebarCollapsed ? '返回博客首页' : ''"
          @click="backToBlog">
          <span class="sb-logo-mark">☁️</span>
          <span class="sb-logo-copy">
            阿胜の博客
            <small>行测申论工作台</small>
          </span>
        </div>
        <button
          type="button"
          class="sb-toggle"
          :title="sidebarCollapsed ? '展开侧栏' : '收起侧栏'"
          :aria-label="sidebarCollapsed ? '展开侧栏' : '收起侧栏'"
          :aria-expanded="!sidebarCollapsed"
          @click="sidebarCollapsed = !sidebarCollapsed">
          <i :class="sidebarCollapsed ? 'el-icon-s-unfold' : 'el-icon-s-fold'"></i>
        </button>
      </div>
      <nav class="sb-scroll">
        <template v-for="item in visibleMenu" :key="item.key">
          <!-- 分组标题（可折叠的是「数据」区，默认收起） -->
          <div
            v-if="item.group"
            class="sb-group"
            :class="{ fold: item.fold, open: dataOpen }"
            :data-short="item.name.slice(0, 1)"
            @click="item.fold && (dataOpen = !dataOpen)">
            <span class="sb-group-label">{{ item.name }}</span>
            <span v-if="item.fold" class="caret">▸</span>
          </div>
          <!-- 菜单项 -->
          <div
            v-else-if="!item.underFold || dataOpen || sidebarCollapsed"
            class="sb-item"
            :class="{ active: isActive(item), sub: item.underFold }"
            :title="sidebarCollapsed ? item.name : null"
            @click="go(item)">
            <span class="i">{{ item.icon }}</span>
            <span class="sb-item-label">{{ item.name }}</span>
            <i v-if="item.star" class="star">★</i>
          </div>
        </template>
      </nav>
      <div class="sb-footer">
        <button
          type="button"
          class="sb-back-workbench"
          :title="sidebarCollapsed ? '返回工作台' : ''"
          aria-label="返回工作台"
          @click="backToWorkbench">
          <i class="el-icon-back" aria-hidden="true"></i>
          <span class="sb-back-label">返回工作台</span>
        </button>
      </div>
    </aside>

    <!-- ==================== 内容区 ==================== -->
    <!-- 各页面自己拥有外壳（@mixin wb-pane / wb-bleed）；通栏页由路由 meta.bleed 告知 -->
    <main class="wb-content" :class="{ 'is-bleed': isBleed }">
      <router-view v-slot="{ Component, route: viewRoute }">
        <keep-alive :include="cachedNames">
          <component :is="Component" :key="viewRoute.fullPath" />
        </keep-alive>
      </router-view>
    </main>
  </div>
</template>

<script>
import { checkPermi } from '@/utils/permission'

export default {
  name: 'GongkaoWorkbench',
  data() {
    return {
      // 数据区默认折叠：题库管理/真题爬取/知识点大纲是「建设期」动作，不是每天要做的
      dataOpen: false,
      // 侧栏默认展开，仅在当前工作台会话内记住收起状态
      sidebarCollapsed: false,
      // 需要保状态的页面（组件 name）。套卷/长表单这类不缓存，避免白白占内存
      cachedNames: ['TodayPanel', 'FeynmanPanel', 'PracticePanel'],
      // 菜单的唯一事实来源。route 即路由 name，与 router/index.js 一一对应。
      // group: true 表示分组标题（不是可点的菜单项），标题文案统一走 name
      menu: [
        { key: 'today', route: 'GongkaoWorkbenchToday', name: '今日', icon: '📌' },
        { key: 'g-xingce', group: true, name: '行测' },
        { key: 'practice', route: 'GongkaoWorkbenchPractice', name: '刷题', icon: '✏️' },
        { key: 'feynman', route: 'GongkaoWorkbenchFeynman', name: '讲台', icon: '🎯', star: true },
        { key: 'paper', route: 'GongkaoWorkbenchPaper', name: '套卷模拟', icon: '📄' },
        { key: 'xingce-cards', route: 'GongkaoWorkbenchXingceCards', name: '素材卡', icon: '🧩' },
        { key: 'g-shenlun', group: true, name: '申论' },
        { key: 'read', route: 'GongkaoWorkbenchRead', name: '真题精读', icon: '📚' },
        { key: 'write', route: 'GongkaoWorkbenchWrite', name: '写作与复盘', icon: '🖊️', star: true },
        { key: 'cards', route: 'GongkaoWorkbenchCards', name: '素材卡', icon: '🧩' },
        { key: 'g-data', group: true, name: '数据', fold: true, dataGroup: true },
        { key: 'knowledge', route: 'GongkaoWorkbenchKnowledge', name: '模块知识管理', icon: '📝', underFold: true, knowledgeAdmin: true },
        { key: 'bank', route: 'GongkaoWorkbenchBank', name: '题库管理', icon: '🗂', underFold: true, contentAdmin: true },
        { key: 'spider', route: 'GongkaoWorkbenchSpider', name: '真题爬取', icon: '🕸️', underFold: true, contentAdmin: true },
        { key: 'kp', route: 'GongkaoWorkbenchKp', name: '知识点大纲', icon: '🌳', underFold: true }
      ]
    }
  },
  computed: {
    loggedIn() {
      return !!this.$store.state.user.token
    },
    canManageContent() {
      return checkPermi([
        'study:xingce:question:edit',
        'study:xingce:paper:edit',
        'study:xingce:material:edit',
        'study:xingce:spider:crawl'
      ])
    },
    canManageKnowledge() {
      return checkPermi(['study:xingce:knowledge:public:manage'])
        && checkPermi(['blog_article:article:query'])
    },
    visibleMenu() {
      return this.menu.filter(item => {
        if (item.dataGroup) return this.canManageContent || this.canManageKnowledge
        if (item.contentAdmin) return this.canManageContent
        if (item.knowledgeAdmin) return this.canManageKnowledge
        return true
      })
    },
    // 通栏页：讲台/套卷/知识点大纲等需要铺满整屏的页面在路由 meta 里标 bleed
    isBleed() {
      return !!(this.$route.meta && this.$route.meta.bleed)
    }
  },
  watch: {
    // 落在数据区的路由上时自动展开折叠组，避免「高亮了却看不到自己点的是哪一项」
    $route: {
      immediate: true,
      handler(route) {
        if (route.meta && route.meta.contentAdmin && !this.canManageContent) {
          this.$router.replace({ name: 'GongkaoWorkbenchToday' }).catch(() => {})
          return
        }
        if (route.meta && route.meta.knowledgeAdmin && !this.canManageKnowledge) {
          this.$router.replace({ name: 'GongkaoWorkbenchToday' }).catch(() => {})
          return
        }
        if (route.meta && route.meta.underFold) {
          this.dataOpen = true
        }
      }
    },
    // 弹窗里登录成功后就地可用；退出登录后本页无内容可看，回博客首页
    loggedIn(val) {
      if (!val) {
        this.$router.replace('/blog/home').catch(() => {})
      }
    }
  },
  created() {
    // 登录门禁：/blog/** 可匿名进入本页，而工作台接口都带 @PreAuthorize，
    // 未登录放进去只会得到一串错误提示。未登录时原地弹登录框（关掉不登就回首页）。
    if (!this.$store.state.user.token) {
      this.$store.dispatch('blogLogin/open', { fallbackOnClose: '/blog/home' })
    }
  },
  methods: {
    // 当前菜单项是否高亮
    isActive(item) {
      return this.$route.name === item.route
    },

    // 切换页面。走路由而不是内部状态：刷新不丢当前位置、可深链、浏览器后退正常
    go(item) {
      if (this.$route.name === item.route) {
        return
      }
      this.$router.push({ name: item.route }).catch(() => {})
    },

    // 返回博客首页
    backToBlog() {
      this.$router.push('/blog/home')
    },

    // 返回工作台入口
    backToWorkbench() {
      this.$router.push({ name: 'WorkbenchHome' }).catch(() => {})
    }
  }
}
</script>

<style lang="scss" scoped>
// 青瓷墨色主题 token（$gk-*）由 vue.config.js additionalData 全局注入；中性 token（圆角/字体）复用 $blog-*
// 布局为整屏后台式：左侧固定菜单 + 右侧滚动内容区（navbar 由 index.vue 的 hideNavbar 按路径前缀隐藏）

// ==================== RuoYi 全局样式隔离 ====================
// RuoYi index.scss 的全局 aside { background/padding/margin/font... } 会污染侧栏，
// 这里在页面根元素下统一清零，避免逐个子组件重复覆盖
.workbench-page {
  :deep(aside) {
    background: transparent;
    padding: 0;
    margin: 0;
    border-radius: 0;
    line-height: normal;
    font-size: inherit;
    font-family: inherit;
    color: inherit;
    -webkit-font-smoothing: auto;
    -moz-osx-font-smoothing: auto;
  }
}

// ==================== 页面根容器 ====================
.workbench-page {
  font-family: $blog-font-body;
  position: relative;
  display: flex;
  height: 100vh;
  overflow: hidden;
  background-color: #E8EEE8;
  // 背景用纯 CSS 渐变，不引外网图（离线和内网站点不会白屏）
  background-image:
    radial-gradient(1200px 600px at 8% -5%, rgba(200, 216, 208, 0.55), transparent 60%),
    radial-gradient(1000px 500px at 100% 0%, rgba(200, 121, 75, 0.13), transparent 55%),
    radial-gradient(900px 600px at 50% 120%, rgba(255, 246, 238, 0.55), transparent 60%),
    linear-gradient(160deg, #E8EEE8, #DCE4DE);
  background-attachment: fixed;
}

// ==================== 左侧菜单栏 ====================
.wb-sidebar {
  width: 224px;
  flex-shrink: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  // 近实色，保证文字对比度（仍保留玻璃模糊质感）
  background: rgba(246, 244, 236, 0.94);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  border-right: 1px solid $gk-glass-border;
  box-shadow: 2px 0 24px rgba(60, 80, 72, 0.12);
  z-index: 2;
  transition: width 0.22s ease;
}

.sb-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 16px 12px 16px 18px;
  border-bottom: 1px solid $gk-glass-border;
}

.sb-logo {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  min-width: 0;
  padding: 0;
  font-family: $blog-font-kaiti;
  font-size: 17px;
  font-weight: 700;
  color: $gk-text-main;
  letter-spacing: 2px;
  cursor: pointer;
  white-space: nowrap;
}

.sb-logo-mark {
  flex-shrink: 0;
  font-size: 17px;
  letter-spacing: 0;
}

.sb-logo-copy {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;

  small {
    display: block;
    font-family: $blog-font-body;
    font-size: 11px;
    font-weight: 400;
    color: $gk-text-soft;
    letter-spacing: 3px;
    margin-top: 4px;
  }
}

.sb-toggle {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  flex-shrink: 0;
  padding: 0;
  border: 1px solid $gk-glass-border;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.44);
  color: $gk-text-soft;
  font-size: 15px;
  cursor: pointer;
  transition: color 0.18s ease, background 0.18s ease, border-color 0.18s ease;

  &:hover {
    color: $gk-accent-blue;
    border-color: rgba(74, 124, 116, 0.28);
    background: rgba(255, 255, 255, 0.78);
  }
}

.sb-scroll {
  flex: 1;
  overflow-y: auto;
  padding: 12px 10px 24px;
}

.sb-group {
  padding: 16px 16px 6px;
  font-size: 12px;
  color: #5A6560;
  letter-spacing: 2px;
  &.fold {
    display: flex;
    align-items: center;
    justify-content: space-between;
    cursor: pointer;
    border-radius: 8px;
    user-select: none;
    &:hover { background: $gk-accent-soft; }
    .caret { font-size: 10px; transition: transform 0.2s; }
    &.open .caret { transform: rotate(90deg); }
  }
}

.sb-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 14px;
  border-radius: 10px;
  border-left: 3px solid transparent;
  cursor: pointer;
  font-size: 14px;
  color: $gk-text-main;
  margin-bottom: 2px;
  transition: all 0.18s;
  user-select: none;
  position: relative;
  .i { font-size: 16px; }
  .star { color: $gk-accent-coral; font-style: normal; font-size: 11px; }
  &:hover { background: $gk-accent-soft; }
  &.active {
    background: linear-gradient(135deg, rgba(74, 124, 116, 0.22), rgba(200, 121, 75, 0.14));
    border-left-color: $gk-accent-blue;
    color: $gk-accent-blue;
    font-weight: 600;
  }
  // 折叠区里的子项缩进一级
  &.sub { padding-left: 22px; font-size: 13.5px; }
}

.sb-footer {
  padding: 12px;
  border-top: 1px solid $gk-glass-border;
}

.sb-back-workbench {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  width: 100%;
  min-height: 36px;
  padding: 0 10px;
  border: 1px solid rgba(74, 124, 116, 0.18);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.36);
  color: $gk-text-soft;
  font-family: inherit;
  font-size: 13px;
  cursor: pointer;
  transition: color 0.16s ease, background 0.16s ease, border-color 0.16s ease;

  i {
    font-size: 14px;
  }

  &:hover {
    border-color: rgba(74, 124, 116, 0.3);
    background: rgba(255, 255, 255, 0.66);
    color: $gk-accent-blue;
  }

  &:focus-visible {
    outline: 3px solid rgba(74, 124, 116, 0.34);
    outline-offset: 3px;
  }
}

// 桌面端收起态：保留图标导航，内容区自动让出宽度
@media (min-width: 901px) {
  .workbench-page.sidebar-collapsed {
    .wb-sidebar {
      width: 72px;
    }

    .sb-header {
      flex-direction: column;
      gap: 9px;
      padding: 15px 9px;
    }

    .sb-logo {
      justify-content: center;
      flex: 0 0 auto;
    }

    .sb-logo-copy {
      display: none;
    }

    .sb-scroll {
      padding: 10px 8px 24px;
    }

    .sb-group {
      display: block;
      padding: 13px 0 5px;
      text-align: center;
      letter-spacing: 0;

      &.fold {
        display: block;
        cursor: default;
      }

      &:hover {
        background: transparent;
      }
    }

    .sb-group-label,
    .sb-group .caret {
      display: none;
    }

    .sb-group::before {
      content: attr(data-short);
      color: rgba(90, 101, 96, 0.7);
      font-size: 11px;
      font-weight: 600;
    }

    .sb-item {
      justify-content: center;
      gap: 0;
      padding: 11px 8px;
      border-left-width: 0;

      &.sub {
        padding-left: 8px;
        font-size: 14px;
      }

      &.active {
        box-shadow: inset 3px 0 0 $gk-accent-blue;
      }
    }

    .sb-item-label {
      display: none;
    }

    .sb-item .i {
      font-size: 18px;
      line-height: 1;
    }

    .sb-item .star {
      position: absolute;
      top: 5px;
      right: 8px;
      font-size: 8px;
    }

    .sb-footer {
      padding: 10px 8px;
    }

    .sb-back-workbench {
      min-height: 38px;
      padding: 0;
      gap: 0;
    }

    .sb-back-label {
      display: none;
    }
  }
}

// ==================== 内容区 ====================
.wb-content {
  flex: 1;
  min-width: 0;
  overflow-y: auto;
  padding: 28px;

  // 纵向 flex：页面外壳用 flex:1 0 auto（见 @mixin wb-pane），内容短时也能铺满，
  // 否则「今日」这类短页面会在下方留一大片空白
  display: flex;
  flex-direction: column;

  // 通栏页：去掉留白、交给页面自己铺满，内部各栏独立滚动
  &.is-bleed {
    padding: 0;
    overflow: hidden;
  }
}

// ==================== 响应式 ====================
@media (max-width: 900px) {
  .workbench-page { flex-direction: column; }
  .wb-sidebar {
    width: 100%;
    height: auto;
    flex-direction: row;
    align-items: center;
    border-right: none;
    border-bottom: 1px solid $gk-glass-border;
    overflow-x: auto;
  }
  .sb-header { flex-shrink: 0; padding: 8px 10px; border-bottom: none; }
  .sb-logo { padding: 0 8px; }
  .sb-toggle { display: none; }
  .sb-scroll { display: flex; flex: 1; overflow-x: auto; padding: 8px; }
  .sb-group { display: none; }
  .sb-item { flex-shrink: 0; margin-bottom: 0; }
  .sb-footer {
    flex-shrink: 0;
    padding: 0 8px;
    border-top: 0;
  }
  .sb-back-workbench {
    width: auto;
    min-height: 38px;
    white-space: nowrap;
  }
  .wb-content { padding: 16px; }
}
</style>
