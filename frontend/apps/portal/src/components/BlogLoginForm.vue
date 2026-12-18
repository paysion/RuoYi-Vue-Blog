<template>
  <el-form ref="loginForm" :model="loginForm" :rules="loginRules" class="blog-login-form" @submit.prevent>
    <el-form-item prop="username">
      <el-input v-model="loginForm.username" placeholder="账号" auto-complete="off">
        <template #prefix><i class="el-icon-user input-icon"></i></template>
      </el-input>
    </el-form-item>

    <el-form-item prop="password">
      <el-input
        v-model="loginForm.password"
        type="password"
        placeholder="密码"
        auto-complete="off"
        @keyup.enter="handleLogin"
      >
        <template #prefix><i class="el-icon-lock input-icon"></i></template>
      </el-input>
    </el-form-item>

    <el-form-item prop="code" v-if="captchaEnabled">
      <div class="captcha-row">
        <el-input
          v-model="loginForm.code"
          placeholder="验证码"
          auto-complete="off"
          @keyup.enter="handleLogin"
        >
          <template #prefix><i class="el-icon-key input-icon"></i></template>
        </el-input>
        <img :src="codeUrl" class="captcha-img" title="点击刷新" @click="getCode" />
      </div>
    </el-form-item>

    <div class="form-assist">
      <el-checkbox v-model="loginForm.rememberMe">记住密码</el-checkbox>
      <button type="button" class="forgot-link" @click="$emit('forgot')">忘记密码？</button>
    </div>

    <el-button class="submit-btn" :loading="loading" @click.prevent="handleLogin">
      <span v-if="!loading">登 录</span>
      <span v-else>登 录 中...</span>
    </el-button>
  </el-form>
</template>

<script>
import { getCodeImg } from '@shared/api/login'

/**
 * 博客前台登录表单（无路由耦合）
 * 登录成功后只 $emit('success')，由宿主决定跳转还是留在当前页：
 *   - 整页 BlogLogin.vue：跳转到 redirect
 *   - 弹窗 BlogLoginDialog.vue：留在当前页
 */
export default {
  name: 'BlogLoginForm',
  data() {
    return {
      codeUrl: '',
      // 验证码开关：由后端 /captchaImage 返回的 captchaEnabled 决定
      captchaEnabled: true,
      loading: false,
      loginForm: {
        username: '',
        password: '',
        code: '',
        uuid: '',
        rememberMe: true
      },
      loginRules: {
        username: [{ required: true, trigger: 'blur', message: '请输入账号' }],
        password: [{ required: true, trigger: 'blur', message: '请输入密码' }],
        code: [{ required: true, trigger: 'change', message: '请输入验证码' }]
      }
    }
  },
  created() {
    this.getCode()
  },
  methods: {
    /** 获取图形验证码 */
    getCode() {
      getCodeImg().then(res => {
        this.captchaEnabled = res.captchaEnabled === undefined ? true : res.captchaEnabled
        if (this.captchaEnabled) {
          this.codeUrl = 'data:image/gif;base64,' + res.img
          this.loginForm.uuid = res.uuid
        }
      })
    },

    /**
     * 供宿主在每次打开时调用
     * 验证码在 Redis 里是单次消费，必须重新拉取，否则复用旧 uuid 会一直报"验证码已失效"
     */
    reset() {
      this.loginForm.password = ''
      this.loginForm.code = ''
      this.loading = false
      this.getCode()
    },

    /** 提交登录 */
    handleLogin() {
      this.$refs.loginForm.validate(valid => {
        if (!valid) return
        this.loading = true
        this.$store.dispatch('Login', this.loginForm).then(() => {
          // /blog/** 不经过后台动态路由分支，登录后主动补齐角色、权限和用户ID
          return this.$store.dispatch('GetInfo')
        }).then(() => {
          this.loading = false
          this.$emit('success')
        }).catch(() => {
          this.loading = false
          // 验证码已被消费，刷新一张新的（保留已填账号密码，只需重输验证码）
          if (this.captchaEnabled) this.getCode()
        })
      })
    }
  }
}
</script>

<style lang="scss" scoped>
// 主题 token（$blog-*）由 vue.config.js additionalData 全局注入，无需 import
.blog-login-form {
  .input-icon {
    width: 14px;
    margin-left: 2px;
    color: $blog-text-soft;
  }

  .captcha-row {
    display: flex;
    align-items: center;
    gap: 10px;
    .captcha-img {
      width: 110px;
      height: 38px;
      flex-shrink: 0;
      cursor: pointer;
      border-radius: $blog-radius-sm;
      border: 1px solid $blog-border-soft;
    }
  }

  .form-assist {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin: -2px 0 16px;
  }

  .forgot-link {
    padding: 0;
    border: 0;
    background: transparent;
    color: $blog-text-soft;
    font-size: 13px;
    line-height: 1.5;
    cursor: pointer;
    transition: color 0.2s;

    &:hover,
    &:focus-visible {
      color: $blog-accent-blue;
    }
  }

  .submit-btn {
    width: 100%;
    height: 42px;
    margin-top: 4px;
    border: none;
    font-size: 15px;
    font-weight: 600;
    letter-spacing: 4px;
    color: #fff !important;
    font-family: $blog-font-wenkai;
    border-radius: $blog-radius-sm;
    background: linear-gradient(135deg, $blog-accent-blue 0%, $blog-accent-lavender 100%);
    transition: $blog-transition;

    span {
      color: inherit;
    }

    &:hover,
    &:focus,
    &:active {
      color: #fff !important;
      opacity: 1;
      filter: brightness(1.12) saturate(1.08);
      box-shadow: 0 10px 28px rgba($blog-accent-blue, 0.42);
      transform: translateY(-1px);
    }

    &:active {
      transform: translateY(0);
    }
  }
}
</style>
