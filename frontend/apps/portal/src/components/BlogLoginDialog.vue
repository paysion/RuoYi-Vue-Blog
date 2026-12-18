<template>
  <el-dialog
    title="登录"
    v-model="visible"
    width="400px"
    append-to-body
    :close-on-click-modal="false"
    custom-class="blog-login-dialog"
    @closed="onClosed"
  >
    <p class="dialog-sub">登录后可评论、收藏与写作</p>
    <BlogLoginForm ref="form" @success="onSuccess" @forgot="openForgotPassword" />
    <template #footer><span class="dialog-footer">
      <el-button @click="visible = false">取 消</el-button>
    </span></template>

    <BlogPasswordDialog
      v-model:visible="passwordVisible"
      mode="forgot"
      @success="onPasswordReset"
    />
  </el-dialog>
</template>

<script>
import BlogLoginForm from './BlogLoginForm.vue'
import BlogPasswordDialog from './BlogPasswordDialog.vue'

/**
 * 博客前台登录弹窗
 * 只在博客布局 blog_new/index.vue 挂载一次，任意博客页通过
 *   this.$store.dispatch('blogLogin/open', { redirect, fallbackOnClose })
 * 唤起。
 */
export default {
  name: 'BlogLoginDialog',
  components: { BlogLoginForm, BlogPasswordDialog },
  data() {
    return {
      passwordVisible: false,
      switchingToForgot: false
    }
  },
  computed: {
    visible: {
      get() {
        return this.$store.state.blogLogin.visible
      },
      set(val) {
        this.$store.dispatch(val ? 'blogLogin/open' : 'blogLogin/close')
      }
    },
    // 登录成功后的落点（'' = 停在当前页）
    redirect() {
      return this.$store.state.blogLogin.redirect
    },
    // 未登录直接关闭时的落点（'' = 不动）
    fallbackOnClose() {
      return this.$store.state.blogLogin.fallbackOnClose
    },
    loggedIn() {
      return !!this.$store.state.user.token
    }
  },
  watch: {
    visible(val) {
      // 每次打开换一张验证码：旧的已在 Redis 里被消费，复用会报"验证码已失效"
      if (val) {
        this.$nextTick(() => {
          if (this.$refs.form) this.$refs.form.reset()
        })
      }
    }
  },
  methods: {
    /** 登录成功：关窗；需要跳转的由调用方传 redirect 决定 */
    onSuccess() {
      const target = this.redirect
      this.visible = false
      if (target) this.$router.replace(target).catch(() => {})
    },

    openForgotPassword() {
      this.switchingToForgot = true
      this.visible = false
    },

    onPasswordReset() {
      this.passwordVisible = false
      this.$nextTick(() => {
        // 重置成功后重新显示登录框，保留来源页面的跳转/关闭策略
        this.$store.dispatch('blogLogin/open', {
          redirect: this.redirect,
          fallbackOnClose: this.fallbackOnClose
        })
      })
    },

    /**
     * 弹窗关闭动画结束后
     * 未登录就关掉时：需登录的整页回首页（调用方通过 fallbackOnClose 指定），其余页面原地不动。
     * 导航栏无需额外处理——登录态变化由布局里的 watch: loggedIn 自动同步。
     */
    onClosed() {
      if (this.switchingToForgot) {
        this.switchingToForgot = false
        this.passwordVisible = true
        this.$store.dispatch('blogLogin/close')
        return
      }
      if (!this.loggedIn && this.fallbackOnClose) {
        this.$router.replace(this.fallbackOnClose).catch(() => {})
      }
      this.$store.dispatch('blogLogin/close')
    }
  }
}
</script>

<style lang="scss" scoped>
.dialog-sub {
  margin: -8px 0 18px;
  font-size: 13px;
  color: $blog-text-soft;
}

// el-dialog 默认插到 body，内部结构需穿透 scoped
:deep(.blog-login-dialog) {
  border-radius: $blog-radius-lg;
  overflow: hidden;

  .el-dialog__header {
    padding: 18px 20px 10px;
    border-bottom: 1px solid $blog-border-soft;
  }

  .el-dialog__title {
    font-size: 17px;
    font-weight: 700;
    color: $blog-text-strong;
    font-family: $blog-font-wenkai;
    letter-spacing: 1px;
  }

  .el-dialog__body {
    padding: 18px 20px 6px;
  }

  .el-dialog__footer {
    padding: 0 20px 18px;
    text-align: right;
  }
}
</style>
