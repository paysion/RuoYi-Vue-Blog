<template>
  <div class="cloud-smoke-layout">
    <!-- ==================== 导航栏 ==================== -->
    <header class="navbar" :class="{ 'navbar-scrolled': isScrolled }">
      <div class="navbar-inner">
        <div class="nav-left" @click="$router.push('/cloud-smoke/home')">
          <span class="logo-icon">☁️</span>
          <span class="logo-text">云烟博客</span>
        </div>
        <nav v-if="!isArticlePage" class="nav-center">
          <div class="nav-item"><i class="el-icon-document"></i> 网站文档<i class="el-icon-arrow-down arrow-down"></i></div>
          <div class="nav-item"><i class="el-icon-edit-outline"></i> 随笔</div>
          <div class="nav-item"><i class="el-icon-footprint"></i> 足迹</div>
          <div class="nav-item"><i class="el-icon-chat-line-square"></i> 留言</div>
          <div class="nav-item"><i class="el-icon-user"></i> 友人帐</div>
          <div class="nav-item"><i class="el-icon-folder-opened"></i> 归档</div>
          <div class="nav-item"><i class="el-icon-guide"></i> 开往</div>
        </nav>
        <div v-if="!isArticlePage" class="nav-right">
          <i class="el-icon-search nav-icon"></i>
          <i class="el-icon-moon nav-icon"></i>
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
  name: 'CloudSmokeLayout',
  data() {
    return {
      isScrolled: false,
      showBackTop: false
    }
  },
  computed: {
    isArticlePage() {
      return this.$route.name === 'CloudSmokeArticle'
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
    }
  }
}
</script>

<style lang="scss" scoped>
$text-white: #FFFFFF; $text-gray: #9CA3AF; $accent-blue: #3B82F6;

.navbar {
  position: fixed; top: 0; left: 0; right: 0; z-index: 1000; height: 64px;
  background: rgba(20,25,35,0.75); backdrop-filter: blur(16px); -webkit-backdrop-filter: blur(16px);
  border-bottom: 1px solid rgba(255,255,255,0.08); transition: all 0.3s ease;

  &.navbar-scrolled { background: rgba(20,25,35,0.95); box-shadow: 0 2px 20px rgba(0,0,0,0.3); }

  .navbar-inner {
    max-width: 1200px; margin: 0 auto; height: 100%; display: flex; align-items: center;
    justify-content: space-between; padding: 0 24px;
  }

  .nav-left {
    display: flex; align-items: center; gap: 8px; cursor: pointer;
    .logo-icon { font-size: 24px; }
    .logo-text { font-size: 20px; font-weight: 700; color: $text-white; font-family: 'STKaiti','KaiTi',serif; letter-spacing: 2px; }
  }

  .nav-center { display: flex; gap: 4px;
    .nav-item { display: flex; align-items: center; gap: 5px; padding: 8px 14px; border-radius: 8px;
      color: $text-gray; font-size: 14px; cursor: pointer; transition: all 0.25s; white-space: nowrap;
      .arrow-down { font-size: 10px; margin-left: -2px; }
      i[class^='el-icon-'] { font-size: 15px; }
      &:nth-child(1) i[class^='el-icon-'] { color: #60A5FA; } &:nth-child(2) i[class^='el-icon-'] { color: #FBBF24; }
      &:nth-child(3) i[class^='el-icon-'] { color: #F87171; } &:nth-child(4) i[class^='el-icon-'] { color: #34D399; }
      &:nth-child(5) i[class^='el-icon-'] { color: #A78BFA; } &:nth-child(6) i[class^='el-icon-'] { color: #F472B6; }
      &:nth-child(7) i[class^='el-icon-'] { color: #38BDF8; }
      &:hover { color: $text-white; background: rgba(255,255,255,0.1); }
    }
  }

  .nav-right { display: flex; gap: 16px;
    .nav-icon { font-size: 20px; color: $text-gray; cursor: pointer; transition: color 0.2s;
      &:hover { color: $text-white; }
    }
  }
}

.back-to-top { position: fixed; bottom: 40px; right: 40px; width: 44px; height: 44px; border-radius: 50%;
  background: rgba($accent-blue,0.85); color: #fff; display: flex; align-items: center; justify-content: center;
  font-size: 22px; cursor: pointer; z-index: 500; box-shadow: 0 4px 14px rgba($accent-blue,0.35);
  transition: all 0.3s; &:hover { background: $accent-blue; transform: translateY(-2px); } }

.fade-enter-active,.fade-leave-active { transition: opacity 0.3s; } .fade-enter,.fade-leave-to { opacity: 0; }

@media (max-width: 1024px) { .navbar .nav-center .nav-item { padding: 6px 10px; font-size: 13px; } }
@media (max-width: 768px) {
  .navbar { .nav-center { display: none; } .navbar-inner { padding: 0 16px; } }
  .back-to-top { bottom: 20px; right: 16px; width: 38px; height: 38px; font-size: 18px; }
}
</style>
