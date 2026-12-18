<template>
  <div class="blog-layout">
    <!-- ==================== 导航栏 ==================== -->
    <header
      v-if="!hideNavbar"
      class="navbar"
      :class="{
        'navbar-scrolled': isScrolled && !onHero,
        'navbar-on-hero': onHero,
        'mobile-nav-open': mobileNavOpen
      }"
    >
      <div class="navbar-inner">
        <div
          class="nav-left"
          role="button"
          tabindex="0"
          aria-label="返回博客首页"
          @click="$router.push('/blog/home')"
          @keydown.enter="$router.push('/blog/home')"
        >
          <span class="logo-icon"><svg-icon icon-class="ph-cloud" /></span>
          <span class="logo-text">阿胜の博客</span>
        </div>

        <nav class="nav-center">
          <div
            class="nav-dropdown"
            :class="{ 'is-open': desktopNavOpen === 'tech' }"
            @mouseenter="openDesktopMenu('tech')"
            @mouseleave="handleDropdownMouseLeave($event, 'tech')"
            @focusin="openDesktopMenu('tech')"
            @focusout="handleDropdownFocusOut($event, 'tech')"
          >
            <button
              type="button"
              class="nav-link nav-trigger"
              :class="{ 'is-active': menuActive === 'tech' }"
              :aria-expanded="desktopNavOpen === 'tech' ? 'true' : 'false'"
              aria-haspopup="true"
              @click="goTechArticles()"
            >
              <svg-icon icon-class="ph-code-simple" />
              <span>技术</span>
              <svg-icon icon-class="ph-caret-down" class-name="caret" />
            </button>
            <div class="dropdown-panel dropdown-panel-tech">
              <button type="button" class="dropdown-item" @click="goTechArticles()">
                <span class="item-icon-wrap">
                  <svg-icon icon-class="ph-files" class-name="item-icon" />
                </span>
                <span class="item-copy">
                  <strong>全部技术文章</strong>
                  <small>汇总全部技术文章与更新</small>
                </span>
                <svg-icon icon-class="ph-arrow-up-right" class-name="row-arrow" />
              </button>
              <button
                v-for="category in techCategories"
                :key="category.id"
                type="button"
                class="dropdown-item"
                @click="goTechArticles(category.code)"
              >
                <span class="item-icon-wrap">
                  <svg-icon icon-class="ph-code-simple" class-name="item-icon" />
                </span>
                <span class="item-copy">
                  <strong>{{ category.name }}</strong>
                  <small>{{ techCategoryDesc(category) }}</small>
                </span>
                <svg-icon icon-class="ph-arrow-up-right" class-name="row-arrow" />
              </button>
            </div>
          </div>

          <div
            class="nav-dropdown"
            :class="{ 'is-open': desktopNavOpen === 'xingce' }"
            @mouseenter="openDesktopMenu('xingce')"
            @mouseleave="handleDropdownMouseLeave($event, 'xingce')"
            @focusin="openDesktopMenu('xingce')"
            @focusout="handleDropdownFocusOut($event, 'xingce')"
          >
            <button
              type="button"
              class="nav-link nav-trigger"
              :class="{ 'is-active': menuActive === 'xingce' }"
              :aria-expanded="desktopNavOpen === 'xingce' ? 'true' : 'false'"
              aria-haspopup="true"
              @click="openDesktopMenu('xingce')"
            >
              <svg-icon icon-class="ph-exam" />
              <span>行测</span>
              <svg-icon icon-class="ph-caret-down" class-name="caret" />
            </button>
            <div class="dropdown-panel dropdown-panel-xingce">
              <button type="button" class="dropdown-item" @click="goModuleKnowledge('xingce')">
                <span class="item-icon-wrap">
                  <svg-icon icon-class="ph-book-open-text" class-name="item-icon" />
                </span>
                <span class="item-copy">
                  <strong>模块知识</strong>
                  <small>梳理高频考点与解题方法</small>
                </span>
                <svg-icon icon-class="ph-arrow-up-right" class-name="row-arrow" />
              </button>
              <button type="button" class="dropdown-item" @click="goXingcePaperList">
                <span class="item-icon-wrap">
                  <svg-icon icon-class="ph-files" class-name="item-icon" />
                </span>
                <span class="item-copy">
                  <strong>往年真题</strong>
                  <small>按年份与地区查阅原卷</small>
                </span>
                <svg-icon icon-class="ph-arrow-up-right" class-name="row-arrow" />
              </button>
              <div class="dropdown-divider"></div>
              <button type="button" class="dropdown-item dropdown-item-featured" @click="goXingceSpecialList">
                <span class="item-icon-wrap">
                  <svg-icon icon-class="ph-archive" class-name="item-icon" />
                </span>
                <span class="item-copy">
                  <strong>专项专题</strong>
                  <small>按考点查阅真题资料</small>
                </span>
                <span class="new-badge">NEW</span>
              </button>
            </div>
          </div>

          <div class="nav-link">
            <svg-icon icon-class="ph-coffee" />
            <span>生活</span>
          </div>

          <!-- 「申论」下拉：收纳人民时评与时评笔记 -->
          <div
            class="nav-dropdown"
            :class="{ 'is-open': desktopNavOpen === 'shenlun' }"
            @mouseenter="openDesktopMenu('shenlun')"
            @mouseleave="handleDropdownMouseLeave($event, 'shenlun')"
            @focusin="openDesktopMenu('shenlun')"
            @focusout="handleDropdownFocusOut($event, 'shenlun')"
          >
            <button
              type="button"
              class="nav-link nav-trigger"
              :class="{ 'is-active': menuActive === 'shenlun' }"
              :aria-expanded="desktopNavOpen === 'shenlun' ? 'true' : 'false'"
              aria-haspopup="true"
              @click="openDesktopMenu('shenlun')"
            >
              <svg-icon icon-class="ph-article" />
              <span>申论</span>
              <svg-icon icon-class="ph-caret-down" class-name="caret" />
            </button>
            <div class="dropdown-panel dropdown-panel-wide">
              <button type="button" class="dropdown-item" @click="goModuleKnowledge('shenlun')">
                <span class="item-icon-wrap">
                  <svg-icon icon-class="ph-book-open-text" class-name="item-icon" />
                </span>
                <span class="item-copy">
                  <strong>模块知识</strong>
                  <small>梳理题型方法与答题框架</small>
                </span>
                <svg-icon icon-class="ph-arrow-up-right" class-name="row-arrow" />
              </button>
              <button type="button" class="dropdown-item" @click="handleRenminClick">
                <span class="item-icon-wrap">
                  <svg-icon icon-class="ph-newspaper-clipping" class-name="item-icon" />
                </span>
                <span class="item-copy">
                  <strong>人民时评</strong>
                  <small>精读评论文章，积累表达</small>
                </span>
                <svg-icon icon-class="ph-arrow-up-right" class-name="row-arrow" />
              </button>
              <button type="button" class="dropdown-item" @click="handleNotesClick">
                <span class="item-icon-wrap">
                  <svg-icon icon-class="ph-note-pencil" class-name="item-icon" />
                </span>
                <span class="item-copy">
                  <strong>时评笔记</strong>
                  <small>沉淀批注与写作素材</small>
                </span>
                <svg-icon icon-class="ph-arrow-up-right" class-name="row-arrow" />
              </button>
              <button type="button" class="dropdown-item" @click="goShenlunPaperList">
                <span class="item-icon-wrap">
                  <svg-icon icon-class="ph-files" class-name="item-icon" />
                </span>
                <span class="item-copy">
                  <strong>往年真题</strong>
                  <small>按年份查阅申论原卷</small>
                </span>
                <svg-icon icon-class="ph-arrow-up-right" class-name="row-arrow" />
              </button>
            </div>
          </div>

          <div
            class="nav-link"
            :class="{ 'is-active': menuActive === 'workbench' }"
            role="button"
            tabindex="0"
            @click="handleWorkbenchClick"
            @keydown.enter="handleWorkbenchClick"
          >
            <svg-icon icon-class="ph-squares-four" />
            <span>工作台</span>
          </div>
        </nav>

        <div class="nav-right">
          <button type="button" class="utility-button" :class="{ 'is-active': searchOpen }" data-tooltip="搜索" aria-label="搜索" aria-haspopup="dialog" aria-keyshortcuts="Control+K Meta+K" @click="openSearch">
            <svg-icon icon-class="ph-magnifying-glass" />
          </button>
          <button type="button" class="utility-button desktop-theme-button" data-tooltip="主题" aria-label="切换主题">
            <svg-icon icon-class="ph-moon" />
          </button>

          <!-- 未登录：打开登录弹窗 -->
          <button v-if="!loggedIn" type="button" class="account-button" @click="goLogin">
            <svg-icon icon-class="ph-user-circle" />
            <span>登录</span>
          </button>

          <!-- 已登录：通知 + 头像昵称下拉 -->
          <blog-notification-bell v-if="loggedIn" />

          <el-dropdown v-if="loggedIn" class="user-dropdown" trigger="click" @command="handleUserCommand">
            <div class="user-trigger" :class="{ 'is-active': menuActive === 'profile' }">
              <el-avatar :size="30" :src="userAvatar" class="user-avatar">{{ userInitial }}</el-avatar>
              <span class="user-name">{{ userName }}</span>
              <svg-icon icon-class="ph-caret-down" class-name="user-arrow" />
            </div>
            <template #dropdown><el-dropdown-menu>
              <el-dropdown-item command="profile"><i class="el-icon-user"></i> 个人主页</el-dropdown-item>
              <el-dropdown-item command="logout" divided><i class="el-icon-switch-button"></i> 退出登录</el-dropdown-item>
            </el-dropdown-menu></template>
          </el-dropdown>

          <button
            type="button"
            class="mobile-menu-trigger"
            :aria-expanded="mobileNavOpen ? 'true' : 'false'"
            aria-label="打开频道导航"
            @click="openMobileNav"
          >
            <svg-icon icon-class="ph-list" />
          </button>
        </div>
      </div>

    </header>

    <transition name="mobile-nav-fade">
      <div v-if="mobileNavOpen" class="mobile-nav-layer" @click.self="closeMobileNav">
        <aside class="mobile-nav-sheet" role="dialog" aria-modal="true" aria-label="频道导航">
          <div class="mobile-sheet-head">
            <span>频道导航</span>
            <button type="button" class="mobile-sheet-close" aria-label="关闭频道导航" @click="closeMobileNav">
              <svg-icon icon-class="ph-x" />
            </button>
          </div>

          <div class="mobile-nav-list">
            <div class="mobile-nav-group">
              <button
                type="button"
                class="mobile-nav-row mobile-nav-button"
                :class="{ 'is-active': menuActive === 'tech' }"
                :aria-expanded="expandedMobileMenu === 'tech' ? 'true' : 'false'"
                @click="toggleMobileMenu('tech')"
              >
                <svg-icon icon-class="ph-code-simple" />
                <span>技术</span>
                <svg-icon
                  icon-class="ph-caret-down"
                  class-name="caret"
                  :class="{ 'is-open': expandedMobileMenu === 'tech' }"
                />
              </button>
              <transition name="mobile-submenu">
                <div v-if="expandedMobileMenu === 'tech'" class="mobile-sub">
                  <button type="button" @click="goTechArticles()">全部技术文章</button>
                  <button
                    v-for="category in techCategories"
                    :key="category.id"
                    type="button"
                    @click="goTechArticles(category.code)"
                  >
                    {{ category.name }}
                  </button>
                </div>
              </transition>
            </div>

            <div class="mobile-nav-group">
              <button
                type="button"
                class="mobile-nav-row mobile-nav-button"
                :class="{ 'is-active': menuActive === 'xingce' }"
                :aria-expanded="expandedMobileMenu === 'xingce' ? 'true' : 'false'"
                @click="toggleMobileMenu('xingce')"
              >
                <svg-icon icon-class="ph-exam" />
                <span>行测</span>
                <svg-icon
                  icon-class="ph-caret-down"
                  class-name="caret"
                  :class="{ 'is-open': expandedMobileMenu === 'xingce' }"
                />
              </button>
              <transition name="mobile-submenu">
                <div v-if="expandedMobileMenu === 'xingce'" class="mobile-sub">
                  <button type="button" @click="goModuleKnowledge('xingce')">模块知识</button>
                  <button type="button" @click="goXingcePaperList">往年真题</button>
                  <button type="button" class="is-featured" @click="goXingceSpecialList">
                    专项专题
                    <span class="new-badge">NEW</span>
                  </button>
                </div>
              </transition>
            </div>

            <div class="mobile-nav-row">
              <svg-icon icon-class="ph-coffee" />
              <span>生活</span>
            </div>

            <div class="mobile-nav-group">
              <button
                type="button"
                class="mobile-nav-row mobile-nav-button"
                :class="{ 'is-active': menuActive === 'shenlun' }"
                :aria-expanded="expandedMobileMenu === 'shenlun' ? 'true' : 'false'"
                @click="toggleMobileMenu('shenlun')"
              >
                <svg-icon icon-class="ph-article" />
                <span>申论</span>
                <svg-icon
                  icon-class="ph-caret-down"
                  class-name="caret"
                  :class="{ 'is-open': expandedMobileMenu === 'shenlun' }"
                />
              </button>
              <transition name="mobile-submenu">
                <div v-if="expandedMobileMenu === 'shenlun'" class="mobile-sub">
                  <button type="button" @click="goModuleKnowledge('shenlun')">模块知识</button>
                  <button type="button" @click="handleRenminClick">人民时评</button>
                  <button type="button" @click="handleNotesClick">时评笔记</button>
                  <button type="button" @click="goShenlunPaperList">往年真题</button>
                </div>
              </transition>
            </div>

            <button type="button" class="mobile-nav-row mobile-nav-button" @click="handleWorkbenchClick">
              <svg-icon icon-class="ph-squares-four" />
              <span>工作台</span>
            </button>
          </div>

          <div class="mobile-nav-footer">
            <button type="button" class="mobile-nav-row mobile-nav-button">
              <svg-icon icon-class="ph-moon" />
              <span>切换主题</span>
            </button>

            <div v-if="loggedIn" class="mobile-account">
              <div class="mobile-account-profile">
                <el-avatar :size="32" :src="userAvatar" class="user-avatar">{{ userInitial }}</el-avatar>
                <span>{{ userName }}</span>
              </div>
              <div class="mobile-account-actions">
                <button type="button" @click="handleUserCommand('profile')">个人主页</button>
                <button type="button" @click="handleUserCommand('logout')">退出登录</button>
              </div>
            </div>
            <button v-else type="button" class="mobile-nav-row mobile-nav-button" @click="goLogin">
              <svg-icon icon-class="ph-user-circle" />
              <span>登录</span>
            </button>
          </div>
        </aside>
      </div>
    </transition>

    <!-- ==================== 页面内容区 ==================== -->
    <router-view />

    <!-- 站内搜索浮层：桌面弹层，移动端自动切换为全屏面板 -->
    <blog-search-overlay ref="searchOverlay" v-model="searchOpen" />

    <!-- 登录弹窗：全站唯一实例，任意博客页通过 store 唤起 -->
    <blog-login-dialog />

    <!-- ==================== 回到顶部 ==================== -->
    <transition name="fade">
      <div v-show="showBackTop" class="back-to-top" @click="scrollToTop">
        <i class="el-icon-caret-top"></i>
      </div>
    </transition>
  </div>
</template>

<script>
import { getUserProfile } from '@shared/api/blog_article/article'
import { getCategoryTreeByCode } from '@shared/api/blog_article/category'
import { resolveResourceUrl } from '@shared/utils/blogResource'
import BlogLoginDialog from '@/components/BlogLoginDialog.vue'
import BlogNotificationBell from '@/components/BlogNotificationBell.vue'
import BlogSearchOverlay from '@/components/BlogSearchOverlay.vue'

export default {
  name: 'BlogLayout',
  components: { BlogLoginDialog, BlogNotificationBell, BlogSearchOverlay },
  data() {
    return {
      isScrolled: false,
      showBackTop: false,
      desktopNavOpen: '',
      mobileNavOpen: false,
      searchOpen: false,
      expandedMobileMenu: '',
      previousBodyOverflow: '',
      // 导航栏用户资料：/blog/** 属路由白名单，permission.js 不会调 GetInfo，
      // 故 store 里的 nickName/avatar 恒空，需自行从博客 profile 接口拉取
      userNameText: '',
      userAvatarUrl: '',
      techCategories: []
    }
  },
  computed: {
    // 当前是否位于首页 Hero 上：导航透明 + 白色文字（可读性靠阴影）
    onHero() {
      return this.$route.name === 'BlogHome'
    },
    // 整屏页面通过路由 meta 控制顶栏显隐
    hideNavbar() {
      return (this.$route.matched || []).some(
        record => record.meta && record.meta.hideNavbar
      )
    },
    // 是否已登录（token 由 store 维护，登出/登录后同步更新）
    loggedIn() {
      return !!this.$store.state.user.token
    },
    userName() {
      return this.$store.state.user.nickName || this.userNameText || this.$store.state.user.name || '用户'
    },
    userAvatar() {
      const avatar = this.$store.state.user.avatar || this.userAvatarUrl
      return resolveResourceUrl(avatar)
    },
    userInitial() {
      return this.userName.charAt(0).toUpperCase()
    },
    // 当前激活的导航菜单由各业务路由的 meta.section 决定
    menuActive() {
      return (this.$route.meta && this.$route.meta.section) || this.$route.query.section || ''
    }
  },
  // 站内从登录页登录时布局组件不会重建（同一父路由 /blog），
  // 故需侦听登录态变化来补拉/清理导航栏用户资料
  watch: {
    loggedIn(val) {
      if (val) {
        this.loadUserInfo()
      } else {
        this.userNameText = ''
        this.userAvatarUrl = ''
      }
    },
    '$route'() {
      this.desktopNavOpen = ''
      this.closeMobileNav()
      this.searchOpen = false
    },
    mobileNavOpen(val) {
      if (val) {
        this.previousBodyOverflow = document.body.style.overflow
        document.body.style.overflow = 'hidden'
      } else {
        document.body.style.overflow = this.previousBodyOverflow || ''
      }
    }
  },
  created() {
    this.loadUserInfo()
    this.loadTechCategories()
  },
  mounted() {
    window.addEventListener('scroll', this.handleScroll)
    window.addEventListener('keydown', this.handleKeydown)
  },
  beforeUnmount() {
    window.removeEventListener('scroll', this.handleScroll)
    window.removeEventListener('keydown', this.handleKeydown)
    document.body.style.overflow = this.previousBodyOverflow || ''
  },
  methods: {
    openSearch() {
      this.desktopNavOpen = ''
      this.closeMobileNav()
      this.searchOpen = true
      this.$nextTick(() => this.$refs.searchOverlay?.focusInput())
    },

    openDesktopMenu(name) {
      this.desktopNavOpen = name
    },

    closeDesktopMenu(name) {
      if (this.desktopNavOpen === name) {
        this.desktopNavOpen = ''
      }
    },

    handleDropdownFocusOut(event, name) {
      if (!event.currentTarget.contains(event.relatedTarget)) {
        this.closeDesktopMenu(name)
      }
    },

    handleDropdownMouseLeave(event, name) {
      if (!event.currentTarget.contains(document.activeElement)) {
        this.closeDesktopMenu(name)
      }
    },

    openMobileNav() {
      this.desktopNavOpen = ''
      this.mobileNavOpen = true
    },

    closeMobileNav() {
      this.mobileNavOpen = false
      this.expandedMobileMenu = ''
    },

    toggleMobileMenu(name) {
      this.expandedMobileMenu = this.expandedMobileMenu === name ? '' : name
    },

    handleKeydown(event) {
      if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault()
        if (this.searchOpen) {
          this.$refs.searchOverlay?.focusInput()
        } else {
          this.openSearch()
        }
        return
      }
      if (this.searchOpen) return
      if (event.key === 'Escape' && this.mobileNavOpen) {
        this.closeMobileNav()
      } else if (event.key === 'Escape' && this.desktopNavOpen) {
        if (document.activeElement instanceof HTMLElement) {
          document.activeElement.blur()
        }
        this.desktopNavOpen = ''
      }
    },

    /**
     * 拉取导航栏展示所需的昵称与头像
     * 仅在已登录时调用，避免未登录触发 401 弹窗；失败静默回退 store / 默认文案
     */
    loadUserInfo() {
      if (!this.loggedIn) return
      getUserProfile().then(res => {
        const user = (res.data || res).user || {}
        if (user.nickName) {
          this.userNameText = user.nickName
          this.$store.commit('SET_NICK_NAME', user.nickName)
        }
        if (user.avatar) {
          const avatar = resolveResourceUrl(user.avatar)
          this.userAvatarUrl = avatar
          this.$store.commit('SET_AVATAR', avatar)
        }
      }).catch(() => {})
    },

    // 技术频道子分类由后台分类树驱动，新增分类后导航无需再改代码
    loadTechCategories() {
      getCategoryTreeByCode('tech').then(res => {
        const root = res.data || res
        this.techCategories = (root && root.children) || []
      }).catch(() => {
        this.techCategories = []
      })
    },

    techCategoryDesc(category) {
      const description = String(category?.description || '').trim()
      return description || `浏览${category?.name || '技术'}相关技术文章`
    },

    // 用户下拉菜单：个人主页 / 退出登录
    handleUserCommand(command) {
      this.closeMobileNav()
      if (command === 'profile') {
        this.$router.push('/blog/profile')
      } else if (command === 'logout') {
        this.logout()
      }
    },

    // 退出登录：后端删 Redis 登录态，本地清 token；停在当前页不动
    // （需登录才能用的页面由各自的 watch: loggedIn 处理回首页）
    logout() {
      this.$confirm('确定要退出登录吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.$store.dispatch('LogOut')
      }).catch(() => {})
    },

    handleScroll() {
      this.isScrolled = window.scrollY > 60
      this.showBackTop = window.scrollY > 400
    },
    scrollToTop() {
      window.scrollTo({ top: 0, behavior: 'smooth' })
    },

    // 跳转行测、申论的模块知识列表
    goModuleKnowledge(subject) {
      const name = subject === 'shenlun' ? 'ShenlunModuleList' : 'XingceModuleList'
      this.$router.push({ name })
    },

    // 技术栏目入口：不传分类时进入全部技术文章
    goTechArticles(categoryCode = '') {
      this.desktopNavOpen = ''
      this.closeMobileNav()
      const query = categoryCode ? { category: categoryCode } : {}
      if (
        this.$route.name === 'TechArticleList' &&
        String(this.$route.query.category || '') === categoryCode
      ) {
        return
      }
      this.$router.push({ name: 'TechArticleList', query }).catch(() => {})
    },

    // 跳转人民时评页面
    handleRenminClick() {
      this.$router.push({ name: 'RenminReviewList' })
    },

    // 跳转人民时评「时评笔记」
    handleNotesClick() {
      this.$router.push({ name: 'RenminReviewNotes' })
    },

    // 跳转申论「往年真题」
    goShenlunPaperList() {
      this.$router.push({ name: 'ShenlunPaperList' })
    },

    // 跳转行测「往年真题」
    goXingcePaperList() {
      this.$router.push({ name: 'XingcePaperList' })
    },

    // 跳转行测「专项专题」资料库
    goXingceSpecialList() {
      this.desktopNavOpen = ''
      this.closeMobileNav()
      this.$router.push({ name: 'XingceSpecialList' })
    },

    // 跳转工作台首页
    handleWorkbenchClick() {
      this.$router.push({ name: 'WorkbenchHome' })
    },

    // 打开登录弹窗（留在当前页；登录成功后导航栏经 watch: loggedIn 自动切换为已登录态）
    goLogin() {
      this.closeMobileNav()
      this.$store.dispatch('blogLogin/open')
    }
  }
}
</script>

<style lang="scss" scoped>
// 导航主题 token（$blog-*）由 vue.config.js additionalData 全局注入。
// 视觉基线：纸光导航 2.0（Phosphor 顶部图标 + 清透工具感下拉）。

.navbar {
  position: fixed;
  top: 0;
  right: 0;
  left: 0;
  z-index: 1000;
  height: 64px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.72);
  background: rgba(250, 251, 252, 0.78);
  box-shadow:
    0 8px 30px rgba(67, 76, 90, 0.1),
    inset 0 1px 0 rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(22px);
  -webkit-backdrop-filter: blur(22px);
  transition:
    background-color 220ms ease,
    border-color 220ms ease,
    box-shadow 220ms ease;

  button {
    margin: 0;
    padding: 0;
    border: 0;
    outline: 0;
    background: transparent;
    font: inherit;
  }

  button:focus-visible,
  [role='button']:focus-visible {
    outline: 2px solid rgba(95, 135, 185, 0.78);
    outline-offset: 2px;
  }

  &.navbar-scrolled {
    background: rgba(250, 251, 252, 0.9);
    box-shadow:
      0 10px 34px rgba(67, 76, 90, 0.14),
      inset 0 1px 0 rgba(255, 255, 255, 0.78);
  }

  .navbar-inner {
    display: grid;
    grid-template-columns: 210px minmax(0, 1fr) 228px;
    align-items: center;
    gap: 12px;
    width: 100%;
    max-width: 1380px;
    height: 100%;
    margin: 0 auto;
    padding: 0 24px;
  }

  .nav-left {
    display: flex;
    min-width: 0;
    align-items: center;
    gap: 10px;
    cursor: pointer;

    .logo-icon {
      display: grid;
      width: 30px;
      height: 30px;
      flex: none;
      place-items: center;
      border-radius: 9px;
      background: linear-gradient(
        135deg,
        rgba(246, 197, 200, 0.96),
        rgba(220, 232, 247, 0.96) 55%,
        rgba(222, 213, 242, 0.96)
      );
      color: #566373;
      box-shadow: 0 5px 14px rgba(45, 55, 70, 0.16);

      .svg-icon {
        width: 18px;
        height: 18px;
      }
    }

    .logo-text {
      overflow: hidden;
      color: #3a3a4a;
      font-family: $blog-font-wenkai;
      font-size: 20px;
      font-weight: 700;
      letter-spacing: 0.07em;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .nav-center {
    display: flex;
    min-width: 0;
    align-items: center;
    justify-content: center;
    gap: 3px;
  }

  .nav-link {
    position: relative;
    display: flex;
    min-height: 38px;
    align-items: center;
    gap: 7px;
    padding: 7px 12px;
    border-radius: 8px;
    color: $blog-nav-text-main;
    font-family: $blog-font-wenkai;
    font-size: 15px;
    font-weight: 600;
    white-space: nowrap;
    cursor: pointer;
    transition:
      color 180ms ease,
      background-color 180ms ease;

    > .svg-icon {
      width: 17px;
      height: 17px;
      flex: none;
      color: #596778;
      transition:
        color 180ms ease,
        transform 180ms ease;
    }

    .caret {
      width: 11px;
      height: 11px;
      margin-left: -3px;
      color: #7f8995;
      transition: transform 180ms ease;
    }

    &:hover,
    &.is-active {
      color: $blog-nav-text-strong;
      background: rgba(255, 255, 255, 0.54);
    }

    &:hover > .svg-icon,
    &.is-active > .svg-icon {
      color: #5f87b9;
    }

    &::after {
      content: '';
      position: absolute;
      right: 14px;
      bottom: 3px;
      left: 14px;
      height: 2px;
      border-radius: 99px;
      background: linear-gradient(90deg, #7ba7d9 0%, #f0a8a0 52%, #c8b6e8 100%);
      box-shadow: 0 2px 8px rgba(123, 167, 217, 0.25);
      opacity: 0;
      transform: scaleX(0.25);
      transition:
        opacity 180ms ease,
        transform 220ms cubic-bezier(0.2, 0.8, 0.2, 1);
    }

    &:hover::after,
    &.is-active::after {
      opacity: 1;
      transform: scaleX(1);
    }
  }

  .nav-dropdown {
    position: relative;

    &::after {
      content: '';
      position: absolute;
      top: 100%;
      right: 0;
      left: 0;
      height: 11px;
    }

    &.is-open > .nav-trigger,
    &:focus-within > .nav-trigger {
      color: $blog-nav-text-strong;
      background: rgba(255, 255, 255, 0.54);
    }

    &.is-open > .nav-trigger > .svg-icon,
    &:focus-within > .nav-trigger > .svg-icon {
      color: #5f87b9;
    }

    &.is-open > .nav-trigger .caret,
    &:focus-within > .nav-trigger .caret {
      transform: rotate(180deg);
    }

    &.is-open > .nav-trigger::after,
    &:focus-within > .nav-trigger::after {
      opacity: 1;
      transform: scaleX(1);
    }

    &.is-open .dropdown-panel,
    &:focus-within .dropdown-panel {
      visibility: visible;
      opacity: 1;
      transform: translate(-50%, 0);
    }
  }

  .dropdown-panel {
    position: absolute;
    top: calc(100% + 13px);
    left: 50%;
    z-index: 100;
    width: 248px;
    padding: 7px;
    border: 1px solid rgba(255, 255, 255, 0.82);
    border-radius: 12px;
    background: rgba(252, 252, 253, 0.94);
    box-shadow: 0 16px 40px rgba(47, 57, 71, 0.18);
    visibility: hidden;
    opacity: 0;
    transform: translate(-50%, -7px);
    transition:
      opacity 180ms ease,
      visibility 180ms ease,
      transform 220ms cubic-bezier(0.2, 0.8, 0.2, 1);
    backdrop-filter: blur(22px);
    -webkit-backdrop-filter: blur(22px);

    &.dropdown-panel-tech {
      width: 252px;
    }

    &.dropdown-panel-wide {
      width: 252px;
    }

    &.dropdown-panel-xingce {
      width: 262px;
    }

    &::before {
      content: '';
      position: absolute;
      top: 0;
      right: 18px;
      left: 18px;
      height: 2px;
      border-radius: 99px;
      background: linear-gradient(90deg, #7ba7d9 0%, #f0a8a0 52%, #c8b6e8 100%);
    }
  }

  .dropdown-item {
    display: flex;
    width: 100%;
    min-height: 54px;
    align-items: center;
    gap: 10px;
    padding: 7px 8px;
    border-radius: 9px;
    color: #515a66;
    font-family: $blog-font-wenkai;
    font-size: 13px;
    font-weight: 600;
    text-align: left;
    cursor: pointer;
    transition:
      color 160ms ease,
      background-color 160ms ease;

    .item-icon-wrap {
      display: grid;
      width: 32px;
      height: 32px;
      flex: none;
      place-items: center;
      border-radius: 9px;
      background: rgba(237, 243, 249, 0.86);
      box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.74);

      .item-icon {
        width: 17px;
        height: 17px;
        color: #6a8096;
      }
    }

    .item-copy {
      display: flex;
      min-width: 0;
      flex: 1;
      flex-direction: column;
      gap: 2px;

      strong {
        color: #465364;
        font-family: $blog-font-wenkai;
        font-size: 13px;
        font-weight: 700;
        line-height: 1.3;
      }

      small {
        color: #8b97a5;
        font-family: $blog-font-wenkai;
        font-size: 10.5px;
        font-weight: 500;
        line-height: 1.35;
      }
    }

    .row-arrow {
      width: 12px;
      height: 12px;
      flex: none;
      margin-left: auto;
      color: #a2a9b2;
      opacity: 0;
      transform: translateX(-3px);
      transition:
        color 160ms ease,
        opacity 160ms ease,
        transform 160ms ease;
    }

    &:hover,
    &:focus-visible {
      background: rgba(123, 167, 217, 0.1);

      .item-icon-wrap .item-icon {
        color: #5f87b9;
      }

      .item-copy strong {
        color: $blog-nav-text-strong;
      }

      .row-arrow {
        color: #5f87b9;
        opacity: 1;
        transform: translateX(0);
      }
    }
  }

  .dropdown-divider {
    height: 1px;
    margin: 5px 7px;
    background: linear-gradient(90deg, transparent, rgba(103, 122, 145, 0.16), transparent);
  }

  .dropdown-item-featured {
    margin: 2px 0;
    background: linear-gradient(110deg, rgba(238, 244, 251, 0.86), rgba(251, 241, 239, 0.68));
    box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.78);

    &:hover,
    &:focus-visible {
      background: linear-gradient(110deg, rgba(232, 241, 251, 0.98), rgba(250, 235, 232, 0.82));
    }

    .item-icon-wrap {
      background: rgba(255, 255, 255, 0.82);
      box-shadow: 0 4px 12px rgba(69, 88, 113, 0.09);

      .item-icon {
        color: #5f87b9;
      }
    }

    .new-badge {
      display: inline-flex;
      height: 18px;
      flex: none;
      align-items: center;
      padding: 0 6px;
      border-radius: 99px;
      background: linear-gradient(135deg, #7c9fcf, #e6a39e);
      color: #fff;
      font-family: Georgia, 'Times New Roman', serif;
      font-size: 8px;
      font-weight: 700;
      letter-spacing: 0.06em;
      box-shadow: 0 4px 10px rgba(95, 135, 185, 0.2);
    }
  }

  .nav-right {
    display: flex;
    min-width: 0;
    align-items: center;
    justify-content: flex-end;
    gap: 8px;
  }

  .utility-button {
    position: relative;
    display: grid;
    width: 34px;
    height: 34px;
    flex: none;
    place-items: center;
    border-radius: 8px;
    color: #5b6674;
    cursor: pointer;
    transition:
      color 180ms ease,
      background-color 180ms ease;

    .svg-icon {
      width: 19px;
      height: 19px;
    }

    &::before {
      content: attr(data-tooltip);
      position: absolute;
      top: calc(100% + 8px);
      left: 50%;
      z-index: 110;
      padding: 5px 8px;
      border-radius: 5px;
      background: rgba(43, 50, 60, 0.88);
      color: #fff;
      font-size: 10px;
      white-space: nowrap;
      opacity: 0;
      pointer-events: none;
      transform: translate(-50%, -3px);
      transition:
        opacity 150ms ease,
        transform 150ms ease;
    }

    &:hover,
    &.is-active {
      color: $blog-nav-text-strong;
      background: rgba(123, 167, 217, 0.1);

      &::before {
        opacity: 1;
        transform: translate(-50%, 0);
      }
    }
  }

  .account-button {
    display: flex;
    min-height: 34px;
    flex: none;
    align-items: center;
    gap: 6px;
    padding: 5px 11px;
    border: 1px solid rgba(95, 108, 124, 0.12);
    border-radius: 8px;
    background: rgba(255, 255, 255, 0.54);
    color: #555e6b;
    font-family: $blog-font-wenkai;
    font-size: 13px;
    font-weight: 600;
    cursor: pointer;
    transition:
      color 180ms ease,
      border-color 180ms ease,
      background-color 180ms ease;

    .svg-icon {
      width: 17px;
      height: 17px;
    }

    &:hover {
      border-color: rgba(95, 130, 167, 0.22);
      background: rgba(123, 167, 217, 0.1);
      color: $blog-nav-text-strong;
    }
  }

  .user-trigger {
    display: flex;
    min-width: 0;
    min-height: 38px;
    align-items: center;
    gap: 7px;
    padding: 3px 8px 3px 4px;
    border-radius: 8px;
    cursor: pointer;
    transition: background-color 180ms ease;

    &:hover,
    &.is-active {
      background: rgba(123, 167, 217, 0.1);
    }

    .user-avatar {
      flex: none;
      border: 2px solid rgba(255, 255, 255, 0.92);
      box-shadow: 0 2px 8px rgba(120, 110, 130, 0.16);
      font-size: 13px;
    }

    .user-name {
      overflow: hidden;
      max-width: 92px;
      color: $blog-nav-text-main;
      font-family: $blog-font-wenkai;
      font-size: 13px;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .user-arrow {
      width: 11px;
      height: 11px;
      flex: none;
      color: #7f8995;
    }

    &.is-active {
      .user-name {
        color: $blog-nav-text-strong;
      }

      .user-arrow {
        color: #5f87b9;
      }
    }
  }

  .mobile-menu-trigger {
    display: none;
    width: 34px;
    height: 34px;
    flex: none;
    place-items: center;
    border-radius: 8px;
    color: #596778;
    cursor: pointer;

    .svg-icon {
      width: 19px;
      height: 19px;
    }
  }

  // 首页 Hero：完全透明，白字与白色图标靠轻阴影维持可读性。
  &.navbar-on-hero {
    border-bottom-color: transparent;
    background: transparent;
    box-shadow: none;
    backdrop-filter: none;
    -webkit-backdrop-filter: none;

    .nav-left .logo-icon {
      border: 1px solid rgba(255, 255, 255, 0.46);
      background: rgba(255, 255, 255, 0.16);
      color: #fff;
      box-shadow: none;
      backdrop-filter: blur(10px);
      -webkit-backdrop-filter: blur(10px);
    }

    .nav-left .logo-text {
      color: #fff;
      font-size: 23px;
      text-shadow: 0 2px 10px rgba(18, 28, 43, 0.42);
    }

    .nav-center .nav-link {
      color: rgba(255, 255, 255, 0.96);
      font-size: 17px;
      text-shadow: 0 2px 8px rgba(18, 28, 43, 0.46);

      > .svg-icon,
      .caret {
        color: rgba(255, 255, 255, 0.92);
        filter: drop-shadow(0 2px 7px rgba(18, 28, 43, 0.38));
      }

      &::after {
        right: 12px;
        left: 12px;
        background: linear-gradient(90deg, #aed3fb 0%, #ffc1b8 52%, #ddc9ff 100%);
        box-shadow: 0 2px 10px rgba(255, 193, 184, 0.3);
      }

      &:hover,
      &.is-active {
        color: #fff;
        background: rgba(255, 255, 255, 0.14);
      }

      &:hover > .svg-icon,
      &.is-active > .svg-icon {
        color: #fff;
      }
    }

    .nav-dropdown {
      &.is-open > .nav-trigger,
      &:focus-within > .nav-trigger {
        color: #fff;
        background: rgba(255, 255, 255, 0.14);
      }

      &.is-open > .nav-trigger > .svg-icon,
      &:focus-within > .nav-trigger > .svg-icon {
        color: #fff;
      }
    }

    .nav-right .utility-button {
      color: rgba(255, 255, 255, 0.95);
      filter: drop-shadow(0 2px 7px rgba(18, 28, 43, 0.38));

      &:hover {
        background: rgba(255, 255, 255, 0.13);
        color: #fff;
      }
    }

    .nav-right :deep(.notification-trigger) {
      color: rgba(255, 255, 255, 0.95);
      filter: drop-shadow(0 2px 7px rgba(18, 28, 43, 0.38));

      &:hover {
        background: rgba(255, 255, 255, 0.13);
        color: #fff;
      }
    }

    .nav-right .account-button {
      border-color: rgba(255, 255, 255, 0.3);
      background: rgba(255, 255, 255, 0.12);
      color: #fff;
      backdrop-filter: blur(8px);
      -webkit-backdrop-filter: blur(8px);

      &:hover {
        border-color: rgba(255, 255, 255, 0.5);
        background: rgba(255, 255, 255, 0.18);
        color: #fff;
      }
    }

    .user-trigger {
      &:hover,
      &.is-active {
        background: rgba(255, 255, 255, 0.13);
      }

      .user-name {
        color: #fff;
        text-shadow: 0 2px 8px rgba(18, 28, 43, 0.42);
      }

      .user-arrow {
        color: #fff;
        filter: drop-shadow(0 2px 7px rgba(18, 28, 43, 0.38));
      }
    }

    .mobile-menu-trigger {
      color: #fff;
      filter: drop-shadow(0 2px 7px rgba(18, 28, 43, 0.38));
    }
  }
}

.mobile-nav-layer {
  position: fixed;
  top: 64px;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 999;
  background: rgba(31, 42, 56, 0.3);
  backdrop-filter: blur(4px);
  -webkit-backdrop-filter: blur(4px);
}

.mobile-nav-sheet {
  position: absolute;
  top: 8px;
  right: 12px;
  bottom: 16px;
  display: flex;
  width: min(360px, calc(100% - 24px));
  flex-direction: column;
  overflow-y: auto;
  padding: 13px 11px;
  border: 1px solid rgba(255, 255, 255, 0.86);
  border-radius: 17px;
  background: rgba(250, 251, 252, 0.96);
  box-shadow: 0 18px 42px rgba(34, 45, 60, 0.22);
  backdrop-filter: blur(22px);
  -webkit-backdrop-filter: blur(22px);
}

.mobile-sheet-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 2px 10px;
  color: #7a8490;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.08em;
}

.mobile-nav-layer button:focus-visible {
  outline: 2px solid rgba(95, 135, 185, 0.78);
  outline-offset: 2px;
}

.mobile-sheet-close {
  display: grid;
  width: 30px;
  height: 30px;
  margin: 0;
  padding: 0;
  place-items: center;
  border: 0;
  border-radius: 7px;
  outline: 0;
  background: transparent;
  color: #65717f;
  font: inherit;
  cursor: pointer;

  .svg-icon {
    width: 16px;
    height: 16px;
  }

  &:hover {
    background: rgba(123, 167, 217, 0.1);
  }
}

.mobile-nav-list {
  display: grid;
  gap: 2px;
}

.mobile-nav-row {
  position: relative;
  display: flex;
  width: 100%;
  min-height: 43px;
  align-items: center;
  gap: 10px;
  padding: 8px 9px;
  border-radius: 8px;
  color: #4f5864;
  font-family: $blog-font-wenkai;
  font-size: 14px;
  font-weight: 600;
  text-align: left;

  > .svg-icon {
    width: 17px;
    height: 17px;
    flex: none;
    color: #5f7183;
  }

  .caret {
    width: 11px;
    height: 11px;
    margin-left: auto;
    color: #929aa4;
    transition: transform 180ms ease;

    &.is-open {
      transform: rotate(180deg);
    }
  }

  &.is-active {
    background: rgba(123, 167, 217, 0.1);

    &::after {
      content: '';
      position: absolute;
      right: 9px;
      bottom: 4px;
      left: 9px;
      height: 2px;
      border-radius: 99px;
      background: linear-gradient(90deg, #7ba7d9 0%, #f0a8a0 52%, #c8b6e8 100%);
    }
  }
}

.mobile-nav-button {
  border: 0;
  background: transparent;
  cursor: pointer;
  transition:
    color 160ms ease,
    background-color 160ms ease;

  &:hover,
  &:focus-visible {
    color: $blog-nav-text-strong;
    background: rgba(123, 167, 217, 0.1);
  }
}

.mobile-sub {
  display: grid;
  gap: 2px;
  margin: 2px 4px 7px 18px;
  padding: 5px 8px 5px 12px;
  border-left: 1px solid rgba(105, 120, 136, 0.16);

  button {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding: 7px 0;
    border: 0;
    background: transparent;
    color: #6b7581;
    font-family: $blog-font-wenkai;
    font-size: 12px;
    text-align: left;
    cursor: pointer;

    &:hover,
    &:focus-visible,
    &.is-featured {
      color: #4d6f98;
    }

    &.is-featured {
      font-weight: 700;
    }

    .new-badge {
      display: inline-flex;
      height: 16px;
      align-items: center;
      padding: 0 5px;
      border-radius: 99px;
      background: linear-gradient(135deg, #7c9fcf, #e6a39e);
      color: #fff;
      font-family: Georgia, 'Times New Roman', serif;
      font-size: 7.5px;
      letter-spacing: 0.05em;
    }
  }
}

.mobile-nav-footer {
  display: grid;
  gap: 6px;
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px solid rgba(105, 113, 125, 0.1);
}

.mobile-account {
  padding: 7px 4px 2px;
}

.mobile-account-profile {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 3px 5px 10px;
  color: #4f5864;
  font-family: $blog-font-wenkai;
  font-size: 14px;
  font-weight: 600;

  .user-avatar {
    border: 2px solid rgba(255, 255, 255, 0.94);
    box-shadow: 0 2px 8px rgba(120, 110, 130, 0.16);
    font-size: 13px;
  }
}

.mobile-account-actions {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 4px;

  button {
    min-height: 32px;
    border: 1px solid rgba(105, 120, 136, 0.12);
    border-radius: 7px;
    background: rgba(255, 255, 255, 0.5);
    color: #66717e;
    font-family: $blog-font-wenkai;
    font-size: 11px;
    cursor: pointer;

    &:hover,
    &:focus-visible {
      border-color: rgba(95, 130, 167, 0.2);
      background: rgba(123, 167, 217, 0.1);
      color: $blog-nav-text-strong;
    }
  }
}

.mobile-nav-fade-enter-active,
.mobile-nav-fade-leave-active {
  transition: opacity 180ms ease;

  .mobile-nav-sheet {
    transition: transform 220ms cubic-bezier(0.2, 0.8, 0.2, 1);
  }
}

.mobile-nav-fade-enter,
.mobile-nav-fade-leave-to {
  opacity: 0;

  .mobile-nav-sheet {
    transform: translateX(12px);
  }
}

.mobile-submenu-enter-active,
.mobile-submenu-leave-active {
  overflow: hidden;
  transition:
    opacity 160ms ease,
    transform 180ms ease;
}

.mobile-submenu-enter,
.mobile-submenu-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

.back-to-top {
  position: fixed;
  right: 40px;
  bottom: 40px;
  display: flex;
  width: 44px;
  height: 44px;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: rgba($blog-nav-accent, 0.85);
  color: #fff;
  font-size: 22px;
  cursor: pointer;
  box-shadow: 0 4px 14px rgba($blog-nav-accent, 0.35);
  transition: all 0.3s;

  &:hover {
    background: $blog-nav-accent;
    transform: translateY(-2px);
  }
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s;
}

.fade-enter,
.fade-leave-to {
  opacity: 0;
}

@media (max-width: 1080px) {
  .navbar {
    .navbar-inner {
      grid-template-columns: 186px minmax(0, 1fr) 205px;
      padding: 0 18px;
    }

    .nav-link {
      gap: 5px;
      padding-right: 9px;
      padding-left: 9px;
      font-size: 14px;
    }

    &.navbar-on-hero .nav-center .nav-link {
      font-size: 15px;
    }
  }
}

@media (max-width: 900px) {
  .navbar {
    .navbar-inner {
      grid-template-columns: minmax(0, 1fr) auto;
      gap: 10px;
      padding: 0 14px;
    }

    .nav-center,
    .desktop-theme-button,
    .account-button,
    .user-dropdown {
      display: none;
    }

    .nav-left .logo-text,
    &.navbar-on-hero .nav-left .logo-text {
      font-size: 20px;
    }

    .nav-left .logo-icon {
      width: 28px;
      height: 28px;
    }

    .nav-right {
      gap: 3px;
    }

    .mobile-menu-trigger {
      display: grid;
    }

    &.navbar-on-hero .nav-right .utility-button,
    &.navbar-on-hero .nav-right :deep(.notification-trigger),
    &.navbar-on-hero .mobile-menu-trigger {
      color: #fff;
    }
  }
}

@media (max-width: 420px) {
  .navbar {
    .navbar-inner {
      padding: 0 10px;
    }

    .nav-left {
      gap: 7px;
    }

    .nav-left .logo-text,
    &.navbar-on-hero .nav-left .logo-text {
      font-size: 18px;
      letter-spacing: 0.04em;
    }

    .utility-button {
      width: 32px;
      height: 32px;
    }
  }

  .mobile-nav-sheet {
    right: 8px;
    bottom: 8px;
    left: 8px;
    width: auto;
  }

  .back-to-top {
    right: 16px;
    bottom: 20px;
    width: 38px;
    height: 38px;
    font-size: 18px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .navbar *,
  .mobile-nav-fade-enter-active,
  .mobile-nav-fade-leave-active,
  .mobile-submenu-enter-active,
  .mobile-submenu-leave-active {
    scroll-behavior: auto !important;
    transition-duration: 0.01ms !important;
    animation-duration: 0.01ms !important;
    animation-iteration-count: 1 !important;
  }
}
</style>
