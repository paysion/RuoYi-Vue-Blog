<template>
  <div class="renmin-list-page">
    <!-- 简洁标题 -->
    <header class="renmin-header">
      <h1 class="renmin-header-title">人民日报·人民时评</h1>
      <span class="renmin-header-date">{{ today }}</span>
    </header>

    <!-- 简单文字列表 -->
    <main class="renmin-main">
      <div v-loading="loading" class="renmin-list">
        <div v-for="item in articleList" :key="item.id" class="renmin-item" @click="goArticle(item.id)">
          <div class="item-title">{{ item.title }}</div>
          <div class="item-meta">
            <span><i class="el-icon-date"></i> {{ formatDate(item.publishTime) }}</span>
            <span v-if="item.source">{{ item.source }}</span>
            <span v-if="item.viewCount"><i class="el-icon-view"></i> {{ item.viewCount }}</span>
          </div>
          <div class="item-summary">{{ item.summary || '暂无摘要' }}</div>
        </div>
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
.renmin-list-page { max-width: 900px; margin: 0 auto; padding: 88px 16px 60px; }

.renmin-header { display: flex; align-items: baseline; justify-content: space-between; margin-bottom: 16px; padding-bottom: 12px; border-bottom: 3px double #333; }
.renmin-header-title { font-family: 'STKaiti', 'KaiTi', 'STZhongsong', serif; font-size: 26px; font-weight: 700; letter-spacing: 3px; margin: 0; color: #1a1a1a; }
.renmin-header-date { font-size: 13px; color: #8a8370; }

.renmin-list { }
.renmin-item { padding: 16px 0; border-bottom: 1px solid #e8e0cc; cursor: pointer; transition: background .2s; }
.renmin-item:hover { background: #faf6ee; }
.item-title { font-size: 16px; font-weight: 600; color: #1a1a1a; line-height: 1.5; margin-bottom: 6px; }
.item-meta { display: flex; gap: 14px; font-size: 12px; color: #8a8370; margin-bottom: 6px; }
.item-summary { font-size: 13px; color: #6b7280; line-height: 1.7;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }

.renmin-pager { margin-top: 24px; text-align: center; }
</style>
