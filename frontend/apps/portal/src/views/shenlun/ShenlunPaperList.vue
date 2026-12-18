<template>
  <div class="paper-list-page">
    <div class="page">
      <h1 class="hero-title">往年真题</h1>

      <!-- 筛选栏：地区 + 年份 -->
      <div class="filter-bar">
        <div class="filter-item">
          地区
          <el-select v-model="filterProvince" size="small" style="width: 120px" @change="handleProvinceChange">
            <el-option label="国考" value="国考" />
            <el-option label="江西" value="江西" />
          </el-select>
        </div>
        <div class="filter-item">
          年份
          <el-select v-model="filterYear" size="small" style="width: 120px" @change="handleFilterChange">
            <el-option label="全部年份" value="" />
            <el-option v-for="y in yearOptions" :key="y" :label="y + ' 年'" :value="y" />
          </el-select>
        </div>
        <div class="filter-count">共 <b>{{ total }}</b> 套</div>
      </div>

      <!-- 真题卷卡片列表 -->
      <div v-loading="loading" class="card-grid">
        <div v-for="p in pagedPapers" :key="p.id" class="paper-card" @click="goDetail(p)">
          <div class="card-title" :title="p.title">{{ p.title }}</div>
          <div class="tags">
            <span class="tag">{{ p.year || '未知年份' }}</span>
            <span class="tag green">{{ p.province }}</span>
          </div>
          <div class="card-desc">{{ p.province }} · 申论真题整卷在线阅读</div>
          <div class="read-link">阅读试卷 →</div>
        </div>
      </div>

      <!-- 空状态 -->
      <div v-if="!loading && total === 0" class="empty-state">
        <i class="el-icon-box empty-icon"></i>
        <div class="empty-title">真题库暂无内容</div>
        <div class="empty-tip">{{ allPapers.length ? '当前筛选条件下暂无试卷，换个年份试试' : '可登录后到 工作台 → 真题爬取 触发同步（类型选「申论」）' }}</div>
      </div>

      <!-- 分页 -->
      <div v-if="!loading && total > 0" class="pagination-wrap">
        <el-pagination
          background
          size="small"
          :current-page="currentPage"
          :page-size="pageSize"
          :pager-count="5"
          :total="total"
          layout="prev, pager, next"
          @current-change="handlePageChange"
        />
      </div>
    </div>
  </div>
</template>

<script>
import { listPaper } from '@shared/api/blog_shenlun/paper'

export default {
  name: 'ShenlunPaperList',
  data() {
    return {
      loading: false,
      allPapers: [],          // 全量卷列表（用于聚合年份下拉）
      filterProvince: '国考',
      filterYear: '',
      currentPage: 1,
      pageSize: 10
    }
  },
  computed: {
    provincePapers() {
      return this.allPapers.filter(p => !this.filterProvince || p.province === this.filterProvince)
    },
    // 年份下拉选项：由当前地区聚合，去重降序
    yearOptions() {
      const years = [...new Set(this.provincePapers.map(p => p.year).filter(Boolean))]
      return years.sort((a, b) => String(b).localeCompare(String(a)))
    },
    filteredPapers() {
      return this.provincePapers.filter(p => !this.filterYear || p.year === this.filterYear)
    },
    total() {
      return this.filteredPapers.length
    },
    pagedPapers() {
      const start = (this.currentPage - 1) * this.pageSize
      return this.filteredPapers.slice(start, start + this.pageSize)
    }
  },
  created() {
    this.load()
  },
  methods: {
    async load() {
      this.loading = true
      try {
        const res = await listPaper()
        if (res.code === 200 || res.code === 0) {
          this.allPapers = res.data || []
          this.currentPage = 1
        }
      } catch (e) {
        console.error('加载申论真题列表失败:', e)
      } finally {
        this.loading = false
      }
    },
    handleProvinceChange() {
      this.currentPage = 1
      if (this.filterYear && !this.provincePapers.some(p => p.year === this.filterYear)) {
        this.filterYear = ''
      }
    },
    handleFilterChange() {
      this.currentPage = 1
    },
    handlePageChange(page) {
      this.currentPage = page
    },
    goDetail(p) {
      this.$router.push({
        name: 'ShenlunPaperDetail',
        params: { paperId: p.id }
      })
    }
  }
}
</script>

<style lang="scss" scoped>
.paper-list-page {
  min-height: 100vh;
  background: #F5F5F7;
  padding-top: 88px; // 顶部导航 64px + 留白
}

.page {
  max-width: 1100px;
  margin: 0 auto;
  padding: 24px 24px 80px;
}

.hero-title {
  margin: 0 0 24px;
  font-size: 34px;
  font-weight: 600;
  color: #2b2b2f;
  font-family: 'LXGW WenKai', 'STKaiti', 'KaiTi', serif;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px 20px;
  margin-bottom: 24px;
  flex-wrap: wrap;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(14px);
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 16px;
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.06);
}

.filter-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #86868b;
}

.filter-count {
  margin-left: auto;
  font-size: 14px;
  color: #86868b;
  b { color: #4f6ef2; }
}

.card-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  align-items: stretch;
  gap: 20px;
  min-height: 120px;
}

.pagination-wrap {
  display: flex;
  justify-content: center;
  padding-top: 28px;
}

.paper-card {
  height: 180px;
  padding: 20px 24px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;
  overflow: hidden;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(14px);
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 16px;
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.06);
  transition: transform 0.18s ease, box-shadow 0.18s ease;

  &:hover {
    transform: translateY(-3px);
    box-shadow: 0 10px 32px rgba(0, 0, 0, 0.10);
  }
}

.card-title {
  display: -webkit-box;
  height: 48px;
  overflow: hidden;
  font-size: 17px;
  line-height: 24px;
  color: #2b2b2f;
  font-family: 'LXGW WenKai', 'STKaiti', 'KaiTi', serif;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.tags { display: flex; gap: 8px; }

.tag {
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 999px;
  background: rgba(79, 110, 242, 0.08);
  color: #4f6ef2;

  &.green { background: rgba(52, 168, 83, 0.10); color: #2f9e52; }
}

.card-desc {
  height: 18px;
  overflow: hidden;
  font-size: 13px;
  line-height: 18px;
  color: #86868b;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.read-link {
  font-size: 14px;
  line-height: 19px;
  color: #4f6ef2;
  margin-top: auto;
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
  .card-grid { grid-template-columns: 1fr; }
}
</style>
