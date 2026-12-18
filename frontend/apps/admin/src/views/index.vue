<template>
  <div class="app-container dashboard-page">
    <div class="admin-page">
      <header class="admin-page-heading">
        <div>
          <div class="page-kicker">{{ todayLabel }}</div>
          <h1>内容总览</h1>
          <p>文章表现、读者互动和学习内容，集中在一个工作台里查看。</p>
        </div>
        <div class="admin-heading-actions">
          <el-button icon="el-icon-refresh" size="small" :loading="loading" @click="loadDashboard">刷新</el-button>
          <el-button type="primary" icon="el-icon-edit-outline" size="small" @click="createArticle">写文章</el-button>
        </div>
      </header>

      <section class="stat-grid" v-loading="loading">
        <article v-for="item in statCards" :key="item.key" class="stat-card admin-surface">
          <div class="stat-card-top">
            <span>{{ item.label }}</span>
            <span class="stat-icon" :class="item.tone"><i :class="item.icon"></i></span>
          </div>
          <strong>{{ formatNumber(item.value) }}</strong>
          <p>{{ item.meta }}</p>
        </article>
      </section>

      <div class="dashboard-main-grid">
        <section class="trend-panel admin-surface">
          <div class="panel-heading">
            <div>
              <h2>近 7 天内容动态</h2>
              <p>按文章创建时间统计发布节奏</p>
            </div>
            <span class="panel-badge">{{ recentArticles.length }} 篇最近更新</span>
          </div>
          <div class="trend-chart" aria-label="近七天文章创建趋势">
            <div v-for="bar in weeklyBars" :key="bar.date" class="trend-column">
              <div class="trend-value">{{ bar.count }}</div>
              <div class="trend-track">
                <span :style="{ height: bar.height + '%' }"></span>
              </div>
              <div class="trend-label">{{ bar.label }}</div>
            </div>
          </div>
          <div class="trend-summary">
            <span><b>{{ formatNumber(stats.views) }}</b> 总阅读</span>
            <span><b>{{ formatNumber(stats.likes) }}</b> 总点赞</span>
            <span><b>{{ formatNumber(stats.comments) }}</b> 可见评论</span>
          </div>
        </section>

        <section class="attention-panel admin-surface">
          <div class="panel-heading">
            <div>
              <h2>需要处理</h2>
              <p>按对内容运营的影响排序</p>
            </div>
            <span class="panel-count">{{ attentionItems.length }}</span>
          </div>
          <div v-if="attentionItems.length" class="attention-list">
            <button v-for="item in attentionItems" :key="item.key" class="attention-row" @click="go(item.path)">
              <span class="attention-mark" :class="item.tone">{{ item.count }}</span>
              <span class="attention-copy">
                <strong>{{ item.title }}</strong>
                <small>{{ item.desc }}</small>
              </span>
              <i class="el-icon-arrow-right"></i>
            </button>
          </div>
          <div v-else class="attention-empty">
            <i class="el-icon-circle-check"></i>
            <strong>当前没有积压事项</strong>
            <span>可以继续创作或整理学习内容。</span>
          </div>
        </section>
      </div>

      <div class="dashboard-bottom-grid">
        <section class="recent-panel admin-surface">
          <div class="panel-heading">
            <div>
              <h2>最近文章</h2>
              <p>按创建时间从新到旧</p>
            </div>
            <button class="text-action" @click="go('/blog_manage/article')">全部文章 <i class="el-icon-arrow-right"></i></button>
          </div>
          <div v-if="recentArticles.length" class="recent-list">
            <button v-for="article in recentArticles" :key="article.id" class="recent-row" @click="openArticle(article)">
              <!-- 封面功能暂停：总览最近文章不读取或展示封面 -->
              <!-- <span class="article-thumb" :class="statusTone(article.status)">
                <img v-if="article.cover" :src="article.cover" alt="">
                <span v-else>{{ titleInitial(article.title) }}</span>
              </span> -->
              <span class="recent-copy">
                <strong>{{ article.title || '未命名文章' }}</strong>
                <small>{{ article.summary || '暂无摘要' }}</small>
              </span>
              <span class="recent-meta">
                <span :class="['status-pill', article.status === '0' ? 'published' : 'draft']">
                  {{ article.status === '0' ? '已发布' : '草稿' }}
                </span>
                <span>{{ formatDate(article.createTime) }}</span>
              </span>
            </button>
          </div>
          <div v-else class="admin-empty">还没有文章，先写一篇吧。</div>
        </section>

        <section class="quick-panel admin-surface">
          <div class="panel-heading">
            <div>
              <h2>快捷入口</h2>
              <p>高频操作与内容资产</p>
            </div>
          </div>
          <div class="quick-grid">
            <button v-for="item in quickLinks" :key="item.path" class="quick-card" @click="go(item.path)">
              <span class="quick-icon"><i :class="item.icon"></i></span>
              <strong>{{ item.title }}</strong>
              <small>{{ item.meta }}</small>
            </button>
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<script>
import { listManageArticle } from '@shared/api/blog_article/article'
import { listCategory } from '@shared/api/blog_article/category'
import { listAllTag } from '@shared/api/blog_article/tag'
import { listComment } from '@shared/api/blog_comment/comment'
import { adminRouteUrl } from '@/utils/appUrls'

export default {
  name: 'Index',
  data() {
    return {
      loading: false,
      articles: [],
      pendingComments: [],
      stats: {
        articleCount: 0,
        published: 0,
        draft: 0,
        views: 0,
        likes: 0,
        comments: 0,
        pending: 0,
        categories: 0,
        tags: 0
      }
    }
  },
  computed: {
    todayLabel() {
      const now = new Date()
      const weekday = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六'][now.getDay()]
      return `${now.getFullYear()} · ${String(now.getMonth() + 1).padStart(2, '0')} · ${String(now.getDate()).padStart(2, '0')}  ${weekday}`
    },
    recentArticles() {
      return this.articles.slice(0, 6)
    },
    statCards() {
      return [
        {
          key: 'article',
          label: '文章总数',
          value: this.stats.articleCount,
          meta: `${this.stats.published} 篇已发布`,
          icon: 'el-icon-document',
          tone: 'sage'
        },
        {
          key: 'draft',
          label: '待完成草稿',
          value: this.stats.draft,
          meta: this.stats.draft ? '继续沉淀未完成内容' : '草稿已清空',
          icon: 'el-icon-edit-outline',
          tone: 'amber'
        },
        {
          key: 'comment',
          label: '待审核评论',
          value: this.stats.pending,
          meta: this.stats.pending ? '等待确认后展示给读者' : '评论审核已处理',
          icon: 'el-icon-chat-line-square',
          tone: 'coral'
        },
        {
          key: 'view',
          label: '累计阅读',
          value: this.stats.views,
          meta: `累计获赞 ${this.formatNumber(this.stats.likes)}`,
          icon: 'el-icon-view',
          tone: 'blue'
        }
      ]
    },
    weeklyBars() {
      const days = []
      const now = new Date()
      for (let i = 6; i >= 0; i--) {
        const date = new Date(now.getFullYear(), now.getMonth(), now.getDate() - i)
        const key = this.dateKey(date)
        const count = this.articles.filter(article => this.dateKey(article.createTime) === key).length
        days.push({
          date: key,
          label: `${date.getMonth() + 1}/${date.getDate()}`,
          count
        })
      }
      const max = Math.max(1, ...days.map(item => item.count))
      return days.map(item => ({ ...item, height: item.count ? Math.max(14, item.count / max * 100) : 4 }))
    },
    attentionItems() {
      const items = []
      if (this.stats.pending) {
        items.push({
          key: 'pending-comments',
          count: this.stats.pending,
          title: '评论等待审核',
          desc: '通过后再展示到博客文章页',
          path: '/blog_manage/comment',
          tone: 'coral'
        })
      }
      if (this.stats.draft) {
        items.push({
          key: 'drafts',
          count: this.stats.draft,
          title: '草稿尚未发布',
          desc: '继续补充内容或设置发布时间',
          path: '/blog_manage/draft',
          tone: 'amber'
        })
      }
      const staleCount = this.articles.filter(article => {
        if (article.status !== '1') return false
        const updated = new Date(article.updateTime || article.createTime).getTime()
        return Date.now() - updated > 7 * 24 * 3600 * 1000
      }).length
      if (staleCount) {
        items.push({
          key: 'stale',
          count: staleCount,
          title: '草稿超过 7 天未更新',
          desc: '建议回顾并决定发布或归档',
          path: '/blog_manage/draft',
          tone: 'blue'
        })
      }
      if (!items.length) {
        items.push({
          key: 'taxonomy',
          count: this.stats.categories + this.stats.tags,
          title: '内容结构',
          desc: `${this.stats.categories} 个分类 · ${this.stats.tags} 个标签`,
          path: '/blog_manage/category',
          tone: 'sage'
        })
      }
      return items
    },
    quickLinks() {
      return [
        { title: '文章管理', meta: `${this.stats.articleCount} 篇文章`, icon: 'el-icon-document', path: '/blog_manage/article' },
        { title: '评论审核', meta: `${this.stats.pending} 条待处理`, icon: 'el-icon-chat-line-square', path: '/blog_manage/comment' },
        { title: '分类与标签', meta: `${this.stats.categories + this.stats.tags} 项资产`, icon: 'el-icon-collection-tag', path: '/blog_manage/category' },
        { title: '学习中心', meta: '行测 · 申论', icon: 'el-icon-reading', path: '/learning' }
      ]
    }
  },
  created() {
    this.loadDashboard()
  },
  methods: {
    async loadDashboard() {
      this.loading = true
      const articleRequest = listManageArticle({ pageNum: 1, pageSize: 100, status: '' })
      const commentRequest = this.$auth.hasPermi('blog_comment:comment:list')
        ? listComment({ pageNum: 1, pageSize: 5, status: '3' })
        : Promise.resolve({ rows: [], total: 0 })
      const categoryRequest = listCategory().catch(() => ({ data: [] }))
      const tagRequest = listAllTag().catch(() => ({ data: [] }))

      try {
        const [articleRes, commentRes, categoryRes, tagRes] = await Promise.all([
          articleRequest,
          commentRequest,
          categoryRequest,
          tagRequest
        ])
        this.articles = articleRes.rows || []
        this.pendingComments = commentRes.rows || []
        const categoryList = this.flattenCategories(categoryRes.data || [])
        const tagList = tagRes.data || []
        this.stats = {
          articleCount: articleRes.total || this.articles.length,
          published: this.articles.filter(item => item.status === '0').length,
          draft: this.articles.filter(item => item.status === '1').length,
          views: this.articles.reduce((sum, item) => sum + Number(item.viewCount || 0), 0),
          likes: this.articles.reduce((sum, item) => sum + Number(item.likeCount || 0), 0),
          comments: this.articles.reduce((sum, item) => sum + Number(item.commentCount || 0), 0),
          pending: commentRes.total || 0,
          categories: categoryList.length,
          tags: tagList.length
        }
      } finally {
        this.loading = false
      }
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
    go(path) {
      this.$router.push(path).catch(() => {})
    },
    createArticle() {
      window.open(adminRouteUrl(this.$router, { name: 'BlogArticleCreate' }), '_blank')
    },
    openArticle(article) {
      window.open(adminRouteUrl(this.$router, { name: 'BlogArticleEdit', params: { id: article.id } }), '_blank')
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
    },
    dateKey(value) {
      if (!value) return ''
      if (typeof value === 'string') return value.slice(0, 10)
      const date = new Date(value)
      return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
    }
  }
}
</script>

<style scoped lang="scss">
.dashboard-page {
  overflow-x: hidden;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 18px;
}

.stat-card {
  min-height: 132px;
  padding: 18px 19px 16px;

  .stat-card-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: #71827c;
    font-size: 12px;
  }

  strong {
    display: block;
    margin-top: 13px;
    color: #20372f;
    font-size: 28px;
    line-height: 1;
  }

  p {
    margin: 10px 0 0;
    color: #8a9a94;
    font-size: 11px;
  }
}

.stat-icon {
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  border-radius: 8px;
  font-size: 16px;

  &.sage { background: #edf4f0; color: #397664; }
  &.amber { background: #fbf4e8; color: #a8732d; }
  &.coral { background: #fbefea; color: #b86649; }
  &.blue { background: #edf3f7; color: #517b96; }
}

.dashboard-main-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.65fr) minmax(300px, .85fr);
  gap: 16px;
  margin-bottom: 16px;
}

.dashboard-bottom-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.55fr) minmax(300px, 1fr);
  gap: 16px;
}

.trend-panel,
.attention-panel,
.recent-panel,
.quick-panel {
  padding: 20px;
}

.panel-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;

  h2 {
    margin: 0;
    color: #294139;
    font-size: 15px;
    font-weight: 700;
    letter-spacing: 0;
  }

  p {
    margin: 5px 0 0;
    color: #8a9a94;
    font-size: 11px;
  }
}

.panel-badge,
.panel-count {
  display: inline-flex;
  align-items: center;
  height: 24px;
  padding: 0 9px;
  border-radius: 12px;
  background: #f0f5f2;
  color: #5b786d;
  font-size: 10px;
}

.panel-count {
  min-width: 24px;
  justify-content: center;
  background: #fbf0e9;
  color: #a55e43;
}

.trend-chart {
  display: flex;
  height: 184px;
  align-items: flex-end;
  gap: 14px;
  margin-top: 22px;
  padding: 0 4px;
}

.trend-column {
  display: flex;
  flex: 1;
  min-width: 0;
  flex-direction: column;
  align-items: center;
}

.trend-value {
  height: 20px;
  color: #6f817a;
  font-size: 10px;
}

.trend-track {
  display: flex;
  width: min(38px, 72%);
  height: 118px;
  align-items: flex-end;
  border-radius: 5px 5px 2px 2px;
  background: #f2f6f4;
  overflow: hidden;

  span {
    display: block;
    width: 100%;
    min-height: 4px;
    border-radius: 5px 5px 2px 2px;
    background: linear-gradient(180deg, #79a695, #2f6f5e);
    transition: height .32s ease;
  }
}

.trend-label {
  margin-top: 8px;
  color: #8a9a94;
  font-size: 10px;
}

.trend-summary {
  display: flex;
  justify-content: space-around;
  margin-top: 16px;
  padding-top: 13px;
  border-top: 1px solid #edf1ef;
  color: #8a9a94;
  font-size: 10px;
  text-align: center;

  b {
    display: block;
    margin-bottom: 3px;
    color: #314a41;
    font-size: 13px;
  }
}

.attention-list {
  margin-top: 14px;
}

.attention-row {
  display: flex;
  width: 100%;
  align-items: center;
  gap: 11px;
  padding: 12px 0;
  border: 0;
  border-bottom: 1px solid #edf1ef;
  background: transparent;
  text-align: left;
  cursor: pointer;

  &:last-child {
    border-bottom: 0;
  }

  > i {
    margin-left: auto;
    color: #a4b1ac;
    font-size: 11px;
  }

  &:hover .attention-copy strong {
    color: #2f6f5e;
  }
}

.attention-mark {
  display: grid;
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  place-items: center;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 700;

  &.coral { background: #fbefea; color: #b86649; }
  &.amber { background: #fbf4e8; color: #a8732d; }
  &.blue { background: #edf3f7; color: #517b96; }
  &.sage { background: #edf4f0; color: #397664; }
}

.attention-copy {
  min-width: 0;

  strong,
  small {
    display: block;
  }
  strong {
    color: #394f47;
    font-size: 12px;
    font-weight: 600;
  }
  small {
    margin-top: 4px;
    color: #8a9a94;
    font-size: 10px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.attention-empty {
  display: flex;
  min-height: 188px;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  color: #8a9a94;
  text-align: center;

  i {
    margin-bottom: 9px;
    color: #79a695;
    font-size: 28px;
  }
  strong {
    color: #40564e;
    font-size: 12px;
  }
  span {
    margin-top: 5px;
    font-size: 10px;
  }
}

.text-action {
  padding: 0;
  border: 0;
  background: transparent;
  color: #5b7d70;
  font-size: 10px;
  cursor: pointer;

  i {
    margin-left: 3px;
  }
}

.recent-list {
  margin-top: 9px;
}

.recent-row {
  display: flex;
  width: 100%;
  align-items: center;
  gap: 12px;
  padding: 11px 0;
  border: 0;
  border-bottom: 1px solid #edf1ef;
  background: transparent;
  text-align: left;
  cursor: pointer;

  &:last-child {
    border-bottom: 0;
  }

  &:hover .recent-copy strong {
    color: #2f6f5e;
  }
}

.article-thumb {
  display: grid;
  width: 42px;
  height: 42px;
  flex-shrink: 0;
  place-items: center;
  overflow: hidden;
  border-radius: 7px;
  color: #2f6f5e;
  font-size: 15px;
  font-weight: 700;

  &.is-published { background: #eaf3ee; }
  &.is-draft { background: #fbf2e6; color: #9b6a2c; }

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }
}

.recent-copy {
  min-width: 0;
  flex: 1;

  strong,
  small {
    display: block;
  }
  strong {
    overflow: hidden;
    color: #344a42;
    font-size: 12px;
    font-weight: 600;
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

.recent-meta {
  display: flex;
  align-items: flex-end;
  flex-direction: column;
  gap: 5px;
  flex-shrink: 0;
  color: #99a7a2;
  font-size: 9px;
}

.status-pill {
  display: inline-flex;
  padding: 2px 7px;
  border-radius: 9px;
  font-size: 9px;
  line-height: 16px;

  &.published { background: #edf4f0; color: #397664; }
  &.draft { background: #fbf2e6; color: #9b6a2c; }
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  margin-top: 16px;
}

.quick-card {
  min-height: 106px;
  padding: 14px;
  border: 1px solid #e6ece9;
  border-radius: 8px;
  background: #fafcfb;
  text-align: left;
  cursor: pointer;
  transition: transform .16s ease, border-color .16s ease, box-shadow .16s ease;

  &:hover {
    transform: translateY(-2px);
    border-color: #b9d0c6;
    box-shadow: 0 6px 18px rgba(33, 74, 61, .08);
  }

  strong,
  small {
    display: block;
  }
  strong {
    margin-top: 9px;
    color: #344a42;
    font-size: 12px;
  }
  small {
    margin-top: 4px;
    color: #8a9a94;
    font-size: 10px;
  }
}

.quick-icon {
  color: #4b806e;
  font-size: 19px;
}

@media (max-width: 1180px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .dashboard-main-grid,
  .dashboard-bottom-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .stat-grid {
    grid-template-columns: 1fr;
  }
  .stat-card {
    min-height: 116px;
  }
  .trend-chart {
    gap: 7px;
  }
  .quick-grid {
    grid-template-columns: 1fr;
  }
  .recent-meta {
    display: none;
  }
}
</style>

