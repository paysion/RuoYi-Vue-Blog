<template>
  <div class="search-page">
    <div class="search-shell">
      <header class="search-hero">
        <div class="hero-copy">
          <span class="hero-kicker">SEARCH LIBRARY</span>
          <h1>站内搜索</h1>
          <p>在技术笔记、行测、申论与生活文章中，查找标题、摘要、正文和标签里的内容。</p>
        </div>

        <form class="search-form" role="search" @submit.prevent="submitSearch">
          <svg-icon icon-class="ph-magnifying-glass" class-name="form-icon" />
          <input
            ref="searchInput"
            v-model="searchInput"
            type="search"
            maxlength="50"
            autocomplete="off"
            aria-label="搜索文章"
            placeholder="输入关键词，例如 Spring、资料分析、复盘..."
          />
          <button
            v-if="searchInput"
            type="button"
            class="form-clear"
            aria-label="清空关键词"
            @click="clearInput"
          >
            <svg-icon icon-class="ph-x" />
          </button>
          <button type="submit" class="form-submit">搜索</button>
        </form>
      </header>

      <section v-if="!keyword" class="search-landing">
        <template v-if="recentSearches.length">
          <div class="landing-heading">
            <div>
              <span class="section-kicker">RECENT</span>
              <h2>最近搜索</h2>
            </div>
            <button type="button" class="text-button" @click="clearRecent">清空记录</button>
          </div>
          <div class="recent-grid">
            <button
              v-for="item in recentSearches"
              :key="item"
              type="button"
              class="recent-card"
              @click="applyRecent(item)"
            >
              <span class="recent-dot"></span>
              <span>{{ item }}</span>
              <svg-icon icon-class="ph-arrow-up-right" />
            </button>
          </div>
        </template>

        <div v-else class="landing-empty">
          <span class="landing-icon"><svg-icon icon-class="ph-magnifying-glass" /></span>
          <h2>输入关键词，开始查找文章</h2>
          <p>搜索第一版会优先匹配标题，再依次匹配摘要、正文与标签，并且只展示已发布内容。</p>
        </div>
      </section>

      <main v-else class="search-body">
        <div class="result-overview">
          <div>
            <span class="section-kicker">SEARCH RESULTS</span>
            <h2>“{{ keyword }}”的搜索结果</h2>
          </div>
          <div class="total-count">
            <strong>{{ total }}</strong>
            <span>篇文章</span>
          </div>
        </div>

        <div class="channel-tabs" role="group" aria-label="按频道筛选">
          <button
            v-for="channel in channels"
            :key="channel.code || 'all'"
            type="button"
            class="channel-tab"
            :class="{ 'is-active': activeCategory === channel.code }"
            :aria-pressed="activeCategory === channel.code ? 'true' : 'false'"
            @click="selectCategory(channel.code)"
          >
            {{ channel.label }}
          </button>
        </div>

        <div v-loading="loading" class="result-feed">
          <div v-if="error" class="feed-state feed-error">
            <span class="state-icon"><svg-icon icon-class="ph-magnifying-glass" /></span>
            <h3>搜索暂时没有完成</h3>
            <p>{{ error }}</p>
            <button type="button" @click="retrySearch">重新搜索</button>
          </div>

          <div v-else-if="!loading && results.length" class="result-list">
            <article
              v-for="item in results"
              :key="item.id"
              class="result-row"
              tabindex="0"
              role="link"
              @click="goArticle(item)"
              @keydown.enter="goArticle(item)"
            >
              <div
                v-if="item.cover"
                class="result-cover"
                :style="coverStyle(item)"
                aria-hidden="true"
              ></div>

              <div class="result-copy">
                <div class="result-meta">
                  <span class="meta-category">{{ item.categoryName || '未分类' }}</span>
                  <span v-if="item.authorName">{{ item.authorName }}</span>
                  <span>{{ formatDate(item.createTime) }}</span>
                </div>

                <h3 class="result-title">
                  <template
                    v-for="(part, index) in highlight(item.title)"
                    :key="`title-${index}`"
                  >
                    <mark v-if="part.match">{{ part.text }}</mark>
                    <template v-else>{{ part.text }}</template>
                  </template>
                </h3>

                <p class="result-excerpt">
                  <template
                    v-for="(part, index) in highlight(item.excerpt || item.summary || '暂无摘要')"
                    :key="`excerpt-${index}`"
                  >
                    <mark v-if="part.match">{{ part.text }}</mark>
                    <template v-else>{{ part.text }}</template>
                  </template>
                </p>

                <div class="result-footer">
                  <div class="result-tags">
                    <span
                      v-for="tag in (item.tags || []).slice(0, 4)"
                      :key="tag.id"
                      class="result-tag"
                    >
                      <template
                        v-for="(part, index) in highlight(tag.name)"
                        :key="`tag-${tag.id}-${index}`"
                      >
                        <mark v-if="part.match">{{ part.text }}</mark>
                        <template v-else>{{ part.text }}</template>
                      </template>
                    </span>
                  </div>

                  <div class="result-stats">
                    <span>{{ item.viewCount || 0 }} 阅读</span>
                    <span>{{ item.likeCount || 0 }} 赞</span>
                    <span class="read-more">
                      阅读全文
                      <svg-icon icon-class="ph-arrow-up-right" />
                    </span>
                  </div>
                </div>
              </div>
            </article>
          </div>

          <div v-else-if="!loading" class="feed-state feed-empty">
            <span class="state-icon"><svg-icon icon-class="ph-files" /></span>
            <h3>没有找到匹配文章</h3>
            <p>可以尝试更简短的关键词，或切换到“全部”频道扩大搜索范围。</p>
            <button v-if="activeCategory" type="button" @click="selectCategory('')">查看全部频道</button>
          </div>
        </div>

        <div v-if="total > queryParams.pageSize" class="search-pager">
          <el-pagination
            background
            layout="prev, pager, next"
            :current-page="queryParams.pageNum"
            :page-size="queryParams.pageSize"
            :total="total"
            @current-change="handlePageChange"
          />
        </div>
      </main>
    </div>
  </div>
</template>

<script>
import { searchArticles } from '@shared/api/blog_article/article'
import { resolveResourceUrl } from '@shared/utils/blogResource'
import {
  addRecentSearch,
  clearRecentSearches,
  getRecentSearches,
  splitHighlight
} from '@/utils/search'

export default {
  name: 'BlogSearch',
  data() {
    return {
      searchInput: '',
      keyword: '',
      activeCategory: '',
      channels: [
        { code: '', label: '全部' },
        { code: 'tech', label: '技术' },
        { code: 'xingce', label: '行测' },
        { code: 'shenlun', label: '申论' },
        { code: 'life', label: '生活' }
      ],
      results: [],
      total: 0,
      loading: false,
      error: '',
      recentSearches: [],
      queryParams: {
        pageNum: 1,
        pageSize: 10
      },
      requestId: 0
    }
  },
  watch: {
    '$route.query': {
      handler() {
        this.syncFromRoute()
      },
      deep: true
    }
  },
  created() {
    this.syncFromRoute()
  },
  mounted() {
    if (!this.keyword) {
      this.$nextTick(() => this.focusInput())
    }
  },
  beforeUnmount() {
    this.requestId += 1
  },
  methods: {
    focusInput() {
      if (this.$refs.searchInput && typeof this.$refs.searchInput.focus === 'function') {
        this.$refs.searchInput.focus()
      }
    },
    parsePage(value) {
      const page = Number(value)
      return Number.isInteger(page) && page > 0 ? page : 1
    },
    syncFromRoute() {
      this.requestId += 1
      const keyword = String(this.$route.query.q || '').trim().slice(0, 50)
      const rawCategory = String(this.$route.query.category || '')
      const category = this.channels.some(channel => channel.code && channel.code === rawCategory)
        ? rawCategory
        : ''
      const pageNum = this.parsePage(this.$route.query.page)

      this.keyword = keyword
      this.searchInput = keyword
      this.activeCategory = category
      this.queryParams.pageNum = pageNum

      if (!keyword) {
        this.loading = false
        this.error = ''
        this.results = []
        this.total = 0
        this.recentSearches = getRecentSearches()
        return
      }

      this.loadResults(keyword, category, pageNum)
    },
    async loadResults(keyword, category, pageNum) {
      const currentRequestId = ++this.requestId
      this.loading = true
      this.error = ''
      this.results = []
      this.total = 0

      try {
        const res = await searchArticles({
          keyword,
          categoryCode: category || undefined,
          pageNum,
          pageSize: this.queryParams.pageSize
        })
        if (currentRequestId !== this.requestId) return

        this.results = res.rows || []
        this.total = Number(res.total || 0)
        this.recentSearches = addRecentSearch(keyword)

        if (pageNum > 1 && this.results.length === 0 && this.total > 0) {
          const lastPage = Math.max(1, Math.ceil(this.total / this.queryParams.pageSize))
          if (lastPage !== pageNum) {
            this.goPage(lastPage)
          }
        }
      } catch (error) {
        if (currentRequestId !== this.requestId) return
        this.results = []
        this.total = 0
        this.error = '搜索服务暂时不可用，请稍后重试。'
      } finally {
        if (currentRequestId === this.requestId) {
          this.loading = false
        }
      }
    },
    retrySearch() {
      if (!this.keyword) return
      this.loadResults(this.keyword, this.activeCategory, this.queryParams.pageNum)
    },
    submitSearch() {
      const term = String(this.searchInput || '').trim()
      if (!term) {
        this.$message.warning('请输入搜索关键词')
        this.focusInput()
        return
      }
      const query = { q: term }
      if (this.activeCategory) {
        query.category = this.activeCategory
      }
      this.$router.push({ name: 'BlogSearch', query }).catch(() => {})
    },
    clearInput() {
      this.searchInput = ''
      this.$nextTick(() => this.focusInput())
    },
    selectCategory(code) {
      if (code === this.activeCategory) return
      const query = { q: this.keyword }
      if (code) query.category = code
      this.$router.push({ name: 'BlogSearch', query }).catch(() => {})
    },
    handlePageChange(page) {
      this.goPage(page)
    },
    goPage(page) {
      const safePage = Math.max(1, Number(page) || 1)
      const query = { q: this.keyword }
      if (this.activeCategory) query.category = this.activeCategory
      if (safePage > 1) query.page = String(safePage)
      this.$router.push({ name: 'BlogSearch', query }).catch(() => {})
      window.scrollTo({ top: 0, behavior: 'smooth' })
    },
    applyRecent(term) {
      this.$router.push({ name: 'BlogSearch', query: { q: term } }).catch(() => {})
    },
    clearRecent() {
      this.recentSearches = clearRecentSearches()
    },
    goArticle(article) {
      if (!article || article.id == null) return
      this.recentSearches = addRecentSearch(this.keyword)
      this.$router.push({ name: 'ArticleDetail', params: { id: article.id } }).catch(() => {})
    },
    coverStyle(item) {
      const cover = resolveResourceUrl(item.cover)
      return cover ? { backgroundImage: `url(${cover})` } : {}
    },
    highlight(text) {
      return splitHighlight(text, this.keyword)
    },
    formatDate(value) {
      if (!value) return ''
      return String(value).replace('T', ' ').slice(0, 10)
    }
  }
}
</script>

<style lang="scss" scoped>
.search-page {
  min-height: 100vh;
  padding-top: 88px;
  background: $blog-bg-page;
}

.search-shell {
  width: min(1120px, calc(100% - 48px));
  margin: 0 auto;
  padding: 30px 0 80px;
}

.search-hero {
  position: relative;
  overflow: hidden;
  padding: 34px 36px 32px;
  border: 1px solid rgba(255, 255, 255, 0.76);
  border-radius: 20px;
  background:
    radial-gradient(circle at 88% 12%, rgba(240, 168, 160, 0.18), transparent 30%),
    radial-gradient(circle at 8% 0%, rgba(123, 167, 217, 0.2), transparent 36%),
    rgba(255, 255, 255, 0.72);
  box-shadow: $blog-shadow-soft;
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);

  &::after {
    position: absolute;
    top: -34px;
    right: 72px;
    width: 120px;
    height: 120px;
    border: 1px solid rgba(123, 167, 217, 0.14);
    border-radius: 50%;
    content: '';
  }
}

.hero-copy {
  position: relative;
  z-index: 1;

  .hero-kicker,
  .section-kicker {
    display: block;
    margin-bottom: 7px;
    color: #7d93ab;
    font-family: $blog-font-mono;
    font-size: 10px;
    letter-spacing: 2px;
  }

  h1 {
    margin: 0;
    color: $blog-text-strong;
    font-size: 34px;
    font-weight: 700;
    letter-spacing: 0.04em;
  }

  p {
    max-width: 650px;
    margin: 10px 0 0;
    color: $blog-text-soft;
    font-size: 14px;
    line-height: 1.8;
  }
}

.search-form {
  position: relative;
  z-index: 1;
  display: flex;
  max-width: 760px;
  height: 54px;
  align-items: center;
  gap: 10px;
  margin-top: 24px;
  padding: 0 7px 0 17px;
  border: 1px solid rgba(95, 130, 167, 0.2);
  border-radius: 15px;
  background: rgba(255, 255, 255, 0.9);
  box-shadow: 0 8px 24px rgba(96, 119, 147, 0.08);
  transition: border-color 180ms ease, box-shadow 180ms ease;

  &:focus-within {
    border-color: rgba(95, 130, 167, 0.48);
    box-shadow: 0 0 0 3px rgba(123, 167, 217, 0.12), 0 10px 28px rgba(96, 119, 147, 0.1);
  }

  .form-icon {
    width: 21px;
    height: 21px;
    flex: none;
    color: #5d83ae;
  }

  input {
    min-width: 0;
    height: 100%;
    flex: 1;
    border: 0;
    outline: 0;
    background: transparent;
    color: $blog-text-strong;
    font-family: $blog-font-wenkai;
    font-size: 16px;

    &::-webkit-search-cancel-button {
      display: none;
    }

    &::placeholder {
      color: #aaa2ad;
      font-size: 14px;
    }
  }
}

.form-clear {
  display: grid;
  width: 30px;
  height: 30px;
  flex: none;
  place-items: center;
  border: 0;
  border-radius: 50%;
  background: transparent;
  color: $blog-text-soft;
  cursor: pointer;

  .svg-icon {
    width: 16px;
    height: 16px;
  }

  &:hover,
  &:focus-visible {
    background: rgba(107, 93, 107, 0.08);
    color: $blog-text-strong;
  }
}

.form-submit {
  height: 40px;
  flex: none;
  padding: 0 22px;
  border: 0;
  border-radius: 10px;
  background: linear-gradient(135deg, #719dcc, #5f87b9);
  color: #fff;
  font-family: $blog-font-wenkai;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.05em;
  cursor: pointer;
  box-shadow: 0 5px 14px rgba(95, 135, 185, 0.24);
  transition: transform 160ms ease, box-shadow 160ms ease;

  &:hover,
  &:focus-visible {
    box-shadow: 0 7px 18px rgba(95, 135, 185, 0.32);
    transform: translateY(-1px);
  }
}

.search-landing {
  margin-top: 28px;
  padding: 28px 30px 30px;
  border: 1px solid rgba(255, 255, 255, 0.72);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.58);
  box-shadow: $blog-shadow-card;
}

.landing-heading,
.result-overview {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
}

.landing-heading h2,
.result-overview h2 {
  margin: 0;
  color: $blog-text-strong;
  font-size: 22px;
  font-weight: 700;
}

.text-button {
  border: 0;
  background: transparent;
  color: #7b91a8;
  font-family: $blog-font-wenkai;
  font-size: 12px;
  cursor: pointer;

  &:hover,
  &:focus-visible {
    color: #4d6f98;
  }
}

.recent-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
  margin-top: 18px;
}

.recent-card {
  display: flex;
  min-width: 0;
  min-height: 48px;
  align-items: center;
  gap: 10px;
  padding: 0 14px;
  border: 1px solid rgba(123, 167, 217, 0.16);
  border-radius: 11px;
  background: rgba(255, 255, 255, 0.72);
  color: $blog-text-main;
  font-family: $blog-font-wenkai;
  font-size: 14px;
  text-align: left;
  cursor: pointer;
  transition: border-color 160ms ease, background-color 160ms ease, transform 160ms ease;

  > span:nth-child(2) {
    min-width: 0;
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .recent-dot {
    width: 6px;
    height: 6px;
    flex: none;
    border-radius: 50%;
    background: #8fb3db;
  }

  .svg-icon {
    width: 14px;
    height: 14px;
    flex: none;
    color: #8ea8c3;
  }

  &:hover,
  &:focus-visible {
    border-color: rgba(123, 167, 217, 0.38);
    background: rgba(255, 255, 255, 0.94);
    transform: translateY(-2px);
  }
}

.landing-empty {
  display: grid;
  justify-items: center;
  padding: 38px 20px 30px;
  text-align: center;

  .landing-icon {
    display: grid;
    width: 58px;
    height: 58px;
    place-items: center;
    border-radius: 18px;
    background: rgba(123, 167, 217, 0.12);
    color: #668eb9;

    .svg-icon {
      width: 27px;
      height: 27px;
    }
  }

  h2 {
    margin: 18px 0 8px;
    color: $blog-text-strong;
    font-size: 21px;
  }

  p {
    max-width: 520px;
    margin: 0;
    color: $blog-text-soft;
    font-size: 13px;
    line-height: 1.8;
  }
}

.search-body {
  margin-top: 28px;
}

.result-overview {
  padding: 0 4px 17px;
  border-bottom: 1px solid rgba(74, 61, 76, 0.1);

  .total-count {
    display: flex;
    align-items: baseline;
    gap: 6px;
    flex: none;
    color: $blog-text-soft;
    font-size: 12px;

    strong {
      color: #4d78a8;
      font-family: $blog-font-mono;
      font-size: 30px;
      line-height: 1;
    }
  }
}

.channel-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 18px 0 16px;
}

.channel-tab {
  min-width: 62px;
  height: 34px;
  padding: 0 14px;
  border: 1px solid rgba(107, 93, 107, 0.11);
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.58);
  color: #716776;
  font-family: $blog-font-wenkai;
  font-size: 13px;
  cursor: pointer;
  transition: color 160ms ease, border-color 160ms ease, background-color 160ms ease;

  &:hover,
  &:focus-visible {
    border-color: rgba(123, 167, 217, 0.34);
    color: #4d6f98;
  }

  &.is-active {
    border-color: rgba(95, 135, 185, 0.35);
    background: rgba(123, 167, 217, 0.16);
    color: #3f6d9f;
    font-weight: 600;
  }
}

.result-feed {
  min-height: 360px;
  position: relative;
}

.result-list {
  display: grid;
  gap: 14px;
}

.result-row {
  display: flex;
  min-height: 180px;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.76);
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.68);
  box-shadow: $blog-shadow-card;
  cursor: pointer;
  transition: transform 180ms ease, box-shadow 180ms ease, border-color 180ms ease;

  &:hover,
  &:focus-visible {
    border-color: rgba(123, 167, 217, 0.34);
    box-shadow: $blog-shadow-hover;
    outline: none;
    transform: translateY(-3px);

    .result-title {
      color: #416f9f;
    }

    .read-more .svg-icon {
      transform: translate(2px, -2px);
    }
  }
}

.result-cover {
  width: 224px;
  min-height: 180px;
  flex: none;
  background-position: center;
  background-size: cover;
}

.result-copy {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  justify-content: center;
  padding: 22px 26px;
}

.result-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 14px;
  color: $blog-text-soft;
  font-size: 12px;

  .meta-category {
    color: #4d78a8;
    font-weight: 600;
  }

  span + span::before {
    margin-right: 14px;
    color: rgba(155, 143, 160, 0.5);
    content: '·';
  }
}

.result-title {
  margin: 9px 0 8px;
  color: $blog-text-strong;
  font-size: 20px;
  font-weight: 700;
  line-height: 1.5;
  transition: color 160ms ease;
}

.result-excerpt {
  display: -webkit-box;
  margin: 0;
  overflow: hidden;
  color: $blog-text-main;
  font-size: 14px;
  line-height: 1.8;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.result-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  margin-top: 15px;
  padding-top: 12px;
  border-top: 1px solid rgba(74, 61, 76, 0.08);
}

.result-tags {
  display: flex;
  min-width: 0;
  flex-wrap: wrap;
  gap: 6px;
}

.result-tag {
  padding: 2px 8px;
  border: 1px solid rgba(123, 167, 217, 0.2);
  border-radius: 5px;
  background: rgba(123, 167, 217, 0.08);
  color: #5f7f9f;
  font-size: 11px;
}

.result-stats {
  display: flex;
  flex: none;
  align-items: center;
  gap: 12px;
  color: $blog-text-soft;
  font-size: 11px;

  .read-more {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    color: $blog-accent-coral-deep;
    font-size: 12px;
    font-weight: 600;

    .svg-icon {
      width: 13px;
      height: 13px;
      transition: transform 160ms ease;
    }
  }
}

mark {
  border-radius: 3px;
  background: rgba(240, 168, 160, 0.3);
  color: #8f574f;
  padding: 0 2px;
}

.feed-state {
  display: grid;
  justify-items: center;
  padding: 72px 20px;
  text-align: center;

  .state-icon {
    display: grid;
    width: 58px;
    height: 58px;
    place-items: center;
    border-radius: 17px;
    background: rgba(123, 167, 217, 0.11);
    color: #6a91bb;

    .svg-icon {
      width: 27px;
      height: 27px;
    }
  }

  h3 {
    margin: 17px 0 7px;
    color: $blog-text-strong;
    font-size: 19px;
  }

  p {
    max-width: 460px;
    margin: 0;
    color: $blog-text-soft;
    font-size: 13px;
    line-height: 1.8;
  }

  button {
    margin-top: 15px;
    padding: 7px 14px;
    border: 1px solid rgba(123, 167, 217, 0.28);
    border-radius: 9px;
    background: rgba(255, 255, 255, 0.72);
    color: #4d6f98;
    font-family: $blog-font-wenkai;
    font-size: 12px;
    cursor: pointer;
  }
}

.search-pager {
  display: flex;
  justify-content: center;
  padding-top: 30px;
}

@media (max-width: 900px) {
  .recent-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .result-cover {
    width: 190px;
  }

  .result-stats > span:not(.read-more) {
    display: none;
  }
}

@media (max-width: 768px) {
  .search-page {
    padding-top: 72px;
  }

  .search-shell {
    width: min(100% - 28px, 720px);
    padding-top: 18px;
  }

  .search-hero {
    padding: 24px 18px 20px;
    border-radius: 16px;

    h1 {
      font-size: 28px;
    }

    p {
      font-size: 13px;
    }
  }

  .search-form {
    height: auto;
    min-height: 50px;
    flex-wrap: wrap;
    margin-top: 19px;
    padding: 7px 7px 7px 14px;
    border-radius: 13px;

    input {
      height: 36px;
      font-size: 14px;
    }

    .form-submit {
      height: 36px;
      padding: 0 17px;
    }
  }

  .search-landing {
    padding: 22px 16px;
  }

  .landing-heading,
  .result-overview {
    align-items: flex-start;
  }

  .recent-grid {
    grid-template-columns: 1fr;
  }

  .result-overview {
    h2 {
      font-size: 19px;
      line-height: 1.5;
    }

    .total-count strong {
      font-size: 26px;
    }
  }

  .channel-tabs {
    flex-wrap: nowrap;
    margin-right: -14px;
    padding-right: 14px;
    overflow-x: auto;
    scrollbar-width: none;

    &::-webkit-scrollbar {
      display: none;
    }
  }

  .channel-tab {
    flex: none;
  }

  .result-row {
    flex-direction: column;
  }

  .result-cover {
    width: 100%;
    height: 168px;
    min-height: 168px;
  }

  .result-copy {
    padding: 18px 16px;
  }

  .result-title {
    font-size: 18px;
  }

  .result-footer {
    align-items: flex-start;
    flex-direction: column;
    gap: 10px;
  }

  .result-stats {
    width: 100%;
    justify-content: flex-end;

    > span:not(.read-more) {
      display: inline;
    }
  }
}

@media (max-width: 420px) {
  .search-form {
    .form-icon {
      display: none;
    }

    padding-left: 11px;

    input {
      width: calc(100% - 78px);
      flex: 1 1 auto;
    }
  }

  .form-submit {
    padding: 0 14px;
  }
}
</style>