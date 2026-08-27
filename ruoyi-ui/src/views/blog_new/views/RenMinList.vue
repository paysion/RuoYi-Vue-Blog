<template>
  <div class="renmin-list-page">
    <!-- 刊头 -->
    <header class="renmin-masthead">
      <div class="masthead-inner">
        <h1 class="masthead-title">人民日报·人民时评</h1>
        <div class="masthead-rule top"></div>
        <div class="masthead-meta">
          <span>{{ today }}</span>
          <span>第 {{ total }} 篇</span>
          <span>来源：人民日报</span>
        </div>
        <div class="masthead-rule bottom"></div>
      </div>
    </header>

    <!-- 头版多栏网格 -->
    <main class="renmin-main">
      <div v-loading="loading" class="renmin-grid">
        <article v-for="(item, idx) in articleList" :key="item.id"
                 class="renmin-card" :class="{ lead: idx === 0 }"
                 @click="goArticle(item.id)">
          <div class="card-meta">
            <span class="card-source">{{ item.source }}</span>
            <span class="card-date">{{ formatDate(item.publishTime) }}</span>
            <span v-if="item.author" class="card-author">{{ item.author }}</span>
          </div>
          <h2 class="card-title">{{ item.title }}</h2>
          <p class="card-summary">{{ item.summary || '暂无摘要' }}</p>
          <div class="card-footer"><span class="read-link">阅读全文 <i class="el-icon-arrow-right"></i></span></div>
        </article>
        <el-empty v-if="!loading && articleList.length === 0" description="暂无时评文章，等待每日抓取" />
      </div>

      <!-- 分页 -->
      <div class="renmin-pager" v-if="total > 0">
        <el-pagination
          background
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
          :current-page="queryParams.pageNum"
          :page-size="queryParams.pageSize"
          :page-sizes="[10, 20, 50]"
          layout="total, prev, pager, next, jumper"
          :total="total">
        </el-pagination>
      </div>
    </main>
  </div>
</template>

<script>
import { listRenmin } from '@/api/blog_article/renmin'

export default {
  name: 'RenMinList',
  data() {
    return {
      articleList: [],
      loading: false,
      total: 0,
      queryParams: { pageNum: 1, pageSize: 10 }
    }
  },
  computed: {
    today() {
      const d = new Date()
      return `${d.getFullYear()}.${String(d.getMonth() + 1).padStart(2, '0')}.${String(d.getDate()).padStart(2, '0')}`
    }
  },
  created() {
    this.getList()
  },
  methods: {
    async getList() {
      this.loading = true
      try {
        const res = await listRenmin({ pageNum: this.queryParams.pageNum, pageSize: this.queryParams.pageSize })
        if (res.code === 200 || res.code === 0) {
          this.articleList = res.rows || []
          this.total = res.total || 0
        }
      } catch (e) {
        console.error('加载人民时评列表失败:', e)
        this.articleList = []
      } finally {
        this.loading = false
      }
    },
    handleSizeChange(size) {
      this.queryParams.pageSize = size
      this.queryParams.pageNum = 1
      this.getList()
    },
    handleCurrentChange(page) {
      this.queryParams.pageNum = page
      this.getList()
    },
    goArticle(id) {
      this.$router.push(`/cloud-smoke/renmin/${id}`)
    },
    formatDate(t) {
      if (!t) return ''
      return String(t).replace('T', ' ').slice(0, 10)
    }
  }
}
</script>

<style lang="scss" scoped>
.renmin-list-page { max-width: 1200px; margin: 0 auto; padding: 24px 16px 60px; }

/* 刊头：双线分隔的报纸 masthead */
.renmin-masthead { text-align: center; margin-bottom: 28px; font-family: Georgia, 'Songti SC', serif; }
.masthead-title { font-size: 34px; font-weight: 800; letter-spacing: 4px; margin: 0 0 6px; }
.masthead-meta { display: flex; justify-content: center; gap: 18px; font-size: 13px; color: #6b7280; padding: 6px 0; }
.masthead-rule { border-top: 3px double #333; }
.masthead-rule.bottom { border-top: 1px solid #999; margin-top: 2px; }

/* 头版多栏网格：首篇 lead 跨 2 列 */
.renmin-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 18px 22px; }
.renmin-card { cursor: pointer; padding: 14px 0; border-bottom: 1px solid #e5e5e5; transition: background .2s; }
.renmin-card:hover { background: #faf8f3; }
.renmin-card.lead { grid-column: span 2; border-bottom: 2px solid #333; }
.card-meta { display: flex; gap: 12px; font-size: 12px; color: #9a8f6f; margin-bottom: 6px; }
.card-title { font-family: Georgia, 'Songti SC', serif; font-size: 18px; font-weight: 700; line-height: 1.4; margin: 0 0 8px; color: #1a1a1a; }
.renmin-card.lead .card-title { font-size: 26px; }
.card-summary { font-size: 14px; color: #555; line-height: 1.7; margin: 0 0 8px;
  display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }
.card-footer { font-size: 13px; color: #b45309; }
.renmin-pager { margin-top: 32px; text-align: center; }

@media (max-width: 768px) {
  .renmin-grid { grid-template-columns: 1fr; }
  .renmin-card.lead { grid-column: span 1; }
}
</style>
