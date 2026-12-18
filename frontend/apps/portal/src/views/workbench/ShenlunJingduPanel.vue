<template>
  <div class="jingdu-page">
    <!-- ==================== 卷列表 ==================== -->
    <div v-if="!pickedId" class="jd-list">
      <div class="view-title">真题精读</div>
      <div class="view-sub">
        选一套卷进三栏阅读：左「作答要求」· 中「材料」· 右「标记与批注」。
        精读时划出的句子会在「写作与复盘」里自动变成采分点清单。
      </div>

      <div class="filter-bar">
        <div class="filter-item">
          地区
          <select v-model="filterProvince" @change="renderList">
            <option value="国考">国考</option>
            <option value="江西">江西</option>
            <option value="">全部</option>
          </select>
        </div>
        <div class="filter-item">
          年份
          <select v-model="filterYear" @change="renderList">
            <option value="">全部</option>
            <option v-for="y in yearOptions" :key="y" :value="y">{{ y }}</option>
          </select>
        </div>
        <div class="filter-count">共 <b>{{ paperList.length }}</b> 套</div>
      </div>

      <div v-if="loadError" class="side-err">
        没取到卷列表 —— 请求失败了。<span class="retry" @click="load()">重试</span>
      </div>
      <div v-else v-loading="loading" class="card-grid">
        <div v-for="p in paperList" :key="p.id" class="paper-card" @click="openReader(p)">
          <div class="card-title">{{ p.title }}</div>
          <div class="tags">
            <span class="tag">{{ p.year || '未知年份' }}</span>
            <span class="tag ok">{{ p.province }}</span>
          </div>
          <div class="read-link">精读这一卷 →</div>
        </div>
      </div>

      <div v-if="!loading && !loadError && paperList.length === 0" class="empty-line">
        这个筛选下没有卷子 · 去「数据 → 真题爬取」同步（类型选「申论」）
      </div>
    </div>

    <!-- ==================== 阅读（内嵌三栏） ==================== -->
    <ShenlunReader
      v-else
      :key="pickedId"
      :paper-id="pickedId"
      embedded
      back-label="返回卷列表"
      @back="pickedId = null" />
  </div>
</template>

<script>
import { listPaper } from '@shared/api/blog_shenlun/paper'
import ShenlunReader from '@/components/ShenlunReader.vue'

/**
 * 工作台 · 真题精读
 *
 * 列表 + 内嵌 ShenlunReader。阅读器是抽出来的共用组件，独立页 /blog/shenlun/papers/:paperId
 * 用的是同一个实现 —— 避免「重写一份」和「硬塞现有页」两种两头不是人的做法。
 *
 * 列表筛选是前端过滤：一次拉全量，量级小（59 套）。
 */
export default {
  name: 'ShenlunJingduPanel',
  components: { ShenlunReader },
  data() {
    return {
      loading: false,
      loadError: false,
      allPapers: [],
      paperList: [],
      filterProvince: '国考',
      filterYear: '',
      pickedId: null
    }
  },
  computed: {
    yearOptions() {
      const years = [...new Set(this.allPapers.map(p => p.year).filter(Boolean))]
      return years.sort((a, b) => b - a)
    }
  },
  created() {
    this.load()
  },
  methods: {
    load() {
      this.loading = true
      this.loadError = false
      listPaper()
        .then(res => {
          if (res.code === 200 || res.code === 0) {
            this.allPapers = res.data || []
            this.renderList()
          } else {
            this.loadError = true
          }
        })
        .catch(() => {
          this.loadError = true
        })
        .finally(() => {
          this.loading = false
        })
    },

    renderList() {
      this.paperList = this.allPapers.filter(p => {
        return (!this.filterProvince || p.province === this.filterProvince) &&
               (!this.filterYear || p.year === this.filterYear)
      })
    },

    openReader(p) {
      // 空卷不进阅读页：中栏什么都没得读，不如在列表就拦住
      this.pickedId = p.id
    }
  }
}
</script>

<style lang="scss" scoped>
.jingdu-page {
  flex: 1 1 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

// ---------- 列表态：一张铺满且可滚动的玻璃卡 ----------
.jd-list {
  flex: 1 1 0;
  min-height: 0;
  overflow-y: auto;
  padding: 26px 28px;
  background: $gk-glass-bg;
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  border-radius: $blog-radius-lg;
  box-shadow: $gk-soft-shadow;
  border: 1px solid $gk-glass-border;
}

.view-title {
  font-size: 26px;
  font-weight: 700;
  font-family: $blog-font-kaiti;
  color: $gk-text-main;
  letter-spacing: 3px;
}
.view-sub {
  font-size: 13.5px;
  color: $gk-text-soft;
  margin: 6px 0 22px;
  line-height: 1.9;
  max-width: 760px;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 14px 18px;
  margin-bottom: 20px;
  flex-wrap: wrap;
  background: rgba(255, 255, 255, 0.5);
  border: 1px solid $gk-glass-border;
  border-radius: $blog-radius-lg;
}
.filter-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13.5px;
  color: $gk-text-soft;
  select {
    padding: 7px 12px;
    border-radius: 9px;
    border: 1px solid $gk-glass-border;
    background: rgba(255, 255, 255, 0.8);
    outline: none;
    font-size: 13px;
    color: $gk-text-main;
  }
}
.filter-count {
  margin-left: auto;
  font-size: 13.5px;
  color: $gk-text-soft;
  b { color: $gk-accent-blue; }
}

.card-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 18px;
  min-height: 100px;
}
.paper-card {
  padding: 20px 22px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 11px;
  background: rgba(255, 255, 255, 0.55);
  border: 1px solid $gk-glass-border;
  border-radius: $blog-radius-lg;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
  &:hover {
    transform: translateY(-3px);
    box-shadow: 0 10px 30px rgba(60, 80, 72, 0.16);
  }
}
.card-title {
  font-size: 16px;
  line-height: 1.55;
  color: $gk-text-main;
  font-family: $blog-font-kaiti;
}
.tags { display: flex; gap: 8px; }
.tag {
  font-size: 11.5px;
  padding: 3px 10px;
  border-radius: 999px;
  background: $gk-accent-soft;
  color: $gk-accent-blue;
  &.ok { background: rgba(91, 155, 107, 0.16); color: #5B9B6B; }
}
.read-link {
  font-size: 13.5px;
  color: $gk-accent-blue;
  margin-top: auto;
  font-weight: 600;
}

.empty-line {
  font-size: 13px;
  color: $gk-text-soft;
  padding: 20px 4px;
  line-height: 1.8;
}
.side-err {
  padding: 12px 14px;
  font-size: 13px;
  line-height: 1.8;
  color: $gk-accent-coral;
  background: rgba(200, 121, 75, 0.1);
  border: 1px solid rgba(200, 121, 75, 0.32);
  border-radius: 10px;
  .retry { color: $gk-accent-blue; cursor: pointer; font-weight: 600; margin-left: 4px; text-decoration: underline; }
}
</style>
