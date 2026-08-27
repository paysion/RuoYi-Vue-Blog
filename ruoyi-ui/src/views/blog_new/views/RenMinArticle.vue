<template>
  <div class="renmin-article-page">
    <div class="article-wrapper">
      <!-- 刊头 -->
      <header class="renmin-masthead">
        <h1 class="masthead-title">人民日报·人民时评</h1>
        <div class="masthead-rule"></div>
        <div class="masthead-meta">
          <span>{{ formatDate(article.publishTime) }}</span>
          <span>来源：{{ article.source }}</span>
        </div>
      </header>

      <!-- 单栏正文（DOMPurify 清洗 RSSHub HTML，不经 marked） -->
      <main v-loading="loading" class="article-main">
        <div v-if="article.id" class="article-body">
          <h2 class="article-title">{{ article.title }}</h2>
          <div class="article-byline">
            <span v-if="article.author">{{ article.author }}</span>
            <span>{{ formatDate(article.publishTime) }}</span>
            <span><i class="el-icon-view"></i> {{ article.viewCount || 0 }}</span>
          </div>
          <!-- 关键：DOMPurify.sanitize 清洗后 v-html，防 XSS -->
          <article class="article-content" v-html="sanitizedContent"></article>
        </div>
        <el-empty v-if="!loading && !article.id" description="文章不存在" />
      </main>

      <!-- 右侧 sticky 栏：Phase 1 占位，Phase 2 接批注 -->
      <aside class="article-aside">
        <div class="aside-card">
          <h3 class="aside-title"><i class="el-icon-document"></i> 今日时评</h3>
          <p class="aside-hint">侧边批注栏（Phase 2 接入按用户批注/高亮）</p>
        </div>
        <div class="aside-card">
          <h3 class="aside-title"><i class="el-icon-reading"></i> 相关阅读</h3>
          <ul class="aside-list">
            <li v-for="r in related" :key="r.id" @click="$router.push(`/cloud-smoke/renmin/${r.id}`)">{{ r.title }}</li>
          </ul>
        </div>
      </aside>
    </div>
  </div>
</template>

<script>
import DOMPurify from 'dompurify'
import { getRenmin, listRenmin } from '@/api/blog_article/renmin'

export default {
  name: 'RenMinArticle',
  data() {
    return {
      article: {},
      related: [],
      loading: false
    }
  },
  computed: {
    sanitizedContent() {
      // RSSHub 给的是 HTML，不经 marked，直接 sanitize + v-html
      const html = this.article.content || ''
      return DOMPurify.sanitize(html, { USE_PROFILES: { html: true } })
    }
  },
  watch: {
    $route() { this.load() }
  },
  created() {
    this.load()
  },
  methods: {
    async load() {
      const id = this.$route.params.id
      if (!id) return
      this.loading = true
      try {
        const res = await getRenmin(id)
        if (res.code === 200 || res.code === 0) {
          this.article = res.data || {}
          this.loadRelated()
        } else {
          this.article = {}
        }
      } catch (e) {
        console.error('加载人民时评详情失败:', e)
        this.article = {}
      } finally {
        this.loading = false
      }
    },
    async loadRelated() {
      try {
        const res = await listRenmin({ pageNum: 1, pageSize: 5 })
        this.related = (res.rows || []).filter(r => r.id !== this.article.id).slice(0, 4)
      } catch (e) { this.related = [] }
    },
    formatDate(t) {
      if (!t) return ''
      return String(t).replace('T', ' ').slice(0, 10)
    }
  }
}
</script>

<style lang="scss" scoped>
.renmin-article-page { max-width: 1200px; margin: 0 auto; padding: 24px 16px 60px; }

/* 双栏：单栏正文 + 右侧 sticky */
.article-wrapper { display: flex; gap: 32px; }
.article-main { flex: 1; min-width: 0; }
.article-aside { width: 260px; flex-shrink: 0; align-self: flex-start; position: sticky; top: 84px; }

/* 刊头 */
.renmin-masthead { text-align: center; margin-bottom: 24px; font-family: Georgia, 'Songti SC', serif; }
.masthead-title { font-size: 28px; font-weight: 800; letter-spacing: 3px; margin: 0 0 6px; }
.masthead-rule { border-top: 3px double #333; }
.masthead-meta { display: flex; justify-content: center; gap: 16px; font-size: 12px; color: #6b7280; padding-top: 6px; }

/* 单栏报纸排版：衬线 + 首字下沉 + 段落分隔线 */
.article-title { font-family: Georgia, 'Songti SC', serif; font-size: 30px; font-weight: 800; line-height: 1.35; margin: 0 0 12px; }
.article-byline { display: flex; gap: 16px; font-size: 13px; color: #888; padding-bottom: 12px; border-bottom: 1px solid #ddd; margin-bottom: 20px; }
.article-content { font-family: Georgia, 'Songti SC', serif; font-size: 17px; line-height: 1.95; color: #222; }
.article-content ::v-deep p { margin: 0 0 18px; padding-bottom: 12px; border-bottom: 1px solid #f0e9d6; }
.article-content ::v-deep p:first-of-type::first-letter { font-size: 3.2em; font-weight: 700; float: left; line-height: 0.8; padding: 6px 8px 0 0; }
.article-content ::v-deep img { max-width: 100%; height: auto; }
.article-content ::v-deep a { color: #b45309; }

/* 右侧栏 */
.aside-card { border: 1px solid #e2e6ee; border-radius: 8px; padding: 14px; margin-bottom: 16px; background: #fff; }
.aside-title { font-size: 14px; margin: 0 0 8px; color: #1a56db; }
.aside-hint { font-size: 12px; color: #9aa3b2; margin: 0; }
.aside-list { list-style: none; padding: 0; margin: 0; }
.aside-list li { font-size: 13px; color: #4b5563; padding: 6px 0; cursor: pointer; border-bottom: 1px dashed #eee; }
.aside-list li:hover { color: #b45309; }

@media (max-width: 768px) {
  .article-wrapper { flex-direction: column; }
  .article-aside { width: 100%; position: static; }
}
</style>
