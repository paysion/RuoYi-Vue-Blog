<template>
  <div class="blog-layout">
    <!-- ==================== 导航栏 ==================== -->
    <header v-if="!hideNavbar" class="navbar" :class="{ 'navbar-scrolled': isScrolled && !onHero, 'navbar-on-hero': onHero }">
      <div class="navbar-inner">
        <div class="nav-left" @click="$router.push('/blog/home')">
          <span class="logo-icon">☁️</span>
          <span class="logo-text">阿胜の博客</span>
        </div>
        <nav v-if="!isArticlePage" class="nav-center">
          <div class="nav-item"><i class="el-icon-edit-outline"></i> 技术 </div>
          <div class="nav-dropdown">
            <div class="nav-item nav-trigger" :class="{ on: menuActive === 'xingce' }">
              <i class="el-icon-footprint"></i> 行测 <i class="el-icon-arrow-down arrow-down"></i>
            </div>
            <div class="dropdown-panel">
              <div class="dropdown-item" @click="handleGongkaoClick('xingce')">
                <i class="el-icon-document"></i> 行测
              </div>
              <div class="dropdown-item" @click="handleXingceZhentiClick">
                <i class="el-icon-collection"></i> 往年真题
              </div>
            </div>
          </div>
          <div class="nav-item"><i class="el-icon-chat-line-square"></i> 生活 </div>
          <!--<div class="nav-item"><i class="el-icon-folder-opened"></i> 归档</div>-->
          <!-- 「申论」下拉：收纳人民时评与时评笔记 -->
          <div class="nav-dropdown">
            <div class="nav-item nav-trigger" :class="{ on: menuActive === 'shenlun' }">
              <i class="el-icon-edit-outline"></i> 申论 <i class="el-icon-arrow-down arrow-down"></i>
            </div>
            <div class="dropdown-panel">
              <div class="dropdown-item" @click="handleGongkaoClick('shenlun')">
                <i class="el-icon-edit-outline"></i> 申论
              </div>
              <div class="dropdown-item" @click="handleRenminClick">
                <i class="el-icon-document"></i> 人民时评
              </div>
              <div class="dropdown-item" @click="handleNotesClick">
                <i class="el-icon-notebook-2"></i> 时评笔记
              </div>
              <div class="dropdown-item" @click="handleZhentiClick">
                <i class="el-icon-collection"></i> 往年真题
              </div>
            </div>
          </div>
          <div class="nav-item" :class="{ on: menuActive === 'workbench' }" @click="handleWorkbenchClick">
            <i class="el-icon-s-grid"></i> 工作台
          </div>
          <!--<div class="nav-item"><i class="el-icon-guide"></i> 开往</div>-->
        </nav>
        <div v-if="!isArticlePage" class="nav-right">
          <i class="el-icon-search nav-icon"></i>
          <i class="el-icon-moon nav-icon"></i>
          <i
            title="个人主页"
            class="el-icon-user nav-icon"
            :class="{ 'nav-icon-on': menuActive === 'profile' }"
            @click="goProfile"></i>
        </div>
      </div>
    </header>

    <!-- ==================== 页面内容区 ==================== -->
    <router-view />

    <!-- ==================== 回到顶部 ==================== -->
    <transition name="fade">
      <div v-show="showBackTop" class="back-to-top" @click="scrollToTop">
        <i class="el-icon-caret-top"></i>
      </div>
    </transition>
  </div>
</template>

<script>
export default {
  name: 'BlogLayout',
  data() {
    return {
      isScrolled: false,
      showBackTop: false
    }
  },
  computed: {
    isArticlePage() {
      return this.$route.name === 'BlogArticle'
    },
    // 当前是否位于首页 Hero 上：导航透明 + 白色文字（可读性靠阴影）
    onHero() {
      return this.$route.name === 'BlogHome'
    },
    // 人民时评详情页 / 真题阅读页 / 公考工作台：整条顶栏（含 logo）隐藏，沉浸式阅读
    hideNavbar() {
      return this.$route.name === 'RenMinArticle'
        || this.$route.name === 'ShenlunZhentiDetail'
        || this.$route.name === 'XingceZhentiDetail'
        || this.$route.name === 'BlogWorkbench'
    },
    // 当前激活的导航菜单：公考 / 申论；技术·生活·归档暂无路由，为 ''
    menuActive() {
      const p = this.$route.path
      // 申论「模块学习」页（原挂在公考下，已迁至申论下拉）归入「申论」高亮
      if (p.startsWith('/blog/gongkao/shenlun')) return 'shenlun'
      if (p.startsWith('/blog/gongkao')) return 'xingce'
      // 行测「往年真题」阅卷归入「行测」高亮
      if (p.startsWith('/blog/xingce')) return 'xingce'
      // 工作台（首页 + 公考工作台）归入顶层「工作台」高亮
      if (p.startsWith('/blog/workbench')) return 'workbench'
      if (p.startsWith('/blog/renmin')) return 'shenlun'
      // 申论往年真题归入「申论」高亮
      if (p.startsWith('/blog/shenlun')) return 'shenlun'
      if (p.startsWith('/blog/profile')) return 'profile'
      return ''
    }
  },
  mounted() {
    window.addEventListener('scroll', this.handleScroll)
  },
  beforeDestroy() {
    window.removeEventListener('scroll', this.handleScroll)
  },
  methods: {
    handleScroll() {
      this.isScrolled = window.scrollY > 60
      this.showBackTop = window.scrollY > 400
    },
    scrollToTop() {
      window.scrollTo({ top: 0, behavior: 'smooth' })
    },

    // 跳转行测、申论页面
    handleGongkaoClick(type) {
      this.$router.push(`/blog/gongkao/${type}`)
    },

    // 跳转人民时评页面
    handleRenminClick() {
      this.$router.push('/blog/renmin')
    },

    // 跳转人民时评「时评笔记」
    handleNotesClick() {
      this.$router.push('/blog/renmin/notes')
    },

    // 跳转申论「往年真题」
    handleZhentiClick() {
      this.$router.push('/blog/shenlun/zhenti')
    },

    // 跳转行测「往年真题」
    handleXingceZhentiClick() {
      this.$router.push('/blog/xingce/zhenti')
    },

    // 跳转工作台首页
    handleWorkbenchClick() {
      this.$router.push('/blog/workbench')
    },

    // 跳转个人主页（未登录则引导登录）
    goProfile() {
      if (this.$store.state.user.token) {
        this.$router.push('/blog/profile')
      } else {
        this.$router.push('/login?redirect=' + encodeURIComponent('/blog/profile'))
      }
    }
  }
}
</script>

<style lang="scss" scoped>
// 导航主题 token（$blog-*）由 vue.config.js additionalData 全局注入；
// 值与原 $text-*/$glass-*/$blog-nav-accent 完全一致，视觉零变化

.navbar {
  position: fixed; top: 0; left: 0; right: 0; z-index: 1000; height: 64px;
  background: $blog-glass-bg; backdrop-filter: blur(22px); -webkit-backdrop-filter: blur(22px);
  border-bottom: 1px solid $blog-glass-border;
  box-shadow: 0 8px 30px rgba(120,110,130,0.08), inset 0 1px 0 rgba(255,255,255,0.7);
  transition: all 0.3s ease;

  &.navbar-scrolled { background: $blog-glass-bg-scrolled; box-shadow: 0 8px 30px rgba(120,110,130,0.14); }

  // 首页 Hero 上：完全透明 + 白色大字（可读性靠强文字阴影），借鉴 chortle.asia
  // 注意：选择器深度需达到与基础规则同级（否则基础深色字会压过白色）
  &.navbar.navbar-on-hero {
    background: transparent; backdrop-filter: none; -webkit-backdrop-filter: none;
    border-bottom-color: transparent; box-shadow: none;
    .nav-center .nav-item { font-size: 18px; font-weight: 600; color: #fff; text-shadow: 0 2px 10px rgba(0,0,0,0.5); }
    .nav-center .nav-item:hover { color: #fff; background: rgba(255,255,255,0.12); }
    .nav-center .nav-item::after { background: linear-gradient(90deg,#fff,#ffffffcc,#fff); }
    .nav-right .nav-icon { color: #fff; text-shadow: 0 2px 8px rgba(0,0,0,0.5); }
    .nav-right .nav-icon:hover { color: #fff; }
    .nav-right .nav-icon.nav-icon-on { color: #fff; }
  }
  &.navbar-on-hero .navbar-inner .nav-left .logo-text { font-size: 26px; font-weight: 700; color: #fff; text-shadow: 0 2px 10px rgba(0,0,0,0.5); }

  .navbar-inner {
    max-width: 1200px; margin: 0 auto; height: 100%; display: flex; align-items: center;
    justify-content: space-between; padding: 0 24px;
  }

  .nav-left {
    display: flex; align-items: center; gap: 8px; cursor: pointer;
    .logo-icon { font-size: 24px; }
    .logo-text { font-size: 20px; font-weight: 700; color: #3A3A4A; font-family: 'LXGW WenKai','STKaiti','KaiTi',serif; letter-spacing: 2px; }
  }

  .nav-center { display: flex; gap: 4px; align-items: center;
    .nav-item { position: relative; display: flex; align-items: center; gap: 5px; padding: 8px 14px; border-radius: 8px;
      color: $blog-nav-text-main; font-size: 15px; font-weight: 500; font-family: 'LXGW WenKai','STKaiti','KaiTi',serif; cursor: pointer; transition: all 0.25s; white-space: nowrap;
      .arrow-down { font-size: 10px; margin-left: -2px; }
      i[class^='el-icon-'] { font-size: 15px; }
      .chip { font-size: 10px; color: $blog-accent-blue; border: 1px solid $blog-accent-blue; border-radius: 8px; padding: 0 5px; margin-left: 3px; line-height: 1.4; }
      &:hover { color: $blog-nav-text-strong; background: rgba(134,169,232,0.10); }
    }

    .nav-item::after {
      content: ''; position: absolute; left: 14px; right: 14px; bottom: 4px;
      height: 2px; border-radius: 3px;
      background: linear-gradient(90deg, #86A9E8, #E8A89C, #B7A0E2, #86A9E8);
      background-size: 220% 220%;
      transform: scaleX(0); transform-origin: left;
      transition: transform 0.3s ease;
    }
    .nav-item:hover::after,
    .nav-item.on::after { transform: scaleX(1); }
    .nav-item.on::after { animation: navUnderlineFlow 3.2s linear infinite; }
    @keyframes navUnderlineFlow {
      0% { background-position: 0% 50%; }
      100% { background-position: 100% 50%; }
    }

    .nav-dropdown { position: relative;
      &:hover .dropdown-panel { opacity: 1; visibility: visible; transform: translateY(0); }
      &:hover .nav-trigger { color: $blog-nav-text-strong; background: rgba(134,169,232,0.10); }
    }

    .dropdown-panel { position: absolute; top: 100%; left: 0; margin-top: 6px;
      min-width: 130px; background: rgba(252,252,253,0.88);
      backdrop-filter: blur(22px); -webkit-backdrop-filter: blur(22px);
      border: 1px solid rgba(255,255,255,0.7); border-radius: 10px; padding: 6px;
      opacity: 0; visibility: hidden; transform: translateY(-6px);
      transition: all 0.2s cubic-bezier(0.4,0,0.2,1); z-index: 100;
      box-shadow: 0 12px 30px rgba(120,110,130,0.18); }

    .dropdown-item { display: flex; align-items: center; gap: 8px;
      padding: 9px 14px; border-radius: 6px; color: $blog-nav-text-main; font-size: 14px;
      cursor: pointer; transition: all 0.2s;
      i { font-size: 14px; color: #FBBF24; }
      &:hover { color: $blog-nav-text-strong; background: rgba(134,169,232,0.16); }
    }
  }

  .nav-right { display: flex; gap: 16px; align-items: center;
    .nav-icon { font-size: 20px; color: $blog-nav-text-main; cursor: pointer; transition: color 0.2s;
      &:hover { color: $blog-nav-text-strong; }
      &.nav-icon-on { color: $blog-nav-accent; }
    }
  }
}

.back-to-top { position: fixed; bottom: 40px; right: 40px; width: 44px; height: 44px; border-radius: 50%;
  background: rgba($blog-nav-accent,0.85); color: #fff; display: flex; align-items: center; justify-content: center;
  font-size: 22px; cursor: pointer; z-index: 500; box-shadow: 0 4px 14px rgba($blog-nav-accent,0.35);
  transition: all 0.3s; &:hover { background: $blog-nav-accent; transform: translateY(-2px); } }

.fade-enter-active,.fade-leave-active { transition: opacity 0.3s; } .fade-enter,.fade-leave-to { opacity: 0; }

@media (max-width: 1024px) { .navbar .nav-center .nav-item { padding: 6px 10px; font-size: 13px; } }
@media (max-width: 768px) {
  .navbar { .nav-center { display: none; } .navbar-inner { padding: 0 16px; } }
  .back-to-top { bottom: 20px; right: 16px; width: 38px; height: 38px; font-size: 18px; }
}
</style>
