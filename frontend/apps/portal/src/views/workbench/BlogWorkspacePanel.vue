<template>
  <section v-loading="loading" class="bw-panel">
    <header class="panel-head">
      <div class="head-copy">
        <span class="kicker">BLOG WORKSPACE</span>
        <h1>{{ pageTitle }}</h1>
        <p>{{ pageSubtitle }}</p>
      </div>
      <div class="head-actions">
        <button v-if="view === 'overview'" type="button" class="bw-btn ghost" @click="goArticles">
          <svg-icon icon-class="ph-files" />
          文章库
        </button>
        <button v-else-if="view !== 'taxonomy'" type="button" class="bw-btn ghost" @click="goOverview">
          <svg-icon icon-class="ph-squares-four" />
          返回总览
        </button>
        <button v-else type="button" class="bw-btn ghost" @click="goArticles">
          <svg-icon icon-class="ph-files" />
          查看文章
        </button>
        <button type="button" class="bw-btn primary" @click="createArticle(view === 'drafts')">
          <i class="el-icon-plus"></i>
          {{ view === 'drafts' ? '新建草稿' : '写新文章' }}
        </button>
      </div>
    </header>

    <div v-if="loadError" class="state-panel error-state">
      <div class="state-title">内容暂时没有加载出来</div>
      <p>可能是登录状态失效或后端服务未启动。</p>
      <button type="button" class="bw-btn ghost" @click="loadCurrentView">重新加载</button>
    </div>

    <div v-else-if="view === 'overview'" class="panel-body overview-body">
      <div class="stat-grid">
        <div class="stat-item">
          <span class="stat-label">已发布</span>
          <strong>{{ publishedCount }}</strong>
          <small>公开可阅读</small>
        </div>
        <div class="stat-item warm">
          <span class="stat-label">草稿</span>
          <strong>{{ stats.draftCount || 0 }}</strong>
          <small>等待继续</small>
        </div>
        <div class="stat-item">
          <span class="stat-label">总浏览</span>
          <strong>{{ stats.viewCount || 0 }}</strong>
          <small>全部文章</small>
        </div>
        <div class="stat-item">
          <span class="stat-label">获赞</span>
          <strong>{{ stats.likeCount || 0 }}</strong>
          <small>全部文章</small>
        </div>
        <div class="stat-item cool">
          <span class="stat-label">标签</span>
          <strong>{{ stats.tagCount || 0 }}</strong>
          <small>内容主题</small>
        </div>
      </div>

      <div class="overview-grid">
        <section class="content-section recent-section">
          <div class="section-head">
            <div>
              <h2>最近文章</h2>
              <span>共 {{ stats.articleCount || 0 }} 篇内容</span>
            </div>
            <button type="button" class="text-link" @click="goArticles">
              查看全部
              <i class="el-icon-arrow-right"></i>
            </button>
          </div>

          <ul v-if="recentArticles.length" class="article-list article-card-list">
            <li
              v-for="article in recentArticles"
              :key="article.id"
              class="article-row"
              @click="openArticle(article)"
            >
              <div class="article-main">
                <div class="article-title-line">
                  <button type="button" class="article-title" @click.stop="openArticle(article)">
                    {{ article.title }}
                  </button>
                  <span class="status-pill" :class="statusClass(article)">{{ statusText(article) }}</span>
                </div>
                <p class="article-summary">{{ article.summary || '暂无摘要' }}</p>
                <div class="article-meta">
                  <span>
                    <i class="el-icon-collection-tag"></i>
                    {{ categoryName(article) }}
                  </span>
                  <span>
                    <i class="el-icon-time"></i>
                    {{ formatTime(article.updateTime || article.createTime) }}
                  </span>
                  <span>
                    <i class="el-icon-view"></i>
                    {{ article.viewCount || 0 }}
                  </span>
                </div>
              </div>
              <div class="row-actions">
                <button type="button" class="row-action" @click.stop="editArticle(article.id)">
                  <i class="el-icon-edit-outline"></i>
                  {{ article.status === '1' ? '继续写' : '编辑' }}
                </button>
                <button
                  v-if="article.status !== '1'"
                  type="button"
                  class="row-action muted"
                  @click.stop="openArticleDetail(article.id)"
                >
                  <i class="el-icon-view"></i>
                  查看
                </button>
              </div>
            </li>
          </ul>

          <div v-else class="empty-state">
            <div class="empty-mark"><svg-icon icon-class="ph-note-pencil" /></div>
            <div class="empty-title">还没有文章</div>
            <p>从第一篇开始，把零散的想法整理成可以长期维护的内容。</p>
            <button type="button" class="bw-btn primary" @click="createArticle(false)">
              <i class="el-icon-plus"></i>
              写第一篇
            </button>
          </div>
        </section>

        <aside class="overview-aside">
          <section class="content-section side-section">
            <div class="section-head compact">
              <div>
                <h2>待完成</h2>
                <span>{{ stats.draftCount || 0 }} 篇草稿</span>
              </div>
              <button type="button" class="text-link" @click="goDrafts">全部</button>
            </div>
            <ul v-if="draftArticles.length" class="draft-list">
              <li v-for="article in draftArticles" :key="article.id">
                <button type="button" class="draft-title" @click="editArticle(article.id)">
                  {{ article.title }}
                </button>
                <span>{{ formatShortDate(article.updateTime || article.createTime) }}</span>
              </li>
            </ul>
            <div v-else class="side-empty">没有待完成的草稿</div>
          </section>

          <section class="content-section side-section">
            <div class="section-head compact">
              <div>
                <h2>内容结构</h2>
                <span>已发布文章</span>
              </div>
              <button type="button" class="text-link" @click="goTaxonomy">查看</button>
            </div>
            <div v-if="topCategories.length" class="category-bars">
              <div v-for="category in topCategories" :key="category.categoryId || category.id" class="category-bar">
                <div class="bar-label">
                  <span>{{ category.name || category.categoryName }}</span>
                  <b>{{ category.articleCount || 0 }}</b>
                </div>
                <div class="bar-track">
                  <span :style="{ width: categoryWidth(category) }"></span>
                </div>
              </div>
            </div>
            <div v-else class="side-empty">发布文章后会在这里形成分类分布</div>
            <div v-if="topTags.length" class="tag-cloud">
              <span v-for="tag in topTags" :key="tag.id || tag.name" class="tag-chip">
                {{ tag.name }}
                <b>{{ tag.articleCount || 0 }}</b>
              </span>
            </div>
          </section>
        </aside>
      </div>
    </div>

    <div v-else-if="view === 'taxonomy'" class="panel-body taxonomy-body">
      <div class="taxonomy-grid">
        <section class="content-section taxonomy-section">
          <div class="section-head">
            <div>
              <h2>分类分布</h2>
              <span>{{ categories.length }} 个分类正在承载公开内容</span>
            </div>
          </div>
          <div v-if="categories.length" class="taxonomy-list">
            <div
              v-for="category in categories"
              :key="category.categoryId || category.id || category.name"
              class="taxonomy-row"
            >
              <div class="taxonomy-name">
                <i class="el-icon-folder"></i>
                <span>{{ category.name || category.categoryName }}</span>
              </div>
              <div class="taxonomy-track">
                <span :style="{ width: categoryWidth(category) }"></span>
              </div>
              <b>{{ category.articleCount || 0 }} 篇</b>
            </div>
          </div>
          <div v-else class="empty-state small">
            <div class="empty-title">还没有分类数据</div>
            <p>发布文章并设置分类后，这里会自动汇总。</p>
          </div>
        </section>

        <section class="content-section taxonomy-section">
          <div class="section-head">
            <div>
              <h2>标签主题</h2>
              <span>{{ tags.length }} 个标签用于组织内容</span>
            </div>
          </div>
          <div v-if="tags.length" class="taxonomy-tags">
            <div v-for="tag in tags" :key="tag.id || tag.name" class="taxonomy-tag">
              <span>{{ tag.name }}</span>
              <b>{{ tag.articleCount || 0 }}</b>
            </div>
          </div>
          <div v-else class="empty-state small">
            <div class="empty-title">还没有标签数据</div>
            <p>给文章添加标签后，这里会自动汇总主题。</p>
          </div>
        </section>
      </div>
    </div>

    <div v-else class="panel-body articles-body">
      <div class="list-toolbar">
        <div class="toolbar-primary">
          <div v-if="view === 'articles'" class="filter-tabs" role="group" aria-label="文章状态">
            <button
              v-for="option in statusOptions"
              :key="option.value"
              type="button"
              :class="{ active: filterStatus === option.value }"
              @click="setFilter(option.value)"
            >
              {{ option.label }}
            </button>
          </div>
          <div v-else class="draft-hint">
            <i class="el-icon-edit-outline"></i>
            草稿不会出现在公开页面
          </div>
          <div v-if="view === 'articles' && selectedArticleIds.length" class="selection-bar">
            <span>已选 {{ selectedArticleIds.length }} 篇</span>
            <button type="button" @click="openBulkMoveDialog">
              <i class="el-icon-folder-opened"></i>
              移动
            </button>
            <button type="button" class="muted" @click="clearSelection">取消选择</button>
          </div>
        </div>
        <span class="list-count">共 {{ articleTotal }} 篇</span>
      </div>

      <div v-if="view === 'articles'" class="article-scope-bar">
        <div class="folder-breadcrumb">
          <button type="button" @click="goFolder(null)">文章库</button>
          <template v-if="currentFolderId != null">
            <i class="el-icon-arrow-right"></i>
            <span>{{ currentFolderLabel }}</span>
          </template>
        </div>
        <div class="scope-controls">
          <div v-if="currentFolderId != null && currentFolderId > 0" class="scope-depth-switch" role="group" aria-label="文件夹范围">
            <button
              type="button"
              :class="{ active: includeChildren }"
              @click="setIncludeChildren(true)"
            >
              含子级
            </button>
            <button
              type="button"
              :class="{ active: !includeChildren }"
              @click="setIncludeChildren(false)"
            >
              当前层
            </button>
          </div>
          <el-select
            :value="folderScopeValue"
            class="folder-scope-select"
            size="small"
            @change="goFolder"
          >
            <el-option label="全部文章" :value="'all'" />
            <el-option label="未归档" :value="'0'" />
            <el-option
              v-for="folder in folderRows"
              :key="folder.id"
              :label="folder.label"
              :value="String(folder.id)"
            />
          </el-select>
          <el-input
            v-model="keyword"
            class="article-search"
            size="small"
            clearable
            prefix-icon="el-icon-search"
            placeholder="搜索标题或摘要"
            @keyup.enter="applyKeyword"
            @clear="applyKeyword"
          />
        </div>
      </div>

      <ul v-if="articleList.length" class="article-list article-card-list">
        <li
          v-for="article in articleList"
          :key="article.id"
          class="article-row"
          :class="{
            selected: isArticleSelected(article.id),
            dragging: isArticleDragging(article.id)
          }"
          :draggable="view === 'articles'"
          @click="openArticle(article)"
          @dragstart="onArticleDragStart($event, article)"
          @dragend="onArticleDragEnd"
        >
          <el-checkbox
            v-if="view === 'articles'"
            class="row-select"
            :value="isArticleSelected(article.id)"
            @change="toggleArticleSelection(article.id, $event)"
            @click.stop
          />
          <div class="article-main">
            <div class="article-title-line">
              <i
                v-if="view === 'articles'"
                class="el-icon-rank article-drag-handle"
                title="拖动到左侧文件夹"
                draggable="true"
                @dragstart.stop="onArticleDragStart($event, article)"
                @dragend.stop="onArticleDragEnd"
              ></i>
              <button type="button" class="article-title" @click.stop="openArticle(article)">
                {{ article.title }}
              </button>
              <span class="status-pill" :class="statusClass(article)">{{ statusText(article) }}</span>
            </div>
            <p class="article-summary">{{ article.summary || '暂无摘要' }}</p>
            <div class="article-meta">
              <span>
                <i class="el-icon-collection-tag"></i>
                {{ categoryName(article) }}
              </span>
                  <span>
                    <i class="el-icon-folder"></i>
                    {{ article.folderName || '未归档' }}
                  </span>
              <span>
                <i class="el-icon-time"></i>
                创建于 {{ formatTime(article.createTime) }}
              </span>
            </div>
          </div>
          <div class="article-numbers">
            <span><b>{{ article.viewCount || 0 }}</b>浏览</span>
            <span><b>{{ article.likeCount || 0 }}</b>获赞</span>
            <span><b>{{ article.commentCount || 0 }}</b>评论</span>
          </div>
          <div class="row-actions">
            <button type="button" class="row-action" @click.stop="openMoveDialog(article)">
              <i class="el-icon-folder-opened"></i>
              移动
            </button>
            <button type="button" class="row-action" @click.stop="editArticle(article.id)">
              <i class="el-icon-edit-outline"></i>
              {{ article.status === '1' ? '继续写' : '编辑' }}
            </button>
            <button
              v-if="article.status !== '1'"
              type="button"
              class="row-action muted"
              @click.stop="openArticleDetail(article.id)"
            >
              <i class="el-icon-view"></i>
              查看
            </button>
          </div>
        </li>
      </ul>

      <div v-else class="empty-state">
        <div class="empty-mark"><svg-icon icon-class="ph-files" /></div>
        <div class="empty-title">{{ view === 'drafts' ? '草稿箱是空的' : '没有符合条件的文章' }}</div>
        <p>{{ view === 'drafts' ? '未完成的文章会安全保存在这里。' : '换一个状态筛选，或者开始写一篇新文章。' }}</p>
        <button type="button" class="bw-btn primary" @click="createArticle(view === 'drafts')">
          <i class="el-icon-plus"></i>
          {{ view === 'drafts' ? '新建草稿' : '写新文章' }}
        </button>
      </div>

      <div v-if="articleTotal > queryParams.pageSize" class="pager">
        <el-pagination
          background
          v-model:current-page="queryParams.pageNum"
          :page-size="queryParams.pageSize"
          :total="articleTotal"
          layout="prev, pager, next"
          @current-change="loadArticleList"
        />
      </div>
    </div>

    <el-dialog
      title="移动文章"
      v-model="moveDialog.visible"
      width="420px"
      append-to-body
      @closed="resetMoveDialog"
    >
      <div class="move-dialog-note">
        将 {{ moveDialog.ids.length }} 篇文章移动到：
      </div>
      <el-select v-model="moveDialog.folderId" class="move-folder-select" filterable>
        <el-option label="未归档" :value="0" />
        <el-option
          v-for="folder in folderRows"
          :key="folder.id"
          :label="folder.label"
          :value="folder.id"
        />
      </el-select>
      <template #footer><span class="dialog-footer">
        <el-button size="small" @click="moveDialog.visible = false">取消</el-button>
        <el-button size="small" type="primary" :loading="moveDialog.saving" @click="submitMove">
          移动
        </el-button>
      </span></template>
    </el-dialog>
  </section>
</template>

<script>
import { getMyArticles, getUserProfile, moveArticles } from '@shared/api/blog_article/article'
import { folderPathText } from '@shared/utils/articleFolder'
import { isAdminOrigin, portalAdminUrl } from '@/utils/appUrls'

const ARTICLE_DRAG_TYPE = 'application/x-blog-article-ids'
const ARTICLE_FOLDER_DRAG_TYPE = 'application/x-blog-article-source-folder'

export default {
  name: 'BlogWorkspacePanel',
  props: {
    folders: {
      type: Array,
      default: () => []
    },
    folderRows: {
      type: Array,
      default: () => []
    },
    allCount: {
      type: Number,
      default: 0
    },
    unfiledCount: {
      type: Number,
      default: 0
    },
    refreshToken: {
      type: Number,
      default: 0
    }
  },
  data() {
    return {
      loading: false,
      loadError: false,
      profile: {
        statistics: {},
        categories: [],
        tags: []
      },
      recentArticles: [],
      draftArticles: [],
      articleList: [],
      articleTotal: 0,
      selectedArticleIds: [],
      draggingArticleIds: [],
      keyword: '',
      includeChildren: true,
      filterStatus: 'all',
      moveDialog: {
        visible: false,
        saving: false,
        ids: [],
        folderId: 0
      },
      queryParams: {
        pageNum: 1,
        pageSize: 8,
        status: null
      },
      statusOptions: [
        { value: 'all', label: '全部' },
        { value: '0', label: '已发布' },
        { value: '1', label: '草稿' }
      ]
    }
  },
  computed: {
    view() {
      return (this.$route.meta && this.$route.meta.workspaceView) || 'overview'
    },
    pageTitle() {
      if (this.view === 'articles') return this.currentFolderId == null ? '文章库' : this.currentFolderLabel
      if (this.view === 'drafts') return '草稿箱'
      if (this.view === 'taxonomy') return '内容结构'
      return '博客文章'
    },
    pageSubtitle() {
      if (this.view === 'articles') {
        if (this.currentFolderId == null) return '按私有文件夹整理文章，公开分类和标签保持独立。'
        return this.currentFolderPath
      }
      if (this.view === 'drafts') return '把未完成的想法留在这里，之后再继续。'
      if (this.view === 'taxonomy') return '从分类和标签两个角度检查公开内容的组织方式。'
      return '写作、整理和发布，从一个安静的内容工作台开始。'
    },
    stats() {
      return this.profile.statistics || {}
    },
    publishedCount() {
      return Math.max(0, Number(this.stats.articleCount || 0) - Number(this.stats.draftCount || 0))
    },
    categories() {
      return this.profile.categories || []
    },
    tags() {
      return this.profile.tags || []
    },
    topCategories() {
      return this.categories.slice(0, 5)
    },
    topTags() {
      return this.tags.slice(0, 8)
    },
    currentFolderId() {
      const value = this.$route.query.folderId
      if (value === undefined || value === '') return null
      const folderId = Number(value)
      return Number.isFinite(folderId) ? folderId : null
    },
    currentFolder() {
      if (this.currentFolderId == null || this.currentFolderId <= 0) return null
      return this.folderRows.find(folder => String(folder.id) === String(this.currentFolderId)) || null
    },
    currentFolderLabel() {
      if (this.currentFolderId === 0) return '未归档'
      return this.currentFolder ? this.currentFolder.name : '未知文件夹'
    },
    currentFolderPath() {
      if (this.currentFolderId === 0) return '没有归入任何私有文件夹的文章。'
      return this.currentFolder ? folderPathText(this.currentFolder) : '文件夹可能已被删除。'
    },
    folderScopeValue() {
      return this.currentFolderId == null ? 'all' : String(this.currentFolderId)
    },
    categoryMax() {
      return Math.max(1, ...this.categories.map(item => Number(item.articleCount || 0)))
    }
  },
  watch: {
    loggedIn(val) {
      if (val) this.loadCurrentView()
    },
    $route(to, from) {
      if (to.name && String(to.name).indexOf('BlogWorkbench') === 0) {
        if (!from.meta || from.meta.workspaceView !== to.meta.workspaceView) {
          this.queryParams.pageNum = 1
          this.selectedArticleIds = []
          if (to.meta.workspaceView === 'articles') {
            this.filterStatus = 'all'
          }
        }
        this.loadCurrentView()
      }
    },
    refreshToken() {
      if (this.view === 'articles' || this.view === 'drafts') {
        this.loadArticleList()
      }
    }
  },
  created() {
    if (this.$store.state.user.token) {
      this.loadCurrentView()
    }
  },
  mounted() {
    window.addEventListener('message', this.onChildMessage)
  },
  beforeUnmount() {
    window.removeEventListener('message', this.onChildMessage)
  },
  methods: {
    loadCurrentView() {
      if (this.view === 'articles' || this.view === 'drafts') {
        this.loadArticleList()
      } else if (this.view === 'taxonomy') {
        this.loadProfile()
      } else {
        this.loadOverview()
      }
    },
    async loadOverview() {
      this.loading = true
      this.loadError = false
      try {
        const [profileRes, recentRes, draftRes] = await Promise.all([
          getUserProfile(),
          getMyArticles({ pageNum: 1, pageSize: 6 }),
          getMyArticles({ pageNum: 1, pageSize: 4, status: '1' })
        ])
        this.applyProfile(profileRes)
        this.recentArticles = recentRes.rows || []
        this.draftArticles = draftRes.rows || []
      } catch (error) {
        console.error('加载博客工作台总览失败:', error)
        this.loadError = true
      } finally {
        this.loading = false
      }
    },
    async loadProfile() {
      this.loading = true
      this.loadError = false
      try {
        const res = await getUserProfile()
        this.applyProfile(res)
      } catch (error) {
        console.error('加载内容结构失败:', error)
        this.loadError = true
      } finally {
        this.loading = false
      }
    },
    async loadArticleList() {
      this.loading = true
      this.loadError = false
      try {
        const status = this.view === 'drafts'
          ? '1'
          : (this.filterStatus === 'all' ? null : this.filterStatus)
        const [listRes, profileRes] = await Promise.all([
          getMyArticles({
            pageNum: this.queryParams.pageNum,
            pageSize: this.queryParams.pageSize,
            status,
            folderId: this.currentFolderId == null ? undefined : this.currentFolderId,
            includeChildren: this.includeChildren,
            keyword: this.keyword.trim() || undefined
          }),
          this.profile.statistics && this.profile.statistics.articleCount != null
            ? Promise.resolve(null)
            : getUserProfile()
        ])
        this.articleList = listRes.rows || []
        this.articleTotal = Number(listRes.total || 0)
        const visibleIds = new Set(this.articleList.map(article => String(article.id)))
        this.selectedArticleIds = this.selectedArticleIds.filter(id => visibleIds.has(String(id)))
        if (profileRes) this.applyProfile(profileRes)
      } catch (error) {
        console.error('加载文章列表失败:', error)
        this.articleList = []
        this.articleTotal = 0
        this.loadError = true
      } finally {
        this.loading = false
      }
    },
    applyProfile(res) {
      const data = (res && (res.data || res)) || {}
      this.profile = {
        statistics: data.statistics || {},
        categories: data.categories || [],
        tags: data.tags || []
      }
    },
    setFilter(status) {
      if (this.filterStatus === status) return
      this.filterStatus = status
      this.queryParams.pageNum = 1
      this.loadArticleList()
    },
    createArticle(asDraft = false) {
      const query = new URLSearchParams()
      if (asDraft) query.set('status', '1')
      if (this.currentFolderId != null && this.currentFolderId > 0) {
        query.set('folderId', String(this.currentFolderId))
      }
      const search = query.toString()
      const url = portalAdminUrl(`/blog-manage/articles/create${search ? `?${search}` : ''}`)
      window.open(url, '_blank')
    },
    editArticle(id) {
      if (!id) return
      window.open(portalAdminUrl(`/blog-manage/articles/${id}/edit`), '_blank')
    },
    openArticle(article) {
      if (!article || !article.id) return
      if (article.status === '1') {
        this.editArticle(article.id)
        return
      }
      this.openArticleDetail(article.id)
    },
    openArticleDetail(id) {
      if (!id) return
      const target = this.$router.resolve({
        name: 'ArticleDetail',
        params: { id }
      })
      window.open(target.href, '_blank', 'noopener')
    },
    goOverview() {
      this.$router.push({ name: 'BlogWorkbenchOverview' }).catch(() => {})
    },
    goArticles() {
      this.$router.push({ name: 'BlogWorkbenchArticles' }).catch(() => {})
    },
    goDrafts() {
      this.$router.push({ name: 'BlogWorkbenchDrafts' }).catch(() => {})
    },
    goTaxonomy() {
      this.$router.push({ name: 'BlogWorkbenchTaxonomy' }).catch(() => {})
    },
    goFolder(value) {
      const query = { ...this.$route.query }
      if (value === 'all' || value == null || value === '') {
        delete query.folderId
      } else {
        query.folderId = String(value)
      }
      this.$router.push({
        name: 'BlogWorkbenchArticles',
        query
      }).catch(() => {})
    },
    applyKeyword() {
      this.queryParams.pageNum = 1
      this.loadArticleList()
    },
    setIncludeChildren(value) {
      if (this.includeChildren === value) return
      this.includeChildren = value
      this.queryParams.pageNum = 1
      this.loadArticleList()
    },
    isArticleSelected(id) {
      return this.selectedArticleIds.some(item => String(item) === String(id))
    },
    toggleArticleSelection(id, checked) {
      if (checked) {
        if (!this.isArticleSelected(id)) this.selectedArticleIds.push(id)
      } else {
        this.selectedArticleIds = this.selectedArticleIds.filter(item => String(item) !== String(id))
      }
    },
    clearSelection() {
      this.selectedArticleIds = []
    },
    isArticleDragging(id) {
      return this.draggingArticleIds.some(item => String(item) === String(id))
    },
    onArticleDragStart(event, article) {
      if (!event.dataTransfer || !article || this.view !== 'articles') return
      const ids = this.isArticleSelected(article.id)
        ? this.selectedArticleIds
        : [article.id]
      const draggedArticles = this.articleList.filter(item => {
        return ids.some(id => String(id) === String(item.id))
      })
      const sourceFolders = new Set(
        draggedArticles.map(item => String(item.folderId || 0))
      )
      this.draggingArticleIds = ids
      event.dataTransfer.effectAllowed = 'move'
      event.dataTransfer.setData(ARTICLE_DRAG_TYPE, ids.join(','))
      if (sourceFolders.size === 1) {
        event.dataTransfer.setData(ARTICLE_FOLDER_DRAG_TYPE, [...sourceFolders][0])
      }
      event.dataTransfer.setData('text/plain', 'articles:' + ids.join(','))
    },
    onArticleDragEnd() {
      this.draggingArticleIds = []
    },
    openMoveDialog(article) {
      if (!article || !article.id) return
      this.moveDialog.ids = [article.id]
      this.moveDialog.folderId = article.folderId || 0
      this.moveDialog.visible = true
    },
    openBulkMoveDialog() {
      if (!this.selectedArticleIds.length) return
      this.moveDialog.ids = [...this.selectedArticleIds]
      this.moveDialog.folderId = 0
      this.moveDialog.visible = true
    },
    async submitMove() {
      if (!this.moveDialog.ids.length) return
      this.moveDialog.saving = true
      try {
        const res = await moveArticles({
          ids: this.moveDialog.ids,
          folderId: this.moveDialog.folderId
        })
        if (res.code === 200) {
          this.$modal.msgSuccess(res.msg || '文章已移动')
          this.moveDialog.visible = false
          this.clearSelection()
          this.$emit('refresh-folders')
          await this.loadArticleList()
        }
      } finally {
        this.moveDialog.saving = false
      }
    },
    resetMoveDialog() {
      this.moveDialog.saving = false
      this.moveDialog.ids = []
      this.moveDialog.folderId = 0
    },
    categoryName(article) {
      if (article.categoryName) return article.categoryName
      const category = this.categories.find(item => {
        const id = item.categoryId != null ? item.categoryId : item.id
        return String(id) === String(article.categoryId)
      })
      return category ? (category.name || category.categoryName) : '未分类'
    },
    categoryWidth(category) {
      const count = Number(category.articleCount || 0)
      return Math.max(8, Math.round((count / this.categoryMax) * 100)) + '%'
    },
    statusText(article) {
      return article.status === '1' ? '草稿' : '已发布'
    },
    statusClass(article) {
      return article.status === '1' ? 'draft' : 'published'
    },
    formatTime(value) {
      if (!value) return '-'
      return String(value).replace('T', ' ').slice(0, 16)
    },
    formatShortDate(value) {
      if (!value) return '-'
      return String(value).replace('T', ' ').slice(5, 10)
    },
    onChildMessage(event) {
      if (!isAdminOrigin(event.origin)) return
      if (event.data && event.data.type === 'blog-article-saved') {
        this.loadCurrentView()
        this.$emit('refresh-folders')
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.bw-panel {
  @include wb-pane;
  min-height: calc(100vh - 56px);
  padding: 0;
  overflow: hidden;
  border-radius: 8px;
  color: $gk-text-main;
  font-family: $blog-font-body;
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 28px;
  padding: 28px 30px 24px;
  border-bottom: 1px solid $gk-glass-border;
}

.head-copy {
  min-width: 0;

  h1 {
    margin: 4px 0 7px;
    font-family: $blog-font-wenkai;
    font-size: 29px;
    line-height: 1.25;
    letter-spacing: 1px;
  }

  p {
    margin: 0;
    color: $gk-text-soft;
    font-size: 14px;
    line-height: 1.7;
  }
}

.kicker {
  color: $gk-accent-coral;
  font-family: $blog-font-mono;
  font-size: 10px;
  letter-spacing: 2px;
}

.head-actions {
  display: flex;
  flex-shrink: 0;
  gap: 9px;
}

.bw-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  min-height: 38px;
  padding: 0 16px;
  border: 1px solid transparent;
  border-radius: 8px;
  font-family: inherit;
  font-size: 14px;
  cursor: pointer;
  transition: transform 0.16s ease, background 0.16s ease, border-color 0.16s ease;

  .svg-icon {
    width: 16px;
    height: 16px;
  }

  &.primary {
    background: $gk-accent-blue;
    color: #fff;
    box-shadow: 0 6px 16px rgba(74, 124, 116, 0.2);

    &:hover {
      background: #3d6b64;
      transform: translateY(-1px);
    }
  }

  &.ghost {
    border-color: $gk-glass-border;
    background: rgba(255, 255, 255, 0.48);
    color: $gk-text-soft;

    &:hover {
      background: rgba(255, 255, 255, 0.78);
      color: $gk-accent-blue;
    }
  }
}

.panel-body {
  padding: 25px 30px 32px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 24px;
}

.stat-item {
  min-width: 0;
  padding: 17px 17px 15px;
  border: 1px solid rgba(74, 124, 116, 0.13);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.4);

  &.warm {
    border-color: rgba(200, 121, 75, 0.18);
    background: rgba(200, 121, 75, 0.065);

    strong {
      color: $gk-accent-coral;
    }
  }

  &.cool {
    border-color: rgba(122, 140, 160, 0.2);
    background: rgba(122, 140, 160, 0.07);
  }

  strong {
    display: block;
    margin: 8px 0 4px;
    font-family: $blog-font-mono;
    font-size: 26px;
    line-height: 1;
    color: $gk-text-main;
  }

  small {
    color: $gk-text-soft;
    font-size: 11px;
  }
}

.stat-label {
  color: $gk-text-soft;
  font-size: 12px;
  letter-spacing: 1px;
}

.overview-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.7fr) minmax(280px, 0.9fr);
  gap: 22px;
  align-items: start;
}

.content-section {
  min-width: 0;
  border-top: 2px solid rgba(74, 124, 116, 0.42);
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  padding: 15px 0 14px;
  border-bottom: 1px solid $gk-glass-border;

  &.compact {
    padding-top: 13px;
  }

  h2 {
    display: inline;
    margin: 0;
    font-family: $blog-font-wenkai;
    font-size: 18px;
    letter-spacing: 0.5px;
  }

  span {
    margin-left: 8px;
    color: $gk-text-soft;
    font-size: 12px;
  }
}

.text-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 0;
  border: 0;
  background: transparent;
  color: $gk-accent-blue;
  font-family: inherit;
  font-size: 12px;
  cursor: pointer;

  &:hover {
    color: #3d6b64;
  }
}

.article-list {
  margin: 0;
  padding: 0;
  list-style: none;
}

.article-row {
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 18px 0;
  border-bottom: 1px solid rgba(74, 124, 116, 0.12);

  &:last-child {
    border-bottom: 0;
  }

  &:hover .article-title {
    color: $gk-accent-blue;
  }

  &.dragging {
    opacity: 0.45;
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

.article-drag-handle {
  flex-shrink: 0;
  color: rgba(74, 124, 116, 0.46);
  font-size: 14px;
  cursor: grab;
}

.article-title {
  min-width: 0;
  max-width: 100%;
  padding: 0;
  overflow: hidden;
  border: 0;
  background: transparent;
  color: $gk-text-main;
  font-family: inherit;
  font-size: 15px;
  font-weight: 700;
  line-height: 1.5;
  text-align: left;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: pointer;
  transition: color 0.16s ease;
}

.status-pill {
  flex-shrink: 0;
  padding: 2px 7px;
  border: 1px solid rgba(74, 124, 116, 0.16);
  border-radius: 999px;
  font-size: 10px;
  line-height: 1.5;

  &.published {
    background: rgba(74, 124, 116, 0.09);
    color: $gk-accent-blue;
  }

  &.draft {
    border-color: rgba(200, 121, 75, 0.2);
    background: rgba(200, 121, 75, 0.09);
    color: $gk-accent-coral;
  }
}

.article-summary {
  margin: 5px 0 8px;
  overflow: hidden;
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

  &.muted {
    color: $gk-text-soft;
  }
}

.overview-aside {
  display: grid;
  gap: 24px;
}

.draft-list {
  margin: 0;
  padding: 0;
  list-style: none;

  li {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 12px 0;
    border-bottom: 1px dashed rgba(74, 124, 116, 0.15);

    &:last-child {
      border-bottom: 0;
    }

    > span {
      flex-shrink: 0;
      color: $gk-text-soft;
      font-family: $blog-font-mono;
      font-size: 10px;
    }
  }
}

.draft-title {
  min-width: 0;
  overflow: hidden;
  padding: 0;
  border: 0;
  background: transparent;
  color: $gk-text-main;
  font-family: inherit;
  font-size: 13px;
  text-align: left;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: pointer;

  &:hover {
    color: $gk-accent-blue;
  }
}

.side-empty {
  padding: 18px 0 8px;
  color: $gk-text-soft;
  font-size: 12px;
}

.category-bars {
  display: grid;
  gap: 12px;
  padding: 15px 0 4px;
}

.bar-label {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 5px;
  color: $gk-text-soft;
  font-size: 12px;

  b {
    color: $gk-text-main;
    font-family: $blog-font-mono;
    font-size: 11px;
  }
}

.bar-track,
.taxonomy-track {
  height: 4px;
  overflow: hidden;
  border-radius: 999px;
  background: rgba(74, 124, 116, 0.1);

  span {
    display: block;
    height: 100%;
    border-radius: inherit;
    background: $gk-accent-blue;
  }
}

.tag-cloud {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  padding-top: 15px;
}

.tag-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 8px;
  border: 1px solid rgba(122, 140, 160, 0.17);
  border-radius: 999px;
  background: rgba(122, 140, 160, 0.065);
  color: $gk-text-soft;
  font-size: 11px;

  b {
    color: $gk-accent-lavender;
    font-family: $blog-font-mono;
    font-size: 10px;
  }
}

.taxonomy-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(0, 0.85fr);
  gap: 28px;
}

.taxonomy-list {
  padding-top: 5px;
}

.taxonomy-row {
  display: grid;
  grid-template-columns: minmax(130px, 0.8fr) minmax(100px, 1fr) 48px;
  align-items: center;
  gap: 16px;
  min-height: 48px;
  border-bottom: 1px solid rgba(74, 124, 116, 0.1);

  > b {
    color: $gk-text-soft;
    font-family: $blog-font-mono;
    font-size: 11px;
    font-weight: 500;
    text-align: right;
  }
}

.taxonomy-name {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  color: $gk-text-main;
  font-size: 13px;

  span {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  i {
    color: $gk-accent-blue;
  }
}

.taxonomy-tags {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 9px;
  padding-top: 15px;
}

.taxonomy-tag {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  min-width: 0;
  padding: 10px 11px;
  border: 1px solid rgba(122, 140, 160, 0.16);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.32);
  color: $gk-text-main;
  font-size: 12px;

  span {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  b {
    flex-shrink: 0;
    color: $gk-accent-lavender;
    font-family: $blog-font-mono;
    font-size: 10px;
  }
}

.list-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  min-height: 38px;
  margin-bottom: 6px;
}

.toolbar-primary {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  min-width: 0;
}

.filter-tabs {
  display: inline-flex;
  padding: 3px;
  border: 1px solid rgba(74, 124, 116, 0.14);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.32);

  button {
    min-height: 29px;
    padding: 0 12px;
    border: 0;
    border-radius: 6px;
    background: transparent;
    color: $gk-text-soft;
    font-family: inherit;
    font-size: 12px;
    cursor: pointer;

    &:hover {
      color: $gk-accent-blue;
    }

    &.active {
      background: rgba(74, 124, 116, 0.14);
      color: $gk-accent-blue;
      font-weight: 600;
    }
  }
}

.selection-bar {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding-left: 12px;
  border-left: 1px solid rgba(74, 124, 116, 0.16);
  color: $gk-text-soft;
  font-size: 12px;

  button {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 0;
    border: 0;
    background: transparent;
    color: $gk-accent-blue;
    font-family: inherit;
    font-size: 12px;
    cursor: pointer;

    &.muted {
      color: $gk-text-soft;
    }
  }
}

.article-scope-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 4px;
  padding: 10px 12px;
  border: 1px solid rgba(74, 124, 116, 0.12);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.26);
}

.folder-breadcrumb {
  display: flex;
  align-items: center;
  min-width: 0;
  gap: 6px;
  color: $gk-text-soft;
  font-size: 12px;

  button {
    padding: 0;
    border: 0;
    background: transparent;
    color: $gk-accent-blue;
    font-family: inherit;
    font-size: 12px;
    cursor: pointer;
  }

  span {
    overflow: hidden;
    color: $gk-text-main;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.scope-controls {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  gap: 8px;
}

.scope-depth-switch {
  display: inline-flex;
  padding: 3px;
  border: 1px solid rgba(74, 124, 116, 0.14);
  border-radius: 7px;
  background: rgba(255, 255, 255, 0.28);

  button {
    min-height: 25px;
    padding: 0 8px;
    border: 0;
    border-radius: 5px;
    background: transparent;
    color: $gk-text-soft;
    font-family: inherit;
    font-size: 10px;
    cursor: pointer;

    &.active {
      background: rgba(74, 124, 116, 0.14);
      color: $gk-accent-blue;
      font-weight: 600;
    }
  }
}

.folder-scope-select {
  width: 170px;
}

.article-search {
  width: 210px;
}

.draft-hint {
  color: $gk-text-soft;
  font-size: 12px;

  i {
    margin-right: 4px;
    color: $gk-accent-coral;
  }
}

.list-count {
  flex-shrink: 0;
  color: $gk-text-soft;
  font-size: 12px;
}

.article-card-list {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 10px;
  padding-top: 12px;
}

.article-card-list .article-row {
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

  &.selected {
    border-color: rgba(74, 124, 116, 0.42);
    background: rgba(74, 124, 116, 0.09);
  }
}

.row-select {
  flex-shrink: 0;
  margin-right: -6px;
}

.move-dialog-note {
  margin-bottom: 12px;
  color: $gk-text-soft;
  font-size: 13px;
}

.move-folder-select {
  width: 100%;
}

.article-numbers {
  display: flex;
  flex-shrink: 0;
  gap: 14px;
  color: $gk-text-soft;
  font-size: 10px;

  span {
    display: flex;
    flex-direction: column;
    gap: 3px;
    text-align: center;
  }

  b {
    color: $gk-text-main;
    font-family: $blog-font-mono;
    font-size: 14px;
    font-weight: 600;
  }
}

.empty-state {
  display: flex;
  min-height: 310px;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 20px;
  text-align: center;

  &.small {
    min-height: 180px;
  }

  p {
    max-width: 360px;
    margin: 6px 0 17px;
    color: $gk-text-soft;
    font-size: 13px;
    line-height: 1.7;
  }
}

.empty-mark {
  display: grid;
  width: 44px;
  height: 44px;
  margin-bottom: 12px;
  place-items: center;
  border: 1px solid rgba(74, 124, 116, 0.16);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.38);
  color: $gk-accent-blue;
  font-size: 20px;
}

.empty-title {
  color: $gk-text-main;
  font-family: $blog-font-wenkai;
  font-size: 18px;
}

.state-panel {
  margin: 26px 30px;
  padding: 26px;
  border: 1px solid rgba(200, 121, 75, 0.2);
  border-radius: 8px;
  background: rgba(200, 121, 75, 0.07);

  p {
    margin: 6px 0 16px;
    color: $gk-text-soft;
    font-size: 13px;
  }
}

.state-title {
  font-family: $blog-font-wenkai;
  font-size: 18px;
}

.pager {
  display: flex;
  justify-content: center;
  padding-top: 24px;
}

@media (max-width: 1120px) {
  .stat-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .overview-grid {
    grid-template-columns: 1fr;
  }

  .overview-aside {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .article-numbers {
    display: none;
  }
}

@media (max-width: 760px) {
  .bw-panel {
    min-height: calc(100vh - 112px);
  }

  .list-toolbar,
  .article-scope-bar {
    align-items: flex-start;
    flex-direction: column;
  }

  .scope-controls {
    flex-wrap: wrap;
    width: 100%;
  }

  .folder-scope-select,
  .article-search {
    width: 100%;
  }

  .panel-head {
    flex-direction: column;
    gap: 17px;
    padding: 22px 20px 19px;

    h1 {
      font-size: 25px;
    }
  }

  .head-actions {
    width: 100%;

    .bw-btn {
      flex: 1;
    }
  }

  .panel-body {
    padding: 20px;
  }

  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .overview-aside,
  .taxonomy-grid {
    grid-template-columns: 1fr;
  }

  .article-row {
    align-items: flex-start;
    flex-wrap: wrap;
    gap: 12px;
  }

  .article-title-line {
    align-items: flex-start;
  }

  .article-title {
    white-space: normal;
  }

  .row-actions {
    width: 100%;
    padding-left: 0;
  }
}

@media (max-width: 520px) {
  .panel-head,
  .panel-body {
    padding-right: 15px;
    padding-left: 15px;
  }

  .head-actions {
    flex-direction: column-reverse;
  }

  .stat-grid {
    gap: 8px;
  }

  .stat-item {
    padding: 14px;

    strong {
      font-size: 22px;
    }
  }

  .article-meta {
    gap: 8px;
  }

  .taxonomy-row {
    grid-template-columns: minmax(100px, 1fr) 82px 40px;
    gap: 10px;
  }

  .taxonomy-tags {
    grid-template-columns: 1fr;
  }

  .list-toolbar {
    align-items: flex-start;
    flex-direction: column;
    gap: 9px;
  }
}
</style>
