<template>
  <div class="article-page">
    <div class="reading-progress" aria-hidden="true">
      <span :style="{ width: `${readingProgress}%` }"></span>
    </div>

    <div v-loading="loading" class="article-shell">
      <nav class="article-breadcrumb" aria-label="文章位置">
        <button type="button" class="channel-link" @click="goChannel">
          <svg-icon icon-class="ph-code-simple" />
          <span>{{ channelName }}</span>
        </button>
        <i class="el-icon-arrow-right"></i>
        <span class="category-name">{{ categoryLabel }}</span>
      </nav>

      <div class="article-layout">
        <div class="article-column">
          <main class="article-main">
            <header class="article-header">
              <span class="article-category">{{ categoryLabel }}</span>
              <h1>{{ article.title || '文章标题' }}</h1>
              <p v-if="article.summary" class="article-summary">{{ article.summary }}</p>

              <div class="article-meta">
                <span class="meta-author">
                  <el-avatar :size="24" :src="authorAvatar" class="meta-avatar">
                    {{ authorInitial }}
                  </el-avatar>
                  {{ article.authorName || '匿名作者' }}
                </span>
                <span><i class="el-icon-date"></i>{{ formatDate(article.createTime) }}</span>
                <span><i class="el-icon-time"></i>约 {{ readingMinutes }} 分钟</span>
                <span><i class="el-icon-view"></i>{{ article.viewCount || 0 }} 次阅读</span>
              </div>
            </header>

            <details v-if="tocItems.length" class="mobile-toc">
              <summary>
                <span><i class="el-icon-notebook-2"></i>本文目录</span>
                <span>{{ readingProgress }}%</span>
              </summary>
              <nav class="mobile-toc-list" aria-label="本文目录">
                <button
                  v-for="item in tocItems"
                  :key="item.id"
                  type="button"
                  :class="[`level-${item.level}`, { 'is-active': activeHeadingId === item.id }]"
                  @click="scrollToHeading(item)"
                >
                  {{ item.text }}
                </button>
              </nav>
            </details>

            <article
              v-if="article.content"
              ref="articleContent"
              class="article-content markdown-body"
              v-html="renderedContent"
            ></article>
            <el-empty v-else-if="!loading" description="暂无内容" />

            <footer class="article-footer">
              <div v-if="article.tags && article.tags.length" class="article-tags">
                <span v-for="tag in article.tags" :key="tag.id" class="article-tag">
                  {{ tag.name }}
                </span>
              </div>

              <p class="copyright">
                本文作者
                <strong>{{ article.authorName || '匿名作者' }}</strong>
                ，发布于 {{ formatDate(article.createTime) }}。采用
                <a href="https://creativecommons.org/licenses/by-sa/4.0/" target="_blank" rel="noopener noreferrer">
                  CC BY-SA 4.0
                </a>
                授权，转载请注明出处。
              </p>
            </footer>
          </main>

          <nav v-if="prevArticle || nextArticle" class="article-navigation" aria-label="相邻文章">
            <button
              v-if="prevArticle"
              type="button"
              class="article-nav-item"
              @click="openAdjacentArticle(prevArticle)"
            >
              <span class="nav-label"><i class="el-icon-arrow-left"></i>上一篇</span>
              <strong>{{ prevArticle.title }}</strong>
            </button>
            <button
              v-if="nextArticle"
              type="button"
              class="article-nav-item is-next"
              @click="openAdjacentArticle(nextArticle)"
            >
              <span class="nav-label">下一篇<i class="el-icon-arrow-right"></i></span>
              <strong>{{ nextArticle.title }}</strong>
            </button>
          </nav>
        </div>

        <aside class="article-sidebar">
          <section v-if="tocItems.length" class="toc-card">
            <div class="toc-head">
              <span>本文目录</span>
              <small>{{ readingProgress }}%</small>
            </div>
            <nav class="toc-list" aria-label="本文目录">
              <button
                v-for="item in tocItems"
                :key="item.id"
                type="button"
                :class="[`level-${item.level}`, { 'is-active': activeHeadingId === item.id }]"
                @click="scrollToHeading(item)"
              >
                {{ item.text }}
              </button>
            </nav>
          </section>

          <section class="author-card">
            <el-avatar :size="48" :src="authorAvatar" class="author-avatar">
              {{ authorInitial }}
            </el-avatar>
            <div class="author-info">
              <strong>{{ article.authorName || '匿名作者' }}</strong>
              <span>持续记录与整理</span>
            </div>
            <button type="button" class="channel-button" @click="goChannel">
              <i class="el-icon-arrow-left"></i>
              返回{{ channelName }}
            </button>
          </section>
        </aside>
      </div>
    </div>
  </div>
</template>

<script>
import { getArticleDetail, listArticle } from '@/views/blog/api/article'
import { renderMarkdown } from '@/utils/markdown'
import 'github-markdown-css/github-markdown.css'

function stripDuplicateTitle(content, title) {
  const source = String(content || '').replace(/^\uFEFF/, '').trimStart()
  const lines = source.split(/\r?\n/)
  const headingMatch = /^#\s+(.+?)\s*$/.exec(lines[0] || '')
  if (
    headingMatch &&
    headingMatch[1].trim() === String(title || '').trim()
  ) {
    return lines.slice(1).join('\n').trimStart()
  }
  return source
}

export default {
  name: 'BlogArticleDetail',
  data() {
    return {
      article: {},
      loading: true,
      tocItems: [],
      activeHeadingId: '',
      readingProgress: 0,
      prevArticle: null,
      nextArticle: null,
      scrollFrame: null
    }
  },
  computed: {
    renderedContent() {
      if (!this.article.content) return ''
      return renderMarkdown(stripDuplicateTitle(this.article.content, this.article.title))
    },
    authorAvatar() {
      if (!this.article.authorAvatar) return ''
      const baseUrl = process.env.VUE_APP_BASE_API || ''
      return this.article.authorAvatar.startsWith('http')
        ? this.article.authorAvatar
        : baseUrl + this.article.authorAvatar
    },
    authorInitial() {
      return (this.article.authorName || 'U').charAt(0).toUpperCase()
    },
    readingMinutes() {
      const content = String(this.article.content || '')
        .replace(/[#>*`_[\]()!:-]/g, '')
        .replace(/\s/g, '')
      return Math.max(1, Math.ceil(content.length / 450))
    },
    isTechArticle() {
      return this.article.categoryCode === 'tech' || this.article.parentCategoryCode === 'tech'
    },
    channelName() {
      if (this.isTechArticle) return '技术笔记'
      return this.article.parentCategoryName || this.article.categoryName || '博客文章'
    },
    categoryLabel() {
      return this.article.categoryName || '文章'
    }
  },
  watch: {
    '$route.params.id'(id) {
      if (id) this.loadArticle()
    }
  },
  mounted() {
    window.addEventListener('scroll', this.handlePageScroll, { passive: true })
    window.addEventListener('resize', this.handlePageScroll)
    this.loadArticle()
  },
  beforeDestroy() {
    window.removeEventListener('scroll', this.handlePageScroll)
    window.removeEventListener('resize', this.handlePageScroll)
    if (this.scrollFrame) {
      cancelAnimationFrame(this.scrollFrame)
    }
  },
  methods: {
    async loadArticle() {
      const id = this.$route.params.id
      if (!id) {
        this.$message.error('文章不存在')
        this.$router.push('/blog/home')
        return
      }

      this.loading = true
      this.article = {}
      this.tocItems = []
      this.activeHeadingId = ''
      this.readingProgress = 0
      this.prevArticle = null
      this.nextArticle = null

      try {
        const res = await getArticleDetail(id)
        if (res.code !== 0 && res.code !== 200) {
          this.$message.error(res.msg || '加载失败')
          this.$router.push('/blog/home')
          return
        }

        this.article = res.data || res
        await this.loadAdjacentArticles()
        this.$nextTick(() => {
          this.buildToc()
          this.handlePageScroll()
        })
      } catch (error) {
        console.error('加载文章失败:', error)
        this.$message.error('加载文章失败')
      } finally {
        this.loading = false
      }
    },
    async loadAdjacentArticles() {
      if (!this.article.categoryId) return
      const rootCategoryId = this.article.parentCategoryId || this.article.categoryId
      try {
        const res = await listArticle({
          categoryId: rootCategoryId,
          pageNum: 1,
          pageSize: 200
        })
        const rows = res.rows || []
        const currentIndex = rows.findIndex(item => String(item.id) === String(this.article.id))
        if (currentIndex === -1) return
        this.prevArticle = rows[currentIndex - 1] || null
        this.nextArticle = rows[currentIndex + 1] || null
      } catch (error) {
        console.error('加载相邻文章失败:', error)
      }
    },
    buildToc() {
      const container = this.$refs.articleContent
      if (!container) {
        this.tocItems = []
        return
      }

      const headings = Array.from(container.querySelectorAll('h2, h3'))
      this.tocItems = headings.map((heading, index) => {
        if (!heading.id) {
          heading.id = `article-section-${index + 1}`
        }
        return {
          id: heading.id,
          text: heading.textContent.trim(),
          level: Number(heading.tagName.slice(1))
        }
      }).filter(item => item.text)
      this.activeHeadingId = this.tocItems[0] ? this.tocItems[0].id : ''
    },
    handlePageScroll() {
      if (this.scrollFrame) return
      this.scrollFrame = requestAnimationFrame(() => {
        const container = this.$refs.articleContent
        if (container) {
          const rect = container.getBoundingClientRect()
          const documentTop = rect.top + window.scrollY
          const scrollableDistance = Math.max(1, rect.height - window.innerHeight + 240)
          const rawProgress = (window.scrollY - documentTop + 120) / scrollableDistance
          this.readingProgress = Math.min(100, Math.max(0, Math.round(rawProgress * 100)))

          const headings = Array.from(container.querySelectorAll('h2, h3'))
          let currentId = headings[0] ? headings[0].id : ''
          headings.forEach(heading => {
            if (heading.getBoundingClientRect().top <= 128) {
              currentId = heading.id
            }
          })
          this.activeHeadingId = currentId
        }
        this.scrollFrame = null
      })
    },
    scrollToHeading(item) {
      this.activeHeadingId = item.id
      const mobileToc = this.$el.querySelector('.mobile-toc[open]')
      if (mobileToc) {
        mobileToc.removeAttribute('open')
      }
      requestAnimationFrame(() => {
        const heading = document.getElementById(item.id)
        if (!heading) return
        const top = heading.getBoundingClientRect().top + window.scrollY - 88
        window.scrollTo({ top, behavior: 'smooth' })
      })
    },
    goChannel() {
      if (this.isTechArticle) {
        const query = {}
        if (this.article.parentCategoryCode === 'tech' && this.article.categoryCode) {
          query.category = this.article.categoryCode
        }
        this.$router.push({ name: 'TechArticleList', query })
        return
      }
      this.$router.push('/blog/home')
    },
    openAdjacentArticle(target) {
      if (!target || !target.id) return
      const query = {}
      if (this.$route.query.section) {
        query.section = this.$route.query.section
      } else if (this.isTechArticle) {
        query.section = 'tech'
      }
      if (target.categoryCode && target.categoryCode !== 'tech') {
        query.category = target.categoryCode
      }
      this.$router.push({
        name: 'BlogArticleDetail',
        params: { id: target.id },
        query
      })
    },
    formatDate(time) {
      if (!time) return ''
      const date = new Date(time)
      if (Number.isNaN(date.getTime())) return String(time).slice(0, 10)
      return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
    }
  }
}
</script>

<style lang="scss" scoped>
.article-page {
  min-height: 100vh;
  padding-top: 88px;
  background: $blog-bg-page;
}

.reading-progress {
  position: fixed;
  top: 64px;
  right: 0;
  left: 0;
  z-index: 101;
  height: 3px;
  background: rgba(123, 167, 217, 0.12);
  pointer-events: none;

  span {
    display: block;
    height: 100%;
    background: #4f83bd;
    transition: width 0.12s linear;
  }
}

.article-shell {
  width: min(1120px, calc(100% - 48px));
  min-height: 560px;
  margin: 0 auto;
  padding: 24px 0 80px;
}

.article-breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 32px;
  margin-bottom: 18px;
  color: $blog-text-soft;
  font-size: 12px;

  i {
    font-size: 10px;
  }
}

.channel-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 0;
  border: 0;
  background: transparent;
  color: #527ba6;
  font: inherit;
  cursor: pointer;

  .svg-icon {
    width: 14px;
    height: 14px;
  }

  &:hover {
    color: #355f8c;
  }
}

.category-name {
  color: $blog-text-main;
}

.article-layout {
  display: grid;
  grid-template-columns: minmax(0, 780px) 252px;
  align-items: start;
  justify-content: center;
  gap: 46px;
}

.article-column {
  min-width: 0;
}

.article-main {
  padding: 48px 54px 38px;
  border: 1px solid rgba(74, 61, 76, 0.09);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.82);
}

.article-header {
  padding-bottom: 26px;
  border-bottom: 1px solid rgba(74, 61, 76, 0.1);

  h1 {
    margin: 12px 0 14px;
    color: $blog-text-strong;
    font-size: 38px;
    font-weight: 800;
    line-height: 1.32;
  }
}

.article-category {
  display: inline-flex;
  min-height: 24px;
  align-items: center;
  padding: 0 9px;
  border: 1px solid rgba(79, 131, 189, 0.22);
  border-radius: 4px;
  background: rgba(79, 131, 189, 0.08);
  color: #4f7aa6;
  font-size: 11px;
  font-weight: 600;
}

.article-summary {
  margin: 0 0 20px;
  color: $blog-text-main;
  font-size: 15px;
  line-height: 1.85;
}

.article-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px 18px;
  color: $blog-text-soft;
  font-size: 12px;

  span {
    display: inline-flex;
    align-items: center;
    gap: 5px;
  }

  i {
    font-size: 13px;
  }
}

.meta-author {
  color: $blog-text-main;
  font-weight: 600;
}

.meta-avatar {
  border: 1px solid rgba(74, 61, 76, 0.08);
  background: rgba(123, 167, 217, 0.15);
  color: #527ba6;
  font-size: 10px;
}

.mobile-toc {
  display: none;
  margin-top: 26px;
  border: 1px solid rgba(74, 61, 76, 0.1);
  border-radius: 6px;
  background: rgba(248, 250, 252, 0.74);

  summary {
    display: flex;
    min-height: 42px;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 0 14px;
    color: $blog-text-main;
    font-size: 13px;
    font-weight: 600;
    cursor: pointer;
    list-style: none;

    &::-webkit-details-marker {
      display: none;
    }

    span:first-child {
      display: inline-flex;
      align-items: center;
      gap: 7px;
    }
  }
}

.mobile-toc-list {
  display: flex;
  flex-direction: column;
  padding: 4px 10px 10px;
  border-top: 1px solid rgba(74, 61, 76, 0.08);

  button {
    min-height: 32px;
    padding: 4px 8px;
    border: 0;
    border-radius: 4px;
    background: transparent;
    color: $blog-text-main;
    font: inherit;
    font-size: 12px;
    line-height: 1.5;
    text-align: left;
    cursor: pointer;

    &.level-3 {
      padding-left: 22px;
      color: $blog-text-soft;
    }

    &.is-active {
      background: rgba(123, 167, 217, 0.1);
      color: #4f7aa6;
    }
  }
}

.article-content {
  padding-top: 30px;
}

::v-deep .markdown-body {
  color: #344054;
  font-family: $blog-font-body;
  font-size: 18px;
  line-height: 1.95;

  h1,
  h2,
  h3,
  h4,
  h5,
  h6 {
    color: $blog-text-strong;
    font-family: $blog-font-body;
  }

  h1 {
    margin: 2em 0 0.8em;
    padding-bottom: 0.35em;
    border-bottom: 1px solid rgba(74, 61, 76, 0.12);
    font-size: 1.55em;
  }

  h2 {
    margin: 2.15em 0 0.85em;
    padding-bottom: 0.38em;
    border-bottom: 1px solid rgba(74, 61, 76, 0.12);
    font-size: 1.38em;
    font-weight: 700;
  }

  h3 {
    margin: 1.8em 0 0.72em;
    font-size: 1.15em;
    font-weight: 700;
  }

  p,
  ul,
  ol {
    margin-top: 0.85em;
    margin-bottom: 0.85em;
  }

  a {
    color: #3f75aa;

    &:hover {
      color: #275f96;
    }
  }

  code {
    padding: 0.15em 0.38em;
    border-radius: 4px;
    background: rgba(79, 131, 189, 0.08);
    color: #b45309;
    font-family: $blog-font-mono;
    font-size: 0.84em;
  }

  pre {
    padding: 18px 20px;
    border: 1px solid rgba(74, 61, 76, 0.1);
    border-radius: 6px;
    background: #f7f8fa;
    color: #344054;

    code {
      padding: 0;
      background: transparent;
      color: inherit;
      font-size: 14px;
      line-height: 1.75;
    }
  }

  blockquote {
    margin: 1.3em 0;
    padding: 12px 18px;
    border-left: 3px solid rgba(79, 131, 189, 0.55);
    border-radius: 0 4px 4px 0;
    background: rgba(79, 131, 189, 0.05);
    color: #667085;
  }

  table {
    font-size: 15px;
  }

  th {
    background: #f8fafc;
  }

  img {
    max-width: 100%;
    border: 1px solid rgba(74, 61, 76, 0.08);
    border-radius: 6px;
  }

  hr {
    height: 1px;
    border: 0;
    background: rgba(74, 61, 76, 0.12);
  }

  .katex .cjk_fallback {
    font-family: $blog-font-wenkai;
    font-style: normal;
  }
}

.article-footer {
  margin-top: 34px;
  padding-top: 22px;
  border-top: 1px solid rgba(74, 61, 76, 0.1);
}

.article-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  margin-bottom: 16px;
}

.article-tag {
  padding: 3px 9px;
  border: 1px solid rgba(123, 167, 217, 0.22);
  border-radius: 4px;
  background: rgba(123, 167, 217, 0.07);
  color: #5f7f9f;
  font-size: 11px;
}

.copyright {
  margin: 0;
  color: $blog-text-soft;
  font-size: 12px;
  line-height: 1.8;

  strong {
    color: $blog-text-main;
  }

  a {
    color: #527ba6;
  }
}

.article-navigation {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
  margin-top: 18px;
}

.article-nav-item {
  min-height: 92px;
  padding: 16px 18px;
  border: 1px solid rgba(74, 61, 76, 0.09);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.68);
  font: inherit;
  text-align: left;
  cursor: pointer;
  transition: border-color 0.2s ease, background 0.2s ease;

  &:hover {
    border-color: rgba(79, 131, 189, 0.28);
    background: rgba(255, 255, 255, 0.9);
  }

  &.is-next {
    text-align: right;
  }

  .nav-label {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    margin-bottom: 8px;
    color: $blog-text-soft;
    font-size: 11px;
  }

  strong {
    display: -webkit-box;
    overflow: hidden;
    color: $blog-text-strong;
    font-size: 14px;
    font-weight: 600;
    line-height: 1.55;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
  }
}

.article-sidebar {
  position: sticky;
  top: 92px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.toc-card,
.author-card {
  border: 1px solid rgba(74, 61, 76, 0.09);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.66);
}

.toc-card {
  max-height: calc(100vh - 210px);
  overflow: hidden;
}

.toc-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  border-bottom: 1px solid rgba(74, 61, 76, 0.08);
  color: $blog-text-strong;
  font-size: 12px;
  font-weight: 700;

  small {
    color: $blog-text-soft;
    font-family: $blog-font-mono;
    font-size: 10px;
    font-weight: 400;
  }
}

.toc-list {
  max-height: calc(100vh - 270px);
  overflow-y: auto;
  padding: 8px;

  button {
    position: relative;
    display: block;
    width: 100%;
    min-height: 32px;
    padding: 5px 9px;
    border: 0;
    border-radius: 4px;
    background: transparent;
    color: $blog-text-main;
    font: inherit;
    font-size: 12px;
    line-height: 1.55;
    text-align: left;
    cursor: pointer;
    transition: background 0.2s ease, color 0.2s ease;

    &:hover {
      background: rgba(123, 167, 217, 0.08);
      color: $blog-text-strong;
    }

    &.level-3 {
      padding-left: 21px;
      color: $blog-text-soft;
    }

    &.is-active {
      background: rgba(123, 167, 217, 0.12);
      color: #4f7aa6;
      font-weight: 600;
    }
  }
}

.author-card {
  padding: 18px;
}

.author-avatar {
  border: 1px solid rgba(74, 61, 76, 0.08);
  background: rgba(123, 167, 217, 0.15);
  color: #527ba6;
  font-size: 16px;
}

.author-info {
  display: flex;
  flex-direction: column;
  gap: 3px;
  margin-top: 10px;

  strong {
    color: $blog-text-strong;
    font-size: 14px;
  }

  span {
    color: $blog-text-soft;
    font-size: 11px;
  }
}

.channel-button {
  display: flex;
  width: 100%;
  min-height: 34px;
  align-items: center;
  justify-content: center;
  gap: 5px;
  margin-top: 16px;
  padding: 0 10px;
  border: 1px solid rgba(79, 131, 189, 0.2);
  border-radius: 5px;
  background: rgba(79, 131, 189, 0.06);
  color: #4f7aa6;
  font: inherit;
  font-size: 12px;
  cursor: pointer;
  transition: background 0.2s ease, border-color 0.2s ease;

  &:hover {
    border-color: rgba(79, 131, 189, 0.36);
    background: rgba(79, 131, 189, 0.1);
  }
}

@media (max-width: 1024px) {
  .article-layout {
    grid-template-columns: minmax(0, 820px);
  }

  .article-sidebar {
    display: none;
  }

  .mobile-toc {
    display: block;
  }
}

@media (max-width: 768px) {
  .article-page {
    padding-top: 72px;
  }

  .reading-progress {
    top: 64px;
  }

  .article-shell {
    width: min(100% - 28px, 720px);
    padding: 16px 0 52px;
  }

  .article-breadcrumb {
    margin-bottom: 12px;
  }

  .article-main {
    padding: 28px 18px 26px;
  }

  .article-header {
    padding-bottom: 22px;

    h1 {
      margin-top: 10px;
      font-size: 29px;
      line-height: 1.4;
    }
  }

  .article-summary {
    font-size: 14px;
  }

  .article-meta {
    gap: 9px 14px;
  }

  .article-content {
    padding-top: 22px;
  }

  ::v-deep .markdown-body {
    font-size: 17px;
    line-height: 1.9;

    h2 {
      margin-top: 1.8em;
    }

    pre {
      padding: 15px 14px;
    }
  }

  .article-navigation {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
