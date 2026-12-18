<template>
  <div class="article-studio">
    <header class="studio-header">
      <button class="back-button" title="返回" @click="goBack">
        <i class="el-icon-arrow-left"></i>
      </button>

      <div class="title-block">
        <span class="title-kicker">{{ isNew ? 'NEW ARTICLE' : 'EDIT ARTICLE' }}</span>
        <el-input
          v-model="form.title"
          class="title-input"
          maxlength="20"
          placeholder="给这篇文章起一个清晰的标题"
        />
      </div>

      <div class="header-actions">
        <span class="save-state" :class="saveStateClass" aria-live="polite">
          <i :class="saveStateIcon"></i>
          {{ saveStateText }}
        </span>
        <button
          class="tool-button"
          :class="{ active: metaOpen && panelMode === 'meta' }"
          @click="togglePanel('meta')"
        >
          <i class="el-icon-tickets"></i>
          文章信息
        </button>
        <button
          class="tool-button ai-tool-button"
          :class="{ active: metaOpen && panelMode === 'ai' }"
          @click="togglePanel('ai')"
        >
          <i class="el-icon-magic-stick"></i>
          AI 助手
        </button>
        <button
          class="tool-button"
          :disabled="!canPreview"
          :title="previewButtonTitle"
          @click="previewArticle"
        >
          <i class="el-icon-view"></i>
          预览
        </button>
        <button
          v-if="!isPublished"
          class="draft-button"
          :disabled="saving"
          @click="saveDraft"
        >
          <i :class="saving && savingAction === 'draft' ? 'el-icon-loading' : 'el-icon-document'"></i>
          {{ draftButtonText }}
        </button>
        <button class="publish-button" :disabled="saving" @click="handlePrimaryAction">
          <i :class="primaryButtonIcon"></i>
          {{ primaryButtonText }}
        </button>
        <el-dropdown
          v-if="isPublished"
          class="article-more-actions"
          trigger="click"
          @command="handleArticleCommand"
        >
          <button class="more-button" :disabled="saving" title="更多文章操作">
            <i class="el-icon-more"></i>
          </button>
          <template #dropdown><el-dropdown-menu>
            <el-dropdown-item command="draft">转为草稿</el-dropdown-item>
          </el-dropdown-menu></template>
        </el-dropdown>
      </div>
    </header>

    <div v-loading="loading" class="studio-body" :class="{ 'without-meta': !metaOpen }">
      <main class="writing-stage">
        <div class="stage-head">
          <div class="breadcrumb">
            <span>模块知识</span>
            <i class="el-icon-arrow-right"></i>
            <b>{{ currentCategoryName || '未选择分类' }}</b>
          </div>
          <div class="stage-stats">
            <span>{{ wordCount }} 字</span>
            <span>Markdown</span>
          </div>
        </div>

        <div class="editor-frame">
          <md-editor
            v-if="editorReady"
            ref="editor"
            v-model="form.content"
            :title="form.title"
            height="100%"
            @save="handleEditorSave"
          />
          <div v-else class="editor-placeholder">
            <i class="el-icon-loading"></i>
            <span>正在准备编辑器...</span>
          </div>
        </div>
      </main>

      <transition name="sidebar-slide">
        <aside v-show="metaOpen" class="workspace-sidebar">
          <section v-if="panelMode === 'meta'" class="meta-panel">
            <div class="meta-header">
              <div>
                <span>ARTICLE SETTINGS</span>
                <h2>文章信息</h2>
              </div>
              <button title="收起信息栏" @click="metaOpen = false">
                <i class="el-icon-close"></i>
              </button>
            </div>

            <div class="meta-scroll">
              <section class="meta-section">
                <div class="field-label">
                  <label>摘要</label>
                  <div class="field-tools">
                    <span>{{ (form.summary || '').length }}/500</span>
                    <button
                      type="button"
                      class="inline-ai-button"
                      :disabled="summaryGenerating"
                      @click="generateSummaryInline"
                    >
                      <i :class="summaryGenerating ? 'el-icon-loading' : 'el-icon-magic-stick'"></i>
                      {{ summaryGenerating ? '生成中' : 'AI 生成' }}
                    </button>
                  </div>
                </div>
                <el-input
                  v-model="form.summary"
                  type="textarea"
                  :rows="5"
                  maxlength="500"
                  placeholder="用一两句话说明这篇文章解决什么问题"
                />
                <div v-if="summaryAiNotice" class="ai-summary-notice" role="status">
                  <span>
                    <i class="el-icon-success"></i>
                    AI 摘要已填入，是否保留？
                  </span>
                  <div>
                    <button type="button" class="accept" @click="acceptAiSummary">接受</button>
                    <button type="button" @click="undoAiSummary">撤销</button>
                  </div>
                </div>
              </section>

              <section class="meta-section">
                <div class="field-label">
                  <label>所属模块</label>
                  <span>必选</span>
                </div>
                <el-select
                  v-model="form.categoryId"
                  class="full-select"
                  filterable
                  clearable
                  placeholder="请选择行测/申论模块">
                  <el-option
                    v-for="category in categoryList"
                    :key="category.id"
                    :label="category.label"
                    :value="category.id"
                  />
                </el-select>
              </section>

              <section class="meta-section">
                <div class="field-label">
                  <label>管理文件夹</label>
                  <span>仅自己可见</span>
                </div>
                <el-select
                  v-model="form.folderId"
                  class="full-select"
                  filterable
                  clearable
                  placeholder="未归档">
                  <el-option
                    v-for="folder in folderList"
                    :key="folder.id"
                    :label="folder.label"
                    :value="folder.id"
                  />
                </el-select>
              </section>

              <section class="meta-section">
                <div class="field-label">
                  <label>标签</label>
                  <span>{{ form.tagIds.length }} 个</span>
                </div>
                <el-select
                  v-model="form.tagIds"
                  class="full-select"
                  multiple
                  filterable
                  collapse-tags
                  placeholder="选择文章标签">
                  <el-option
                    v-for="tag in tagList"
                    :key="tag.id"
                    :label="tag.name"
                    :value="tag.id"
                  />
                </el-select>
              </section>

              <!-- TODO 封面功能暂未启用，恢复时再开放上传入口并接入文章/分类/全局兜底策略 -->
              <!-- <section class="meta-section">
                <div class="field-label">
                  <label>封面</label>
                  <span>可选</span>
                </div>
                <image-upload
                  v-model="form.cover"
                  class="cover-upload"
                  :limit="1"
                  :file-size="5"
                  :is-show-tip="false"
                  :drag="false"
                />
              </section> -->

              <section class="meta-summary">
                <div>
                  <span>状态</span>
                  <b :class="articleStatusClass">
                    {{ articleStatusText }}
                  </b>
                </div>
                <div>
                  <span>作者</span>
                  <b>{{ authorName }}</b>
                </div>
                <div>
                  <span>文章 ID</span>
                  <b>{{ form.id || '保存后生成' }}</b>
                </div>
              </section>
            </div>
          </section>

          <ai-assistant-panel
            v-else
            ref="aiAssistant"
            :title="form.title"
            :category-name="currentCategoryName"
            :content="form.content"
            :author-name="authorName"
            :initial-tab="aiInitialTab"
            @close="metaOpen = false"
            @apply-summary="applyAiSummary"
          />
        </aside>
      </transition>
    </div>
  </div>
</template>

<script>
import { getArticleForEdit, addArticle, updateArticle, getArticleFolderTree } from '@shared/api/blog_article/article'
import { listAllTag } from '@shared/api/blog_article/tag'
import { listCategory } from '@shared/api/blog_article/category'
import { generateArticleSummary } from '@shared/api/blog_article/ai'
import { checkPermi } from '@/utils/permission'
import { flattenArticleFolders } from '@shared/utils/articleFolder'
import { getPortalOrigin, portalUrl } from '@/utils/appUrls'
import MdEditor from '@/components/MdEditor/index.vue'
import AiAssistantPanel from './components/AiAssistantPanel.vue'

export default {
  name: 'BlogArticleEdit',
  components: { MdEditor, AiAssistantPanel },
  data() {
    return {
      form: this.emptyForm(),
      categoryList: [],
      folderList: [],
      tagList: [],
      loading: false,
      saving: false,
      savingAction: '',
      editorReady: false,
      metaOpen: window.innerWidth > 980,
      panelMode: 'meta',
      aiInitialTab: 'summary',
      summaryGenerating: false,
      summaryAiNotice: false,
      summaryBeforeAi: '',
      savedSnapshot: '',
      lastSavedAt: null,
      autoSaveTimer: null,
      allowLeave: false
    }
  },
  computed: {
    isNew() {
      return !this.form.id
    },
    isPublished() {
      return !!this.form.id && this.form.status === '0'
    },
    canPreview() {
      return !!this.form.id && this.isPublished && !this.loading
    },
    previewButtonTitle() {
      if (!this.form.id) return '保存并发布后可预览'
      if (!this.isPublished) return '发布后可预览'
      if (this.isDirty) return '预览最近一次发布的版本'
      return '在新标签页预览文章'
    },
    isDirty() {
      if (!this.savedSnapshot) return false
      return this.snapshotForm() !== this.savedSnapshot
    },
    saveStateText() {
      if (this.loading) return '加载中'
      if (this.saving) return '保存中...'
      if (this.isDirty) return '有未保存更改'
      if (this.lastSavedAt) return '已保存 ' + this.formatSavedTime(this.lastSavedAt)
      return this.form.id ? '已保存' : '尚未保存'
    },
    saveStateClass() {
      return {
        dirty: this.isDirty && !this.saving,
        saving: this.saving || this.loading
      }
    },
    saveStateIcon() {
      if (this.saving || this.loading) return 'el-icon-loading'
      return this.isDirty ? 'el-icon-warning-outline' : 'el-icon-circle-check'
    },
    draftButtonText() {
      if (this.saving && this.savingAction === 'draft') return '保存中'
      return this.isNew ? '存草稿' : '保存草稿'
    },
    primaryButtonText() {
      if (this.saving && ['publish', 'update'].includes(this.savingAction)) {
        return this.isPublished ? '更新中' : '发布中'
      }
      return this.isPublished ? '更新发布' : '发布'
    },
    primaryButtonIcon() {
      if (this.saving && ['publish', 'update'].includes(this.savingAction)) {
        return 'el-icon-loading'
      }
      return this.isPublished ? 'el-icon-upload2' : 'el-icon-s-promotion'
    },
    articleStatusText() {
      if (!this.form.id) return '未保存'
      return this.form.status === '0' ? '已发布' : '草稿'
    },
    articleStatusClass() {
      if (!this.form.id) return 'unsaved'
      return this.form.status === '0' ? 'published' : 'draft'
    },
    currentCategoryName() {
      const category = this.categoryList.find(item => item.id === this.form.categoryId)
      return category ? category.name : ''
    },
    authorName() {
      return this.$store.state.user.nickName || this.$store.state.user.userName || '当前账号'
    },
    wordCount() {
      const text = (this.form.content || '')
        .replace(/```[\s\S]*?```/g, '')
        .replace(/[#>*_`~\-[\]()!]/g, '')
        .replace(/\s/g, '')
      return text.length
    }
  },
  created() {
    const id = this.$route.params.id
    const requiredPermission = id ? 'blog_article:article:edit' : 'blog_article:article:add'
    if (!checkPermi([requiredPermission])) {
      this.$modal.msgError(id ? '没有编辑文章的权限' : '没有新增文章的权限')
      this.goBack()
      return
    }
    this.loading = !!id
    this.loadLists()
    this.initialize(id)
  },
  mounted() {
    window.addEventListener('keydown', this.handleGlobalKeydown)
    window.addEventListener('beforeunload', this.handleBeforeUnload)
    this.autoSaveTimer = window.setInterval(this.autoSaveDraft, 30000)
  },
  beforeRouteLeave(to, from, next) {
    if (!this.isDirty || this.allowLeave) {
      next()
      return
    }
    this.$modal.confirm('当前修改尚未保存，确定离开吗？')
      .then(() => {
        this.allowLeave = true
        next()
      })
      .catch(() => next(false))
  },
  beforeUnmount() {
    window.removeEventListener('keydown', this.handleGlobalKeydown)
    window.removeEventListener('beforeunload', this.handleBeforeUnload)
    if (this.autoSaveTimer) {
      window.clearInterval(this.autoSaveTimer)
      this.autoSaveTimer = null
    }
  },
  methods: {
    emptyForm() {
      return {
        id: null,
        title: '',
        summary: '',
        content: '',
        // TODO 封面功能暂未启用，保留字段用于兼容已有文章数据
        cover: null,
        tagIds: [],
        categoryId: null,
        folderId: null,
        userId: null,
        status: '0',
        viewCount: 0,
        likeCount: 0,
        commentCount: 0
      }
    },

    async initialize(id) {
      if (id) {
        await this.loadArticle(id)
      } else {
        this.initNew()
      }
      this.savedSnapshot = this.snapshotForm()
      this.lastSavedAt = null
      this.loading = false
      this.$nextTick(() => {
        this.editorReady = true
      })
    },

    loadLists() {
      listAllTag().then(res => {
        this.tagList = res.data || []
      }).catch(() => {})

      listCategory().then(res => {
        const flat = []
        const flatten = (nodes, depth = 0) => {
          ;(nodes || []).forEach(node => {
            if (depth > 0) {
              flat.push({
                ...node,
                label: '　'.repeat(depth - 1) + node.name
              })
            }
            if (node.children && node.children.length) {
              flatten(node.children, depth + 1)
            }
          })
        }
        flatten(res.data || [])
        this.categoryList = flat
      }).catch(() => {})

      getArticleFolderTree().then(res => {
        const tree = (res.data && res.data.folders) || []
        this.folderList = flattenArticleFolders(tree)
      }).catch(() => {})
    },

    initNew() {
      this.form = this.emptyForm()
      this.form.userId = this.$store.state.user.id || this.$store.state.user.userId
      this.form.status = this.$route.query.status === '1' ? '1' : '0'
      const categoryId = Number(this.$route.query.categoryId)
      this.form.categoryId = Number.isFinite(categoryId) && categoryId > 0 ? categoryId : null
      const folderId = Number(this.$route.query.folderId)
      this.form.folderId = Number.isFinite(folderId) && folderId > 0 ? folderId : null
    },

    togglePanel(mode) {
      if (this.metaOpen && this.panelMode === mode) {
        this.metaOpen = false
        return
      }
      this.metaOpen = true
      this.panelMode = mode
      if (mode === 'ai') {
        this.$nextTick(() => {
          const assistant = this.$refs.aiAssistant
          if (assistant && assistant.setTab) {
            assistant.setTab(this.aiInitialTab)
          }
        })
      }
    },

    async generateSummaryInline() {
      if (this.summaryGenerating) return
      if ((this.form.content || '').trim().length < 10) {
        this.$modal.msgWarning('正文至少需要 10 个字符')
        return
      }

      const previousSummary = this.summaryAiNotice ? this.summaryBeforeAi : this.form.summary
      this.summaryGenerating = true
      try {
        const res = await generateArticleSummary({
          title: this.form.title,
          categoryName: this.currentCategoryName,
          content: this.form.content
        })
        const summary = (res.content || '').trim().slice(0, 500)
        if (!summary) {
          this.$modal.msgWarning('AI 没有返回有效摘要，请稍后重试')
          return
        }
        this.summaryBeforeAi = previousSummary || ''
        this.form.summary = summary
        this.summaryAiNotice = true
      } catch (e) {
        // 请求层已经显示服务端返回的错误信息
      } finally {
        this.summaryGenerating = false
      }
    },

    acceptAiSummary() {
      this.summaryAiNotice = false
      this.summaryBeforeAi = ''
      this.$modal.msgSuccess('已接受 AI 摘要')
    },

    undoAiSummary() {
      this.form.summary = this.summaryBeforeAi
      this.summaryAiNotice = false
      this.summaryBeforeAi = ''
    },

    applyAiSummary(summary) {
      this.form.summary = (summary || '').slice(0, 500)
    },

    async loadArticle(id) {
      try {
        const res = await getArticleForEdit(id)
        if (res.code === 200 && res.data) {
          this.form = { ...this.emptyForm(), ...res.data }
          this.form.tagIds = (res.data.tags || []).map(tag => tag.id)
        } else {
          this.$modal.msgError(res.msg || '文章不存在')
          this.goBack()
        }
      } catch (e) {
        this.$modal.msgError('加载文章失败')
        this.goBack()
      }
    },

    snapshotForm() {
      const tagIds = [...(this.form.tagIds || [])]
        .sort((a, b) => String(a).localeCompare(String(b)))
      return JSON.stringify({
        title: this.form.title || '',
        summary: this.form.summary || '',
        content: this.form.content || '',
        categoryId: this.form.categoryId || null,
        folderId: this.form.folderId || null,
        tagIds,
        status: this.form.status
      })
    },

    validateForSave(mode, showMessage = true) {
      const title = (this.form.title || '').trim()
      if (!title) {
        if (showMessage) this.$modal.msgWarning('请填写文章标题')
        return false
      }
      if (title.length > 20) {
        if (showMessage) this.$modal.msgWarning('文章标题不能超过 20 个字符')
        return false
      }
      if ((this.form.content || '').trim().length < 10) {
        if (showMessage) this.$modal.msgWarning('文章内容不能少于 10 个字符')
        return false
      }
      if (mode !== 'draft' && !this.form.categoryId) {
        if (showMessage) this.$modal.msgWarning('发布前请选择文章所属模块')
        return false
      }
      return true
    },

    async persistArticle(mode, options = {}) {
      if (this.saving || !this.validateForSave(mode, !options.silent)) {
        return false
      }

      const wasNew = this.isNew
      const desiredStatus = mode === 'draft' ? '1' : '0'
      const payload = {
        ...this.form,
        title: this.form.title.trim(),
        status: desiredStatus,
        tagIds: [...this.form.tagIds]
      }
      // 封面功能暂停期间不提交该字段，已有文章的封面数据保持不变。
      delete payload.cover

      this.saving = true
      this.savingAction = mode
      try {
        const res = this.form.id
          ? await updateArticle(payload)
          : await addArticle(payload)

        if (res.code !== 200) {
          this.$modal.msgError(res.msg || '保存失败')
          return false
        }

        if (wasNew) {
          this.form.id = res.id
        }
        this.form.title = payload.title
        this.form.status = desiredStatus
        this.markSaved()
        this.notifyOpener()

        if (wasNew && this.form.id) {
          const query = { ...this.$route.query }
          if (this.form.categoryId) {
            query.categoryId = this.form.categoryId
          } else {
            delete query.categoryId
          }
          query.status = desiredStatus
          this.$router.replace({
            name: 'BlogArticleEdit',
            params: { id: this.form.id },
            query
          }).catch(() => {})
        }

        if (!options.silent) {
          if (mode === 'draft') {
            this.$modal.msgSuccess(wasNew ? '草稿已创建' : '草稿已保存')
          } else if (mode === 'publish') {
            this.$modal.msgSuccess('文章已发布')
          } else {
            this.$modal.msgSuccess('已更新发布')
          }
        }
        return true
      } catch (e) {
        this.$modal.msgError('保存失败')
        return false
      } finally {
        this.saving = false
        this.savingAction = ''
      }
    },

    markSaved() {
      this.savedSnapshot = this.snapshotForm()
      this.lastSavedAt = new Date()
    },

    saveDraft() {
      return this.persistArticle('draft')
    },

    handlePrimaryAction() {
      return this.persistArticle(this.isPublished ? 'update' : 'publish')
    },

    handleKeyboardSave() {
      return this.persistArticle(this.isPublished ? 'update' : 'draft')
    },

    handleEditorSave() {
      return this.handleKeyboardSave()
    },

    previewArticle() {
      if (!this.canPreview) return
      if (this.isDirty) {
        this.$modal.confirm('当前修改尚未保存，预览将显示最近一次发布的版本。确定继续吗？')
          .then(() => this.openPreviewTab())
          .catch(() => {})
        return
      }
      this.openPreviewTab()
    },

    openPreviewTab() {
      window.open(portalUrl(`/blog/article/${this.form.id}`), '_blank', 'noopener')
    },

    handleArticleCommand(command) {
      if (command !== 'draft') return
      this.$modal.confirm('转为草稿后，前台将不再展示这篇文章。确定继续吗？')
        .then(() => this.persistArticle('draft'))
        .catch(() => {})
    },

    async autoSaveDraft() {
      if (this.loading || this.saving || this.isPublished || !this.isDirty) return
      if (!this.validateForSave('draft', false)) return
      await this.persistArticle('draft', { silent: true })
    },

    handleGlobalKeydown(event) {
      if (!(event.ctrlKey || event.metaKey) || event.key.toLowerCase() !== 's') return
      event.preventDefault()
      this.handleKeyboardSave()
    },

    handleBeforeUnload(event) {
      if (!this.isDirty || this.allowLeave) return
      event.preventDefault()
      event.returnValue = ''
    },

    formatSavedTime(value) {
      const date = value instanceof Date ? value : new Date(value)
      if (Number.isNaN(date.getTime())) return ''
      return [
        String(date.getHours()).padStart(2, '0'),
        String(date.getMinutes()).padStart(2, '0')
      ].join(':')
    },

    notifyOpener() {
      if (!window.opener || window.opener.closed) return
      const origins = Array.from(new Set([
        window.location.origin,
        getPortalOrigin()
      ].filter(Boolean)))
      origins.forEach(origin => {
        try {
          window.opener.postMessage({ type: 'blog-article-saved' }, origin)
        } catch (e) {
          // 跨源窗口无法通信时忽略
        }
      })
    },

    goBack() {
      if (this.isDirty && !this.allowLeave) {
        this.$modal.confirm('当前修改尚未保存，确定离开吗？')
          .then(() => {
            this.allowLeave = true
            this.performGoBack()
          })
          .catch(() => {})
        return
      }
      this.performGoBack()
    },

    performGoBack() {
      if (window.opener && !window.opener.closed) {
        this.allowLeave = true
        window.close()
        return
      }
      this.allowLeave = true
      const target = this.form.status === '1' ? '/blog_manage/draft' : '/blog_manage/article'
      this.$router.push(target).catch(() => {
        this.$router.replace('/index').catch(() => {})
      })
    }
  }
}
</script>

<style lang="scss" scoped>
.article-studio {
  height: 100vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  color: $gk-text-main;
  font-family: $blog-font-body;
  background-color: #E8EEE8;
  background-image:
    radial-gradient(1100px 520px at 8% -10%, rgba(200, 216, 208, 0.6), transparent 62%),
    radial-gradient(900px 460px at 100% 0%, rgba(200, 121, 75, 0.12), transparent 56%),
    linear-gradient(150deg, #E8EEE8 0%, #DFE7E1 58%, #F3EEE5 100%);
}

.studio-header {
  position: relative;
  z-index: 2;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 14px;
  min-height: 76px;
  padding: 10px 18px;
  border-bottom: 1px solid $gk-glass-border;
  background: rgba(246, 244, 236, 0.9);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  box-shadow: 0 4px 24px rgba(60, 80, 72, 0.09);
}

.back-button,
.tool-button,
.draft-button,
.publish-button,
.more-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  flex-shrink: 0;
  height: 36px;
  border-radius: 8px;
  font-family: inherit;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.18s ease;
}

.back-button {
  width: 36px;
  padding: 0;
  border: 1px solid $gk-glass-border;
  background: rgba(255, 255, 255, 0.5);
  color: $gk-text-soft;

  &:hover {
    color: $gk-accent-blue;
    background: rgba(255, 255, 255, 0.78);
  }
}

.title-block {
  flex: 1;
  min-width: 0;
}

.title-kicker {
  display: block;
  margin: 0 0 2px 2px;
  color: $gk-accent-coral;
  font-family: $blog-font-mono;
  font-size: 9px;
  letter-spacing: 1.8px;
}

.title-input {
  max-width: 760px;

  :deep(.el-input__inner) {
    height: 38px;
    padding: 0 4px;
    border: 0;
    border-radius: 0;
    background: transparent;
    color: $gk-text-main;
    font-family: $blog-font-wenkai;
    font-size: 20px;
    font-weight: 700;
  }

  :deep(.el-input__inner::placeholder) {
    color: rgba(107, 120, 114, 0.55);
    font-weight: 500;
  }
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 9px;
  flex-shrink: 0;
}

.save-state {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  flex-shrink: 0;
  height: 30px;
  padding: 0 9px;
  border: 1px solid rgba(74, 124, 116, 0.12);
  border-radius: 7px;
  background: rgba(255, 255, 255, 0.4);
  color: $gk-text-soft;
  font-family: $blog-font-mono;
  font-size: 10px;
  white-space: nowrap;

  i {
    font-size: 12px;
  }

  &.dirty {
    border-color: rgba(200, 121, 75, 0.22);
    background: rgba(200, 121, 75, 0.06);
    color: $gk-accent-coral;
  }

  &.saving {
    color: $gk-accent-blue;
  }
}

.tool-button {
  padding: 0 12px;
  border: 1px solid $gk-glass-border;
  background: rgba(255, 255, 255, 0.46);
  color: $gk-text-soft;

  &.active,
  &:hover:not(:disabled) {
    color: $gk-accent-blue;
    background: rgba(255, 255, 255, 0.76);
  }

  &:disabled {
    opacity: 0.48;
    cursor: not-allowed;
  }
}

.draft-button {
  padding: 0 12px;
  border: 1px solid rgba(74, 124, 116, 0.2);
  background: rgba(255, 255, 255, 0.54);
  color: $gk-text-soft;

  &:hover:not(:disabled) {
    border-color: rgba(74, 124, 116, 0.38);
    color: $gk-accent-blue;
    background: rgba(255, 255, 255, 0.82);
  }
}

.publish-button {
  padding: 0 16px;
  border: 1px solid $gk-accent-blue;
  background: $gk-accent-blue;
  color: #fff;
  box-shadow: 0 6px 18px rgba(74, 124, 116, 0.22);

  &:hover:not(:disabled) {
    background: #3D6B64;
    transform: translateY(-1px);
  }

  &:disabled {
    opacity: 0.65;
    cursor: wait;
  }
}

.article-more-actions {
  display: inline-flex;
}

.more-button {
  width: 36px;
  padding: 0;
  border: 1px solid $gk-glass-border;
  background: rgba(255, 255, 255, 0.46);
  color: $gk-text-soft;

  &:hover:not(:disabled) {
    color: $gk-accent-blue;
    background: rgba(255, 255, 255, 0.76);
  }
}

.draft-button:disabled,
.more-button:disabled {
  opacity: 0.55;
  cursor: wait;
}

.studio-body {
  position: relative;
  flex: 1;
  min-height: 0;
  display: flex;
  overflow: hidden;
}

.writing-stage {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 16px 18px 18px;
}

.stage-head {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  min-height: 36px;
  padding: 0 2px 10px;
  color: $gk-text-soft;
  font-size: 11px;
}

.breadcrumb {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;

  span {
    white-space: nowrap;
  }

  i {
    font-size: 9px;
    opacity: 0.45;
  }

  b {
    overflow: hidden;
    color: $gk-text-main;
    font-weight: 600;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.stage-stats {
  display: flex;
  gap: 14px;
  flex-shrink: 0;
  font-family: $blog-font-mono;
}

.editor-frame {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.editor-placeholder {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border: 1px solid $gk-glass-border;
  border-radius: 8px;
  background: rgba(255, 253, 248, 0.76);
  color: $gk-text-soft;
  font-size: 13px;
}

.workspace-sidebar {
  width: 380px;
  flex-shrink: 0;
  min-height: 0;
  overflow: hidden;
  border-left: 1px solid $gk-glass-border;
  background: rgba(246, 244, 236, 0.9);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
}

.meta-panel {
  width: 100%;
  height: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.meta-header {
  flex-shrink: 0;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 20px 20px 15px;
  border-bottom: 1px solid rgba(74, 124, 116, 0.12);

  span {
    color: $gk-accent-coral;
    font-family: $blog-font-mono;
    font-size: 9px;
    letter-spacing: 1.5px;
  }

  h2 {
    margin: 3px 0 0;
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

.meta-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 4px 20px 24px;
}

.meta-section {
  padding: 15px 0;
  border-bottom: 1px solid rgba(74, 124, 116, 0.1);

  :deep(.el-textarea__inner),
  :deep(.el-input__inner) {
    border: 1px solid rgba(74, 124, 116, 0.16);
    border-radius: 8px;
    background: rgba(255, 255, 255, 0.62);
    color: $gk-text-main;
    font-family: inherit;
    font-size: 12px;
    line-height: 1.7;
    box-shadow: none;
  }

  :deep(.el-textarea__inner) {
    padding: 10px 12px;
  }

  :deep(.el-textarea__inner:focus),
  :deep(.el-input__inner:focus) {
    border-color: $gk-accent-blue;
  }
}

.field-label {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;

  label {
    color: $gk-text-main;
    font-size: 12px;
    font-weight: 700;
  }

  span {
    color: $gk-text-soft;
    font-family: $blog-font-mono;
    font-size: 10px;
  }
}

.field-tools {
  display: flex;
  align-items: center;
  gap: 8px;
}

.inline-ai-button {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 26px;
  padding: 0 8px;
  border: 1px solid rgba(200, 121, 75, 0.32);
  border-radius: 6px;
  background: rgba(200, 121, 75, 0.06);
  color: $gk-accent-coral;
  font-family: inherit;
  font-size: 10px;
  cursor: pointer;

  &:hover {
    border-color: rgba(200, 121, 75, 0.52);
    background: rgba(200, 121, 75, 0.11);
  }

  &:disabled {
    opacity: 0.55;
    cursor: wait;
  }
}

.ai-summary-notice {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 8px;
  padding: 8px 9px;
  border: 1px solid rgba(74, 124, 116, 0.18);
  border-radius: 7px;
  background: rgba(74, 124, 116, 0.07);
  color: $gk-text-soft;
  font-size: 10px;

  > span {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    min-width: 0;

    i {
      color: $gk-accent-blue;
      font-size: 13px;
    }
  }

  > div {
    display: flex;
    flex-shrink: 0;
    gap: 4px;
  }

  button {
    height: 24px;
    padding: 0 7px;
    border: 1px solid rgba(74, 124, 116, 0.18);
    border-radius: 5px;
    background: rgba(255, 255, 255, 0.58);
    color: $gk-text-soft;
    font-family: inherit;
    font-size: 10px;
    cursor: pointer;

    &:hover {
      border-color: rgba(74, 124, 116, 0.34);
      color: $gk-accent-blue;
      background: rgba(255, 255, 255, 0.86);
    }

    &.accept {
      border-color: $gk-accent-blue;
      color: #fff;
      background: $gk-accent-blue;
    }
  }
}

.full-select {
  width: 100%;
}

.cover-upload {
  :deep(.el-upload--picture-card),
  :deep(.el-upload-list--picture-card .el-upload-list__item) {
    width: 92px;
    height: 92px;
    border-radius: 8px;
  }

  :deep(.el-upload--picture-card) {
    border-color: rgba(74, 124, 116, 0.2);
    background: rgba(255, 255, 255, 0.48);
  }
}

.meta-summary {
  padding-top: 16px;

  div {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    padding: 6px 0;
  }

  span {
    color: $gk-text-soft;
    font-size: 11px;
  }

  b {
    max-width: 190px;
    overflow: hidden;
    color: $gk-text-main;
    font-size: 11px;
    font-weight: 600;
    text-overflow: ellipsis;
    white-space: nowrap;

    &.published {
      color: $gk-accent-blue;
    }

    &.draft {
      color: $gk-accent-coral;
    }

    &.unsaved {
      color: $gk-text-soft;
    }
  }
}

.sidebar-slide-enter-active,
.sidebar-slide-leave-active {
  transition: transform 0.22s ease, opacity 0.22s ease;
}

.sidebar-slide-enter,
.sidebar-slide-leave-to {
  opacity: 0;
  transform: translateX(22px);
}

@media (max-width: 980px) {
  .tool-button {
    width: 36px;
    padding: 0;
    font-size: 0;

    i {
      font-size: 14px;
    }
  }

  .workspace-sidebar {
    position: absolute;
    top: 0;
    right: 0;
    bottom: 0;
    width: min(380px, 92vw);
    z-index: 3;
    box-shadow: -12px 0 30px rgba(60, 80, 72, 0.14);
  }
}

@media (max-width: 700px) {
  .studio-header {
    flex-wrap: wrap;
    min-height: auto;
    padding: 10px 12px;
  }

  .title-block {
    order: 3;
    flex-basis: 100%;
  }

  .title-input :deep(.el-input__inner) {
    font-size: 18px;
  }

  .header-actions {
    margin-left: auto;
  }

  .save-state {
    display: none;
  }

  .draft-button,
  .publish-button {
    height: 34px;
    padding: 0 10px;
    font-size: 12px;
  }

  .writing-stage {
    padding: 10px;
  }

  .stage-stats {
    display: none;
  }

}
</style>
