<template>
  <div class="module-article-list-page">
    <div class="page">
      <h1 class="hero-title">{{ pageTitle }}</h1>

      <!-- 筛选栏：模块（分类树子节点） -->
      <div class="filter-bar">
        <div class="filter-item">
          模块
          <el-select v-model="activeId" size="small" style="width: 140px" @change="onModuleSelect">
            <el-option v-for="m in treeData" :key="m.id" :label="m.name" :value="m.id" />
          </el-select>
        </div>
        <div class="filter-right">
          <el-button
            v-if="canAddArticle"
            size="small"
            type="primary"
            icon="el-icon-plus"
            @click="openCreateArticle">
            新增文章
          </el-button>
          <span class="filter-count">共 <b>{{ articleTotal }}</b> 篇</span>
        </div>
      </div>

      <!-- 文章卡片网格 -->
      <div v-loading="articleLoading" class="card-grid">
        <div v-for="a in articleList" :key="a.id" class="paper-card" @click="goDetail(a)">
          <div class="card-title">{{ a.title }}</div>
          <div class="tags">
            <span class="tag">{{ moduleName }}</span>
            <span class="tag green">{{ (a.createTime || '').slice(0, 10) }}</span>
          </div>
          <div class="card-desc">{{ a.summary || '暂无摘要' }}</div>
          <div class="read-link">阅读 →</div>
        </div>
      </div>

      <!-- 空状态 -->
      <div v-if="!articleLoading && articleList.length === 0" class="empty-state">
        <i class="el-icon-box empty-icon"></i>
        <div class="empty-title">{{ moduleName || '本模块' }}暂无文章</div>
        <div class="empty-tip">可登录后到 工作台 → 博客文章 发布内容</div>
      </div>

      <!-- 分页（原生 .pager .pg） -->
      <div v-if="articleTotal > queryParams.pageSize" class="article-pager">
        <div class="pager">
          <button class="pg" :disabled="queryParams.pageNum <= 1" @click="onPrevPage">‹</button>
          <button v-for="p in pagerPages" :key="p" class="pg" :class="{ active: p === queryParams.pageNum }" @click="goPage(p)">{{ p }}</button>
          <button class="pg" :disabled="queryParams.pageNum >= pageCount" @click="onNextPage">›</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { getCategoryTreeByCode } from '@/api/blog_article/category'
import { listArticle } from '@/api/blog_article/article'
import { checkPermi } from '@/utils/permission'

export default {
  name: 'ModuleArticleList',
  props: {
    subject: {
      type: String,
      required: true
    }
  },
  data() {
    return {
      pageTitle: '模块学习',
      treeData: [],
      activeId: null,
      articleList: [],
      articleTotal: 0,
      articleLoading: false,
      queryParams: { pageNum: 1, pageSize: 10 }
    }
  },
  created() {
    if (this.subject) this.getCategoryTree(this.subject)
  },
  mounted() {
    window.addEventListener('message', this.onChildMessage)
  },
  beforeDestroy() {
    window.removeEventListener('message', this.onChildMessage)
  },
  watch: {
    // 行测 ↔ 申论切换（同一组件复用于两个科目）
    subject: {
      handler(subject) { if (subject) this.getCategoryTree(subject) }
    }
  },
  computed: {
    currentModule() {
      return this.treeData.find(m => m.id === this.activeId) || this.treeData[0] || null
    },
    moduleName() {
      return this.currentModule ? this.currentModule.name : ''
    },
    canAddArticle() {
      return !!this.$store.state.user.token &&
        checkPermi(['blog_article:article:add'])
    },
    // 分页总页数 / 页码数组
    pageCount() {
      return Math.ceil(this.articleTotal / this.queryParams.pageSize)
    },
    pagerPages() {
      return Array.from({ length: this.pageCount }, (_, i) => i + 1)
    }
  },
  methods: {
    // 根据科目编码拉取分类树，构建模块下拉选项
    async getCategoryTree(code) {
      try {
        const res = await getCategoryTreeByCode(code)
        if (!res.data) return
        const root = res.data
        this.pageTitle = root.name || '模块学习'
        this.treeData = (root.children || []).map(m => ({
          id: m.id,
          code: m.code,
          name: m.name,
          description: m.description || ''
        }))
        // 切换分类后回到第一个模块、第一页
        this.activeId = this.treeData.length ? this.treeData[0].id : null
        this.queryParams.pageNum = 1
        if (this.activeId) {
          await this.getArticleList()
        } else {
          this.articleList = []
          this.articleTotal = 0
        }
      } catch (e) {
        console.error('获取分类数据失败:', e)
      }
    },

    // 切换模块 → 重置分页并拉取该分类下的文章
    onModuleSelect(id) {
      this.activeId = id
      this.queryParams.pageNum = 1
      this.getArticleList()
    },

    // 拉取当前模块的文章列表
    async getArticleList() {
      const mod = this.currentModule
      if (!mod) return
      this.articleLoading = true
      try {
        const res = await listArticle({
          categoryId: mod.id,
          pageNum: this.queryParams.pageNum,
          pageSize: this.queryParams.pageSize
        })
        this.articleList = res.rows || []
        this.articleTotal = res.total || 0
      } catch (e) {
        console.error('加载文章失败:', e)
        this.articleList = []
        this.articleTotal = 0
      } finally {
        this.articleLoading = false
      }
    },

    // 跳转独立详情页
    goDetail(a) {
      this.$router.push({
        name: this.subject === 'shenlun' ? 'ShenlunModuleArticleDetail' : 'XingceModuleArticleDetail',
        params: { articleId: a.id }
      })
    },

    // 作者/编辑从当前模块直接进入独立写作页，带上分类便于预填
    openCreateArticle() {
      if (!this.activeId) return
      const url = '/blog_manage/article-edit?categoryId=' + encodeURIComponent(this.activeId)
      window.open(url, '_blank')
    },
    onChildMessage(e) {
      if (e.origin !== window.location.origin) return
      if (e.data && e.data.type === 'blog-article-saved') {
        this.getArticleList()
      }
    },

    // 分页跳转到指定页
    goPage(p) {
      this.queryParams.pageNum = p
      this.getArticleList()
    },
    // 上一页
    onPrevPage() {
      if (this.queryParams.pageNum > 1) this.goPage(this.queryParams.pageNum - 1)
    },
    // 下一页
    onNextPage() {
      if (this.queryParams.pageNum < this.pageCount) this.goPage(this.queryParams.pageNum + 1)
    }
  }
}
</script>

<style lang="scss" scoped>
.module-article-list-page {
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
  font-size: 14px;
  color: #86868b;
  b { color: #4f6ef2; }
}

.filter-right {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-left: auto;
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
  line-height: 1.7;
  color: #86868b;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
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

.article-pager { display: flex; justify-content: center; margin-top: 28px; }
.pager { display: inline-flex; gap: 6px; }
.pager .pg {
  min-width: 34px; height: 34px; padding: 0 10px; border-radius: 8px;
  border: 1px solid rgba(0, 0, 0, 0.08); cursor: pointer; font-size: 13px;
  background: rgba(255, 255, 255, 0.72); color: #2b2b2f;
  transition: all 0.18s ease;
}
.pager .pg:hover:not(:disabled) { border-color: #4f6ef2; color: #4f6ef2; }
.pager .pg.active { background: #4f6ef2; color: #fff; border-color: transparent; }
.pager .pg:disabled { opacity: 0.4; cursor: default; }

@media (max-width: 760px) {
  .card-grid { grid-template-columns: 1fr; }
}
</style>
