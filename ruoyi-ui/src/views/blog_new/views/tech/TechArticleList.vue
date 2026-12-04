<template>
  <div class="tech-page">
    <div class="tech-shell">
      <header class="tech-header">
        <div class="tech-heading">
          <span class="tech-kicker">ENGINEERING NOTES</span>
          <h1>技术笔记</h1>
          <p>记录 Java、后端工程、数据库与开发工具中的实践和思考。</p>
        </div>
        <div class="tech-total">
          <strong>{{ articleTotal }}</strong>
          <span>篇公开文章</span>
        </div>
      </header>

      <div class="tech-layout">
        <aside class="tech-sidebar">
          <div class="sidebar-label">文章分类</div>
          <nav class="category-nav" aria-label="技术文章分类">
            <button
              type="button"
              class="category-item"
              :class="{ 'is-active': !activeCategoryCode }"
              :aria-pressed="!activeCategoryCode ? 'true' : 'false'"
              @click="selectCategory('')"
            >
              <svg-icon icon-class="ph-files" />
              <span>全部文章</span>
            </button>
            <button
              v-for="category in categories"
              :key="category.id"
              type="button"
              class="category-item"
              :class="{ 'is-active': activeCategoryCode === category.code }"
              :aria-pressed="activeCategoryCode === category.code ? 'true' : 'false'"
              @click="selectCategory(category.code)"
            >
              <svg-icon icon-class="ph-code-simple" />
              <span>{{ category.name }}</span>
            </button>
          </nav>
        </aside>

        <main v-loading="loading" class="tech-feed">
          <div class="feed-head">
            <div>
              <span class="feed-eyebrow">CURRENT CHANNEL</span>
              <h2>{{ activeCategoryName }}</h2>
            </div>
            <span class="feed-count">{{ articleTotal }} 篇</span>
          </div>

          <div v-if="articleList.length" class="article-list">
            <article
              v-for="article in articleList"
              :key="article.id"
              class="article-item"
              tabindex="0"
              role="link"
              @click="goArticle(article.id)"
              @keydown.enter="goArticle(article.id)"
            >
              <div class="article-meta">
                <span><i class="el-icon-date"></i>{{ formatDate(article.createTime) }}</span>
                <span><i class="el-icon-collection-tag"></i>{{ article.categoryName || '技术' }}</span>
                <span><i class="el-icon-view"></i>{{ article.viewCount || 0 }} 次阅读</span>
              </div>

              <h3>{{ article.title }}</h3>
              <p class="article-summary">{{ article.summary || '暂无摘要' }}</p>

              <div class="article-footer">
                <div class="article-tags">
                  <span v-for="tag in article.tags || []" :key="tag.id" class="article-tag">
                    {{ tag.name }}
                  </span>
                </div>
                <span class="read-more">
                  阅读全文
                  <svg-icon icon-class="ph-arrow-up-right" />
                </span>
              </div>
            </article>
          </div>

          <el-empty
            v-else-if="!loading"
            class="tech-empty"
            :description="`${activeCategoryName}暂无文章`"
          />

          <div v-if="articleTotal > queryParams.pageSize" class="tech-pager">
            <el-pagination
              background
              layout="prev, pager, next"
              :current-page="queryParams.pageNum"
              :page-size="queryParams.pageSize"
              :total="articleTotal"
              @current-change="handlePageChange"
            />
          </div>
        </main>
      </div>
    </div>
  </div>
</template>

<script>
import { getCategoryTreeByCode } from '@/api/blog_article/category'
import { listArticle } from '@/api/blog_article/article'

export default {
  name: 'TechArticleList',
  data() {
    return {
      rootCategory: null,
      categories: [],
      activeCategoryCode: '',
      articleList: [],
      articleTotal: 0,
      loading: false,
      queryParams: {
        pageNum: 1,
        pageSize: 10
      }
    }
  },
  computed: {
    activeCategory() {
      return this.categories.find(category => category.code === this.activeCategoryCode) || null
    },
    activeCategoryName() {
      return this.activeCategory ? this.activeCategory.name : '全部技术文章'
    }
  },
  watch: {
    '$route.query.category'() {
      if (this.rootCategory) {
        this.syncCategoryFromRoute()
      }
    }
  },
  created() {
    this.loadCategories()
  },
  methods: {
    async loadCategories() {
      try {
        const res = await getCategoryTreeByCode('tech')
        const root = res.data || res
        if (!root || !root.id) {
          throw new Error('技术分类不存在')
        }
        this.rootCategory = root
        this.categories = root.children || []
        await this.syncCategoryFromRoute()
      } catch (error) {
        console.error('加载技术分类失败:', error)
        this.rootCategory = null
        this.categories = []
        this.articleList = []
        this.articleTotal = 0
        this.$message.error('技术分类加载失败，请稍后重试')
      }
    },
    async syncCategoryFromRoute() {
      const code = String(this.$route.query.category || '')
      const category = this.categories.find(item => item.code === code)
      this.activeCategoryCode = category ? category.code : ''
      this.queryParams.pageNum = 1
      await this.getArticleList()
    },
    async getArticleList() {
      if (!this.rootCategory) return
      this.loading = true
      try {
        const categoryId = this.activeCategory ? this.activeCategory.id : this.rootCategory.id
        const res = await listArticle({
          categoryId,
          pageNum: this.queryParams.pageNum,
          pageSize: this.queryParams.pageSize
        })
        this.articleList = res.rows || []
        this.articleTotal = res.total || 0
      } catch (error) {
        console.error('加载技术文章失败:', error)
        this.articleList = []
        this.articleTotal = 0
        this.$message.error('技术文章加载失败，请稍后重试')
      } finally {
        this.loading = false
      }
    },
    selectCategory(code) {
      const query = { ...this.$route.query }
      if (code) {
        query.category = code
      } else {
        delete query.category
      }
      if (String(query.category || '') === this.activeCategoryCode && this.$route.name === 'TechArticleList') {
        return
      }
      this.$router.replace({ name: 'TechArticleList', query }).catch(() => {})
    },
    handlePageChange(page) {
      this.queryParams.pageNum = page
      this.getArticleList()
      window.scrollTo({ top: 0, behavior: 'smooth' })
    },
    goArticle(id) {
      const query = { section: 'tech' }
      if (this.activeCategoryCode) {
        query.category = this.activeCategoryCode
      }
      this.$router.push({ name: 'BlogArticleDetail', params: { id }, query })
    },
    formatDate(value) {
      if (!value) return ''
      return String(value).replace('T', ' ').slice(0, 10)
    }
  }
}
</script>

<style lang="scss" scoped>
.tech-page {
  min-height: 100vh;
  padding-top: 88px;
  background: $blog-bg-page;
}

.tech-shell {
  width: min(1120px, calc(100% - 48px));
  margin: 0 auto;
  padding: 30px 0 80px;
}

.tech-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 32px;
  padding: 12px 0 28px;
  border-bottom: 1px solid rgba(74, 61, 76, 0.12);
}

.tech-heading {
  .tech-kicker {
    display: block;
    margin-bottom: 12px;
    color: $blog-accent-blue;
    font-family: $blog-font-mono;
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 2px;
  }

  h1 {
    margin: 0 0 10px;
    color: $blog-text-strong;
    font-family: $blog-font-wenkai;
    font-size: 38px;
    font-weight: 700;
    line-height: 1.25;
  }

  p {
    margin: 0;
    color: $blog-text-soft;
    font-size: 14px;
    line-height: 1.8;
  }
}

.tech-total {
  display: flex;
  align-items: baseline;
  gap: 8px;
  flex-shrink: 0;
  color: $blog-text-soft;

  strong {
    color: $blog-text-strong;
    font-family: $blog-font-mono;
    font-size: 32px;
    line-height: 1;
  }

  span {
    font-size: 13px;
  }
}

.tech-layout {
  display: grid;
  grid-template-columns: 210px minmax(0, 1fr);
  gap: 52px;
  padding-top: 34px;
}

.tech-sidebar {
  position: sticky;
  top: 92px;
  align-self: start;
  padding: 18px 14px;
  border: 1px solid rgba(74, 61, 76, 0.1);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.66);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
}

.sidebar-label {
  padding: 0 10px 10px;
  color: $blog-text-soft;
  font-size: 12px;
  font-weight: 600;
}

.category-nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.category-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-height: 40px;
  padding: 0 10px;
  border: 0;
  border-radius: 6px;
  background: transparent;
  color: $blog-text-main;
  font: inherit;
  font-size: 14px;
  text-align: left;
  cursor: pointer;
  transition: background 0.2s ease, color 0.2s ease;

  .svg-icon {
    width: 16px;
    height: 16px;
    color: $blog-text-soft;
  }

  &:hover {
    background: rgba(123, 167, 217, 0.1);
    color: $blog-text-strong;
  }

  &.is-active {
    background: rgba(123, 167, 217, 0.16);
    color: #4d78a8;
    font-weight: 600;

    .svg-icon {
      color: #4d78a8;
    }
  }
}

.tech-feed {
  min-height: 420px;
}

.feed-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid rgba(74, 61, 76, 0.12);

  .feed-eyebrow {
    display: block;
    margin-bottom: 5px;
    color: $blog-text-soft;
    font-family: $blog-font-mono;
    font-size: 10px;
    letter-spacing: 1.5px;
  }

  h2 {
    margin: 0;
    color: $blog-text-strong;
    font-size: 22px;
    font-weight: 700;
  }

  .feed-count {
    flex-shrink: 0;
    color: $blog-text-soft;
    font-size: 13px;
  }
}

.article-item {
  padding: 24px 4px 22px;
  border-bottom: 1px solid rgba(74, 61, 76, 0.1);
  cursor: pointer;
  transition: padding 0.2s ease, background 0.2s ease;

  &:hover,
  &:focus-visible {
    padding-right: 16px;
    padding-left: 16px;
    outline: none;
    background: rgba(255, 255, 255, 0.62);

    h3 {
      color: #4d78a8;
    }

    .read-more .svg-icon {
      transform: translate(2px, -2px);
    }
  }

  h3 {
    margin: 10px 0 8px;
    color: $blog-text-strong;
    font-size: 20px;
    font-weight: 700;
    line-height: 1.5;
    transition: color 0.2s ease;
  }
}

.article-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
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

.article-summary {
  margin: 0;
  color: $blog-text-main;
  font-size: 14px;
  line-height: 1.85;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.article-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-top: 14px;
}

.article-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.article-tag {
  padding: 2px 8px;
  border: 1px solid rgba(123, 167, 217, 0.22);
  border-radius: 4px;
  background: rgba(123, 167, 217, 0.08);
  color: #5f7f9f;
  font-size: 11px;
}

.read-more {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  flex-shrink: 0;
  color: $blog-accent-coral-deep;
  font-size: 12px;
  font-weight: 600;

  .svg-icon {
    width: 13px;
    height: 13px;
    transition: transform 0.2s ease;
  }
}

.tech-empty {
  padding: 72px 0;
}

.tech-pager {
  display: flex;
  justify-content: center;
  padding-top: 30px;
}

@media (max-width: 768px) {
  .tech-page {
    padding-top: 72px;
  }

  .tech-shell {
    width: min(100% - 28px, 720px);
    padding-top: 18px;
  }

  .tech-header {
    align-items: flex-start;
    padding-bottom: 20px;
  }

  .tech-heading {
    h1 {
      font-size: 30px;
    }

    p {
      max-width: 260px;
      font-size: 13px;
    }
  }

  .tech-total {
    align-items: flex-end;
    flex-direction: column;
    gap: 2px;

    strong {
      font-size: 26px;
    }
  }

  .tech-layout {
    display: block;
    padding-top: 22px;
  }

  .tech-sidebar {
    position: static;
    margin-bottom: 24px;
    padding: 8px;
  }

  .sidebar-label {
    display: none;
  }

  .category-nav {
    flex-direction: row;
    gap: 6px;
    overflow-x: auto;
    scrollbar-width: none;

    &::-webkit-scrollbar {
      display: none;
    }
  }

  .category-item {
    width: auto;
    min-width: max-content;
    min-height: 36px;
    padding: 0 12px;
  }

  .article-item {
    padding: 20px 2px;

    &:hover,
    &:focus-visible {
      padding-right: 8px;
      padding-left: 8px;
    }

    h3 {
      font-size: 18px;
    }
  }

  .article-footer {
    align-items: flex-start;
  }
}
</style>
