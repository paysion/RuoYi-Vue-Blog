<template>
  <div v-loading="loading" class="app-container ai-settings-page">
    <header class="settings-header">
      <div>
        <span class="header-kicker">AI WRITING SERVICE</span>
        <h1>AI 助手设置</h1>
        <p>DeepSeek 服务参数保存后即时生效，无需重启后端。</p>
      </div>
      <div class="service-state" :class="{ online: isServiceReady }">
        <i :class="isServiceReady ? 'el-icon-circle-check' : 'el-icon-warning-outline'"></i>
        <div>
          <b>{{ isServiceReady ? '服务已就绪' : '服务未就绪' }}</b>
          <span>{{ stateDescription }}</span>
        </div>
      </div>
    </header>

    <el-form ref="form" :model="form" :rules="rules" label-position="top">
      <section class="settings-section">
        <div class="section-heading">
          <span>01</span>
          <div>
            <h2>服务接入</h2>
            <p>配置模型服务入口和访问凭证。</p>
          </div>
        </div>

        <div class="field-grid field-grid-main">
          <el-form-item label="服务状态" prop="enabled">
            <div class="switch-field">
              <el-switch
                v-model="form.enabled"
                active-value="0"
                inactive-value="1"
                active-text="启用"
                inactive-text="停用"
              />
              <span>{{ form.enabled === '0' ? '文章编辑页可调用 AI 助手' : '所有 AI 请求将立即停止' }}</span>
            </div>
          </el-form-item>

          <el-form-item label="模型名称" prop="model">
            <el-input v-model="form.model" maxlength="100" placeholder="deepseek-chat" />
          </el-form-item>
        </div>

        <el-form-item label="API 地址" prop="baseUrl">
          <el-input v-model="form.baseUrl" maxlength="500" placeholder="https://api.deepseek.com" />
        </el-form-item>

        <el-form-item label="DeepSeek API Key" prop="apiKey">
          <div class="key-field">
            <el-input
              v-model="form.apiKey"
              type="password"
              show-password
              maxlength="500"
              :disabled="form.clearApiKey"
              :placeholder="apiKeyPlaceholder"
              autocomplete="new-password"
            />
            <el-checkbox
              v-if="apiKeyConfigured"
              v-model="form.clearApiKey"
              class="clear-key"
              @change="handleClearKeyChange"
            >
              清除已保存密钥
            </el-checkbox>
          </div>
          <div class="field-hint">
            <span v-if="apiKeyConfigured">当前密钥：{{ apiKeyMasked }}</span>
            <span v-else>尚未保存 API Key</span>
            <span>输入新密钥会覆盖旧值，留空则保持不变。</span>
          </div>
        </el-form-item>
      </section>

      <section class="settings-section">
        <div class="section-heading">
          <span>02</span>
          <div>
            <h2>高级参数</h2>
            <p>日常使用无需调整。只有排查超时或需要更长推理输出时再展开。</p>
          </div>
        </div>

        <div class="advanced-settings">
          <el-collapse v-model="advancedPanels">
            <el-collapse-item name="model">
              <template slot="title">
                <div class="advanced-title">
                  <i class="el-icon-setting"></i>
                  <span>模型请求与输出</span>
                  <small>推理模型会先消耗推理 token，再生成最终回答</small>
                </div>
              </template>

              <div class="field-grid">
                <el-form-item label="连接超时（毫秒）" prop="connectTimeout">
                  <el-input-number v-model="form.connectTimeout" :min="1000" :max="30000" :step="1000" controls-position="right" />
                </el-form-item>
                <el-form-item label="请求超时（毫秒）" prop="readTimeout">
                  <el-input-number v-model="form.readTimeout" :min="5000" :max="60000" :step="5000" controls-position="right" />
                </el-form-item>
                <el-form-item label="最大文章上下文（字符）" prop="maxContextChars">
                  <el-input-number v-model="form.maxContextChars" :min="1000" :max="100000" :step="1000" controls-position="right" />
                </el-form-item>
                <el-form-item label="最大历史消息数" prop="maxHistoryMessages">
                  <el-input-number v-model="form.maxHistoryMessages" :min="0" :max="20" controls-position="right" />
                </el-form-item>
                <el-form-item label="摘要最大 token" prop="summaryMaxTokens">
                  <el-input-number v-model="form.summaryMaxTokens" :min="100" :max="2000" :step="100" controls-position="right" />
                </el-form-item>
                <el-form-item label="问答最大 token" prop="chatMaxTokens">
                  <el-input-number v-model="form.chatMaxTokens" :min="100" :max="8000" :step="100" controls-position="right" />
                </el-form-item>
              </div>
              <p class="advanced-hint">
                `deepseek-flash` 等推理模型会产生 `reasoning_content`，问答输出建议保持在 3000 以上。
              </p>
            </el-collapse-item>
          </el-collapse>
        </div>
      </section>

      <footer class="settings-footer">
        <div class="last-updated">
          <span>最近更新</span>
          <b>{{ form.updateTime || '尚未保存' }}</b>
          <span v-if="form.updateBy">由 {{ form.updateBy }} 操作</span>
        </div>
        <div class="footer-actions">
          <el-button icon="el-icon-refresh" :disabled="saving" @click="loadConfig">重置</el-button>
          <el-button
            type="primary"
            icon="el-icon-check"
            :loading="saving"
            v-hasPermi="['blog_ai:config:edit']"
            @click="submitForm"
          >
            保存配置
          </el-button>
        </div>
      </footer>
    </el-form>
  </div>
</template>

<script>
import { getAiConfig, updateAiConfig } from '@/api/blog_ai/config'

export default {
  name: 'BlogAiConfig',
  data() {
    const validateBaseUrl = (rule, value, callback) => {
      if (!value) {
        callback(new Error('请输入 API 地址'))
        return
      }
      if (!/^https?:\/\//i.test(value)) {
        callback(new Error('API 地址必须以 http:// 或 https:// 开头'))
        return
      }
      callback()
    }

    return {
      loading: false,
      saving: false,
      advancedPanels: [],
      apiKeyConfigured: false,
      apiKeyMasked: '',
      form: this.emptyForm(),
      rules: {
        enabled: [{ required: true, message: '请选择服务状态', trigger: 'change' }],
        baseUrl: [{ validator: validateBaseUrl, trigger: 'blur' }],
        model: [{ required: true, message: '请输入模型名称', trigger: 'blur' }],
        connectTimeout: [{ required: true, message: '请输入连接超时', trigger: 'change' }],
        readTimeout: [{ required: true, message: '请输入请求超时', trigger: 'change' }],
        maxContextChars: [{ required: true, message: '请输入最大上下文长度', trigger: 'change' }],
        maxHistoryMessages: [{ required: true, message: '请输入最大历史消息数', trigger: 'change' }],
        summaryMaxTokens: [{ required: true, message: '请输入摘要最大 token', trigger: 'change' }],
        chatMaxTokens: [{ required: true, message: '请输入问答最大 token', trigger: 'change' }]
      }
    }
  },
  computed: {
    isServiceReady() {
      return this.form.enabled === '0' && this.apiKeyConfigured
    },
    stateDescription() {
      if (this.form.enabled !== '0') return '服务已停用'
      return this.apiKeyConfigured ? 'API Key 已配置' : '等待配置 API Key'
    },
    apiKeyPlaceholder() {
      return this.apiKeyConfigured ? '留空保持当前密钥' : '输入 DeepSeek API Key'
    }
  },
  created() {
    this.loadConfig()
  },
  methods: {
    emptyForm() {
      return {
        enabled: '0',
        apiKey: '',
        clearApiKey: false,
        baseUrl: 'https://api.deepseek.com',
        model: 'deepseek-chat',
        connectTimeout: 10000,
        readTimeout: 60000,
        maxContextChars: 30000,
        maxHistoryMessages: 6,
        summaryMaxTokens: 1000,
        chatMaxTokens: 4096,
        summaryRequestsPerMinute: 60,
        chatRequestsPerMinute: 60,
        updateBy: '',
        updateTime: ''
      }
    },
    loadConfig() {
      this.loading = true
      getAiConfig().then(response => {
        const data = response.data || {}
        this.apiKeyConfigured = !!data.apiKeyConfigured
        this.apiKeyMasked = data.apiKeyMasked || ''
        this.form = {
          ...this.emptyForm(),
          ...data,
          apiKey: '',
          clearApiKey: false
        }
        this.$nextTick(() => this.resetForm('form'))
      }).finally(() => {
        this.loading = false
      })
    },
    handleClearKeyChange(value) {
      if (!value) return
      this.$modal.confirm('清除后 AI 助手将立即停止调用，确认继续吗？').catch(() => {
        this.form.clearApiKey = false
      })
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        if (this.form.enabled === '0' && !this.apiKeyConfigured && !this.form.apiKey.trim()) {
          this.$modal.msgWarning('服务已启用，但尚未配置 API Key')
        }

        this.saving = true
        const payload = {
          enabled: this.form.enabled,
          apiKey: this.form.apiKey,
          clearApiKey: this.form.clearApiKey,
          baseUrl: this.form.baseUrl,
          model: this.form.model,
          connectTimeout: this.form.connectTimeout,
          readTimeout: this.form.readTimeout,
          maxContextChars: this.form.maxContextChars,
          maxHistoryMessages: this.form.maxHistoryMessages,
          summaryMaxTokens: this.form.summaryMaxTokens,
          chatMaxTokens: this.form.chatMaxTokens,
          summaryRequestsPerMinute: this.form.summaryRequestsPerMinute,
          chatRequestsPerMinute: this.form.chatRequestsPerMinute
        }
        updateAiConfig(payload).then(response => {
          const data = response.data || {}
          this.apiKeyConfigured = !!data.apiKeyConfigured
          this.apiKeyMasked = data.apiKeyMasked || ''
          this.form = {
            ...this.emptyForm(),
            ...data,
            apiKey: '',
            clearApiKey: false
          }
          this.$modal.msgSuccess('AI 助手配置已保存并生效')
        }).finally(() => {
          this.saving = false
        })
      })
    }
  }
}
</script>

<style lang="scss" scoped>
.ai-settings-page {
  max-width: 1120px;
  margin: 0 auto;
  padding: 24px;
  color: #24312d;
}

.settings-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 28px;
  padding: 4px 2px 24px;
  border-bottom: 1px solid #dfe7e2;

  h1 {
    margin: 4px 0 7px;
    font-size: 26px;
    font-weight: 700;
    line-height: 1.35;
  }

  p {
    margin: 0;
    color: #73817b;
    font-size: 13px;
  }
}

.header-kicker {
  color: #b4633d;
  font-family: Consolas, Monaco, monospace;
  font-size: 10px;
  letter-spacing: 1.6px;
}

.service-state {
  display: flex;
  align-items: center;
  gap: 11px;
  min-width: 190px;
  padding: 12px 14px;
  border: 1px solid #ead9ce;
  border-radius: 8px;
  background: #fbf5f0;

  > i {
    color: #b4633d;
    font-size: 24px;
  }

  div {
    display: flex;
    flex-direction: column;
    gap: 2px;
  }

  b {
    font-size: 13px;
  }

  span {
    color: #7f746e;
    font-size: 11px;
  }

  &.online {
    border-color: #cfe1d7;
    background: #f0f7f3;

    > i {
      color: #4a7c74;
    }

    span {
      color: #637a72;
    }
  }
}

.settings-section {
  display: grid;
  grid-template-columns: 190px minmax(0, 1fr);
  gap: 28px;
  padding: 28px 2px;
  border-bottom: 1px solid #e4ebe7;
}

.section-heading {
  display: flex;
  gap: 12px;
  align-items: flex-start;

  > span {
    padding-top: 3px;
    color: #b4633d;
    font-family: Consolas, Monaco, monospace;
    font-size: 10px;
  }

  h2 {
    margin: 0 0 6px;
    font-size: 16px;
    line-height: 1.4;
  }

  p {
    margin: 0;
    color: #7a8781;
    font-size: 12px;
    line-height: 1.7;
  }
}

.settings-section > .field-grid,
.settings-section > .el-form-item,
.advanced-settings {
  grid-column: 2;
}

.advanced-settings {
  min-width: 0;

  ::v-deep .el-collapse {
    border-top-color: #dfe7e2;
    border-bottom-color: #dfe7e2;
  }

  ::v-deep .el-collapse-item__header {
    height: 52px;
    border-bottom-color: #e8eeea;
    background: transparent;
    color: #2b3934;
  }

  ::v-deep .el-collapse-item__wrap {
    border-bottom-color: #e8eeea;
    background: transparent;
  }

  ::v-deep .el-collapse-item__content {
    padding: 16px 0 18px;
  }
}

.advanced-title {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 8px;
  padding-right: 14px;

  i {
    color: #b4633d;
  }

  span {
    font-size: 13px;
    font-weight: 600;
  }

  small {
    overflow: hidden;
    color: #87928d;
    font-size: 11px;
    font-weight: 400;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.advanced-hint {
  margin: 4px 0 0;
  color: #87928d;
  font-size: 11px;
  line-height: 1.7;
}

.field-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 2px 20px;
}

.field-grid-main {
  margin-bottom: 2px;
}

.field-grid ::v-deep .el-input-number {
  width: 100%;
}

.switch-field {
  display: flex;
  align-items: center;
  gap: 16px;
  min-height: 40px;
  padding: 0 12px;
  border: 1px solid #dfe7e2;
  border-radius: 6px;
  background: #f8faf9;

  > span {
    color: #7a8781;
    font-size: 12px;
  }
}

.key-field {
  display: flex;
  align-items: center;
  gap: 16px;
}

.key-field > .el-input {
  flex: 1;
}

.clear-key {
  flex-shrink: 0;
}

.field-hint {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  margin-top: 7px;
  color: #87928d;
  font-size: 11px;
  line-height: 1.6;
}

.settings-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 22px 2px 4px;
}

.last-updated {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  color: #87928d;
  font-size: 11px;

  b {
    color: #475650;
    font-weight: 600;
  }
}

.footer-actions {
  display: flex;
  gap: 9px;
}

@media (max-width: 900px) {
  .settings-header,
  .settings-footer {
    flex-direction: column;
    align-items: stretch;
  }

  .service-state {
    width: 100%;
  }

  .settings-section {
    grid-template-columns: 1fr;
    gap: 18px;
  }

  .settings-section > .field-grid,
  .settings-section > .el-form-item,
  .advanced-settings {
    grid-column: 1;
  }

  .footer-actions {
    justify-content: flex-end;
  }
}

@media (max-width: 640px) {
  .ai-settings-page {
    padding: 16px;
  }

  .field-grid {
    grid-template-columns: 1fr;
  }

  .key-field,
  .field-hint {
    flex-direction: column;
    align-items: flex-start;
  }

  .key-field > .el-input {
    width: 100%;
  }
}
</style>
