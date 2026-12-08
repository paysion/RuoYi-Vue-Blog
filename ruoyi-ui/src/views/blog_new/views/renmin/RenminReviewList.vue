<template>
  <div class="renmin-list-page">
    <!-- 标题 + 学习/归档 + 日期 同一行 -->
    <header class="renmin-header">
      <h1 class="renmin-header-title">人民日报·评论</h1>
      <div class="renmin-segmented">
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
      <div v-if="activeTab === 'study'" class="renmin-header-right">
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
      </div>
      <div v-else class="renmin-header-right">
        <div class="renmin-archive-toolbar">
          <el-select
            v-model="archiveMonth"
            class="archive-month-select"
            size="mini"
            :clearable="false"
            placeholder="全部归档"
            @change="handleArchiveMonthChange">
            <el-option label="全部归档" value=""></el-option>
            <el-option v-for="opt in archiveMonthOptions" :key="opt.value" :label="opt.label" :value="opt.value"></el-option>
          </el-select>
        </div>
      </div>
    </header>

    <!-- 学习：按日期浏览 -->
    <main v-if="activeTab === 'study'" class="renmin-main">
      <div v-loading="loading" class="renmin-list">
        <div v-for="item in articleList" :key="item.id" class="renmin-item" @click="goArticle(item.id)">
          <div class="item-title-row">
            <div class="item-title">{{ item.title }}</div>
            <button type="button" class="ops-btn" @click.stop="handleArchive(item)"><i class="el-icon-folder-add"></i><span>归档</span></button>
          </div>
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

    <!-- 归档：按年/月分组 -->
    <main v-else class="renmin-main">
      <div v-loading="archiveLoading" class="archive-list">
        <div v-for="year in archiveGroups" :key="year.year" class="archive-year">
          <div class="archive-year-title">{{ year.year }} 年</div>
          <div v-for="month in year.months" :key="month.month" class="archive-month">
            <div class="archive-month-title">{{ month.month }} 月</div>
            <div v-for="item in month.items" :key="item.id" class="renmin-item" @click="goArticle(item.id)">
              <div class="item-title-row">
                <div class="item-title">{{ item.title }}</div>
                <button type="button" class="ops-btn" @click.stop="handleUnarchive(item)"><i class="el-icon-folder-remove"></i><span>取消归档</span></button>
              </div>
              <div class="item-meta">
                <span><i class="el-icon-date"></i> {{ formatDate(item.publishTime) }}</span>
                <span v-if="item.source">{{ item.source }}</span>
                <span v-if="item.viewCount"><i class="el-icon-view"></i> {{ item.viewCount }}</span>
              </div>
              <div class="item-summary">{{ item.summary || '暂无摘要' }}</div>
            </div>
          </div>
        </div>
        <el-empty v-if="!archiveLoading && archiveGroups.length === 0" description="暂无归档文章" />
      </div>
    </main>
  </div>
</template>

<script>
import { listRenmin, fetchRenmin, archiveRenmin, unarchiveRenmin } from '@/api/blog_article/renmin'
import { archiveConfirmText, unarchiveConfirm } from '@/utils/renminArchive'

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
.renmin-list-page { max-width: 900px; margin: 0 auto; padding: 88px 16px 60px; }

.renmin-header { display: flex; align-items: center; justify-content: space-between; gap: 16px; flex-wrap: wrap; margin-bottom: 16px; padding-bottom: 12px; border-bottom: 3px double #333; position: relative; }
.renmin-header-title { font-family: 'STKaiti', 'KaiTi', 'STZhongsong', serif; font-size: 26px; font-weight: 700; letter-spacing: 3px; margin: 0; color: #1a1a1a; }
.renmin-header-right { display: flex; align-items: center; }
.renmin-segmented { display: inline-flex; position: absolute; left: 50%; top: 50%; transform: translate(-50%, -50%); padding: 2px; background: #faf6ee; border: 1px solid #d8cfb8; border-radius: 5px; }
.renmin-seg-item {
  display: flex; align-items: center; justify-content: center;
  box-sizing: border-box; line-height: 1; font-family: inherit;
  height: 24px; padding: 0 18px;
  font-size: 13px; color: #8a8370; background: transparent; border: none; border-radius: 3px;
  cursor: pointer; transition: background .2s, color .2s;
}
.renmin-seg-item + .renmin-seg-item { margin-left: 2px; }
.renmin-seg-item:hover { color: #1a1a1a; }
.renmin-seg-item.is-active { background: #8a5a00; color: #fff; }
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

.renmin-list {
  display: grid;
  gap: 10px;
}
.renmin-item {
  padding: 16px 18px;
  border: 1px solid rgba(138, 90, 0, 0.16);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.68);
  box-shadow: 0 2px 8px rgba(65, 52, 25, 0.04);
  cursor: pointer;
  transition: transform .18s ease, background .18s ease, border-color .18s ease, box-shadow .18s ease;
}
.renmin-item:hover {
  transform: translateY(-2px);
  border-color: rgba(138, 90, 0, 0.32);
  background: #fffaf0;
  box-shadow: 0 7px 20px rgba(65, 52, 25, 0.09);
}
.item-title-row { display: flex; align-items: flex-start; justify-content: space-between; gap: 8px; }
.item-title-row .item-title { flex: 1; }
.item-title-row .ops-btn { flex-shrink: 0; }
.ops-btn {
  display: inline-flex; align-items: center; gap: 4px;
  background: #faf6ee; border: 1px solid #d8cfb8; border-radius: 4px;
  padding: 3px 10px; font-size: 13px; line-height: 1; font-family: inherit;
  color: #8a8370; cursor: pointer; transition: background .2s, color .2s, border-color .2s;
}
.ops-btn i { font-size: 13px; }
.ops-btn:hover { border-color: #8a5a00; color: #1a1a1a; }
.item-title { font-size: 16px; font-weight: 600; color: #1a1a1a; line-height: 1.5; margin-bottom: 6px; transition: color .18s ease; }
.renmin-item:hover .item-title { color: #8a5a00; }
.item-meta { display: flex; gap: 14px; font-size: 12px; color: #8a8370; margin-bottom: 6px; }
.item-summary { font-size: 13px; color: #6b7280; line-height: 1.7;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }

.renmin-pager { margin-top: 24px; text-align: center; }

/* 归档区 */
.renmin-archive-toolbar { display: flex; align-items: center; }
.archive-month-select { width: 150px; }
.archive-month-select ::v-deep .el-input__inner {
  border: 1px solid #d8cfb8; border-radius: 4px; background: #faf6ee;
  height: 28px; line-height: 28px; color: #8a8370; font-size: 13px;
}
.archive-month-select ::v-deep .el-input__inner:hover,
.archive-month-select ::v-deep .el-input__inner:focus {
  border-color: #8a5a00;
}
.archive-list { }
.archive-year { margin-top: 16px; }
.archive-year-title { font-family: 'STKaiti', 'KaiTi', serif; font-size: 20px; font-weight: 700; color: #1a1a1a; padding-bottom: 6px; border-bottom: 1px solid #d8cfb8; }
.archive-month { display: grid; gap: 10px; margin: 12px 0 0 8px; }
.archive-month-title { font-size: 14px; font-weight: 600; color: #8a5a00; margin: 0; }
</style>
