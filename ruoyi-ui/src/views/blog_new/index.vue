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
          <!-- 未登录：打开登录弹窗 -->
          <div v-if="!loggedIn" class="login-entry" @click="goLogin">
            <i class="el-icon-user nav-icon"></i>
            <span class="login-text">登录</span>
          </div>
          <!-- 已登录：头像 + 昵称下拉 -->
          <el-dropdown v-else class="user-dropdown" trigger="click" @command="handleUserCommand">
            <div class="user-trigger" :class="{ 'nav-icon-on': menuActive === 'profile' }">
              <el-avatar :size="30" :src="userAvatar" class="user-avatar">{{ userInitial }}</el-avatar>
              <span class="user-name">{{ userName }}</span>
              <i class="el-icon-arrow-down user-arrow"></i>
            </div>
            <el-dropdown-menu slot="dropdown">
              <el-dropdown-item command="profile"><i class="el-icon-user"></i> 个人主页</el-dropdown-item>
              <el-dropdown-item command="admin"><i class="el-icon-s-tools"></i> 进入管理后台</el-dropdown-item>
              <el-dropdown-item command="logout" divided><i class="el-icon-switch-button"></i> 退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </el-dropdown>
        </div>
      </div>
    </header>

    <!-- ==================== 页面内容区 ==================== -->
    <router-view />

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
import { getUserProfile } from '@/views/blog/api/article'
import BlogLoginDialog from '@/views/blog_new/components/BlogLoginDialog'

export default {
  name: 'BlogLayout',
  components: { BlogLoginDialog },
  data() {
    return {
      isScrolled: false,
      showBackTop: false,
      // 导航栏用户资料：/blog/** 属路由白名单，permission.js 不会调 GetInfo，
      // 故 store 里的 nickName/avatar 恒空，需自行从博客 profile 接口拉取
      userNameText: '',
      userAvatarUrl: ''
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
    // 人民时评详情页 / 真题阅读页 / 公考工作台 / 登录页 / 模块学习文章详情：整条顶栏（含 logo）隐藏
    hideNavbar() {
      // 工作台按**路径前缀**判断而不是逐个子路由列 name：
      // 工作台有 10 个子路由（today / xingce/* / shenlun/* / data/*），按 name 列白名单
      // 每加一个页面都要回来改这里，漏一个就会在整屏工作台里冒出一条顶栏。
      return this.$route.path.startsWith('/blog/workbench')
        || this.$route.name === 'RenMinArticle'
        || this.$route.name === 'ShenlunZhentiDetail'
        || this.$route.name === 'XingceZhentiDetail'
        || this.$route.name === 'GongKaoDetail'
        || this.$route.name === 'BlogLogin'
    },
    // 是否已登录（token 由 store 维护，登出/登录后同步更新）
    loggedIn() {
      return !!this.$store.state.user.token
    },
    userName() {
      return this.userNameText || this.$store.state.user.nickName || this.$store.state.user.name || '用户'
    },
    userAvatar() {
      const baseUrl = process.env.VUE_APP_BASE_API || ''
      const avatar = this.userAvatarUrl || this.$store.state.user.avatar
      if (!avatar) return ''
      return avatar.startsWith('http') ? avatar : baseUrl + avatar
    },
    userInitial() {
      return this.userName.charAt(0).toUpperCase()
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
    }
  },
  created() {
    this.loadUserInfo()
  },
  mounted() {
    window.addEventListener('scroll', this.handleScroll)
  },
  beforeDestroy() {
    window.removeEventListener('scroll', this.handleScroll)
  },
  methods: {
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
          this.userAvatarUrl = user.avatar
          this.$store.commit('SET_AVATAR', user.avatar)
        }
      }).catch(() => {})
    },

    // 用户下拉菜单：个人主页 / 进入管理后台 / 退出登录
    handleUserCommand(command) {
      if (command === 'profile') {
        this.$router.push('/blog/profile')
      } else if (command === 'admin') {
        this.switchToAdmin()
      } else if (command === 'logout') {
        this.logout()
      }
    },

    // 切换到管理后台：前后台共用同一个 Admin-Token cookie，必须先清掉博客身份，
    // 否则 permission.js 会把带 token 的访问者从 /login 弹回 /blog。
    // 用整页跳转（而非 router.push）重建 SPA，顺带清掉上一身份的 roles 与已注册的动态路由。
    switchToAdmin() {
      this.$confirm('将退出当前账号并前往后台登录页，确定继续吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.$store.dispatch('LogOut').then(() => {
          location.href = '/login'
        })
      }).catch(() => {})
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

    // 打开登录弹窗（留在当前页；登录成功后导航栏经 watch: loggedIn 自动切换为已登录态）
    goLogin() {
      this.$store.dispatch('blogLogin/open')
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
    // Hero 上登录入口与用户昵称同样转为白字，避免深色不可读
    .nav-right .login-text,
    .nav-right .user-trigger .user-name,
    .nav-right .user-trigger .user-arrow { color: #fff; text-shadow: 0 2px 8px rgba(0,0,0,0.5); }
    .nav-right .user-trigger:hover { background: rgba(255,255,255,0.12); }
    .nav-right .user-trigger.nav-icon-on .user-name,
    .nav-right .user-trigger.nav-icon-on .user-arrow { color: #fff; }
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

    // 未登录：图标 + 「登录」文字
    .login-entry { display: flex; align-items: center; gap: 5px; cursor: pointer;
      .login-text { font-size: 14px; font-family: $blog-font-wenkai; color: $blog-nav-text-main; transition: color 0.2s; }
      &:hover {
        .nav-icon { color: $blog-nav-text-strong; }
        .login-text { color: $blog-nav-text-strong; }
      }
    }

    // 已登录：头像 + 昵称 + 下拉箭头
    .user-trigger { display: flex; align-items: center; gap: 8px; cursor: pointer;
      padding: 4px 10px; border-radius: 20px; transition: background 0.2s;
      &:hover { background: rgba(134, 169, 232, 0.10); }
      .user-avatar { border: 2px solid #fff; box-shadow: 0 2px 8px rgba(120,110,130,0.16); font-size: 13px; flex-shrink: 0; }
      .user-name { font-size: 14px; font-family: $blog-font-wenkai; color: $blog-nav-text-main;
        max-width: 96px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
      .user-arrow { font-size: 11px; color: $blog-nav-text-main; }
      &.nav-icon-on {
        .user-name, .user-arrow { color: $blog-nav-accent; }
      }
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
