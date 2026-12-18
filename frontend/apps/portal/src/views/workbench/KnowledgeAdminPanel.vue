<template>
  <div class="knowledge-admin">
    <header class="ka-header">
      <div>
        <div class="ka-kicker">CONTENT DESK</div>
        <h1>模块知识管理</h1>
        <p>统一维护行测、申论的模块知识文章，发布后自动同步到前台。</p>
      </div>
      <div class="ka-header-actions">
        <button class="ka-btn ghost" :disabled="loading" @click="refresh">
          <i class="el-icon-refresh"></i>
          刷新
        </button>
        <button v-if="canAddArticle" class="ka-btn primary" :disabled="!currentModule" @click="openCreate">
          <i class="el-icon-plus"></i>
          新建文章
        </button>
      </div>
    </header>

    <section class="subject-bar">
      <div class="subject-switch">
        <button
          v-for="item in subjects"
          :key="item.value"
          class="subject-item"
          :class="{ active: subject === item.value }"
          @click="switchSubject(item.value)">
          <span class="subject-mark" :class="item.value">{{ item.short }}</span>
          <span>
            <b>{{ item.label }}</b>
            <small>{{ item.desc }}</small>
          </span>
        </button>
      </div>
      <div class="subject-summary">
        当前共 <b>{{ modules.length }}</b> 个模块
        <span>·</span>
        {{ articleTotal }} 篇文章
      </div>
    </section>

    <div class="ka-layout">
      <aside v-loading="treeLoading" class="module-rail">
        <div class="rail-heading">
          <span>知识模块</span>
          <small>{{ subjectLabel }}</small>
        </div>
        <div class="rail-list">
          <button
            v-for="module in modules"
            :key="module.id"
            class="module-item"
            :class="{ active: currentModule && currentModule.id === module.id }"
            :style="{ paddingLeft: 14 + module.depth * 14 + 'px' }"
            @click="selectModule(module)">
            <span class="module-line"></span>
            <span class="module-copy">
              <b>{{ module.name }}</b>
              <small v-if="module.description">{{ module.description }}</small>
            </span>
            <i class="el-icon-arrow-right"></i>
          </button>
        </div>
        <div v-if="!treeLoading && modules.length === 0" class="rail-empty">
          <i class="el-icon-folder-opened"></i>
          <span>该科目还没有模块分类</span>
          <small>请先由管理员在分类管理中创建模块。</small>
        </div>
      </aside>

      <main class="article-panel">
        <div class="panel-heading">
          <div class="panel-title">
            <span class="panel-eyebrow">{{ subjectLabel }} · 模块内容</span>
            <h2>{{ currentModule ? currentModule.name : '请选择模块' }}</h2>
            <p>{{ currentModule && currentModule.description ? currentModule.description : '选择左侧模块后，在这里查看和维护对应知识文章。' }}</p>
          </div>
          <div class="panel-actions">
            <el-select v-model="query.status" class="status-filter" size="small" @change="handleFilter">
              <el-option label="全部状态" value="" />
              <el-option label="已发布" value="0" />
              <el-option label="草稿" value="1" />
            </el-select>
            <button v-if="canAddArticle" class="ka-btn primary compact" :disabled="!currentModule" @click="openCreate">
              <i class="el-icon-edit-outline"></i>
              写文章
            </button>
          </div>
        </div>

        <div class="list-meta">
          <span>共 <b>{{ articleTotal }}</b> 篇</span>
          <span v-if="isAuthorOnly" class="scope-tip">
            <i class="el-icon-view"></i>
            当前账号仅展示自己创建的文章
          </span>
        </div>

        <div v-loading="articleLoading" class="article-list-wrap">
          <ul v-if="articleList.length" class="knowledge-article-list">
            <li
              v-for="row in articleList"
              :key="row.id"
              class="knowledge-article-row"
              @click="previewArticle(row)">
              <div class="article-main">
                <div class="article-title-line">
                  <button type="button" class="article-title" @click.stop="previewArticle(row)">
                    {{ row.title }}
                  </button>
                  <span class="status-pill" :class="row.status === '0' ? 'published' : 'draft'">
                    {{ row.status === '0' ? '已发布' : '草稿' }}
                  </span>
                </div>
                <p class="article-summary">{{ row.summary || '暂无摘要' }}</p>
                <div class="article-meta">
                  <span>
                    <i class="el-icon-user"></i>
                    {{ row.authorName || '未知作者' }}
                  </span>
                  <span>
                    <i class="el-icon-time"></i>
                    更新于 {{ formatTime(row.updateTime || row.createTime) }}
                  </span>
                </div>
              </div>
              <div class="row-actions">
                <button v-if="canEditArticle(row)" class="row-action edit" @click.stop="openEdit(row)">
                  <i class="el-icon-edit"></i>
                  编辑
                </button>
                <button class="row-action" @click.stop="previewArticle(row)">
                  <i class="el-icon-view"></i>
                  预览
                </button>
              </div>
            </li>
          </ul>
          <div v-else-if="!articleLoading" class="article-empty">
            <i class="el-icon-document"></i>
            <span>当前模块暂无文章</span>
          </div>
        </div>

        <div class="ka-pagination">
          <el-pagination
            background
            layout="total, prev, pager, next"
            :current-page="query.pageNum"
            :page-size="query.pageSize"
            :total="articleTotal"
            @current-change="handlePageChange"
          />
        </div>
      </main>
    </div>
  </div>
</template>

<script>
import { getCategoryTreeByCode } from '@shared/api/blog_article/category'
import { listManageArticle } from '@shared/api/blog_article/article'
import { checkPermi } from '@/utils/permission'
import { isAdminOrigin, portalAdminUrl } from '@/utils/appUrls'

const SUBJECTS = {
  xingce: {
    value: 'xingce',
    label: '行测',
    short: '行',
    desc: '判断推理 · 数量资料 · 言语常识'
  },
  shenlun: {
    value: 'shenlun',
    label: '申论',
    short: '申',
    desc: '归纳概括 · 综合分析 · 文章写作'
  }
}

export default {
  name: 'KnowledgeAdminPanel',
  data() {
    return {
      subjects: Object.values(SUBJECTS),
      subject: 'xingce',
      treeLoading: false,
      articleLoading: false,
      modules: [],
      treeCache: {},
      currentModule: null,
      articleList: [],
      articleTotal: 0,
      query: {
        pageNum: 1,
        pageSize: 10,
        status: ''
      }
    }
  },
  computed: {
    subjectLabel() {
      return SUBJECTS[this.subject] ? SUBJECTS[this.subject].label : ''
    },
    isAuthorOnly() {
      const roles = this.$store.getters.roles || []
      return roles.includes('author') && !roles.includes('admin') && !roles.includes('editor')
    },
    canAddArticle() {
      return checkPermi(['blog_article:article:add'])
    },
    loading() {
      return this.treeLoading || this.articleLoading
    }
  },
  created() {
    if (!checkPermi(['blog_article:article:query'])) {
      this.$modal.msgError('没有查看模块知识文章的权限')
      this.$router.replace({ name: 'GongkaoWorkbenchToday' }).catch(() => {})
      return
    }
    const subject = this.$route.query.subject
    if (subject && SUBJECTS[subject]) {
      this.subject = subject
    }
    this.loadSubject()
  },
  mounted() {
    window.addEventListener('message', this.onChildMessage)
  },
  beforeUnmount() {
    window.removeEventListener('message', this.onChildMessage)
  },
  methods: {
    async loadSubject() {
      this.treeLoading = true
      try {
        let modules = this.treeCache[this.subject]
        if (!modules) {
          const res = await getCategoryTreeByCode(this.subject)
          const root = res.data || {}
          modules = this.flattenModules(root.children || [])
          this.treeCache = {
            ...this.treeCache,
            [this.subject]: modules
          }
        }
        this.modules = modules
        this.currentModule = modules[0] || null
        this.query.pageNum = 1
        if (this.currentModule) {
          await this.getArticleList()
        } else {
          this.articleList = []
          this.articleTotal = 0
        }
      } catch (e) {
        this.modules = []
        this.currentModule = null
        this.articleList = []
        this.articleTotal = 0
        this.$modal.msgError('模块分类加载失败')
      } finally {
        this.treeLoading = false
      }
    },

    flattenModules(nodes, depth = 0) {
      const result = []
      ;(nodes || []).forEach(node => {
        result.push({
          id: node.id,
          name: node.name,
          code: node.code,
          description: node.description || '',
          depth
        })
        if (node.children && node.children.length) {
          result.push(...this.flattenModules(node.children, depth + 1))
        }
      })
      return result
    },

    switchSubject(subject) {
      if (this.subject === subject) return
      this.subject = subject
      this.query.pageNum = 1
      this.query.status = ''
      this.loadSubject()
    },

    selectModule(module) {
      if (this.currentModule && this.currentModule.id === module.id) return
      this.currentModule = module
      this.query.pageNum = 1
      this.getArticleList()
    },

    async getArticleList() {
      if (!this.currentModule) {
        this.articleList = []
        this.articleTotal = 0
        return
      }
      this.articleLoading = true
      try {
        const res = await listManageArticle({
          pageNum: this.query.pageNum,
          pageSize: this.query.pageSize,
          categoryId: this.currentModule.id,
          status: this.query.status
        })
        this.articleList = res.rows || []
        this.articleTotal = res.total || 0
      } catch (e) {
        this.articleList = []
        this.articleTotal = 0
        this.$modal.msgError('文章列表加载失败')
      } finally {
        this.articleLoading = false
      }
    },

    handleFilter() {
      this.query.pageNum = 1
      this.getArticleList()
    },

    handlePageChange(page) {
      this.query.pageNum = page
      this.getArticleList()
    },

    refresh() {
      this.treeCache = {}
      this.loadSubject()
    },

    openCreate() {
      if (!this.currentModule) return
      const params = new URLSearchParams({
        categoryId: this.currentModule.id,
        subject: this.subject
      })
      const url = portalAdminUrl('/blog-manage/articles/create?' + params.toString())
      window.open(url, '_blank')
    },

    openEdit(row) {
      const params = new URLSearchParams({ subject: this.subject })
      if (row.categoryId) params.set('categoryId', row.categoryId)
      window.open(portalAdminUrl('/blog-manage/articles/' + row.id + '/edit?' + params.toString()), '_blank')
    },

    previewArticle(row) {
      const route = this.$router.resolve({
        name: 'ArticleDetail',
        params: { id: row.id }
      })
      window.open(route.href, '_blank')
    },

    canEditArticle(row) {
      if (!checkPermi(['blog_article:article:edit'])) return false
      const roles = this.$store.getters.roles || []
      if (roles.includes('admin') || roles.includes('editor')) return true
      const userId = this.$store.state.user.id
      return row.userId != null && String(row.userId) === String(userId)
    },

    formatTime(value) {
      if (!value) return '-'
      return String(value).replace('T', ' ').slice(0, 16)
    },

    onChildMessage(e) {
      if (!isAdminOrigin(e.origin)) return
      if (e.data && e.data.type === 'blog-article-saved') {
        this.getArticleList()
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.knowledge-admin {
  @include wb-pane;
  flex: 1 1 0;
  min-height: 0;
  overflow: hidden;
  color: $gk-text-main;
  font-family: $blog-font-body;
}

.ka-header {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 22px 26px 18px;
  border-bottom: 1px solid $gk-glass-border;

  h1 {
    margin: 3px 0 4px;
    font-family: $blog-font-wenkai;
    font-size: 26px;
    line-height: 1.35;
    letter-spacing: 1px;
  }

  p {
    margin: 0;
    color: $gk-text-soft;
    font-size: 14px;
  }
}

.ka-kicker {
  color: $gk-accent-coral;
  font-family: $blog-font-mono;
  font-size: 11px;
  letter-spacing: 2px;
}

.ka-header-actions,
.panel-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.ka-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  min-height: 36px;
  padding: 0 16px;
  border-radius: 8px;
  border: 1px solid transparent;
  font-size: 14px;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.18s ease;

  &:disabled {
    opacity: 0.48;
    cursor: not-allowed;
  }

  &.primary {
    color: #fff;
    background: $gk-accent-blue;
    box-shadow: 0 6px 18px rgba(74, 124, 116, 0.22);

    &:hover:not(:disabled) {
      background: #3D6B64;
      transform: translateY(-1px);
    }
  }

  &.ghost {
    color: $gk-text-soft;
    background: rgba(255, 255, 255, 0.48);
    border-color: $gk-glass-border;

    &:hover:not(:disabled) {
      color: $gk-accent-blue;
      background: rgba(255, 255, 255, 0.72);
    }
  }

  &.compact {
    min-height: 32px;
    padding: 0 13px;
  }
}

.subject-bar {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 14px 26px;
  background: rgba(255, 253, 248, 0.38);
  border-bottom: 1px solid $gk-glass-border;
}

.subject-switch {
  display: flex;
  gap: 8px;
}

.subject-item {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 205px;
  padding: 9px 13px;
  border: 1px solid transparent;
  border-radius: 8px;
  background: transparent;
  color: $gk-text-soft;
  font-family: inherit;
  text-align: left;
  cursor: pointer;
  transition: all 0.18s ease;

  b {
    display: block;
    color: inherit;
    font-size: 15px;
    line-height: 1.4;
  }

  small {
    display: block;
    margin-top: 1px;
    font-size: 12px;
    color: $gk-text-soft;
    white-space: nowrap;
  }

  &:hover {
    background: rgba(255, 255, 255, 0.48);
  }

  &.active {
    color: $gk-accent-blue;
    background: rgba(255, 255, 255, 0.64);
    border-color: $gk-glass-border;
    box-shadow: 0 4px 18px rgba(60, 80, 72, 0.08);
  }
}

.subject-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  flex-shrink: 0;
  border-radius: 8px;
  color: #fff;
  font-family: $blog-font-wenkai;
  font-size: 15px;
  font-weight: 700;
  background: $gk-accent-blue;

  &.shenlun {
    background: $gk-accent-coral;
  }
}

.subject-summary {
  color: $gk-text-soft;
  font-size: 13px;
  white-space: nowrap;

  b {
    color: $gk-accent-blue;
    font-size: 16px;
  }

  span {
    margin: 0 5px;
    opacity: 0.45;
  }
}

.ka-layout {
  flex: 1;
  min-height: 0;
  display: flex;
}

.module-rail {
  width: 256px;
  flex-shrink: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: rgba(255, 253, 248, 0.34);
  border-right: 1px solid $gk-glass-border;
}

.rail-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 17px 18px 11px;
  color: $gk-text-main;
  font-size: 14px;
  font-weight: 700;

  small {
    color: $gk-text-soft;
    font-weight: 400;
  }
}

.rail-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 2px 10px 16px;
}

.module-item {
  position: relative;
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 11px 11px 14px;
  margin-bottom: 3px;
  border: 1px solid transparent;
  border-radius: 8px;
  background: transparent;
  color: $gk-text-main;
  font-family: inherit;
  text-align: left;
  cursor: pointer;
  transition: all 0.18s ease;

  .el-icon-arrow-right {
    margin-left: auto;
    flex-shrink: 0;
    color: transparent;
    font-size: 12px;
    transition: color 0.18s ease;
  }

  &:hover {
    background: rgba(255, 255, 255, 0.52);
  }

  &.active {
    border-color: rgba(74, 124, 116, 0.18);
    background: rgba(74, 124, 116, 0.1);

    .module-line {
      background: $gk-accent-blue;
    }

    .module-copy b {
      color: $gk-accent-blue;
    }

    .el-icon-arrow-right {
      color: $gk-accent-blue;
    }
  }
}

.module-line {
  width: 3px;
  height: 28px;
  flex-shrink: 0;
  border-radius: 3px;
  background: rgba(74, 124, 116, 0.14);
}

.module-copy {
  min-width: 0;
  flex: 1;

  b {
    display: block;
    font-size: 15px;
    font-weight: 600;
    line-height: 1.45;
  }

  small {
    display: block;
    overflow: hidden;
    margin-top: 3px;
    color: $gk-text-soft;
    font-size: 12px;
    line-height: 1.4;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.rail-empty {
  padding: 48px 18px;
  color: $gk-text-soft;
  text-align: center;

  i {
    display: block;
    margin-bottom: 10px;
    font-size: 28px;
    opacity: 0.55;
  }

  span,
  small {
    display: block;
  }

  span {
    font-size: 14px;
  }

  small {
    margin-top: 6px;
    font-size: 12px;
    line-height: 1.6;
  }
}

.article-panel {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 22px 24px 18px;
}

.panel-heading {
  flex-shrink: 0;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
}

.panel-title {
  min-width: 0;

  h2 {
    margin: 3px 0 4px;
    color: $gk-text-main;
    font-family: $blog-font-wenkai;
    font-size: 22px;
    line-height: 1.4;
  }

  p {
    margin: 0;
    color: $gk-text-soft;
    font-size: 13px;
    line-height: 1.65;
  }
}

.panel-eyebrow {
  color: $gk-accent-coral;
  font-family: $blog-font-mono;
  font-size: 11px;
  letter-spacing: 1px;
}

.status-filter {
  width: 110px;

  :deep(.el-input__inner) {
    height: 32px;
    line-height: 32px;
    border-color: $gk-glass-border;
    border-radius: 8px;
    background: rgba(255, 255, 255, 0.5);
    color: $gk-text-main;
  }
}

.list-meta {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 42px;
  margin-top: 15px;
  color: $gk-text-soft;
  font-size: 13px;
  border-top: 1px solid rgba(74, 124, 116, 0.12);

  b {
    color: $gk-accent-blue;
    font-size: 16px;
  }
}

.scope-tip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.article-list-wrap {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 12px 2px 4px;
}

.knowledge-article-list {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 10px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.knowledge-article-row {
  display: flex;
  align-items: center;
  gap: 18px;
  min-width: 0;
  padding: 16px 18px;
  border: 1px solid rgba(74, 124, 116, 0.16);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.34);
  cursor: pointer;
  transition: border-color 0.16s ease, background 0.16s ease, box-shadow 0.16s ease;

  &:hover {
    border-color: rgba(74, 124, 116, 0.3);
    background: rgba(255, 255, 255, 0.58);
    box-shadow: 0 5px 16px rgba(60, 80, 72, 0.07);
  }
}

.article-main {
  flex: 1;
  min-width: 0;
}

.article-title-line {
  display: flex;
  align-items: center;
  gap: 9px;
  min-width: 0;
}

.article-title {
  min-width: 0;
  max-width: 100%;
  overflow: hidden;
  padding: 0;
  border: 0;
  background: transparent;
  color: $gk-text-main;
  font-family: $blog-font-wenkai;
  font-size: 16px;
  font-weight: 700;
  line-height: 1.5;
  text-align: left;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: pointer;
  transition: color 0.16s ease;

  &:hover {
    color: $gk-accent-blue;
  }
}

.article-summary {
  overflow: hidden;
  margin: 5px 0 8px;
  color: $gk-text-soft;
  font-size: 13px;
  line-height: 1.65;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.article-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  color: $gk-text-soft;
  font-size: 11px;

  span {
    display: inline-flex;
    align-items: center;
    gap: 4px;
  }
}

.status-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  min-width: 52px;
  padding: 3px 8px;
  border-radius: 999px;
  font-size: 12px;

  &.published {
    color: #3E7169;
    background: rgba(74, 124, 116, 0.12);
  }

  &.draft {
    color: #9A6039;
    background: rgba(200, 121, 75, 0.13);
  }
}

.row-actions {
  display: flex;
  flex-shrink: 0;
  gap: 6px;
}

.row-action {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  min-height: 31px;
  padding: 0 9px;
  border: 1px solid rgba(74, 124, 116, 0.17);
  border-radius: 7px;
  background: rgba(255, 255, 255, 0.38);
  color: $gk-accent-blue;
  font-family: inherit;
  font-size: 12px;
  cursor: pointer;

  &:hover {
    background: rgba(255, 255, 255, 0.72);
  }

  &.edit {
    border-color: rgba(74, 124, 116, 0.22);
  }
}

.article-empty {
  display: flex;
  min-height: 180px;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  gap: 10px;
  color: $gk-text-soft;
  font-size: 13px;

  i {
    font-size: 28px;
    opacity: 0.55;
  }
}

.ka-pagination {
  flex-shrink: 0;
  display: flex;
  justify-content: flex-end;
  padding-top: 14px;
  font-size: 13px;

  :deep(.el-pagination.is-background .btn-next),
  :deep(.el-pagination.is-background .btn-prev),
  :deep(.el-pagination.is-background .el-pager li) {
    border-radius: 7px;
    background: rgba(255, 255, 255, 0.46);
    color: $gk-text-soft;
  }

  :deep(.el-pagination.is-background .el-pager li:not(.disabled).active) {
    background: $gk-accent-blue;
    color: #fff;
  }

  :deep(.el-pagination__total) {
    color: $gk-text-soft;
  }
}

@media (max-width: 1080px) {
  .subject-item {
    min-width: 0;
  }

  .module-rail {
    width: 220px;
  }

  .subject-summary {
    display: none;
  }
}

@media (max-width: 820px) {
  .ka-header,
  .panel-heading {
    align-items: stretch;
    flex-direction: column;
  }

  .ka-header-actions,
  .panel-actions {
    justify-content: flex-end;
  }

  .subject-bar {
    align-items: stretch;
    flex-direction: column;
  }

  .subject-switch {
    display: grid;
    grid-template-columns: 1fr 1fr;
  }

  .ka-layout {
    display: block;
    overflow-y: auto;
  }

  .module-rail {
    width: 100%;
    max-height: 230px;
    border-right: 0;
    border-bottom: 1px solid $gk-glass-border;
  }

  .article-panel {
    min-height: 520px;
  }
}

@media (max-width: 760px) {
  .knowledge-article-row {
    align-items: stretch;
    flex-direction: column;
    gap: 12px;
  }

  .article-title-line {
    align-items: flex-start;
  }

  .article-title {
    white-space: normal;
  }

  .row-actions {
    justify-content: flex-end;
  }
}
</style>
