<template>
  <div class="ai-panel">
    <header class="assistant-header">
      <div>
        <span>AI WRITING ASSISTANT</span>
        <h2>AI 助手</h2>
      </div>
      <button type="button" title="收起 AI 助手" @click="$emit('close')">
        <i class="el-icon-close"></i>
      </button>
    </header>

    <div class="assistant-tabs" role="tablist">
      <button
        type="button"
        :class="{ active: activeTab === 'summary' }"
        role="tab"
        @click="setTab('summary')"
      >
        <i class="el-icon-document-copy"></i>
        摘要
      </button>
      <button
        type="button"
        :class="{ active: activeTab === 'chat' }"
        role="tab"
        @click="setTab('chat')"
      >
        <i class="el-icon-chat-line-round"></i>
        问答
      </button>
    </div>

    <section v-show="activeTab === 'summary'" class="assistant-view summary-view">
      <div class="view-meta">
        <span>正文 {{ contentLength }} 字</span>
        <span v-if="summaryCandidate">{{ summaryCandidate.length }}/500</span>
      </div>

      <div v-if="summaryLoading" class="generation-state">
        <i class="el-icon-loading"></i>
        <span>正在生成摘要...</span>
      </div>

      <div v-else-if="summaryCandidate" class="summary-output">
        <p>{{ summaryCandidate }}</p>
      </div>

      <div v-else class="empty-state">
        <i class="el-icon-document"></i>
        <span>暂无摘要候选</span>
      </div>

      <div class="summary-actions">
        <button
          type="button"
          class="action-button primary"
          :disabled="summaryLoading || contentLength < 10"
          @click="generateSummary"
        >
          <i :class="summaryLoading ? 'el-icon-loading' : summaryCandidate ? 'el-icon-refresh' : 'el-icon-magic-stick'"></i>
          {{ summaryCandidate ? '重新生成' : '生成摘要' }}
        </button>
        <button
          v-if="summaryCandidate"
          type="button"
          class="action-button"
          @click="copyText(summaryCandidate)"
        >
          <i class="el-icon-copy-document"></i>
          复制
        </button>
        <button
          v-if="summaryCandidate"
          type="button"
          class="action-button accent"
          @click="applySummary"
        >
          <i class="el-icon-check"></i>
          使用此摘要
        </button>
      </div>
    </section>

    <section v-show="activeTab === 'chat'" class="assistant-view chat-view">
      <div class="context-bar">
        <el-checkbox v-model="includeContext">带入当前正文</el-checkbox>
        <span>{{ includeContext ? contentLength + ' 字' : '未带入' }}</span>
      </div>

      <div ref="messageList" class="message-list">
        <div v-if="chatMessages.length === 0 && !chatLoading" class="empty-state chat-empty">
          <i class="el-icon-chat-dot-square"></i>
          <span>暂无对话</span>
        </div>

        <div
          v-for="message in chatMessages"
          :key="message.id"
          class="message-item"
          :class="message.role"
        >
          <div class="message-head">
            <span>{{ message.role === 'assistant' ? 'AI' : authorName }}</span>
            <button
              v-if="message.role === 'assistant'"
              type="button"
              title="复制回答"
              @click="copyText(message.content)"
            >
              <i class="el-icon-copy-document"></i>
            </button>
          </div>
          <div
            v-if="message.role === 'assistant'"
            class="message-content markdown-body"
            v-html="renderMarkdown(message.content)"
          ></div>
          <template v-else>
            <img
              v-if="message.imageUrl"
              :src="message.imageUrl"
              :alt="message.imageName || '上传的图片'"
              class="message-image"
            >
            <div v-if="message.content" class="message-content user-content">{{ message.content }}</div>
          </template>
        </div>

        <div v-if="chatLoading" class="message-item assistant loading-message">
          <div class="message-head"><span>AI</span></div>
          <div class="typing-indicator">
            <i></i><i></i><i></i>
          </div>
        </div>
      </div>

      <div v-if="chatMessages.length === 0 && !chatLoading" class="quick-prompts">
        <button
          v-for="prompt in quickPrompts"
          :key="prompt"
          type="button"
          @click="question = prompt"
        >
          {{ prompt }}
        </button>
      </div>

      <div class="composer">
        <div v-if="attachedImage" class="composer-attachment">
          <img :src="attachedImage.previewUrl" :alt="attachedImage.name">
          <div class="attachment-copy">
            <span>{{ attachedImage.name }}</span>
            <small>{{ formatFileSize(attachedImage.size) }}</small>
          </div>
          <button type="button" title="移除图片" @click="removeAttachedImage">
            <i class="el-icon-close"></i>
          </button>
        </div>
        <el-input
          v-model="question"
          type="textarea"
          :rows="3"
          maxlength="2000"
          show-word-limit
          resize="none"
          placeholder="输入问题..."
          @keydown.enter.native.exact.prevent="sendQuestion"
          @paste.native="handleComposerPaste"
        />
        <div class="composer-actions">
          <div class="composer-tools">
            <button
              type="button"
              class="image-button"
              :disabled="chatLoading || imagePreparing"
              title="上传或粘贴图片提问"
              @click="openImagePicker"
            >
              <i :class="imagePreparing ? 'el-icon-loading' : 'el-icon-picture-outline'"></i>
              图片
            </button>
            <input
              ref="imageFileInput"
              class="image-file-input"
              type="file"
              accept=".jpg,.jpeg,.png,.gif,.webp,.bmp"
              @change="handleImageFileChange"
            >
          </div>
          <button
            type="button"
            class="send-button"
            :disabled="chatLoading || imagePreparing || (!question.trim() && !attachedImage)"
            @click="sendQuestion"
          >
            <i :class="chatLoading ? 'el-icon-loading' : 'el-icon-s-promotion'"></i>
            {{ chatLoading ? '生成中' : '发送' }}
          </button>
        </div>
      </div>
    </section>
  </div>
</template>

<script>
import { chatWithArticleAi, chatWithArticleImage, generateArticleSummary } from '@/api/blog_article/ai'
import {
  isSupportedArticleImage,
  MAX_ARTICLE_IMAGE_SIZE,
  prepareArticleImage
} from '@/utils/articleImage'
import { renderMarkdown } from '@/utils/markdown'
import 'github-markdown-css/github-markdown.css'

let messageSequence = 0

export default {
  name: 'AiAssistantPanel',
  props: {
    title: { type: String, default: '' },
    categoryName: { type: String, default: '' },
    content: { type: String, default: '' },
    authorName: { type: String, default: '我' },
    initialTab: { type: String, default: 'summary' }
  },
  data() {
    return {
      activeTab: this.initialTab,
      summaryCandidate: '',
      summaryLoading: false,
      question: '',
      chatLoading: false,
      imagePreparing: false,
      attachedImage: null,
      includeContext: true,
      chatMessages: [],
      quickPrompts: [
        '梳理本文的核心公式',
        '举例说明这个知识点',
        '列出常见易错点'
      ]
    }
  },
  computed: {
    contentLength() {
      return (this.content || '').length
    }
  },
  watch: {
    initialTab(value) {
      this.setTab(value)
    }
  },
  beforeDestroy() {
    this.revokePreview(this.attachedImage && this.attachedImage.previewUrl)
    this.chatMessages.forEach(message => this.revokePreview(message.imageUrl))
  },
  methods: {
    renderMarkdown,
    setTab(tab) {
      this.activeTab = tab === 'chat' ? 'chat' : 'summary'
      if (this.activeTab === 'chat') {
        this.scrollToBottom()
      }
    },
    async generateSummary() {
      if (this.summaryLoading) return
      if ((this.content || '').trim().length < 10) {
        this.$modal.msgWarning('正文至少需要 10 个字符')
        return
      }

      this.summaryLoading = true
      try {
        const res = await generateArticleSummary({
          title: this.title,
          categoryName: this.categoryName,
          content: this.content
        })
        this.summaryCandidate = (res.content || '').trim().slice(0, 500)
      } catch (e) {
        // 请求层已经显示服务端返回的错误信息
      } finally {
        this.summaryLoading = false
      }
    },
    applySummary() {
      if (!this.summaryCandidate) return
      this.$emit('apply-summary', this.summaryCandidate.slice(0, 500))
      this.$modal.msgSuccess('摘要已填入')
    },
    async sendQuestion() {
      const question = this.question.trim()
      if ((!question && !this.attachedImage) || this.chatLoading || this.imagePreparing) return

      const history = this.chatMessages.slice(-6).map(message => ({
        role: message.role,
        content: message.content || (message.imageUrl ? '用户上传了一张图片' : '')
      })).filter(message => message.content)
      const requestQuestion = question || '请分析这张图片'
      const image = this.attachedImage
      this.chatMessages.push({
        id: ++messageSequence,
        role: 'user',
        content: requestQuestion,
        imageUrl: image ? image.previewUrl : '',
        imageName: image ? image.name : ''
      })
      this.question = ''
      this.attachedImage = null
      this.chatLoading = true
      this.scrollToBottom()

      try {
        const payload = {
          title: this.title,
          categoryName: this.categoryName,
          context: this.includeContext ? this.content : '',
          history,
          question: requestQuestion
        }
        let res
        if (image) {
          const formData = new FormData()
          formData.append('file', image.file, image.file.name)
          formData.append('request', new Blob([JSON.stringify(payload)], {
            type: 'application/json'
          }))
          res = await chatWithArticleImage(formData)
        } else {
          res = await chatWithArticleAi(payload)
        }
        this.chatMessages.push({
          id: ++messageSequence,
          role: 'assistant',
          content: (res.content || '').trim()
        })
      } catch (e) {
        // 请求层已经显示服务端返回的错误信息
      } finally {
        this.chatLoading = false
        this.scrollToBottom()
      }
    },
    openImagePicker() {
      if (this.chatLoading || this.imagePreparing || !this.$refs.imageFileInput) return
      this.$refs.imageFileInput.value = ''
      this.$refs.imageFileInput.click()
    },
    async handleImageFileChange(event) {
      const file = event.target.files && event.target.files[0]
      event.target.value = ''
      if (!file) return
      await this.attachImageFile(file)
    },
    async handleComposerPaste(event) {
      const clipboardData = event.clipboardData
      if (!clipboardData) return

      const items = Array.from(clipboardData.items || [])
      const imageItem = items.find(item => item.kind === 'file' && item.type.startsWith('image/'))
      const file = imageItem ? imageItem.getAsFile() : null
      if (!file) return

      event.preventDefault()
      if (this.chatLoading || this.imagePreparing) {
        this.$modal.msgWarning('请等待当前操作完成后再粘贴图片')
        return
      }
      await this.attachImageFile(file, '粘贴图片')
    },
    async attachImageFile(file, fallbackName = '图片') {
      if (!file) return
      if (!isSupportedArticleImage(file)) {
        this.$modal.msgWarning('请选择 JPG、PNG、GIF、WebP 或 BMP 图片')
        return
      }

      this.imagePreparing = true
      try {
        let preparedFile = await prepareArticleImage(file)
        if (preparedFile.size > MAX_ARTICLE_IMAGE_SIZE) {
          this.$modal.msgWarning('图片不能超过 8 MB，请压缩后重试')
          return
        }
        if (!preparedFile.name) {
          const extension = preparedFile.type === 'image/jpeg'
            ? 'jpg'
            : (preparedFile.type.split('/')[1] || 'png')
          preparedFile = new File([preparedFile], `${fallbackName}.${extension}`, {
            type: preparedFile.type,
            lastModified: Date.now()
          })
        }
        this.removeAttachedImage()
        this.attachedImage = {
          file: preparedFile,
          name: preparedFile.name,
          size: preparedFile.size,
          previewUrl: URL.createObjectURL(preparedFile)
        }
      } catch (e) {
        this.$modal.msgError(e.message || '图片读取失败')
      } finally {
        this.imagePreparing = false
      }
    },
    removeAttachedImage() {
      if (this.attachedImage) {
        this.revokePreview(this.attachedImage.previewUrl)
        this.attachedImage = null
      }
    },
    revokePreview(url) {
      if (url && url.startsWith('blob:')) {
        URL.revokeObjectURL(url)
      }
    },
    formatFileSize(bytes) {
      if (!bytes) return '0 KB'
      return bytes >= 1024 * 1024
        ? `${(bytes / 1024 / 1024).toFixed(1)} MB`
        : `${Math.max(1, Math.round(bytes / 1024))} KB`
    },
    async copyText(text) {
      if (!text) return
      try {
        if (navigator.clipboard && window.isSecureContext) {
          await navigator.clipboard.writeText(text)
        } else {
          const textarea = document.createElement('textarea')
          textarea.value = text
          textarea.style.position = 'fixed'
          textarea.style.opacity = '0'
          document.body.appendChild(textarea)
          textarea.select()
          document.execCommand('copy')
          document.body.removeChild(textarea)
        }
        this.$modal.msgSuccess('已复制')
      } catch (e) {
        this.$modal.msgError('复制失败，请手动选择内容')
      }
    },
    scrollToBottom() {
      this.$nextTick(() => {
        const list = this.$refs.messageList
        if (list) {
          list.scrollTop = list.scrollHeight
        }
      })
    }
  }
}
</script>

<style lang="scss" scoped>
.ai-panel {
  width: 100%;
  height: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: transparent;
}

.assistant-header {
  flex-shrink: 0;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 20px 20px 14px;
  border-bottom: 1px solid rgba(74, 124, 116, 0.12);

  span {
    color: $gk-accent-coral;
    font-family: $blog-font-mono;
    font-size: 9px;
    letter-spacing: 1.4px;
  }

  h2 {
    margin: 3px 0 0;
    color: $gk-text-main;
    font-family: $blog-font-wenkai;
    font-size: 18px;
    line-height: 1.4;
  }

  button {
    width: 28px;
    height: 28px;
    padding: 0;
    border: 0;
    border-radius: 6px;
    background: transparent;
    color: $gk-text-soft;
    cursor: pointer;

    &:hover {
      color: $gk-accent-blue;
      background: $gk-accent-soft;
    }
  }
}

.assistant-tabs {
  flex-shrink: 0;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 6px;
  padding: 10px 14px;
  border-bottom: 1px solid rgba(74, 124, 116, 0.1);

  button {
    height: 34px;
    border: 1px solid transparent;
    border-radius: 7px;
    background: transparent;
    color: $gk-text-soft;
    font-family: inherit;
    font-size: 12px;
    cursor: pointer;

    i {
      margin-right: 5px;
    }

    &:hover {
      color: $gk-accent-blue;
      background: rgba(255, 255, 255, 0.54);
    }

    &.active {
      border-color: rgba(74, 124, 116, 0.18);
      color: $gk-accent-blue;
      background: rgba(255, 255, 255, 0.78);
      box-shadow: 0 3px 12px rgba(60, 80, 72, 0.07);
    }
  }
}

.assistant-view {
  flex: 1;
  min-height: 0;
}

.summary-view {
  display: flex;
  flex-direction: column;
  padding: 16px 18px 18px;
}

.view-meta,
.context-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  color: $gk-text-soft;
  font-family: $blog-font-mono;
  font-size: 10px;
}

.view-meta {
  flex-shrink: 0;
  margin-bottom: 12px;
}

.generation-state,
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  color: $gk-text-soft;
  font-size: 12px;

  i {
    font-size: 28px;
    opacity: 0.45;
  }
}

.generation-state,
.summary-view > .empty-state {
  flex: 1;
  min-height: 220px;
  border: 1px dashed rgba(74, 124, 116, 0.2);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.32);
}

.summary-output {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 16px;
  border: 1px solid rgba(74, 124, 116, 0.14);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.64);

  p {
    margin: 0;
    color: $gk-text-main;
    font-family: $blog-font-wenkai;
    font-size: 14px;
    line-height: 1.9;
    white-space: pre-wrap;
  }
}

.summary-actions {
  flex-shrink: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding-top: 14px;
}

.action-button,
.send-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  height: 34px;
  padding: 0 12px;
  border: 1px solid rgba(74, 124, 116, 0.2);
  border-radius: 7px;
  background: rgba(255, 255, 255, 0.62);
  color: $gk-text-soft;
  font-family: inherit;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.18s ease;

  &:hover:not(:disabled) {
    border-color: rgba(74, 124, 116, 0.38);
    color: $gk-accent-blue;
    background: rgba(255, 255, 255, 0.9);
  }

  &.primary {
    border-color: $gk-accent-blue;
    color: #fff;
    background: $gk-accent-blue;

    &:hover:not(:disabled) {
      color: #fff;
      background: #3D6B64;
    }
  }

  &.accent {
    border-color: rgba(200, 121, 75, 0.42);
    color: $gk-accent-coral;
  }

  &:disabled {
    opacity: 0.52;
    cursor: not-allowed;
  }
}

.chat-view {
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.context-bar {
  flex-shrink: 0;
  padding: 9px 18px;
  border-bottom: 1px solid rgba(74, 124, 116, 0.1);

  ::v-deep .el-checkbox__label {
    color: $gk-text-soft;
    font-size: 11px;
  }
}

.message-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 16px 16px 8px;
}

.chat-empty {
  height: 100%;
  min-height: 180px;
}

.message-item {
  margin-bottom: 16px;

  &.user {
    margin-left: 38px;

    .message-head {
      justify-content: flex-end;
    }

    .message-content {
      border-color: rgba(74, 124, 116, 0.18);
      background: rgba(74, 124, 116, 0.1);
    }
  }

  &.assistant {
    margin-right: 20px;
    padding: 12px 13px 10px;
    border: 1px solid rgba(74, 124, 116, 0.12);
    border-radius: 8px;
    background: rgba(255, 255, 255, 0.62);
  }
}

.message-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 6px;
  color: $gk-text-soft;
  font-family: $blog-font-mono;
  font-size: 10px;

  button {
    width: 24px;
    height: 24px;
    padding: 0;
    border: 0;
    border-radius: 5px;
    background: transparent;
    color: $gk-text-soft;
    cursor: pointer;

    &:hover {
      color: $gk-accent-blue;
      background: $gk-accent-soft;
    }
  }
}

.message-content {
  padding: 9px 11px;
  border: 1px solid transparent;
  border-radius: 7px;
  color: $gk-text-main;
  font-family: $blog-font-wenkai;
  font-size: 13px;
  line-height: 1.85;
  word-break: break-word;

  &.user-content {
    white-space: pre-wrap;
  }

  &.markdown-body {
    padding: 0;
    background: transparent;
    font-size: 13px;
    line-height: 1.85;

    ::v-deep p {
      margin: 0 0 9px;
    }

    ::v-deep p:last-child {
      margin-bottom: 0;
    }

    ::v-deep ul,
    ::v-deep ol {
      padding-left: 20px;
      margin: 6px 0 10px;
    }

    ::v-deep pre {
      overflow-x: auto;
      border-radius: 6px;
      background: $gk-pre-bg;
      color: $gk-pre-text;
    }

    ::v-deep code {
      font-family: $blog-font-mono;
    }

    ::v-deep table {
      display: block;
      overflow-x: auto;
    }

    // KaTeX 块公式默认不换行，窄侧栏中需要限制宽度并提供局部横向滚动
    ::v-deep .math-block,
    ::v-deep .katex-display {
      display: block;
      width: 100%;
      max-width: 100%;
      overflow-x: auto;
      overflow-y: hidden;
      overscroll-behavior-inline: contain;
      scrollbar-width: thin;
    }

    ::v-deep .math-block {
      margin: 8px 0;
    }

    ::v-deep .katex-display {
      margin: 0;
      padding: 2px 0 4px;
    }

    ::v-deep .katex-display > .katex {
      font-size: 0.94em;
    }
  }
}

.typing-indicator {
  display: flex;
  align-items: center;
  gap: 5px;
  height: 20px;
  padding: 0 4px;

  i {
    width: 5px;
    height: 5px;
    border-radius: 50%;
    background: $gk-accent-blue;
    opacity: 0.35;
    animation: typing 1.1s infinite ease-in-out;

    &:nth-child(2) {
      animation-delay: 0.15s;
    }

    &:nth-child(3) {
      animation-delay: 0.3s;
    }
  }
}

@keyframes typing {
  0%, 80%, 100% {
    opacity: 0.25;
    transform: translateY(0);
  }
  40% {
    opacity: 0.9;
    transform: translateY(-3px);
  }
}

.quick-prompts {
  flex-shrink: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  padding: 0 16px 10px;

  button {
    height: 28px;
    padding: 0 9px;
    border: 1px solid rgba(74, 124, 116, 0.16);
    border-radius: 7px;
    background: rgba(255, 255, 255, 0.46);
    color: $gk-text-soft;
    font-family: inherit;
    font-size: 11px;
    cursor: pointer;

    &:hover {
      border-color: rgba(74, 124, 116, 0.34);
      color: $gk-accent-blue;
      background: rgba(255, 255, 255, 0.82);
    }
  }
}

.composer {
  flex-shrink: 0;
  padding: 12px 16px 16px;
  border-top: 1px solid rgba(74, 124, 116, 0.1);
  background: rgba(246, 244, 236, 0.92);

  ::v-deep .el-textarea__inner {
    border: 1px solid rgba(74, 124, 116, 0.18);
    border-radius: 8px;
    background: rgba(255, 255, 255, 0.74);
    color: $gk-text-main;
    font-family: inherit;
    font-size: 12px;
    line-height: 1.7;
    box-shadow: none;

    &:focus {
      border-color: $gk-accent-blue;
    }
  }

  ::v-deep .el-input__count {
    color: $gk-text-soft;
    background: transparent;
  }
}

.composer-attachment {
  display: flex;
  align-items: center;
  gap: 9px;
  margin-bottom: 9px;
  padding: 7px;
  border: 1px solid rgba(74, 124, 116, 0.16);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.58);

  > img {
    width: 48px;
    height: 48px;
    flex-shrink: 0;
    border-radius: 6px;
    object-fit: cover;
    background: rgba(74, 124, 116, 0.08);
  }

  > button {
    width: 26px;
    height: 26px;
    flex-shrink: 0;
    padding: 0;
    border: 0;
    border-radius: 5px;
    background: transparent;
    color: $gk-text-soft;
    cursor: pointer;

    &:hover {
      color: $gk-accent-coral;
      background: rgba(200, 121, 75, 0.1);
    }
  }
}

.attachment-copy {
  display: flex;
  flex: 1;
  min-width: 0;
  flex-direction: column;
  gap: 3px;

  span {
    overflow: hidden;
    color: $gk-text-main;
    font-size: 11px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  small {
    color: $gk-text-soft;
    font-family: $blog-font-mono;
    font-size: 9px;
  }
}

.composer-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding-top: 9px;
}

.composer-tools {
  display: flex;
  align-items: center;
}

.image-button {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 32px;
  padding: 0 9px;
  border: 1px solid rgba(74, 124, 116, 0.18);
  border-radius: 7px;
  background: rgba(255, 255, 255, 0.58);
  color: $gk-text-soft;
  font-family: inherit;
  font-size: 11px;
  cursor: pointer;

  &:hover:not(:disabled) {
    border-color: rgba(74, 124, 116, 0.36);
    color: $gk-accent-blue;
    background: rgba(255, 255, 255, 0.9);
  }

  &:disabled {
    opacity: 0.52;
    cursor: not-allowed;
  }
}

.image-file-input {
  display: none;
}

.message-image {
  display: block;
  max-width: min(100%, 240px);
  max-height: 190px;
  margin-bottom: 7px;
  border: 1px solid rgba(74, 124, 116, 0.16);
  border-radius: 7px;
  object-fit: contain;
  background: rgba(255, 255, 255, 0.72);
}

.send-button {
  min-width: 78px;
  border-color: $gk-accent-blue;
  color: #fff;
  background: $gk-accent-blue;

  &:hover:not(:disabled) {
    color: #fff;
    background: #3D6B64;
  }
}

@media (max-width: 980px) {
  .ai-panel {
    width: 100%;
  }
}

</style>
