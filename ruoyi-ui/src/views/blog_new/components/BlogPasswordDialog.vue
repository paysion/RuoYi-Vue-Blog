<template>
  <el-dialog
    :title="dialogTitle"
    :visible.sync="dialogVisible"
    width="min(500px, 92vw)"
    append-to-body
    custom-class="blog-password-dialog"
    :close-on-click-modal="!submitting"
    :close-on-press-escape="!submitting"
    :show-close="!submitting"
    @closed="resetForm"
  >
    <p class="dialog-hint">{{ dialogHint }}</p>

    <el-form
      ref="passwordForm"
      :model="form"
      :rules="rules"
      label-position="top"
      @submit.native.prevent
    >
      <el-form-item v-if="mode === 'change'" label="旧密码" prop="oldPassword">
        <el-input
          v-model="form.oldPassword"
          type="password"
          show-password
          autocomplete="current-password"
          placeholder="请输入当前密码"
        >
          <i slot="prefix" class="el-icon-lock input-icon"></i>
        </el-input>
      </el-form-item>

      <template v-else>
        <el-form-item label="账号邮箱" prop="email">
          <el-input
            v-model="form.email"
            type="email"
            autocomplete="email"
            placeholder="请输入账号绑定的邮箱"
          >
            <i slot="prefix" class="el-icon-message input-icon"></i>
          </el-input>
        </el-form-item>

        <el-form-item label="邮箱验证码" prop="code">
          <div class="code-row">
            <el-input
              v-model="form.code"
              maxlength="6"
              autocomplete="one-time-code"
              placeholder="请输入6位验证码"
            >
              <i slot="prefix" class="el-icon-key input-icon"></i>
            </el-input>
            <el-button
              class="send-code-btn"
              :loading="sendingCode"
              :disabled="countdown > 0"
              @click="sendCode"
            >{{ countdown > 0 ? countdown + 's 后重发' : '发送验证码' }}</el-button>
          </div>
        </el-form-item>
      </template>

      <el-form-item label="新密码" prop="password">
        <el-input
          v-model="form.password"
          type="password"
          show-password
          maxlength="20"
          autocomplete="new-password"
          placeholder="6-20个字符"
        >
          <i slot="prefix" class="el-icon-lock input-icon"></i>
        </el-input>
      </el-form-item>

      <el-form-item label="确认新密码" prop="confirmPassword">
        <el-input
          v-model="form.confirmPassword"
          type="password"
          show-password
          maxlength="20"
          autocomplete="new-password"
          placeholder="请再次输入新密码"
          @keyup.enter.native="submit"
        >
          <i slot="prefix" class="el-icon-lock input-icon"></i>
        </el-input>
      </el-form-item>
    </el-form>

    <span slot="footer" class="dialog-footer">
      <el-button :disabled="submitting" @click="dialogVisible = false">取 消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">
        {{ mode === 'change' ? '确认修改' : '重置密码' }}
      </el-button>
    </span>
  </el-dialog>
</template>

<script>
import { sendPasswordResetCode, resetPasswordByEmail } from '@/api/login'
import { updateUserPwd } from '@/api/system/user'
import { validEmail } from '@/utils/validate'
import { Message } from 'element-ui'

export default {
  name: 'BlogPasswordDialog',
  props: {
    visible: {
      type: Boolean,
      default: false
    },
    mode: {
      type: String,
      default: 'change',
      validator: value => ['change', 'forgot'].includes(value)
    },
    initialEmail: {
      type: String,
      default: ''
    }
  },
  data() {
    const validateEmail = (rule, value, callback) => {
      const email = (value || '').trim()
      if (!email) {
        callback(new Error('请输入账号绑定的邮箱'))
      } else if (!validEmail(email)) {
        callback(new Error('请输入正确的邮箱地址'))
      } else {
        callback()
      }
    }
    const validateCode = (rule, value, callback) => {
      if (!/^\d{6}$/.test(value || '')) {
        callback(new Error('请输入6位数字验证码'))
      } else {
        callback()
      }
    }
    const validatePassword = (rule, value, callback) => {
      if (!value) {
        callback(new Error('请输入新密码'))
      } else if (value.length < 6 || value.length > 20) {
        callback(new Error('密码长度必须在6到20个字符之间'))
      } else if (/[<>"'|\\]/.test(value)) {
        callback(new Error('密码不能包含 < > " \' | \\ 等特殊字符'))
      } else if (this.mode === 'change' && value === this.form.oldPassword) {
        callback(new Error('新密码不能与旧密码相同'))
      } else {
        callback()
      }
    }
    const validateConfirmPassword = (rule, value, callback) => {
      if (!value) {
        callback(new Error('请再次输入新密码'))
      } else if (value !== this.form.password) {
        callback(new Error('两次输入的密码不一致'))
      } else {
        callback()
      }
    }

    return {
      form: {
        oldPassword: '',
        email: '',
        code: '',
        password: '',
        confirmPassword: ''
      },
      rules: {
        oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
        email: [{ validator: validateEmail, trigger: 'blur' }],
        code: [{ validator: validateCode, trigger: 'blur' }],
        password: [{ validator: validatePassword, trigger: 'blur' }],
        confirmPassword: [{ validator: validateConfirmPassword, trigger: 'blur' }]
      },
      sendingCode: false,
      submitting: false,
      countdown: 0,
      countdownTimer: null
    }
  },
  computed: {
    dialogVisible: {
      get() {
        return this.visible
      },
      set(value) {
        this.$emit('update:visible', value)
      }
    },
    dialogTitle() {
      return this.mode === 'change' ? '修改登录密码' : '通过邮箱找回密码'
    },
    dialogHint() {
      return this.mode === 'change'
        ? '修改后当前登录状态仍会保留，请使用新密码进行下一次登录。'
        : '验证码会发送到账号绑定的邮箱，10分钟内有效。'
    }
  },
  watch: {
    visible(value) {
      if (value) {
        this.form.email = this.initialEmail || ''
        this.form.oldPassword = ''
        this.form.code = ''
        this.form.password = ''
        this.form.confirmPassword = ''
        this.$nextTick(() => {
          if (this.$refs.passwordForm) this.$refs.passwordForm.clearValidate()
        })
      }
    }
  },
  beforeDestroy() {
    this.clearCountdown()
  },
  methods: {
    async sendCode() {
      const email = this.form.email.trim()
      if (!validEmail(email)) {
        Message.warning('请先填写正确的邮箱地址')
        return
      }

      this.sendingCode = true
      try {
        const res = await sendPasswordResetCode({ email })
        Message.success(res.msg || '验证码已发送，请检查邮箱')
        this.startCountdown()
      } catch {
        // 请求拦截器已经展示具体错误
      } finally {
        this.sendingCode = false
      }
    },
    submit() {
      this.$refs.passwordForm.validate(async valid => {
        if (!valid || this.submitting) return

        this.submitting = true
        try {
          if (this.mode === 'change') {
            await updateUserPwd(this.form.oldPassword, this.form.password)
            Message.success('密码修改成功')
          } else {
            await resetPasswordByEmail({
              email: this.form.email.trim(),
              code: this.form.code.trim(),
              password: this.form.password
            })
            Message.success('密码已重置，请使用新密码登录')
          }
          this.dialogVisible = false
          this.$emit('success', this.mode)
        } catch {
          // 请求拦截器已经展示具体错误
        } finally {
          this.submitting = false
        }
      })
    },
    startCountdown() {
      this.clearCountdown()
      this.countdown = 60
      this.countdownTimer = window.setInterval(() => {
        this.countdown -= 1
        if (this.countdown <= 0) this.clearCountdown()
      }, 1000)
    },
    clearCountdown() {
      if (this.countdownTimer) {
        window.clearInterval(this.countdownTimer)
        this.countdownTimer = null
      }
      this.countdown = 0
    },
    resetForm() {
      this.submitting = false
      this.sendingCode = false
      this.clearCountdown()
      this.form = {
        oldPassword: '',
        email: '',
        code: '',
        password: '',
        confirmPassword: ''
      }
      this.$nextTick(() => {
        if (this.$refs.passwordForm) this.$refs.passwordForm.clearValidate()
      })
    }
  }
}
</script>

<style lang="scss" scoped>
.dialog-hint {
  margin: -8px 0 18px;
  color: $blog-text-soft;
  font-size: 13px;
  line-height: 1.7;
}

.input-icon {
  color: $blog-text-soft;
}

.code-row {
  display: flex;
  align-items: center;
  gap: 10px;

  .el-input {
    flex: 1;
    min-width: 0;
  }

  .send-code-btn {
    width: 116px;
    flex: 0 0 116px;
    padding-left: 10px;
    padding-right: 10px;
  }
}

::v-deep .blog-password-dialog {
  border-radius: $blog-radius-lg;
  overflow: hidden;

  .el-dialog__header {
    padding: 18px 20px 10px;
    border-bottom: 1px solid $blog-border-soft;
  }

  .el-dialog__title {
    color: $blog-text-strong;
    font-family: $blog-font-wenkai;
    font-size: 17px;
    font-weight: 700;
  }

  .el-dialog__body {
    padding: 20px 24px 8px;
  }

  .el-form-item {
    margin-bottom: 18px;
  }

  .el-form-item__label {
    padding-bottom: 6px;
    color: $blog-text-strong;
    font-size: 13px;
    line-height: 1.4;
  }

  .el-dialog__footer {
    padding: 4px 24px 20px;
    text-align: right;
  }
}

@media (max-width: 560px) {
  .code-row {
    align-items: stretch;
    flex-direction: column;

    .send-code-btn {
      width: 100%;
      flex-basis: auto;
    }
  }
}
</style>
