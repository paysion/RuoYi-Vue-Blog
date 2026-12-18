<template>
  <div class="renmin-list-page">
    <header class="renmin-header">
      <div class="renmin-heading">
        <span class="renmin-kicker">SHENLUN · 人民时评</span>
        <h1 class="renmin-header-title">人民时评</h1>
        <p class="renmin-subtitle">按日阅读评论，保留值得反复看的论证与表达。</p>
      </div>

      <div class="renmin-header-actions">
        <div class="renmin-segmented" aria-label="时评查看方式">
          <button
            type="button"
            class="renmin-seg-item"
            :class="{ 'is-active': activeTab === 'study' }"
            @click="switchTab('study')">今日时评</button>
          <button
            type="button"
            class="renmin-seg-item"
            :class="{ 'is-active': activeTab === 'archive' }"
            @click="switchTab('archive')">查看归档</button>
        </div>
      </div>
    </header>

    <main class="renmin-main">
      <template v-if="activeTab === 'study'">
        <aside class="renmin-date-panel">
          <span class="date-label">当前日期</span>
          <span class="date-day">{{ publishDay }}</span>
          <span class="date-ym">{{ publishYearMonth }}</span>
          <span class="date-weekday">{{ publishWeekday }}</span>

          <div class="date-nav">
            <button type="button" class="date-nav-btn" aria-label="前一天" @click="prevDay">
              <i class="el-icon-arrow-left"></i>
            </button>
            <el-date-picker
              v-model="publishDate"
              class="renmin-date-picker"
              type="date"
              size="small"
              :clearable="false"
              :editable="false"
              :disabled-date="disabledDate"
              format="M月D日"
              value-format="YYYY-MM-DD"
              @change="handleDateChange">
            </el-date-picker>
            <button type="button" class="date-nav-btn" aria-label="后一天" :disabled="isToday" @click="nextDay">
              <i class="el-icon-arrow-right"></i>
            </button>
          </div>

          <div class="date-foot">
            <span>本日收录</span>
            <strong>{{ total }} 篇</strong>
          </div>
        </aside>

        <section class="renmin-list-column">
          <div class="renmin-list-meta">
            <span>{{ formattedPublishDate }} · 今日评论</span>
            <span>最新发布</span>
          </div>

          <div v-loading="loading" class="renmin-list">
            <article
              v-for="(item, index) in articleList"
              :key="item.id"
              class="renmin-article-row"
              @click="goArticle(item.id)">
              <span class="row-index">{{ rowNumber(index) }}</span>
              <div class="row-copy">
                <h2>{{ item.title }}</h2>
                <div class="row-meta">
                  <span>{{ formatDate(item.publishTime) }}</span>
                  <span v-if="item.source">{{ item.source }}</span>
                  <span><i class="el-icon-view"></i> {{ item.viewCount || 0 }} 次浏览</span>
                </div>
                <p class="row-summary">{{ item.summary || '暂无摘要' }}</p>
              </div>
              <div class="row-side">
                <span class="row-open">打开精读 <i class="el-icon-arrow-right"></i></span>
                <button type="button" class="row-archive-btn" @click.stop="handleArchive(item)">
                  <i class="el-icon-folder-add"></i><span>归档</span>
                </button>
              </div>
            </article>

            <el-empty v-if="!loading && articleList.length === 0" description="暂无时评文章">
              <el-button
                v-if="isToday"
                class="renmin-fetch-btn"
                size="small"
                :loading="fetching"
                @click="handleFetch">立即抓取</el-button>
            </el-empty>
          </div>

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
        </section>
      </template>

      <template v-else>
        <aside class="renmin-date-panel archive-summary-panel">
          <span class="date-label">归档索引</span>
          <span class="archive-count">{{ visibleArchiveCount }}</span>
          <span class="date-ym">篇已归档时评</span>
          <p class="archive-hint">按月份回看值得沉淀的评论。</p>

          <div class="archive-month-picker">
            <el-select
              v-model="archiveMonth"
              class="archive-month-select"
              size="small"
              :clearable="false"
              placeholder="全部归档"
              @change="handleArchiveMonthChange">
              <el-option label="全部归档" value=""></el-option>
              <el-option v-for="opt in archiveMonthOptions" :key="opt.value" :label="opt.label" :value="opt.value"></el-option>
            </el-select>
          </div>
        </aside>

        <section class="renmin-list-column">
          <div class="renmin-list-meta">
            <span>归档文章</span>
            <span>{{ visibleArchiveCount }} 篇</span>
          </div>

          <div v-loading="archiveLoading" class="archive-list">
            <div v-for="year in archiveGroups" :key="year.year" class="archive-year">
              <div class="archive-year-title">{{ year.year }} 年</div>
              <div v-for="month in year.months" :key="month.month" class="archive-month">
                <div class="archive-month-title">{{ month.month }} 月</div>
                <article
                  v-for="(item, index) in month.items"
                  :key="item.id"
                  class="renmin-article-row"
                  @click="goArticle(item.id)">
                  <span class="row-index">{{ twoDigit(index + 1) }}</span>
                  <div class="row-copy">
                    <h2>{{ item.title }}</h2>
                    <div class="row-meta">
                      <span>{{ formatDate(item.publishTime) }}</span>
                      <span v-if="item.source">{{ item.source }}</span>
                      <span><i class="el-icon-view"></i> {{ item.viewCount || 0 }} 次浏览</span>
                    </div>
                    <p class="row-summary">{{ item.summary || '暂无摘要' }}</p>
                  </div>
                  <div class="row-side">
                    <span class="row-open">打开精读 <i class="el-icon-arrow-right"></i></span>
                    <button type="button" class="row-archive-btn" @click.stop="handleUnarchive(item)">
                      <i class="el-icon-folder-remove"></i><span>取消归档</span>
                    </button>
                  </div>
                </article>
              </div>
            </div>

            <el-empty v-if="!archiveLoading && archiveGroups.length === 0" description="暂无归档文章" />
          </div>
        </section>
      </template>
    </main>
  </div>
</template>

<script>
import { listRenmin, fetchRenmin, archiveRenmin, unarchiveRenmin } from '@shared/api/blog_article/renmin'
import { archiveConfirmText, unarchiveConfirm } from '@shared/utils/renminArchive'

export default {
  name: 'RenminReviewList',
  data() {
    return {
      articleList: [],
      loading: false,
      fetching: false,
      total: 0,
      publishDate: '',
      activeTab: 'study',
      archiveLoading: false,
      archiveGroups: [],
      archiveRows: [],
      archiveMonth: '',
      archiveMonthOptions: [],
      queryParams: { pageNum: 1, pageSize: 10 }
    }
  },
  computed: {
    isToday() {
      return this.publishDate === this.todayStr()
    },
    publishDay() {
      return this.publishDate ? this.publishDate.slice(8, 10) : '--'
    },
    publishYearMonth() {
      if (!this.publishDate) return ''
      const [year, month] = this.publishDate.split('-')
      return `${year}年${Number(month)}月`
    },
    publishWeekday() {
      if (!this.publishDate) return ''
      const [year, month, day] = this.publishDate.split('-').map(Number)
      const weekdays = ['日', '一', '二', '三', '四', '五', '六']
      return `星期${weekdays[new Date(year, month - 1, day).getDay()]}`
    },
    formattedPublishDate() {
      if (!this.publishDate) return ''
      const [year, month, day] = this.publishDate.split('-').map(Number)
      return `${year}年${month}月${day}日`
    },
    visibleArchiveCount() {
      return this.archiveGroups.reduce((total, year) => {
        return total + year.months.reduce((monthTotal, month) => monthTotal + month.items.length, 0)
      }, 0)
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
    disabledDate(time) {
      const now = new Date()
      const todayStart = new Date(now.getFullYear(), now.getMonth(), now.getDate())
      return time.getTime() > todayStart.getTime()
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
          publishDate: this.publishDate,
          archived: '0'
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
    // 切换今日时评/查看归档
    switchTab(tab) {
      this.activeTab = tab
      // 首次进入归档时加载归档数据
      if (tab === 'archive' && this.archiveGroups.length === 0) {
        this.loadArchive()
      }
    },
    // 加载归档文章（数据量小，单页拉全量后前端按年/月分组）
    async loadArchive() {
      this.archiveLoading = true
      try {
        const res = await listRenmin({ pageNum: 1, pageSize: 500, archived: '1' })
        if (res.code === 200 || res.code === 0) {
          this.archiveRows = res.rows || []
          this.buildArchiveMonthOptions()
          this.applyArchiveGrouping()
        }
      } catch (e) {
        console.error('加载归档文章失败:', e)
        this.archiveGroups = []
      } finally {
        this.archiveLoading = false
      }
    },
    // 从已加载的归档文章里提取实际存在的「年-月」作为下拉选项（按时间降序）
    buildArchiveMonthOptions() {
      const set = new Set()
      ;(this.archiveRows || []).forEach(item => {
        const t = item.publishTime ? String(item.publishTime).replace('T', ' ').slice(0, 7) : ''
        if (t) set.add(t)
      })
      this.archiveMonthOptions = Array.from(set)
        .map(v => {
          const [y, m] = v.split('-')
          return { value: v, label: `${y}年${Number(m)}月` }
        })
        .sort((a, b) => b.value.localeCompare(a.value))
    },
    // 按当前选中的月份过滤归档列表（未选则展示全部）
    applyArchiveGrouping() {
      let list = this.archiveRows
      if (this.archiveMonth) {
        list = list.filter(i => {
          const t = i.publishTime ? String(i.publishTime).replace('T', ' ').slice(0, 7) : ''
          return t === this.archiveMonth
        })
      }
      this.archiveGroups = this.groupByYearMonth(list)
    },
    // 年月筛选变化：清空则回退到全部，选中则只显示该月
    handleArchiveMonthChange() {
      this.applyArchiveGrouping()
    },
    // 按 publishTime 的 年/月 分组（年、月均降序）
    groupByYearMonth(list) {
      const years = {}
      list.forEach(item => {
        const t = item.publishTime ? String(item.publishTime).replace('T', ' ').slice(0, 10) : ''
        const [y, m] = t.split('-')
        if (!y) return
        if (!years[y]) years[y] = {}
        if (!years[y][m]) years[y][m] = []
        years[y][m].push(item)
      })
      return Object.keys(years).sort((a, b) => b - a).map(year => ({
        year,
        months: Object.keys(years[year]).sort((a, b) => b - a).map(month => ({
          month,
          items: years[year][month]
        }))
      }))
    },
    // 归档文章（确认后执行，成功后从当前列表移除）
    async handleArchive(item) {
      try {
        await this.$confirm(archiveConfirmText(item.title), '归档文章', {
          type: 'warning', confirmButtonText: '确认归档', cancelButtonText: '取消'
        })
      } catch (e) { return }
      try {
        const res = await archiveRenmin(item.id)
        if (res.code === 200 || res.code === 0) {
          this.$message.success('已归档')
          this.articleList = this.articleList.filter(a => a.id !== item.id)
          this.total = Math.max(0, this.total - 1)
          this.archiveGroups = [] // 下次切归档 tab 时重新加载
        } else {
          this.$message.error(res.msg || '归档失败')
        }
      } catch (e) {
        console.error('归档失败:', e)
        this.$message.error('归档失败，请稍后重试')
      }
    },
    // 取消归档（确认后执行，成功留在归档视图并刷新，toast 指明回到哪个日期）
    async handleUnarchive(item) {
      const cfg = unarchiveConfirm(item.title, item.publishTime)
      try {
        await this.$confirm(cfg.message, '取消归档', {
          type: cfg.type, confirmButtonText: '确定', cancelButtonText: '取消'
        })
      } catch (e) { return }
      try {
        const res = await unarchiveRenmin(item.id)
        if (res.code === 200 || res.code === 0) {
          this.$message.success(cfg.date ? `已取消归档。该文发布于 ${cfg.date}，可到该日期的「今日时评」查看` : '已取消归档')
          this.archiveRows = this.archiveRows.filter(a => a.id !== item.id)
          this.buildArchiveMonthOptions()
          this.applyArchiveGrouping()
        } else {
          this.$message.error(res.msg || '取消归档失败')
        }
      } catch (e) {
        console.error('取消归档失败:', e)
        this.$message.error('取消归档失败，请稍后重试')
      }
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
    rowNumber(index) {
      return this.twoDigit((this.queryParams.pageNum - 1) * this.queryParams.pageSize + index + 1)
    },
    twoDigit(value) {
      return String(value).padStart(2, '0')
    },
    goArticle(id) {
      this.$router.push(`/blog/renmin/${id}`)
    },
    formatDate(t) {
      if (!t) return ''
      return String(t).replace('T', ' ').slice(0, 10)
    }
  }
}
</script>

<style lang="scss" scoped>
.renmin-list-page {
  min-height: 100vh;
  padding: 88px 0 60px;
  color: #2f3a36;
  background:
    radial-gradient(circle at 8% 6%, rgba(201, 220, 210, 0.76), transparent 31%),
    radial-gradient(circle at 92% 0%, rgba(236, 221, 200, 0.72), transparent 30%),
    linear-gradient(135deg, #f5f6f0 0%, #edf2ed 54%, #f4efe5 100%);
  background-attachment: fixed;
  font-family: 'Microsoft YaHei', 'PingFang SC', 'Noto Sans CJK SC', sans-serif;
  -webkit-font-smoothing: antialiased;
}

.renmin-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  width: min(1050px, calc(100% - 48px));
  margin: 0 auto;
  padding: 20px 0 18px;
}

.renmin-kicker {
  display: block;
  color: #4a7c74;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.19em;
}

.renmin-header-title {
  margin: 5px 0 0;
  color: #2f3a36;
  font-family: 'STKaiti', 'KaiTi', 'Songti SC', serif;
  font-size: 31px;
  font-weight: 700;
  line-height: 1.18;
  letter-spacing: 0.03em;
}

.renmin-subtitle {
  margin: 6px 0 0;
  color: #72807a;
  font-size: 12px;
}

.renmin-header-actions { display: flex; align-items: center; }

.renmin-segmented {
  display: inline-flex;
  padding: 3px;
  border: 1px solid rgba(74, 124, 116, 0.14);
  border-radius: 11px;
  background: rgba(255, 255, 255, 0.52);
}

.renmin-seg-item {
  min-height: 30px;
  padding: 6px 13px;
  color: #79857f;
  border: 0;
  border-radius: 8px;
  background: transparent;
  font-family: inherit;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease, box-shadow 0.18s ease;
}

.renmin-seg-item.is-active {
  color: #fff;
  background: #4a7c74;
  box-shadow: 0 4px 11px rgba(58, 103, 95, 0.2);
}

.renmin-main {
  display: grid;
  grid-template-columns: 228px minmax(0, 1fr);
  gap: 18px;
  align-items: start;
  width: min(1050px, calc(100% - 48px));
  margin: 0 auto;
  padding-bottom: 22px;
}

.renmin-date-panel {
  padding: 22px 19px 19px;
  border: 1px solid rgba(74, 124, 116, 0.15);
  border-radius: 16px;
  background: rgba(255, 253, 248, 0.74);
  box-shadow: 0 10px 30px rgba(56, 76, 68, 0.07);
  backdrop-filter: blur(12px);
}

.date-label {
  color: #4a7c74;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.16em;
}

.date-day {
  display: block;
  margin-top: 13px;
  color: #35443f;
  font-family: 'STKaiti', 'KaiTi', serif;
  font-size: 62px;
  font-weight: 700;
  line-height: 0.9;
  letter-spacing: -0.04em;
}

.date-ym {
  display: block;
  margin-top: 7px;
  color: #6b7872;
  font-size: 12px;
  font-weight: 700;
}

.date-weekday {
  display: block;
  margin-top: 4px;
  color: #98a49f;
  font-size: 11px;
}

.date-nav {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 18px;
}

.date-nav-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  flex: 0 0 auto;
  padding: 0;
  color: #4c625b;
  border: 1px solid rgba(74, 124, 116, 0.18);
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.58);
  cursor: pointer;
}

.date-nav-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.renmin-date-picker {
  flex: 1;
  min-width: 0;
  width: auto;
}

.renmin-date-picker :deep(.el-input__wrapper) {
  min-height: 34px;
  padding: 0 8px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.58);
  box-shadow: 0 0 0 1px rgba(74, 124, 116, 0.17) inset;
}

.renmin-date-picker :deep(.el-input__inner) {
  color: #4b5f58;
  font-family: inherit;
  font-size: 11px;
  font-weight: 700;
  text-align: center;
}

.renmin-date-picker :deep(.el-input__prefix) { color: #4a7c74; }

.date-foot {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
  margin-top: 18px;
  padding-top: 14px;
  color: #7c8983;
  border-top: 1px solid rgba(74, 124, 116, 0.12);
  font-size: 11px;
}

.date-foot strong {
  color: #3b625b;
  font-family: 'STKaiti', 'KaiTi', serif;
  font-size: 20px;
  font-weight: 700;
}

.archive-summary-panel { min-height: 260px; }
.archive-count {
  display: block;
  margin-top: 13px;
  color: #35443f;
  font-family: 'STKaiti', 'KaiTi', serif;
  font-size: 52px;
  font-weight: 700;
  line-height: 0.95;
}
.archive-hint {
  margin: 17px 0 0;
  color: #87948e;
  font-size: 11px;
  line-height: 1.65;
}
.archive-month-picker { margin-top: 16px; }
.archive-month-select { width: 100%; }
.archive-month-select :deep(.el-select__wrapper) {
  min-height: 34px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.58);
  box-shadow: 0 0 0 1px rgba(74, 124, 116, 0.17) inset;
  color: #4b5f58;
  font-size: 11px;
  font-weight: 700;
}

.renmin-list-column { min-width: 0; }

.renmin-list-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 10px;
  color: #7a8781;
  font-size: 11px;
}

.renmin-list { display: grid; gap: 10px; min-height: 120px; }

.renmin-article-row {
  display: grid;
  grid-template-columns: 40px minmax(0, 1fr) auto;
  gap: 14px;
  width: 100%;
  padding: 15px 16px;
  border: 1px solid rgba(74, 124, 116, 0.14);
  border-radius: 15px;
  background: rgba(255, 253, 248, 0.77);
  box-shadow: 0 8px 22px rgba(56, 76, 68, 0.055);
  cursor: pointer;
  transition: transform 160ms ease, border-color 160ms ease, background 160ms ease, box-shadow 160ms ease;
}

.renmin-article-row:hover {
  transform: translateY(-2px);
  border-color: rgba(74, 124, 116, 0.28);
  background: rgba(255, 253, 248, 0.95);
  box-shadow: 0 12px 26px rgba(56, 76, 68, 0.08);
}

.row-index {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  color: #43665f;
  border: 1px solid rgba(74, 124, 116, 0.16);
  border-radius: 11px;
  background: rgba(74, 124, 116, 0.08);
  font-family: 'STKaiti', 'KaiTi', serif;
  font-size: 16px;
  font-weight: 700;
}

.row-copy { min-width: 0; }
.row-copy h2 {
  margin: 0;
  color: #2f3a36;
  font-family: 'STZhongsong', 'Songti SC', serif;
  font-size: 17px;
  line-height: 1.48;
}

.row-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 11px;
  margin-top: 6px;
  color: #89958f;
  font-size: 10px;
}

.row-meta i { margin-right: 2px; }

.row-summary {
  margin: 7px 0 0;
  color: #68756f;
  font-size: 11px;
  line-height: 1.65;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.row-side {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
}

.row-open {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #365f58;
  font-size: 11px;
  font-weight: 800;
  white-space: nowrap;
}

.row-archive-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 7px;
  color: #7f8d87;
  border: 1px solid rgba(74, 124, 116, 0.13);
  border-radius: 7px;
  background: rgba(255, 255, 255, 0.45);
  font-family: inherit;
  font-size: 10px;
  cursor: pointer;
  transition: color 0.16s ease, border-color 0.16s ease, background 0.16s ease;
}

.row-archive-btn:hover {
  color: #365f58;
  border-color: rgba(74, 124, 116, 0.3);
  background: rgba(255, 255, 255, 0.76);
}

.archive-list { display: grid; gap: 16px; min-height: 120px; }
.archive-year { display: grid; gap: 10px; }
.archive-year-title {
  padding-bottom: 7px;
  color: #35443f;
  border-bottom: 1px solid rgba(74, 124, 116, 0.16);
  font-family: 'STKaiti', 'KaiTi', serif;
  font-size: 22px;
  font-weight: 700;
}
.archive-month { display: grid; gap: 9px; }
.archive-month-title {
  margin-top: 2px;
  color: #4a7c74;
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0.08em;
}

.renmin-pager {
  display: flex;
  justify-content: center;
  margin-top: 18px;
}

.renmin-pager :deep(.el-pagination.is-background .el-pager li) {
  background: rgba(255, 255, 255, 0.55);
  color: #53645e;
}

.renmin-pager :deep(.el-pagination.is-background .el-pager li.is-active) {
  background: #4a7c74;
  color: #fff;
}

.renmin-pager :deep(.el-pagination button) {
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.55);
}

.renmin-fetch-btn {
  color: #fff;
  border-color: #4a7c74;
  background: #4a7c74;
}

.renmin-fetch-btn:hover,
.renmin-fetch-btn:focus {
  border-color: #3f6d66;
  background: #3f6d66;
}

.renmin-list :deep(.el-empty),
.archive-list :deep(.el-empty) {
  padding: 28px 0;
  border: 1px dashed rgba(74, 124, 116, 0.18);
  border-radius: 15px;
  background: rgba(255, 253, 248, 0.5);
}

@media (max-width: 760px) {
  .renmin-header {
    align-items: flex-start;
    flex-direction: column;
    gap: 12px;
    width: calc(100% - 32px);
  }

  .renmin-main {
    grid-template-columns: minmax(0, 1fr);
    width: calc(100% - 32px);
  }

  .renmin-date-panel {
    display: grid;
    grid-template-columns: auto minmax(0, 1fr);
    column-gap: 14px;
    align-items: center;
    padding: 16px;
  }

  .date-label { grid-column: 1 / -1; }
  .date-day,
  .archive-count { grid-row: 2 / span 2; margin-top: 8px; font-size: 46px; }
  .date-ym { align-self: end; margin-top: 10px; }
  .date-weekday { align-self: start; }
  .date-nav { grid-column: 1 / -1; margin-top: 12px; }
  .date-foot { grid-column: 1 / -1; margin-top: 12px; }
  .archive-hint,
  .archive-month-picker { grid-column: 1 / -1; }
  .archive-hint { margin-top: 12px; }
}

@media (max-width: 540px) {
  .renmin-list-page { padding-top: 82px; }
  .renmin-header-title { font-size: 27px; }
  .renmin-article-row {
    grid-template-columns: 34px minmax(0, 1fr);
    gap: 10px;
    padding: 13px;
  }
  .row-index { width: 32px; height: 32px; font-size: 14px; }
  .row-copy h2 { font-size: 15px; }
  .row-side {
    grid-column: 2;
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
  }
  .renmin-pager :deep(.el-pagination__total),
  .renmin-pager :deep(.el-pagination__jump) { display: none; }
  .archive-month { margin-left: 0; }
}
</style>
