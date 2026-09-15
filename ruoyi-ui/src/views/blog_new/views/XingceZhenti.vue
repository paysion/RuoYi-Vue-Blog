<template>
  <div class="zhenti-page">
    <div class="page">
      <h1 class="hero-title">往年真题</h1>
      <div class="hero-sub">行测历年真题 · 在线阅卷</div>

      <!-- 筛选栏：地区（国考/江西） -->
      <div class="filter-bar">
        <div class="filter-item">
          地区
          <el-select v-model="filterProvince" size="small" style="width: 120px" @change="renderList">
            <el-option label="国考" value="国考" />
            <el-option label="江西" value="江西" />
          </el-select>
        </div>
        <div class="filter-count">共 <b>{{ paperList.length }}</b> 套</div>
      </div>

      <!-- 真题卷卡片列表 -->
      <div v-loading="loading" class="card-grid">
        <div v-for="p in paperList" :key="p.id" class="paper-card" @click="goDetail(p)">
          <div class="card-title">{{ p.title }}</div>
          <div class="tags">
            <span class="tag">{{ p.year || '未知年份' }}</span>
            <span class="tag green">{{ p.province }}</span>
          </div>
          <div class="card-desc">{{ p.description || (p.province + ' · 行测真题整卷阅卷') }}</div>
          <div class="read-link">开始阅卷 →</div>
        </div>
      </div>

      <!-- 空状态 -->
      <div v-if="!loading && paperList.length === 0" class="empty-state">
        <i class="el-icon-box empty-icon"></i>
        <div class="empty-title">真题库暂无内容</div>
        <div class="empty-tip">可登录后到 工作台 → 真题爬取 触发同步（类型选「行测」）</div>
      </div>
    </div>
  </div>
</template>

<script>
import { listPaper } from '@/api/blog_xingce/paper'

export default {
  name: 'XingceZhenti',
  data() {
    return {
      loading: false,
      allPapers: [],          // 全量卷列表
      paperList: [],          // 当前筛选结果
      filterProvince: '国考'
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
          this.renderList()
        }
      } catch (e) {
        console.error('加载行测真题列表失败:', e)
      } finally {
        this.loading = false
      }
    },
    // 前端过滤：一次拉全量，筛选在本地完成（列表量级小）
    renderList() {
      this.paperList = this.allPapers.filter(p => p.province === this.filterProvince)
    },
    goDetail(p) {
      this.$router.push('/blog/xingce/zhenti/' + p.id)
    }
  }
}
</script>

<style lang="scss" scoped>
.zhenti-page {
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
  margin: 0 0 8px;
  font-size: 34px;
  font-weight: 600;
  color: #2b2b2f;
  font-family: 'LXGW WenKai', 'STKaiti', 'KaiTi', serif;
}

.hero-sub {
  margin-bottom: 28px;
  color: #86868b;
  font-size: 15px;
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
  gap: 20px;
  min-height: 120px;
}

.paper-card {
  padding: 22px 24px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 12px;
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
  font-size: 17px;
  line-height: 1.5;
  color: #2b2b2f;
  font-family: 'LXGW WenKai', 'STKaiti', 'KaiTi', serif;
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
  font-size: 13px;
  color: #86868b;
}

.read-link {
  font-size: 14px;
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