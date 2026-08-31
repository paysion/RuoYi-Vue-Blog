<template>
  <div class="renmin-list-page">
    <!-- 简洁标题 -->
    <header class="renmin-header">
      <h1 class="renmin-header-title">人民日报·人民时评</h1>
      <div class="renmin-date-bar">
        <i class="el-icon-arrow-left renmin-arrow" @click="prevDay"></i>
        <el-date-picker
          v-model="publishDate"
          class="renmin-date-picker"
          type="date"
          size="mini"
          :clearable="false"
          :editable="false"
          :picker-options="pickerOptions"
          format="yyyy年M月d日 星期ddd"
          value-format="yyyy-MM-dd"
          @change="handleDateChange">
        </el-date-picker>
        <i class="el-icon-arrow-right renmin-arrow" :class="{ 'is-disabled': isToday }" @click="nextDay"></i>
      </div>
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
        <el-empty v-if="!loading && articleList.length === 0" description="暂无时评文章">
          <el-button v-if="isToday" type="primary" size="small" :loading="fetching" @click="handleFetch">立即抓取</el-button>
        </el-empty>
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
import { listRenmin, fetchRenmin } from '@/api/blog_article/renmin'

export default {
  name: 'RenMinList',
  data() {
    return {
      articleList: [],
      loading: false,
      fetching: false,
      total: 0,
      publishDate: '',
      queryParams: { pageNum: 1, pageSize: 10 },
      pickerOptions: {
        disabledDate: (time) => {
          const now = new Date()
          const todayStart = new Date(now.getFullYear(), now.getMonth(), now.getDate())
          return time.getTime() > todayStart.getTime()
        }
      }
    }
  },
  computed: {
    isToday() {
      return this.publishDate === this.todayStr()
    }
  },
  created() {
    this.publishDate = this.todayStr()
    this.getList()
  },
  methods: {
    toYmd(d) {
      return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
    },
    todayStr() {
      return this.toYmd(new Date())
    },
    prevDay() {
      const [y, m, d] = this.publishDate.split('-').map(Number)
      this.publishDate = this.toYmd(new Date(y, m - 1, d - 1))
      this.handleDateChange()
    },
    nextDay() {
      if (this.isToday) return
      const [y, m, d] = this.publishDate.split('-').map(Number)
      this.publishDate = this.toYmd(new Date(y, m - 1, d + 1))
      this.handleDateChange()
    },
    async getList() {
      this.loading = true
      try {
        const res = await listRenmin({
          pageNum: this.queryParams.pageNum,
          pageSize: this.queryParams.pageSize,
          publishDate: this.publishDate
        })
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
    handleDateChange() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    // 没有文章时手动抓取文章
    async handleFetch() {
      this.fetching = true
      try {
        const res = await fetchRenmin()
        if (res.code === 200 || res.code === 0) {
          this.$message.success(`抓取完成，本次新增 ${res.data ?? 0} 条`)
          this.queryParams.pageNum = 1
          this.getList()
        } else {
          this.$message.error(res.msg || '抓取失败')
        }
      } catch (e) {
        console.error('手动抓取人民时评失败:', e)
        this.$message.error('抓取失败，请稍后重试')
      } finally {
        this.fetching = false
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
.renmin-date-bar { display: flex; align-items: center; gap: 10px; }
.renmin-date-picker { width: 190px; }
.renmin-date-picker ::v-deep .el-input__prefix,
.renmin-date-picker ::v-deep .el-input__suffix { display: none; }
.renmin-date-picker ::v-deep .el-input__inner {
  border: none; background: transparent; box-shadow: none;
  text-align: center; color: #8a8370; font-size: 13px; cursor: pointer; padding: 0;
}
.renmin-date-picker ::v-deep .el-input__inner:hover,
.renmin-date-picker ::v-deep .el-input__inner:focus {
  border-color: transparent; box-shadow: none;
}
.renmin-arrow { font-size: 14px; color: #8a8370; cursor: pointer; transition: color .2s; }
.renmin-arrow:hover { color: #1a1a1a; }
.renmin-arrow.is-disabled { color: #ccc; cursor: not-allowed; }
.renmin-arrow.is-disabled:hover { color: #ccc; }

.renmin-list { }
.renmin-item { padding: 16px 0; border-bottom: 1px solid #e8e0cc; cursor: pointer; transition: background .2s; }
.renmin-item:hover { background: #faf6ee; }
.item-title { font-size: 16px; font-weight: 600; color: #1a1a1a; line-height: 1.5; margin-bottom: 6px; }
.item-meta { display: flex; gap: 14px; font-size: 12px; color: #8a8370; margin-bottom: 6px; }
.item-summary { font-size: 13px; color: #6b7280; line-height: 1.7;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }

.renmin-pager { margin-top: 24px; text-align: center; }
</style>
