<template>
  <div class="module-article-detail-page">
    <div v-loading="loading" class="detail-inner" :class="{ 'detail-inner-with-toc': tocItems.length }">
      <div class="detail-toolbar">
        <span class="back-link" @click="goBack"><i class="el-icon-arrow-left"></i> 返回列表</span>
      </div>

      <div v-if="article" class="article-shell" :class="tocLayoutClass">
        <aside v-if="tocItems.length" class="reader-toc reader-toc-rail">
          <ArticleTableOfContents
            variant="rail"
            :headings="tocItems"
            :active-id="activeHeadingId"
            :progress="readingProgress"
            @navigate="scrollToHeading" />
        </aside>

        <div class="reader-card">
          <div class="reader-heading">
            <h1 class="reader-title">{{ article.title }}</h1>
            <el-button
              v-if="canEditArticle"
              class="edit-article-btn"
              size="small"
              icon="el-icon-edit"
              @click="openEditor">
              编辑文章
            </el-button>
          </div>
          <div class="reader-meta">
            <span class="meta-tag">👤 {{ article.authorName || '匿名' }}</span>
            <span class="meta-tag green">🕐 {{ (article.createTime || '').slice(0, 10) }}</span>
            <span class="meta-tag">👁 {{ article.viewCount || 0 }}</span>
            <span class="meta-tag">★ {{ article.likeCount || 0 }}</span>
          </div>
          <aside v-if="articleSummary" class="reader-summary" aria-labelledby="article-summary-heading">
            <div class="summary-heading">
              <span id="article-summary-heading" class="summary-label">文章摘要</span>
              <span class="summary-rule" aria-hidden="true"></span>
            </div>
            <div class="summary-copy">
              <p class="summary-text summary-placeholder" aria-hidden="true">{{ articleSummary }}</p>
              <p class="summary-text summary-output" aria-hidden="true">
                <span>{{ summaryTypingText }}</span><span v-if="summaryTyping" class="summary-cursor"></span>
              </p>
              <p class="summary-accessible">{{ articleSummary }}</p>
            </div>
          </aside>
          <div ref="readerContent" class="reader-content markdown-body" v-html="renderedContent"></div>
        </div>

        <div v-if="tocItems.length" class="toc-mobile">
          <ArticleTableOfContents
            variant="drawer"
            :headings="tocItems"
            :active-id="activeHeadingId"
            :progress="readingProgress"
            @navigate="scrollToHeading" />
        </div>
      </div>

      <div v-else-if="!loading" class="empty-state">
        <i class="el-icon-document empty-icon"></i>
        <div class="empty-title">文章不存在或已删除</div>
        <div class="empty-tip">可点击上方「返回列表」重新选择</div>
      </div>
    </div>
  </div>
</template>

<script>
import { getArticle } from '@/api/blog_article/article'
import { renderMarkdown } from '@/utils/markdown'
import { checkPermi } from '@/utils/permission'
import ArticleTableOfContents from '@/views/blog_new/components/ArticleTableOfContents.vue'
import 'github-markdown-css/github-markdown.css'

export default {
  name: 'ArticleDetail',
  components: {
    ArticleTableOfContents
  },
  props: {
    articleId: {
      type: [String, Number],
      required: true
    }
  },
  data() {
    return {
      article: null,
      loading: false,
      summaryTypingText: '',
      summaryTyping: false,
      summaryTypingTimer: null,
      loadSequence: 0,
      tocItems: [],
      activeHeadingId: '',
      readingProgress: 0
    }
  },
  computed: {
    detailKey() {
      return String(this.articleId)
    },
    channelCode() {
      if (!this.article) return ''
      const codes = [this.article.parentCategoryCode, this.article.categoryCode]
      return codes.find(code => ['xingce', 'shenlun', 'tech'].includes(code)) || ''
    },
    // markdown 渲染后再净化一层，防注入
    renderedContent() {
      if (!this.article || !this.article.content) return ''
      return renderMarkdown(this.article.content)
    },
    articleSummary() {
      if (!this.article || typeof this.article.summary !== 'string') return ''
      return this.article.summary.trim()
    },
    canEditArticle() {
      if (!this.article || !checkPermi(['blog_article:article:edit'])) {
        return false
      }
      const roles = this.$store.getters.roles || []
      if (roles.includes('admin') || roles.includes('editor')) {
        return true
      }
      const userId = this.$store.state.user.id
      return this.article.userId != null && String(this.article.userId) === String(userId)
    },
    tocLayoutClass() {
      return this.tocItems.length ? 'article-shell-rail' : ''
    }
  },
  watch: {
    detailKey() { this.load() }
  },
  created() {
    this.load()
  },
  mounted() {
    window.addEventListener('message', this.onChildMessage)
  },
  beforeDestroy() {
    this.stopSummaryTyping()
    this.teardownToc()
    window.removeEventListener('message', this.onChildMessage)
  },
  methods: {
    async load() {
      if (!this.articleId) return
      const requestSequence = ++this.loadSequence
      this.teardownToc()
      this.stopSummaryTyping()
      this.summaryTypingText = ''
      this.loading = true
      this.article = null
      try {
        const res = await getArticle(this.articleId)
        if (requestSequence !== this.loadSequence) return
        this.article = res.data || null
        this.startSummaryTyping(this.articleSummary)
        this.$nextTick(this.setupToc)
      } catch (e) {
        if (requestSequence !== this.loadSequence) return
        console.error('加载文章详情失败:', e)
        this.article = null
      } finally {
        if (requestSequence === this.loadSequence) {
          this.loading = false
        }
      }
    },
    startSummaryTyping(text) {
      this.stopSummaryTyping()
      this.summaryTypingText = ''
      if (!text) return

      const reduceMotion = window.matchMedia &&
        window.matchMedia('(prefers-reduced-motion: reduce)').matches
      if (reduceMotion) {
        this.summaryTypingText = text
        return
      }

      let index = 0
      this.summaryTyping = true
      const typeNextCharacter = () => {
        const character = text.charAt(index)
        this.summaryTypingText += character
        index += 1

        if (index >= text.length) {
          this.summaryTyping = false
          this.summaryTypingTimer = null
          return
        }

        const pause = /[，。；：！？、,.!?;:]/.test(character) ? 75 : 18
        this.summaryTypingTimer = setTimeout(typeNextCharacter, pause)
      }
      this.summaryTypingTimer = setTimeout(typeNextCharacter, 160)
    },
    stopSummaryTyping() {
      if (this.summaryTypingTimer) {
        clearTimeout(this.summaryTypingTimer)
        this.summaryTypingTimer = null
      }
      this.summaryTyping = false
    },
    setupToc() {
      this.teardownToc()
      this.tocItems = []
      this.activeHeadingId = ''
      this.readingProgress = 0

      const content = this.$refs.readerContent
      if (!content) return

      const headingNodes = Array.from(content.querySelectorAll('h2, h3, h4'))
      headingNodes.forEach((heading, index) => {
        if (!heading.id) {
          heading.id = 'article-section-' + (index + 1)
        }
      })

      this._tocHeadings = headingNodes
      this.tocItems = headingNodes.map(heading => ({
        id: heading.id,
        text: heading.textContent.trim(),
        level: Number(heading.tagName.slice(1))
      }))
      this.activeHeadingId = this.tocItems.length ? this.tocItems[0].id : ''

      window.addEventListener('scroll', this.handleTocScroll, { passive: true })
      window.addEventListener('resize', this.handleTocScroll)
      this.handleTocScroll()
      this.$nextTick(this.handleTocScroll)
    },
    teardownToc() {
      window.removeEventListener('scroll', this.handleTocScroll)
      window.removeEventListener('resize', this.handleTocScroll)
      if (this._tocScrollFrame) {
        window.cancelAnimationFrame(this._tocScrollFrame)
        this._tocScrollFrame = 0
      }
      this._tocHeadings = []
    },
    handleTocScroll() {
      if (!this._tocHeadings || !this._tocHeadings.length) return
      if (this._tocScrollFrame) return

      this._tocScrollFrame = window.requestAnimationFrame(() => {
        this._tocScrollFrame = 0
        const content = this.$refs.readerContent
        if (!content) return

        const marker = 150
        let currentId = this._tocHeadings[0].id
        this._tocHeadings.forEach(heading => {
          if (heading.getBoundingClientRect().top <= marker) {
            currentId = heading.id
          }
        })
        this.activeHeadingId = currentId

        const contentRect = content.getBoundingClientRect()
        const contentTop = window.pageYOffset + contentRect.top
        const readableDistance = Math.max(content.scrollHeight - window.innerHeight * 0.45, 1)
        const passed = window.pageYOffset + window.innerHeight * 0.28 - contentTop
        this.readingProgress = Math.min(100, Math.max(0, Math.round(passed / readableDistance * 100)))
      })
    },
    scrollToHeading(item) {
      const heading = document.getElementById(item.id)
      if (!heading) return

      const reduceMotion = window.matchMedia &&
        window.matchMedia('(prefers-reduced-motion: reduce)').matches
      const top = window.pageYOffset + heading.getBoundingClientRect().top - 28
      window.scrollTo({
        top,
        behavior: reduceMotion ? 'auto' : 'smooth'
      })
      this.activeHeadingId = item.id
    },
    // 根据文章所属频道返回对应列表
    goBack() {
      if (this.channelCode === 'tech') {
        const query = this.article.categoryCode && this.article.categoryCode !== 'tech'
          ? { category: this.article.categoryCode }
          : {}
        this.$router.push({ name: 'TechArticleList', query })
        return
      }
      if (this.channelCode === 'xingce' || this.channelCode === 'shenlun') {
        this.$router.push({
          name: this.channelCode === 'shenlun' ? 'ShenlunModuleList' : 'XingceModuleList'
        })
        return
      }
      this.$router.push('/blog/home')
    },
    openEditor() {
      const params = new URLSearchParams()
      if (this.channelCode === 'xingce' || this.channelCode === 'shenlun') {
        params.set('subject', this.channelCode)
      }
      if (this.article.categoryId) {
        params.set('categoryId', this.article.categoryId)
      }
      const query = params.toString()
      window.open('/blog-manage/articles/' + this.article.id + '/edit' + (query ? '?' + query : ''), '_blank')
    },
    onChildMessage(e) {
      if (e.origin !== window.location.origin) return
      if (e.data && e.data.type === 'blog-article-saved') {
        this.load()
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.module-article-detail-page {
  min-height: 100vh;
  background: #F5F5F7;
  padding: 24px 24px 80px; // 顶栏已隐藏，无需为固定导航让位
}

.detail-inner {
  max-width: 860px;
  margin: 0 auto;
  min-height: 200px;
  transition: max-width 0.24s ease;
}

.detail-inner-with-toc {
  max-width: 1112px;
}

.detail-toolbar {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}

.reader-heading ::v-deep .edit-article-btn {
  flex: none;
  height: 34px;
  margin-top: 4px;
  padding: 0 15px;
  border: 1px solid rgba(74, 124, 116, 0.28);
  border-radius: 8px;
  color: $gk-accent-blue;
  background: rgba(246, 244, 236, 0.86);
  box-shadow: 0 3px 12px rgba(60, 80, 72, 0.08);
  transition: all 0.18s ease;

  &:hover,
  &:focus {
    color: #fff;
    border-color: $gk-accent-blue;
    background: $gk-accent-blue;
    box-shadow: 0 6px 18px rgba(74, 124, 116, 0.2);
  }
}

.back-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #86868b;
  font-size: 14px;
  cursor: pointer;
  transition: color 0.2s ease;
  &:hover { color: $gk-accent-blue; }
}

.article-shell {
  width: 100%;
}

.article-shell-rail {
  display: grid;
  grid-template-columns: minmax(0, 860px) 220px;
  gap: 32px;
  align-items: start;

  .reader-card {
    grid-column: 1;
    grid-row: 1;
    min-width: 0;
  }
}

.reader-toc-rail {
  position: sticky;
  top: 24px;
  grid-column: 2;
  grid-row: 1;
  min-height: 220px;
}

.toc-mobile {
  display: none;
}

.reader-card {
  padding: 32px 40px 40px;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(14px);
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 16px;
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.06);
}

.reader-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
}

.reader-title {
  min-width: 0;
  margin: 0 0 14px;
  font-size: 26px;
  font-weight: 600;
  line-height: 1.5;
  color: #2b2b2f;
  font-family: 'LXGW WenKai', 'STKaiti', 'KaiTi', serif;
}

.reader-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  padding-bottom: 20px;
  margin-bottom: 24px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
}

.meta-tag {
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 999px;
  background: rgba(79, 110, 242, 0.08);
  color: #4f6ef2;

  &.green { background: rgba(52, 168, 83, 0.10); color: #2f9e52; }
}

.reader-summary {
  padding: 18px 22px 19px;
  margin-bottom: 28px;
  border-left: 3px solid rgba(74, 124, 116, 0.55);
  border-radius: 0 8px 8px 0;
  background: rgba(246, 244, 236, 0.72);
}

.summary-heading {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 11px;
}

.summary-label {
  flex: none;
  color: $gk-accent-blue;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.12em;
}

.summary-rule {
  width: 34px;
  height: 1px;
  background: rgba(74, 124, 116, 0.24);
}

.summary-copy {
  display: grid;
}

.summary-text,
.summary-accessible {
  grid-area: 1 / 1;
  margin: 0;
  font-family: 'LXGW WenKai', 'STKaiti', 'KaiTi', serif;
  font-size: 15px;
  line-height: 1.95;
  white-space: pre-wrap;
}

.summary-text {
  color: #5a6560;
}

.summary-placeholder {
  visibility: hidden;
  user-select: none;
}

.summary-accessible {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: normal;
  border: 0;
}

.summary-cursor {
  display: inline-block;
  width: 2px;
  height: 1.05em;
  margin-left: 3px;
  vertical-align: -0.14em;
  background: $gk-accent-blue;
  animation: summary-cursor-blink 0.72s steps(1) infinite;
}

@keyframes summary-cursor-blink {
  0%, 49% { opacity: 1; }
  50%, 100% { opacity: 0; }
}

// 正文：github-markdown-css 负责基础排版，这里按页面主题收口配色与字体
// 嵌套在 .reader-card 下以提高优先级，压过 .markdown-body 的默认样式
.reader-card .reader-content {
  font-size: 18px;
  line-height: 1.9;
  color: #2b2b2f;
  background: transparent;
  font-family: 'LXGW WenKai', 'STKaiti', 'KaiTi', serif;

  ::v-deep h1, ::v-deep h2, ::v-deep h3, ::v-deep h4 { color: #2b2b2f; font-family: inherit; }
  ::v-deep h1 { font-size: 1.6em; border-bottom: 1px solid rgba(0, 0, 0, 0.08); padding-bottom: 0.3em; }
  ::v-deep h2 { font-size: 1.35em; border-bottom: 1px solid rgba(0, 0, 0, 0.06); padding-bottom: 0.3em; }
  ::v-deep p { margin: 0 0 14px; }
  ::v-deep ul, ::v-deep ol { padding-left: 20px; margin: 0 0 14px; li { margin-bottom: 6px; } }
  ::v-deep img { max-width: 100%; height: auto; border-radius: 8px; }
  ::v-deep pre { background: #f6f8f7; border: 1px solid rgba(74, 124, 116, 0.13); border-radius: 10px; padding: 16px 20px; }
  ::v-deep code { font-family: $blog-font-mono; }
  ::v-deep pre code { color: #2f3a36; background: transparent; font-size: 15px; line-height: 1.7; }
  ::v-deep .katex .cjk_fallback { font-family: $blog-font-wenkai; font-style: normal; }
  ::v-deep blockquote {
    margin: 14px 0 16px;
    padding: 9px 14px;
    color: #5d625e;
    background: rgba(139, 155, 145, 0.075);
    border-left: 3px solid #8b9b91;
    border-radius: 0 6px 6px 0;
    font-size: 0.94em;
    line-height: 1.72;
  }
  ::v-deep blockquote p {
    margin: 0;
  }
  ::v-deep blockquote > :first-child {
    margin-top: 0;
  }
  ::v-deep blockquote > :last-child {
    margin-bottom: 0;
  }
  ::v-deep a { color: #4f6ef2; }
  ::v-deep table { display: block; overflow-x: auto; }
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 80px 20px;
  color: #86868b;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 16px;

  .empty-icon { font-size: 52px; opacity: 0.5; }
  .empty-title { font-size: 16px; }
  .empty-tip { font-size: 13px; }
}

@media (max-width: 760px) {
  .module-article-detail-page { padding: 16px 12px 60px; }
  .reader-card { padding: 22px 18px 26px; }
  .reader-heading { gap: 12px; }
  .reader-heading ::v-deep .edit-article-btn { padding: 0 10px; margin-top: 1px; }
  .reader-title { font-size: 21px; }
  .reader-summary { padding: 16px 16px 17px; margin-bottom: 24px; }
  .summary-text { font-size: 14px; line-height: 1.9; }
}

@media (max-width: 1120px) {
  .detail-inner-with-toc {
    max-width: 860px;
  }

  .article-shell-rail {
    display: block;
  }

  .reader-toc-rail {
    display: none;
  }

  .toc-mobile {
    position: fixed;
    right: 18px;
    bottom: 20px;
    z-index: 20;
    display: block;

    .toc-drawer {
      position: relative;
    }
  }
}

@media (prefers-reduced-motion: reduce) {
  .summary-cursor { animation: none; }
}
</style>
