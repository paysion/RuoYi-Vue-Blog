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
          maxlength="100"
          placeholder="给这篇文章起一个清晰的标题"
        />
      </div>

      <div class="header-actions">
        <div class="status-switch" aria-label="发布状态">
          <button :class="{ active: form.status === '0' }" @click="form.status = '0'">发布</button>
          <button :class="{ active: form.status === '1' }" @click="form.status = '1'">草稿</button>
        </div>
        <button class="tool-button" :class="{ active: metaOpen }" @click="metaOpen = !metaOpen">
          <i class="el-icon-tickets"></i>
          文章信息
        </button>
        <button class="save-button" :disabled="saving" @click="save">
          <i :class="saving ? 'el-icon-loading' : 'el-icon-check'"></i>
          {{ saving ? '保存中' : '保存文章' }}
        </button>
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
            height="100%"
            @save="save"
          />
          <div v-else class="editor-placeholder">
            <i class="el-icon-loading"></i>
            <span>正在准备编辑器...</span>
          </div>
        </div>
      </main>

      <transition name="meta-slide">
        <aside v-show="metaOpen" class="meta-panel">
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
                <span>{{ (form.summary || '').length }}/500</span>
              </div>
              <el-input
                v-model="form.summary"
                type="textarea"
                :rows="5"
                maxlength="500"
                placeholder="用一两句话说明这篇文章解决什么问题"
              />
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
                <b :class="form.status === '0' ? 'published' : 'draft'">
                  {{ form.status === '0' ? '将发布' : '保存为草稿' }}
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
        </aside>
      </transition>
    </div>
  </div>
</template>

<script>
import { getArticleForEdit, addArticle, updateArticle } from '@/api/blog_article/article'
import { listAllTag } from '@/api/blog_article/tag'
import { listCategory } from '@/api/blog_article/category'
import { checkPermi } from '@/utils/permission'
import MdEditor from '@/components/MdEditor'

export default {
  name: 'BlogArticleEdit',
  components: { MdEditor },
  data() {
    return {
      form: this.emptyForm(),
      categoryList: [],
      tagList: [],
      loading: false,
      saving: false,
      editorReady: false,
      metaOpen: window.innerWidth > 980
    }
  },
  computed: {
    isNew() {
      return !this.form.id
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
    },

    initNew() {
      this.form = this.emptyForm()
      this.form.userId = this.$store.state.user.id || this.$store.state.user.userId
      this.form.status = this.$route.query.status === '1' ? '1' : '0'
      const categoryId = Number(this.$route.query.categoryId)
      this.form.categoryId = Number.isFinite(categoryId) && categoryId > 0 ? categoryId : null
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

    async save() {
      if (!this.form.title || !this.form.title.trim()) {
        this.$modal.msgWarning('请填写文章标题')
        return
      }
      if (!this.form.content || this.form.content.trim().length < 10) {
        this.$modal.msgWarning('文章内容不能少于 10 个字符')
        return
      }
      if (!this.form.categoryId) {
        this.$modal.msgWarning('请选择文章所属模块')
        return
      }

      this.saving = true
      try {
        if (this.form.id) {
          const res = await updateArticle(this.form)
          if (res.code === 200) {
            this.$modal.msgSuccess('文章已保存')
            this.notifyOpener()
          } else {
            this.$modal.msgError(res.msg || '保存失败')
          }
        } else {
          const res = await addArticle(this.form)
          if (res.code === 200) {
            if (res.id) {
              this.form.id = res.id
              this.$router.replace({
                path: '/blog_manage/article-edit/' + res.id,
                query: this.form.categoryId ? { categoryId: this.form.categoryId } : {}
              })
            }
            this.$modal.msgSuccess('文章已创建，可以继续编辑')
            this.notifyOpener()
          } else {
            this.$modal.msgError(res.msg || '新增失败')
          }
        }
      } catch (e) {
        this.$modal.msgError('保存失败')
      } finally {
        this.saving = false
      }
    },

    notifyOpener() {
      if (window.opener && !window.opener.closed) {
        try {
          window.opener.postMessage({ type: 'blog-article-saved' }, window.location.origin)
        } catch (e) {
          // 跨源窗口无法通信时忽略
        }
      }
    },

    goBack() {
      if (window.opener && !window.opener.closed) {
        window.close()
        return
      }
      const subject = this.$route.query.subject === 'shenlun' ? 'shenlun' : 'xingce'
      this.$router.push({
        name: 'GongkaoWorkbenchKnowledge',
        query: { subject }
      }).catch(() => {
        this.$router.push('/blog/home')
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
.save-button {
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

  ::v-deep .el-input__inner {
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

  ::v-deep .el-input__inner::placeholder {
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

.status-switch {
  display: inline-flex;
  padding: 3px;
  border: 1px solid rgba(74, 124, 116, 0.14);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.46);

  button {
    min-width: 48px;
    height: 29px;
    padding: 0 10px;
    border: 0;
    border-radius: 6px;
    background: transparent;
    color: $gk-text-soft;
    font-family: inherit;
    font-size: 12px;
    cursor: pointer;
    transition: all 0.18s ease;

    &.active {
      color: #fff;
      background: $gk-accent-blue;
      box-shadow: 0 3px 10px rgba(74, 124, 116, 0.2);
    }
  }
}

.tool-button {
  padding: 0 12px;
  border: 1px solid $gk-glass-border;
  background: rgba(255, 255, 255, 0.46);
  color: $gk-text-soft;

  &.active,
  &:hover {
    color: $gk-accent-blue;
    background: rgba(255, 255, 255, 0.76);
  }
}

.save-button {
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

.studio-body {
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

.meta-panel {
  width: 342px;
  flex-shrink: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  border-left: 1px solid $gk-glass-border;
  background: rgba(246, 244, 236, 0.9);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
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

  ::v-deep .el-textarea__inner,
  ::v-deep .el-input__inner {
    border: 1px solid rgba(74, 124, 116, 0.16);
    border-radius: 8px;
    background: rgba(255, 255, 255, 0.62);
    color: $gk-text-main;
    font-family: inherit;
    font-size: 12px;
    line-height: 1.7;
    box-shadow: none;
  }

  ::v-deep .el-textarea__inner {
    padding: 10px 12px;
  }

  ::v-deep .el-textarea__inner:focus,
  ::v-deep .el-input__inner:focus {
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

.full-select {
  width: 100%;
}

.cover-upload {
  ::v-deep .el-upload--picture-card,
  ::v-deep .el-upload-list--picture-card .el-upload-list__item {
    width: 92px;
    height: 92px;
    border-radius: 8px;
  }

  ::v-deep .el-upload--picture-card {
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
  }
}

.meta-slide-enter-active,
.meta-slide-leave-active {
  transition: transform 0.22s ease, opacity 0.22s ease;
}

.meta-slide-enter,
.meta-slide-leave-to {
  opacity: 0;
  transform: translateX(22px);
}

@media (max-width: 980px) {
  .tool-button {
    width: 36px;
    padding: 0;
    font-size: 0;
  }

  .meta-panel {
    position: absolute;
    top: 76px;
    right: 0;
    bottom: 0;
    width: min(342px, 88vw);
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

  .title-input ::v-deep .el-input__inner {
    font-size: 18px;
  }

  .header-actions {
    margin-left: auto;
  }

  .status-switch button {
    min-width: 42px;
  }

  .save-button {
    width: 36px;
    padding: 0;
    font-size: 0;
  }

  .writing-stage {
    padding: 10px;
  }

  .stage-stats {
    display: none;
  }

  .meta-panel {
    top: 0;
  }
}
</style>
