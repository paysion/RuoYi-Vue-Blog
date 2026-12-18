<template>
  <div class="app-container admin-page article-workspace">
    <header class="admin-page-heading">
      <div>
        <div class="page-kicker">CONTENT LIBRARY</div>
        <h1>{{ pageTitle }}</h1>
        <p>{{ pageDescription }}</p>
      </div>
      <div class="admin-heading-actions">
        <el-button icon="el-icon-upload2" size="small" @click="goMigration">导入与迁移</el-button>
        <el-button type="primary" icon="el-icon-plus" size="small" @click="openEditorWindow(null)">
          写文章
        </el-button>
      </div>
    </header>

    <div class="admin-toolbar article-toolbar">
      <div class="admin-toolbar-left">
        <span class="admin-chip-tabs">
          <button
            v-for="tab in statusTabs"
            :key="tab.value"
            :class="{ 'is-active': queryParams.status === tab.value }"
            @click="changeStatus(tab.value)"
          >
            {{ tab.label }}
            <b>{{ statusCounts[tab.key] }}</b>
          </button>
        </span>
      </div>
      <div class="admin-toolbar-right">
        <label class="admin-search">
          <i class="el-icon-search"></i>
          <input v-model="queryParams.title" placeholder="搜索标题或摘要" @keyup.enter="handleQuery">
        </label>
        <el-select
          v-model="queryParams.categoryId"
          size="small"
          clearable
          filterable
          placeholder="全部分类"
          class="category-filter"
          @change="handleQuery"
        >
          <el-option
            v-for="category in categoryList"
            :key="category.id"
            :label="category.name"
            :value="category.id"
          />
        </el-select>
        <el-button size="small" icon="el-icon-refresh-left" @click="resetQuery">重置</el-button>
      </div>
    </div>

    <div class="batch-bar" v-if="selectedIds.length">
      <span>已选择 <b>{{ selectedIds.length }}</b> 篇文章</span>
      <div>
        <el-button size="small" link icon="el-icon-download" @click="handleExport">导出所选条件</el-button>
        <el-button
          v-hasPermi="['blog_article:article:remove']"
          size="small"
          link
          icon="el-icon-delete"
          class="danger-action"
          @click="handleDelete()"
        >删除</el-button>
      </div>
    </div>

    <section v-loading="loading" class="article-table-wrap admin-surface">
      <div class="article-desktop-table">
        <table class="article-table">
          <thead>
            <tr>
              <th class="select-cell">
                <input type="checkbox" :checked="allSelected" @change="toggleAll($event.target.checked)">
              </th>
              <th>文章</th>
              <th>分类与标签</th>
              <th>状态</th>
              <th>表现</th>
              <th>更新时间</th>
              <th class="action-cell">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="article in articleList" :key="article.id">
              <td class="select-cell">
                <input
                  type="checkbox"
                  :checked="selectedIds.includes(article.id)"
                  @change="toggleSelected(article.id, $event.target.checked)"
                >
              </td>
              <td>
                <div class="article-main-cell">
                  <!-- 封面功能暂停：即使文章已有封面也不在管理列表展示 -->
                  <!-- <span class="article-cover" :class="statusTone(article.status)">
                    <img v-if="article.cover" :src="article.cover" alt="">
                    <span v-else>{{ titleInitial(article.title) }}</span>
                  </span> -->
                  <span class="article-copy">
                    <button class="article-title" @click="openEditor(article)">{{ article.title || '未命名文章' }}</button>
                    <small>{{ article.summary || '暂无摘要' }}</small>
                  </span>
                </div>
              </td>
              <td>
                <div class="taxonomy-cell">
                  <span v-if="article.categoryName || getCategoryName(article.categoryId)" class="category-pill">
                    {{ article.categoryName || getCategoryName(article.categoryId) }}
                  </span>
                  <span v-else class="muted">未分类</span>
                  <span class="tag-line">
                    <span v-for="tag in (article.tags || []).slice(0, 2)" :key="tag.id" class="tag-pill">{{ tag.name }}</span>
                    <span v-if="(article.tags || []).length > 2" class="tag-more">+{{ article.tags.length - 2 }}</span>
                  </span>
                </div>
              </td>
              <td>
                <span class="status-pill" :class="article.status === '0' ? 'published' : 'draft'">
                  <i></i>{{ article.status === '0' ? '已发布' : '草稿' }}
                </span>
              </td>
              <td>
                <div class="metric-cell">
                  <span title="阅读"><i class="el-icon-view"></i>{{ formatNumber(article.viewCount) }}</span>
                  <span title="点赞"><i class="el-icon-star-off"></i>{{ formatNumber(article.likeCount) }}</span>
                  <span title="评论"><i class="el-icon-chat-dot-round"></i>{{ formatNumber(article.commentCount) }}</span>
                </div>
              </td>
              <td>
                <div class="time-cell">
                  <span>{{ formatDate(article.updateTime || article.createTime) }}</span>
                  <small>{{ article.authorName || '本站作者' }}</small>
                </div>
              </td>
              <td class="action-cell">
                <button class="row-action" title="编辑文章" @click="openEditor(article)">
                  <i class="el-icon-edit"></i>
                </button>
                <button class="row-action" title="前台预览" @click="previewArticle(article)">
                  <i class="el-icon-view"></i>
                </button>
                <button
                  v-hasPermi="['blog_article:article:remove']"
                  class="row-action danger"
                  title="删除文章"
                  @click="handleDelete(article)"
                >
                  <i class="el-icon-delete"></i>
                </button>
              </td>
            </tr>
          </tbody>
        </table>
        <div v-if="!loading && articleList.length === 0" class="admin-empty">
          <i class="el-icon-document"></i>
          <p>没有符合条件的文章</p>
        </div>
      </div>

      <div class="article-mobile-list">
        <article v-for="article in articleList" :key="article.id" class="mobile-article-card">
          <div class="mobile-card-top">
            <!-- 封面功能暂停：即使文章已有封面也不在管理列表展示 -->
            <!-- <span class="article-cover" :class="statusTone(article.status)">
              <img v-if="article.cover" :src="article.cover" alt="">
              <span v-else>{{ titleInitial(article.title) }}</span>
            </span> -->
            <span class="mobile-title-copy">
              <strong>{{ article.title || '未命名文章' }}</strong>
              <small>{{ article.summary || '暂无摘要' }}</small>
            </span>
            <span class="status-pill" :class="article.status === '0' ? 'published' : 'draft'">
              {{ article.status === '0' ? '已发布' : '草稿' }}
            </span>
          </div>
          <div class="mobile-card-tags">
            <span v-if="article.categoryName || getCategoryName(article.categoryId)" class="category-pill">
              {{ article.categoryName || getCategoryName(article.categoryId) }}
            </span>
            <span v-for="tag in (article.tags || []).slice(0, 2)" :key="tag.id" class="tag-pill">{{ tag.name }}</span>
          </div>
          <div class="mobile-card-meta">
            <span><i class="el-icon-view"></i>{{ formatNumber(article.viewCount) }}</span>
            <span>{{ formatDate(article.updateTime || article.createTime) }}</span>
            <button @click="openEditor(article)">编辑</button>
          </div>
        </article>
        <div v-if="!loading && articleList.length === 0" class="admin-empty">没有符合条件的文章</div>
      </div>

      <pagination
        v-show="total > 0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
      />
    </section>
  </div>
</template>

<script>
import { listManageArticle, delArticle } from '@shared/api/blog_article/article'
import { listCategory } from '@shared/api/blog_article/category'
import { adminRouteUrl, portalUrl } from '@/utils/appUrls'

export default {
  name: 'ArticleWorkspace',
  props: {
    status: {
      type: String,
      default: ''
    }
  },
  data() {
    return {
      loading: true,
      total: 0,
      articleList: [],
      categoryList: [],
      selectedIds: [],
      statusCounts: {
        all: 0,
        published: 0,
        draft: 0
      },
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        status: this.status || '',
        title: this.$route.query.keyword || '',
        categoryId: null
      }
    }
  },
  computed: {
    pageTitle() {
      return this.isDraftOnly ? '草稿箱' : '文章管理'
    },
    pageDescription() {
      return this.isDraftOnly
        ? '集中管理尚未发布的内容，继续编辑后会同步到文章库。'
        : '浏览、筛选和维护博客文章，快速掌握每篇内容的状态与表现。'
    },
    isDraftOnly() {
      return this.status === '1'
    },
    statusTabs() {
      return [
        { label: '全部', value: '', key: 'all' },
        { label: '已发布', value: '0', key: 'published' },
        { label: '草稿', value: '1', key: 'draft' }
      ]
    },
    allSelected() {
      return this.articleList.length > 0 && this.articleList.every(item => this.selectedIds.includes(item.id))
    }
  },
  watch: {
    '$route.query.keyword'(value) {
      this.queryParams.title = value || ''
      this.handleQuery()
    }
  },
  created() {
    this.getList()
    this.getCategoryList()
    this.loadStatusCounts()
  },
  mounted() {
    window.addEventListener('message', this.onChildMessage)
  },
  beforeUnmount() {
    window.removeEventListener('message', this.onChildMessage)
  },
  methods: {
    async getList() {
      this.loading = true
      try {
        const response = await listManageArticle({
          pageNum: this.queryParams.pageNum,
          pageSize: this.queryParams.pageSize,
          status: this.queryParams.status,
          title: this.queryParams.title || undefined,
          categoryId: this.queryParams.categoryId || undefined
        })
        this.articleList = response.rows || []
        this.total = response.total || 0
        this.selectedIds = []
      } finally {
        this.loading = false
      }
    },
    async loadStatusCounts() {
      try {
        const [all, published, draft] = await Promise.all([
          listManageArticle({ pageNum: 1, pageSize: 1, status: '' }),
          listManageArticle({ pageNum: 1, pageSize: 1, status: '0' }),
          listManageArticle({ pageNum: 1, pageSize: 1, status: '1' })
        ])
        this.statusCounts = {
          all: all.total || 0,
          published: published.total || 0,
          draft: draft.total || 0
        }
      } catch (error) {
        this.statusCounts = {
          all: this.total,
          published: this.total,
          draft: 0
        }
      }
    },
    getCategoryList() {
      listCategory().then(response => {
        this.categoryList = this.flattenCategories(response.data || [])
      }).catch(() => {})
    },
    flattenCategories(nodes) {
      return (nodes || []).reduce((result, node) => {
        result.push(node)
        if (node.children && node.children.length) {
          result.push(...this.flattenCategories(node.children))
        }
        return result
      }, [])
    },
    changeStatus(status) {
      this.queryParams.status = status
      this.handleQuery()
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.queryParams.title = ''
      this.queryParams.categoryId = null
      this.queryParams.status = this.status || ''
      this.queryParams.pageNum = 1
      this.getList()
    },
    toggleSelected(id, checked) {
      if (checked && !this.selectedIds.includes(id)) {
        this.selectedIds.push(id)
      } else if (!checked) {
        this.selectedIds = this.selectedIds.filter(item => item !== id)
      }
    },
    toggleAll(checked) {
      this.selectedIds = checked ? this.articleList.map(item => item.id) : []
    },
    openEditorWindow(id, statusIntent) {
      const location = id
        ? { name: 'BlogArticleEdit', params: { id } }
        : {
            name: 'BlogArticleCreate',
            query: statusIntent === '1' ? { status: '1' } : {}
          }
      window.open(adminRouteUrl(this.$router, location), '_blank')
    },
    openEditor(article) {
      this.openEditorWindow(article.id)
    },
    previewArticle(article) {
      if (article.status !== '0') {
        this.$modal.msgWarning('草稿需要发布后才能在前台预览')
        return
      }
      window.open(portalUrl(`/blog/article/${article.id}`), '_blank', 'noopener')
    },
    goMigration() {
      this.$router.push('/article_tool/migration')
    },
    handleDelete(row) {
      const ids = row ? row.id : this.selectedIds.join(',')
      if (!ids) return
      this.$modal.confirm(`确定删除选中的 ${row ? '这篇文章' : `${this.selectedIds.length} 篇文章`}吗？`).then(() => {
        return delArticle(ids)
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        this.getList()
        this.loadStatusCounts()
      }).catch(() => {})
    },
    handleExport() {
      this.download('blog/article/export', {
        ...this.queryParams,
        title: this.queryParams.title || undefined
      }, `article_${Date.now()}.xlsx`)
    },
    onChildMessage(event) {
      if (event.origin !== window.location.origin) return
      if (event.data && event.data.type === 'blog-article-saved') {
        this.getList()
        this.loadStatusCounts()
      }
    },
    getCategoryName(id) {
      const category = this.categoryList.find(item => item.id === id)
      return category ? category.name : ''
    },
    titleInitial(title) {
      return (title || '文').trim().slice(0, 1)
    },
    statusTone(status) {
      return status === '0' ? 'is-published' : 'is-draft'
    },
    formatNumber(value) {
      return Number(value || 0).toLocaleString('zh-CN')
    },
    formatDate(value) {
      if (!value) return '-'
      return String(value).slice(0, 10)
    }
  }
}
</script>

<style lang="scss" scoped>
.article-workspace {
  overflow-x: hidden;
  max-width: none;
  padding: 22px 22px 30px;
}

.article-toolbar {
  min-height: 58px;
}

.admin-chip-tabs button b {
  margin-left: 4px;
  color: #9aa8a3;
  font-size: 9px;
  font-weight: 500;
}

.admin-chip-tabs button.is-active b {
  color: #4f796b;
}

.category-filter {
  width: 150px;
}

.batch-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
  padding: 9px 13px;
  border: 1px solid #dbe8e2;
  border-radius: 7px;
  background: #f1f7f4;
  color: #60766e;
  font-size: 11px;

  b {
    color: #2f6f5e;
  }

  .danger-action {
    color: #b05f5f;
  }
}

.article-table-wrap {
  overflow: hidden;
  padding: 0;
}

.article-desktop-table {
  overflow-x: auto;
}

.article-table {
  width: 100%;
  min-width: 1040px;
  border-collapse: collapse;
  table-layout: fixed;

  th {
    height: 48px;
    padding: 0 12px;
    border-bottom: 1px solid #e8eeeb;
    background: #fafcfb;
    color: #74847e;
    font-size: 12px;
    font-weight: 600;
    text-align: left;
    white-space: nowrap;
  }

  td {
    padding: 15px 12px;
    border-bottom: 1px solid #edf1ef;
    vertical-align: middle;
  }

  tbody tr {
    transition: background .15s ease;

    &:hover {
      background: #fafcfb;
    }

    &:last-child td {
      border-bottom: 0;
    }
  }

  th:nth-child(2) { width: 44%; }
  th:nth-child(3) { width: 16%; }
  th:nth-child(4) { width: 9%; }
  th:nth-child(5) { width: 12%; }
  th:nth-child(6) { width: 12%; }
}

.select-cell {
  width: 40px;
  padding-right: 2px !important;
  text-align: center !important;

  input {
    accent-color: #2f6f5e;
  }
}

.action-cell {
  width: 96px;
  text-align: right !important;
  white-space: nowrap;
}

.article-main-cell {
  display: flex;
  align-items: center;
  gap: 11px;
  min-width: 0;
}

.article-cover {
  display: grid;
  width: 44px;
  height: 44px;
  flex-shrink: 0;
  place-items: center;
  overflow: hidden;
  border-radius: 7px;
  font-size: 16px;
  font-weight: 700;

  &.is-published { background: #eaf3ee; color: #2f6f5e; }
  &.is-draft { background: #fbf2e6; color: #9b6a2c; }

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }
}

.article-copy {
  min-width: 0;
  flex: 1;

  small {
    display: block;
    max-width: 100%;
    margin-top: 6px;
    overflow: hidden;
    color: #8a9a94;
    font-size: 12px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.article-title {
  display: block;
  max-width: 100%;
  padding: 0;
  overflow: hidden;
  border: 0;
  background: transparent;
  color: #344a42;
  font-size: 14px;
  font-weight: 600;
  text-align: left;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: pointer;

  &:hover {
    color: #2f6f5e;
  }
}

.taxonomy-cell {
  display: flex;
  align-items: flex-start;
  flex-direction: column;
  gap: 6px;
}

.category-pill,
.tag-pill,
.tag-more {
  display: inline-flex;
  align-items: center;
  max-width: 100%;
  min-height: 20px;
  padding: 2px 8px;
  overflow: hidden;
  border-radius: 10px;
  font-size: 11px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.category-pill {
  border: 1px solid #dbe8e2;
  background: #f1f7f4;
  color: #477565;
}

.tag-line {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.tag-pill {
  background: #f4f6f5;
  color: #7a8984;
}

.tag-more {
  color: #9aa8a3;
}

.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 9px;
  border-radius: 10px;
  font-size: 11px;
  white-space: nowrap;

  i {
    width: 5px;
    height: 5px;
    border-radius: 50%;
  }

  &.published {
    background: #edf4f0;
    color: #397664;
    i { background: #4b947e; }
  }
  &.draft {
    background: #fbf2e6;
    color: #9b6a2c;
    i { background: #c89044; }
  }
}

.metric-cell {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  color: #70827b;
  font-size: 12px;

  span {
    display: inline-flex;
    align-items: center;
    gap: 3px;
  }

  i {
    color: #9aaba5;
    font-size: 13px;
  }
}

.time-cell {
  color: #687b74;
  font-size: 12px;

  small {
    display: block;
    margin-top: 5px;
    color: #9aa8a3;
    font-size: 11px;
  }
}

.row-action {
  display: inline-grid;
  width: 28px;
  height: 28px;
  margin-left: 2px;
  place-items: center;
  border: 1px solid transparent;
  border-radius: 6px;
  background: transparent;
  color: #7b8c85;
  cursor: pointer;

  &:hover {
    border-color: #dbe6e1;
    background: #f4f8f6;
    color: #2f6f5e;
  }

  &.danger:hover {
    border-color: #f0d9d4;
    background: #fbf1ee;
    color: #b45f53;
  }
}

.admin-empty {
  i {
    display: block;
    margin-bottom: 8px;
    color: #b7c4bf;
    font-size: 28px;
  }
  p {
    margin: 0;
  }
}

.article-mobile-list {
  display: none;
}

.mobile-article-card {
  padding: 14px 0;
  border-bottom: 1px solid #edf1ef;
}

.mobile-card-top {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.mobile-title-copy {
  min-width: 0;
  flex: 1;

  strong,
  small {
    display: block;
  }
  strong {
    overflow: hidden;
    color: #344a42;
    font-size: 13px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  small {
    margin-top: 5px;
    overflow: hidden;
    color: #8a9a94;
    font-size: 10px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.mobile-card-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
  margin-top: 10px;
}

.mobile-card-meta {
  display: flex;
  align-items: center;
  gap: 13px;
  margin-top: 10px;
  color: #879690;
  font-size: 10px;

  button {
    margin-left: auto;
    padding: 0;
    border: 0;
    background: transparent;
    color: #2f6f5e;
    font-size: 11px;
    cursor: pointer;
  }
}

.muted {
  color: #9aa8a3;
  font-size: 11px;
}

:deep(.el-pagination) {
  justify-content: flex-end;
}

@media (max-width: 900px) {
  .article-desktop-table {
    display: none;
  }
  .article-mobile-list {
    display: block;
  }
  .article-table-wrap {
    padding: 0 14px;
  }
  .category-filter {
    width: 100%;
  }
  .admin-toolbar-right {
    flex-wrap: wrap;
  }
}

@media (max-width: 768px) {
  .article-workspace {
    padding: 16px 14px 28px;
  }
}
</style>
