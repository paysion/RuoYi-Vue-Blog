<template>
  <teleport to="body">
    <transition name="search-layer">
      <div
        v-if="modelValue"
        class="search-overlay"
        @mousedown.self="close"
      >
        <section
          ref="dialog"
          class="search-dialog"
          role="dialog"
          aria-modal="true"
          aria-label="站内搜索"
          @keydown="handleDialogKeydown"
        >
          <header class="search-header">
            <div class="search-input-row">
              <div class="search-box">
                <svg-icon icon-class="ph-magnifying-glass" class-name="search-leading-icon" />
                <input
                  ref="searchInput"
                  v-model="keyword"
                  type="search"
                  maxlength="50"
                  autocomplete="off"
                  role="combobox"
                  aria-label="搜索文章"
                  aria-controls="blog-search-overlay-results"
                  :aria-expanded="normalizedKeyword && results.length ? 'true' : 'false'"
                  placeholder="搜索文章标题、摘要、正文或标签..."
                  @keydown.enter.prevent="submitSearch"
                />
                <button
                  v-if="keyword"
                  type="button"
                  class="clear-input"
                  aria-label="清空关键词"
                  @click="clearKeyword"
                >
                  <svg-icon icon-class="ph-x" />
                </button>
              </div>
              <button type="button" class="close-button" aria-label="关闭搜索" @click="close">
                <span>关闭</span>
                <svg-icon icon-class="ph-x" />
              </button>
            </div>

            <div class="search-hints">
              <span>仅搜索已发布文章</span>
              <span class="shortcut-hint"><kbd>Esc</kbd> 关闭</span>
            </div>
          </header>

          <div id="blog-search-overlay-results" class="search-content">
            <template v-if="!normalizedKeyword">
              <section v-if="recentSearches.length" class="recent-section">
                <div class="section-heading">
                  <span>最近搜索</span>
                  <button type="button" @click="clearRecent">清空记录</button>
                </div>
                <div class="recent-list">
                  <button
                    v-for="item in recentSearches"
                    :key="item"
                    type="button"
                    class="recent-chip"
                    @click="applyRecent(item)"
                  >
                    <span class="recent-dot"></span>
                    <span>{{ item }}</span>
                  </button>
                </div>
              </section>

              <div v-else class="search-welcome">
                <div class="welcome-icon">
                  <svg-icon icon-class="ph-magnifying-glass" />
                </div>
                <h3>想找点什么？</h3>
                <p>输入关键词，快速查找标题、摘要、正文和标签中的匹配内容。</p>
              </div>
            </template>

            <template v-else>
              <div class="result-heading">
                <span>快速结果</span>
                <span v-if="!loading && !error">{{ total }} 条匹配</span>
              </div>

              <div v-if="error" class="search-state search-error">
                <p>{{ error }}</p>
                <button type="button" @click="retrySearch">重新搜索</button>
              </div>

              <div v-else-if="loading" class="search-state search-loading" aria-live="polite">
                <span class="loading-spinner"></span>
                <p>正在搜索“{{ normalizedKeyword }}”...</p>
              </div>

              <template v-else-if="results.length">
                <div class="result-list">
                  <button
                    v-for="item in results"
                    :key="item.id"
                    type="button"
                    class="result-item"
                    @click="openArticle(item)"
                  >
                    <span class="result-icon">
                      <svg-icon icon-class="ph-article" />
                    </span>
                    <span class="result-main">
                      <strong class="result-title">
                        <template
                          v-for="(part, index) in highlight(item.title)"
                          :key="`title-${index}`"
                        >
                          <mark v-if="part.match">{{ part.text }}</mark>
                          <template v-else>{{ part.text }}</template>
                        </template>
                      </strong>
                      <span class="result-excerpt">
                        <template
                          v-for="(part, index) in highlight(item.excerpt || item.summary || '暂无摘要')"
                          :key="`excerpt-${index}`"
                        >
                          <mark v-if="part.match">{{ part.text }}</mark>
                          <template v-else>{{ part.text }}</template>
                        </template>
                      </span>
                      <span class="result-meta">
                        <span v-if="item.categoryName">{{ item.categoryName }}</span>
                        <span v-if="item.authorName">{{ item.authorName }}</span>
                        <span>{{ formatDate(item.createTime) }}</span>
                      </span>
                    </span>
                    <svg-icon icon-class="ph-arrow-up-right" class-name="result-arrow" />
                  </button>
                </div>

                <div class="result-footer">
                  <span><kbd>Enter</kbd> 查看全部结果</span>
                  <button type="button" class="all-results-button" @click="submitSearch">
                    查看全部 {{ total }} 条结果
                    <svg-icon icon-class="ph-arrow-up-right" />
                  </button>
                </div>
              </template>

              <div v-else class="search-state search-empty">
                <span class="empty-icon"><svg-icon icon-class="ph-files" /></span>
                <h3>没有找到相关文章</h3>
                <p>换一个更简短的关键词，或检查输入内容后再试。</p>
              </div>
            </template>
          </div>
        </section>
      </div>
    </transition>
  </teleport>
</template>

<script>
import { searchArticles } from '@shared/api/blog_article/article'
import {
  addRecentSearch,
  clearRecentSearches,
  getRecentSearches,
  splitHighlight
} from '@/utils/search'

export default {
  name: 'BlogSearchOverlay',
  props: {
    modelValue: {
      type: Boolean,
      default: false
    }
  },
  emits: ['update:modelValue'],
  data() {
    return {
      keyword: '',
      results: [],
      total: 0,
      loading: false,
      error: '',
      recentSearches: [],
      searchTimer: null,
      requestId: 0
    }
  },
  computed: {
    normalizedKeyword() {
      return String(this.keyword || '').trim()
    }
  },
  watch: {
    modelValue(open) {
      document.body.classList.toggle('blog-search-open', Boolean(open))
      if (open) {
        this.recentSearches = getRecentSearches()
        this.$nextTick(() => this.focusInput())
      } else {
        clearTimeout(this.searchTimer)
        this.requestId += 1
        this.loading = false
      }
    },
    keyword() {
      this.queueSearch()
    }
  },
  mounted() {
    window.addEventListener('keydown', this.handleGlobalKeydown)
  },
  beforeUnmount() {
    clearTimeout(this.searchTimer)
    window.removeEventListener('keydown', this.handleGlobalKeydown)
    document.body.classList.remove('blog-search-open')
  },
  methods: {
    focusInput() {
      if (this.$refs.searchInput && typeof this.$refs.searchInput.focus === 'function') {
        this.$refs.searchInput.focus()
      }
    },
    close() {
      this.$emit('update:modelValue', false)
    },
    clearKeyword() {
      this.keyword = ''
      this.$nextTick(() => this.focusInput())
    },
    queueSearch() {
      clearTimeout(this.searchTimer)
      const term = this.normalizedKeyword
      const currentRequestId = ++this.requestId
      this.error = ''

      if (!term) {
        this.results = []
        this.total = 0
        this.loading = false
        return
      }

      this.results = []
      this.total = 0
      this.loading = true
      this.searchTimer = window.setTimeout(() => {
        this.fetchResults(term, currentRequestId)
      }, 250)
    },
    async fetchResults(term, currentRequestId) {
      try {
        const res = await searchArticles({
          keyword: term,
          pageNum: 1,
          pageSize: 5
        })
        if (currentRequestId !== this.requestId) return
        this.results = res.rows || []
        this.total = Number(res.total || 0)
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
      const term = this.normalizedKeyword
      if (!term) return
      clearTimeout(this.searchTimer)
      const currentRequestId = ++this.requestId
      this.error = ''
      this.loading = true
      this.fetchResults(term, currentRequestId)
    },
    applyRecent(term) {
      this.keyword = term
      this.$nextTick(() => this.focusInput())
    },
    clearRecent() {
      this.recentSearches = clearRecentSearches()
    },
    submitSearch() {
      const term = this.normalizedKeyword
      if (!term) return
      this.recentSearches = addRecentSearch(term)
      this.close()
      this.$router.push({
        name: 'BlogSearch',
        query: { q: term }
      }).catch(() => {})
    },
    openArticle(article) {
      if (!article || article.id == null) return
      if (this.normalizedKeyword) {
        this.recentSearches = addRecentSearch(this.normalizedKeyword)
      }
      this.close()
      this.$router.push({
        name: 'ArticleDetail',
        params: { id: article.id }
      }).catch(() => {})
    },
    highlight(text) {
      return splitHighlight(text, this.normalizedKeyword)
    },
    formatDate(value) {
      if (!value) return ''
      return String(value).replace('T', ' ').slice(0, 10)
    },
    handleGlobalKeydown(event) {
      if (!this.modelValue) return
      if (event.key === 'Escape') {
        event.preventDefault()
        this.close()
      } else if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault()
        this.focusInput()
      }
    },
    handleDialogKeydown(event) {
      if (event.key !== 'Tab') return
      const dialog = this.$refs.dialog
      if (!dialog) return
      const focusable = Array.from(
        dialog.querySelectorAll('button:not([disabled]), input:not([disabled]), [href], [tabindex]:not([tabindex="-1"])')
      ).filter(element => element.offsetParent !== null)
      if (!focusable.length) return
      const first = focusable[0]
      const last = focusable[focusable.length - 1]
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault()
        last.focus()
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault()
        first.focus()
      }
    }
  }
}
</script>

<style lang="scss" scoped>
:global(body.blog-search-open) {
  overflow: hidden;
}

.search-overlay {
  position: fixed;
  z-index: 2000;
  inset: 0;
  display: flex;
  align-items: flex-start;
  justify-content: center;
  padding: clamp(72px, 10vh, 112px) 24px 24px;
  background: rgba(35, 40, 50, 0.42);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
}

.search-dialog {
  display: flex;
  width: min(736px, 100%);
  max-height: min(76vh, 720px);
  flex-direction: column;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.78);
  border-radius: 20px;
  background: rgba(250, 251, 252, 0.97);
  color: $blog-text-main;
  font-family: $blog-font-wenkai;
  box-shadow: 0 28px 80px rgba(35, 42, 55, 0.24);
}

.search-header {
  flex: none;
  padding: 20px 22px 13px;
  border-bottom: 1px solid rgba(74, 61, 76, 0.08);
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.94), rgba(246, 249, 253, 0.9));
}

.search-input-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.search-box {
  display: flex;
  min-width: 0;
  height: 48px;
  flex: 1;
  align-items: center;
  gap: 10px;
  padding: 0 12px 0 15px;
  border: 1px solid rgba(95, 130, 167, 0.2);
  border-radius: 13px;
  background: rgba(255, 255, 255, 0.9);
  transition: border-color 180ms ease, box-shadow 180ms ease;

  &:focus-within {
    border-color: rgba(95, 130, 167, 0.5);
    box-shadow: 0 0 0 3px rgba(123, 167, 217, 0.13);
  }

  .search-leading-icon {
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
    font: inherit;
    font-size: 17px;

    &::-webkit-search-cancel-button {
      display: none;
    }

    &::placeholder {
      color: #a39aa7;
      font-size: 14px;
    }
  }
}

.clear-input,
.close-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 0;
  background: transparent;
  cursor: pointer;
}

.clear-input {
  width: 28px;
  height: 28px;
  flex: none;
  border-radius: 50%;
  color: $blog-text-soft;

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

.close-button {
  height: 42px;
  flex: none;
  gap: 4px;
  padding: 0 8px;
  border-radius: 9px;
  color: #7c7480;
  font: inherit;
  font-size: 13px;
  transition: color 160ms ease, background-color 160ms ease;

  .svg-icon {
    width: 17px;
    height: 17px;
  }

  &:hover,
  &:focus-visible {
    background: rgba(123, 167, 217, 0.1);
    color: #4d6f98;
  }
}

.search-hints {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  margin-top: 11px;
  padding: 0 3px;
  color: $blog-text-soft;
  font-size: 11px;
}

kbd {
  display: inline-flex;
  min-width: 22px;
  height: 20px;
  align-items: center;
  justify-content: center;
  padding: 0 5px;
  border: 1px solid rgba(107, 93, 107, 0.15);
  border-bottom-width: 2px;
  border-radius: 5px;
  background: rgba(255, 255, 255, 0.78);
  color: #776c7b;
  font-family: $blog-font-mono;
  font-size: 10px;
  line-height: 1;
}

.search-content {
  min-height: 200px;
  flex: 1;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding: 16px 18px 18px;
}

.recent-section {
  padding: 4px 4px 8px;
}

.section-heading,
.result-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  color: $blog-text-soft;
  font-size: 12px;
}

.section-heading {
  margin-bottom: 12px;

  button {
    border: 0;
    background: transparent;
    color: #7d91a8;
    font: inherit;
    font-size: 11px;
    cursor: pointer;

    &:hover,
    &:focus-visible {
      color: #4d6f98;
    }
  }
}

.recent-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.recent-chip {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  max-width: 100%;
  min-height: 34px;
  padding: 0 13px;
  overflow: hidden;
  border: 1px solid rgba(123, 167, 217, 0.18);
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.72);
  color: #615b66;
  font: inherit;
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: pointer;
  transition: border-color 160ms ease, color 160ms ease, background-color 160ms ease;

  .recent-dot {
    width: 5px;
    height: 5px;
    flex: none;
    border-radius: 50%;
    background: #8fb3db;
  }

  &:hover,
  &:focus-visible {
    border-color: rgba(123, 167, 217, 0.42);
    background: rgba(123, 167, 217, 0.09);
    color: #456b98;
  }
}

.search-welcome,
.search-state {
  display: grid;
  justify-items: center;
  padding: 48px 24px;
  text-align: center;
}

.welcome-icon,
.empty-icon {
  display: grid;
  width: 54px;
  height: 54px;
  place-items: center;
  border-radius: 16px;
  background: rgba(123, 167, 217, 0.11);
  color: #6c91bc;

  .svg-icon {
    width: 26px;
    height: 26px;
  }
}

.search-welcome h3,
.search-state h3 {
  margin: 16px 0 7px;
  color: $blog-text-strong;
  font-size: 17px;
}

.search-welcome p,
.search-state p {
  max-width: 390px;
  margin: 0;
  color: $blog-text-soft;
  font-size: 13px;
  line-height: 1.75;
}

.result-heading {
  margin-bottom: 8px;
  padding: 0 4px;
}

.result-list {
  display: grid;
  gap: 4px;
}

.result-item {
  display: flex;
  width: 100%;
  align-items: flex-start;
  gap: 12px;
  padding: 13px 10px;
  border: 0;
  border-radius: 12px;
  background: transparent;
  color: inherit;
  font: inherit;
  text-align: left;
  cursor: pointer;
  transition: background-color 160ms ease;

  &:hover,
  &:focus-visible {
    background: rgba(123, 167, 217, 0.085);
    outline: none;

    .result-title {
      color: #3f6d9f;
    }

    .result-arrow {
      color: #5f87b9;
      opacity: 1;
      transform: translate(2px, -2px);
    }
  }
}

.result-icon {
  display: grid;
  width: 34px;
  height: 34px;
  flex: none;
  place-items: center;
  margin-top: 2px;
  border-radius: 10px;
  background: rgba(123, 167, 217, 0.1);
  color: #668eb9;

  .svg-icon {
    width: 17px;
    height: 17px;
  }
}

.result-main {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
}

.result-title {
  color: $blog-text-strong;
  font-size: 15px;
  font-weight: 700;
  line-height: 1.55;
  transition: color 160ms ease;
}

.result-excerpt {
  display: -webkit-box;
  margin-top: 4px;
  overflow: hidden;
  color: #756b76;
  font-size: 12px;
  line-height: 1.65;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.result-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 7px;
  color: $blog-text-soft;
  font-size: 11px;

  span + span::before {
    margin-right: 10px;
    color: rgba(155, 143, 160, 0.55);
    content: '·';
  }
}

mark {
  border-radius: 3px;
  background: rgba(240, 168, 160, 0.28);
  color: #925a53;
  padding: 0 2px;
}

.result-arrow {
  width: 15px;
  height: 15px;
  flex: none;
  margin-top: 5px;
  color: #8ca6c1;
  opacity: 0.7;
  transition: transform 160ms ease, color 160ms ease, opacity 160ms ease;
}

.result-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 10px;
  padding: 13px 7px 0;
  border-top: 1px solid rgba(74, 61, 76, 0.08);
  color: $blog-text-soft;
  font-size: 11px;
}

.all-results-button {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 6px 10px;
  border: 0;
  border-radius: 8px;
  background: rgba(123, 167, 217, 0.11);
  color: #4f75a1;
  font: inherit;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;

  .svg-icon {
    width: 13px;
    height: 13px;
  }

  &:hover,
  &:focus-visible {
    background: rgba(123, 167, 217, 0.19);
  }
}

.search-loading {
  gap: 13px;
  padding-top: 58px;
}

.loading-spinner {
  width: 24px;
  height: 24px;
  border: 2px solid rgba(123, 167, 217, 0.2);
  border-top-color: #668eb9;
  border-radius: 50%;
  animation: search-spin 700ms linear infinite;
}

.search-error button {
  margin-top: 12px;
  padding: 6px 12px;
  border: 1px solid rgba(123, 167, 217, 0.28);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.78);
  color: #4f75a1;
  font: inherit;
  font-size: 12px;
  cursor: pointer;
}

@keyframes search-spin {
  to {
    transform: rotate(360deg);
  }
}

.search-layer-enter-active,
.search-layer-leave-active {
  transition: opacity 180ms ease;

  .search-dialog {
    transition: transform 220ms cubic-bezier(0.2, 0.8, 0.2, 1), opacity 180ms ease;
  }
}

.search-layer-enter-from,
.search-layer-leave-to {
  opacity: 0;

  .search-dialog {
    opacity: 0;
    transform: translateY(-12px) scale(0.985);
  }
}

@media (max-width: 768px) {
  .search-overlay {
    align-items: stretch;
    padding: 0;
    background: rgba(250, 251, 252, 0.98);
    backdrop-filter: none;
    -webkit-backdrop-filter: none;
  }

  .search-dialog {
    width: 100%;
    height: 100dvh;
    max-height: none;
    border: 0;
    border-radius: 0;
    box-shadow: none;
  }

  .search-header {
    padding: max(14px, env(safe-area-inset-top)) 14px 11px;
  }

  .search-input-row {
    gap: 5px;
  }

  .search-box {
    height: 46px;
    border-radius: 12px;
  }

  .close-button {
    padding: 0 5px;

    span {
      display: none;
    }
  }

  .search-hints {
    margin-top: 8px;
    padding: 0 2px;
  }

  .shortcut-hint {
    display: none;
  }

  .search-content {
    padding: 14px 10px 24px;
  }

  .result-item {
    padding: 13px 8px;
  }

  .result-footer {
    padding-right: 4px;
    padding-left: 4px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .search-layer-enter-active,
  .search-layer-leave-active,
  .search-dialog,
  .loading-spinner {
    transition: none;
    animation: none;
  }
}
</style>