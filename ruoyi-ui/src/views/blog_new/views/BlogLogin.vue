<template>
  <div class="blog-login">
    <!-- 背景装饰：pastel 渐变 + 光斑 -->
    <div class="bg-decor"></div>

    <div class="login-shell">
      <!-- 左：品牌区 -->
      <section class="brand">
        <div class="brand-logo" @click="goHome">
          <span class="brand-icon">☁️</span>
          <span class="brand-name">阿胜の博客</span>
        </div>
        <h2 class="brand-title">云烟过眼，墨痕长存</h2>
        <p class="brand-desc">技术 · 行测 · 申论 · 人民时评</p>
      </section>

      <!-- 右：表单卡（表单本体与登录弹窗共用 BlogLoginForm） -->
      <section class="form-card">
        <h3 class="form-title">欢迎回来</h3>
        <p class="form-sub">登录后可评论、收藏与写作</p>

        <BlogLoginForm ref="form" @success="onSuccess" @forgot="openForgotPassword" />

        <div class="form-foot">
          <span class="foot-link" @click="goHome">← 返回首页</span>
        </div>
      </section>
    </div>

    <BlogPasswordDialog
      :visible.sync="passwordVisible"
      mode="forgot"
      @success="onPasswordReset"
    />
  </div>
</template>

<script>
import BlogLoginForm from '@/views/blog_new/components/BlogLoginForm'
import BlogPasswordDialog from '@/views/blog_new/components/BlogPasswordDialog'

export default {
  name: 'BlogLogin',
  components: { BlogLoginForm, BlogPasswordDialog },
  data() {
    return {
      redirect: undefined,
      passwordVisible: false
    }
  },
  computed: {
    /** 登录后的落点：只接受站内博客路径，其余一律回博客首页 */
    target() {
      const r = this.redirect
      // 排除登录页自身，避免已登录时重定向到本页造成死循环
      if (r && r.indexOf('/blog') === 0 && r.indexOf('/blog/login') !== 0) {
        return r
      }
      return '/blog/home'
    }
  },
  watch: {
    $route: {
      handler(route) {
        this.redirect = route.query && route.query.redirect
      },
      immediate: true
    }
  },
  created() {
    // 已登录用户不必再看登录页
    if (this.$store.state.user.token) {
      this.$router.replace(this.target)
    }
  },
  methods: {
    /** 登录成功：整页入口跳转到 redirect 指定的落点 */
    onSuccess() {
      this.$router.replace(this.target).catch(() => {})
    },
    openForgotPassword() {
      this.passwordVisible = true
    },
    onPasswordReset() {
      this.passwordVisible = false
      this.$nextTick(() => {
        if (this.$refs.form) this.$refs.form.reset()
      })
    },
    /** 回博客首页 */
    goHome() {
      this.$router.push('/blog/home')
    }
  }
}
</script>

<style lang="scss" scoped>
// 主题 token（$blog-*）由 vue.config.js additionalData 全局注入，无需 import
.blog-login {
  position: relative;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background: linear-gradient(135deg, #EEF4FB 0%, #F6EFFB 48%, #FBEFEC 100%);
}

// 浅色马卡龙光斑：与个人资料卡 ProfileCard 的装饰风格一致
.bg-decor {
  position: absolute;
  inset: 0;
  pointer-events: none;
  background:
    radial-gradient(circle at 12% 18%, rgba($blog-accent-blue, 0.28), transparent 42%),
    radial-gradient(circle at 82% 22%, rgba($blog-accent-lavender, 0.26), transparent 40%),
    radial-gradient(circle at 24% 84%, rgba($blog-accent-coral, 0.22), transparent 44%),
    radial-gradient(circle at 76% 78%, rgba($blog-accent-blue, 0.18), transparent 38%);
  filter: blur(6px);
}

.login-shell {
  position: relative;
  z-index: 1;
  display: flex;
  width: 100%;
  max-width: 880px;
  margin: 0 24px;
  border-radius: $blog-radius-lg;
  overflow: hidden;
  background: $blog-glass-bg-strong;
  backdrop-filter: blur($blog-glass-blur);
  -webkit-backdrop-filter: blur($blog-glass-blur);
  border: 1px solid $blog-glass-border;
  box-shadow: $blog-shadow-soft;
}

// ==================== 左：品牌区 ====================
.brand {
  flex: 1 1 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 14px;
  padding: 48px 40px;
  background: $blog-sidebar-glass;

  .brand-logo {
    display: flex;
    align-items: center;
    gap: 8px;
    cursor: pointer;
    margin-bottom: 10px;
    .brand-icon { font-size: 26px; }
    .brand-name {
      font-size: 24px;
      font-weight: 700;
      color: $blog-text-strong;
      font-family: $blog-font-wenkai;
      letter-spacing: 2px;
    }
  }

  .brand-title {
    margin: 0;
    font-size: 22px;
    font-weight: 700;
    color: $blog-text-strong;
    font-family: $blog-font-kaiti;
    letter-spacing: 3px;
  }

  .brand-desc {
    margin: 0;
    font-size: 14px;
    color: $blog-text-soft;
    letter-spacing: 1px;
  }
}

// ==================== 右：表单卡 ====================
.form-card {
  flex: 1 1 0;
  padding: 44px 40px 30px;
  background: $blog-card-bg-solid;

  .form-title {
    margin: 0 0 6px;
    font-size: 20px;
    font-weight: 700;
    color: $blog-text-strong;
    font-family: $blog-font-wenkai;
    letter-spacing: 1px;
  }

  .form-sub {
    margin: 0 0 24px;
    font-size: 13px;
    color: $blog-text-soft;
  }

  .form-foot {
    margin-top: 18px;
    text-align: center;
    .foot-link {
      font-size: 13px;
      color: $blog-text-soft;
      cursor: pointer;
      transition: color 0.2s;
      &:hover { color: $blog-accent-blue; }
    }
  }
}

// ==================== 窄屏：单列 ====================
@media (max-width: 768px) {
  .login-shell {
    flex-direction: column;
    margin: 0 16px;
  }
  .brand {
    padding: 28px 24px;
    text-align: center;
    align-items: center;
    .brand-logo { margin-bottom: 4px; }
    .brand-title { font-size: 18px; }
    .brand-desc { display: none; }
  }
  .form-card { padding: 28px 24px 22px; }
}
</style>
