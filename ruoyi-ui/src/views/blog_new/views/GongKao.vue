<template>
  <div class="gongkao-page" :style="{ backgroundImage: `url(${heroBg})` }">
    <!-- ==================== Hero 标题区 ==================== -->
    <section class="hero-section">
      <div class="hero-content">
        <h1 class="hero-title">{{ pageTitle }}</h1>
        <p class="hero-subtitle">{{ pageDesc || '模块化学习' }}</p>
      </div>
    </section>

    <!-- ==================== 主体：侧边栏 + 内容 ==================== -->
    <main class="main-content-area">
      <div class="content-wrapper">
        <category-sidebar
          :tree-data="treeData"
          :active-id="activeId"
          @select="onModuleSelect"
        />

        <div class="content-area">
          <!-- 模块标题 -->
          <div v-if="currentModule && !selectedArticle" class="module-header">
            <h2 class="module-title">{{ currentModule.name }}</h2>
            <p class="module-desc">{{ currentModule.description }}</p>
          </div>

          <!-- 文章列表（论坛风格） -->
          <div v-if="!selectedArticle" v-loading="articleLoading" class="forum-list">
            <div
              v-for="article in articleList"
              :key="article.id"
              class="forum-item"
              @click="goArticle(article)"
            >
              <div class="forum-avatar">
                <el-avatar :size="40" :src="article.authorAvatar">{{ (article.authorName || 'U').charAt(0) }}</el-avatar>
              </div>
              <div class="forum-body">
                <div class="forum-title-line">
                  <span class="forum-title">{{ article.title }}</span>
                  <el-tag v-if="article.status === '1'" size="mini" type="warning" effect="plain">草稿</el-tag>
                </div>
                <div class="forum-excerpt">{{ article.summary || '暂无摘要' }}</div>
                <div class="forum-meta">
                  <span class="meta-author"><i class="el-icon-user"></i> {{ article.authorName || '匿名' }}</span>
                  <span class="meta-time"><i class="el-icon-time"></i> {{ (article.createTime || '').substring(0, 10) }}</span>
                  <span class="meta-views"><i class="el-icon-view"></i> {{ article.viewCount || 0 }}</span>
                  <span class="meta-likes"><i class="el-icon-star-off"></i> {{ article.likeCount || 0 }}</span>
                  <span class="meta-comments"><i class="el-icon-chat-dot-round"></i> {{ article.commentCount || 0 }}</span>
                </div>
              </div>
            </div>
            <el-empty v-if="!articleLoading && articleList.length === 0" description="暂无文章" />
          </div>

          <!-- 分页 -->
          <div v-if="!selectedArticle && articleTotal > queryParams.pageSize" class="article-pager">
            <el-pagination
              background
              layout="prev, pager, next"
              :total="articleTotal"
              :page-size="queryParams.pageSize"
              :current-page.sync="queryParams.pageNum"
              @current-change="getArticleList"
            />
          </div>

          <!-- 文章详情 -->
          <div v-if="selectedArticle" v-loading="detailLoading" class="article-detail">
            <div class="detail-back" @click="backToList">
              <i class="el-icon-arrow-left"></i> 返回列表
            </div>
            <h1 class="detail-title">{{ selectedArticle.title }}</h1>
            <div class="detail-meta">
              <span><i class="el-icon-user"></i> {{ selectedArticle.authorName || '匿名' }}</span>
              <span><i class="el-icon-time"></i> {{ (selectedArticle.createTime || '').substring(0, 10) }}</span>
              <span><i class="el-icon-view"></i> {{ selectedArticle.viewCount || 0 }}</span>
              <span><i class="el-icon-star-off"></i> {{ selectedArticle.likeCount || 0 }}</span>
            </div>
            <div class="detail-content markdown-body" v-html="renderedContent"></div>

            <!-- 上一篇 / 下一篇 -->
            <div class="detail-nav">
              <div v-if="prevArticle" class="nav-card nav-prev" @click="goArticle(prevArticle)">
                <span class="nav-label"><i class="el-icon-arrow-left"></i> 上一篇</span>
                <span class="nav-title">{{ prevArticle.title }}</span>
              </div>
              <div v-else class="nav-card nav-placeholder">已是第一篇</div>
              <div v-if="nextArticle" class="nav-card nav-next" @click="goArticle(nextArticle)">
                <span class="nav-label">下一篇 <i class="el-icon-arrow-right"></i></span>
                <span class="nav-title">{{ nextArticle.title }}</span>
              </div>
              <div v-else class="nav-card nav-placeholder">已是最后一篇</div>
            </div>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>

<script>
import heroBg from '../img/article_bg.jpg'
import defaultCover from '@/assets/images/default-list-bg.jpg'
import { getCategoryTreeByCode } from '@/api/blog_article/category'
import { listArticle, getArticle } from '@/api/blog_article/article'
import { marked } from 'marked'
import 'github-markdown-css/github-markdown.css'
import CategorySidebar from '../components/CategorySidebar'

const ICONS = ['📊', '🧩', '🔢', '📖', '💡', '✍️', '🎯', '🔥', '📝', '🎓', '📋', '🔍']

export default {
  name: 'GongKao',
  components: { CategorySidebar },
  data() {
    return {
      heroBg,
      defaultCover,
      pageTitle: '模块学习',
      pageDesc: '',
      treeData: [],
      activeId: null,
      articleList: [],
      articleTotal: 0,
      articleLoading: false,
      selectedArticle: null,
      detailLoading: false,
      queryParams: { pageNum: 1, pageSize: 5 }
    }
  },
  created() {
    const type = this.$route.params.type
    if (type) this.getCategoryTree(type)
  },
  watch: {
    '$route.params.type': {
      handler(type) { if (type) this.getCategoryTree(type) }
    }
  },
  computed: {
    currentModule() {
      return this.treeData.find(m => m.id === this.activeId) || this.treeData[0]
    },
    // 渲染文章内容
    renderedContent() {
      if (!this.selectedArticle || !this.selectedArticle.content) {
        return ''
      }
      return marked(this.selectedArticle.content)
    },
    currentIndex() {
      if (!this.selectedArticle) return -1
      return this.articleList.findIndex(a => a.id === this.selectedArticle.id)
    },
    // 上一篇文章
    prevArticle() {
      const i = this.currentIndex
      return i > 0 ? this.articleList[i - 1] : null
    },
    // 下一篇文章
    nextArticle() {
      const i = this.currentIndex
      return i >= 0 && i < this.articleList.length - 1 ? this.articleList[i + 1] : null
    }
  },
  methods: {
    // 根据路由 type 拉取分类树，构建侧边栏模块列表
    async getCategoryTree(code) {
      try {
        const res = await getCategoryTreeByCode(code)
        if (!res.data) return
        const root = res.data
        this.pageTitle = root.name || '模块学习'
        this.pageDesc = root.description || ''
        this.treeData = (root.children || []).map((m, i) => ({
          id: m.id,
          code: m.code,
          icon: ICONS[i % ICONS.length],
          name: m.name,
          description: m.description || ''
        }))
        if (this.treeData.length > 0) {
          this.activeId = this.treeData[0].id
          await this.getArticleList()
        }
      } catch (e) {
        console.error('获取分类数据失败:', e)
      }
    },

    // 点击侧边栏模块 → 重置分页并拉取该分类下的文章
    onModuleSelect(id) {
      this.activeId = id
      this.queryParams.pageNum = 1
      this.getArticleList()
    },

    // 根据当前选中模块的分类标识拉取文章列表
    // pageNum 由分页组件 @current-change 传入，首次加载不传
    async getArticleList(pageNum) {
      if (pageNum) this.queryParams.pageNum = pageNum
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
      } finally {
        this.articleLoading = false
      }
    },

    // 点击文章 → 原页面内联查看详情（侧边栏不动）
    async goArticle(article) {
      this.selectedArticle = { ...article, content: '' }
      this.detailLoading = true
      // scrollTo顶部，避免文章详情内容过长时用户需要手动滚动
      window.scrollTo({ top: 0, behavior: 'smooth' })
      try {
        const res = await getArticle(article.id)
        if (res.data) {
          this.selectedArticle = res.data
        }
      } catch (e) {
        console.error('加载文章详情失败:', e)
      } finally {
        this.detailLoading = false
      }
    },

    // 返回文章列表
    backToList() {
      this.selectedArticle = null
    }
  }
}
</script>

<style lang="scss" scoped>
// ==================== 水彩治愈风 pastel 色板 ====================
$accent-blue: #7BA7D9;       // 柔和婴儿蓝（主强调色）
$accent-coral: #F0A8A0;      // 柔和珊瑚粉（代码/警告）
$accent-lavender: #C8B6E8;   // 柔和薰衣草（图标/引用）
$text-main: #6B5D6B;         // 暖灰紫（主文字，比纯黑柔和）
$text-soft: #9B8FA0;         // 柔灰（次文字/元信息）
$text-white: #FFFFFF;
$glass-bg: rgba(255,253,250,0.72);        // 奶白半透明玻璃底
$glass-border: rgba(255,255,255,0.6);     // 玻璃白色细边
$soft-shadow: 0 8px 32px rgba(200,182,168,0.18);  // 暖色软阴影（替代黑色阴影）
$radius: 16px;               // 统一圆角

// ==================== 页面根容器 ====================
.gongkao-page { font-family: 'Microsoft YaHei','PingFang SC',sans-serif; min-height: 100vh; background-size: cover; background-position: center; background-attachment: fixed; position: relative;
  // fixed 伪元素：三色 pastel 渐变遮罩，叠在背景图上统一色调，不压暗
  &::before { content: ''; position: fixed; inset: 0; background: linear-gradient(135deg, rgba(255,246,238,0.25) 0%, rgba(200,216,232,0.2) 50%, rgba(245,197,200,0.18) 100%); z-index: 0; }
}

// ==================== Hero 标题区 ====================
.hero-section { position: relative; z-index: 1; padding: 90px 24px 36px; max-width: 1200px; margin: 0 auto;
  .hero-content { text-align: center; }
  // 多层文字阴影：深色打底保证对比度 + 暖色晕染保持风格
  .hero-title { font-size: 40px; font-weight: 700; color: $text-white; margin: 0 0 10px; letter-spacing: 6px; font-family: 'STKaiti','KaiTi',serif; text-shadow: 0 2px 8px rgba(60,50,60,0.6), 0 4px 24px rgba(200,182,168,0.5); }
  .hero-subtitle { font-size: 15px; color: $text-white; letter-spacing: 3px; font-family: 'STKaiti','KaiTi',serif; margin: 0; text-shadow: 0 1px 6px rgba(60,50,60,0.55), 0 2px 12px rgba(200,182,168,0.4); }
}

// ==================== 主体布局 ====================
.main-content-area { position: relative; z-index: 1; padding: 0 24px 60px; min-height: 60vh;
  .content-wrapper { max-width: 1200px; margin: 0 auto; display: flex; gap: 24px; }
}

// ==================== 侧边栏（::v-deep 穿透到子组件 CategorySidebar） ====================
::v-deep .category-sidebar {
  width: 240px; flex-shrink: 0;
  // sticky：滚动时侧边栏固定在视口顶部 84px 处（64px 导航栏 + 20px 间隙）
  .sidebar-inner { position: sticky; top: 84px; background: $glass-bg; backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px); border-radius: $radius; box-shadow: $soft-shadow; overflow: hidden; border: 1px solid $glass-border; }
  .sidebar-title { padding: 16px 18px; font-size: 14px; font-weight: 600; color: $text-main; border-bottom: 1px solid rgba(200,182,168,0.18); display: flex; align-items: center; gap: 8px;
    i { color: $accent-blue; font-size: 16px; }
  }
}

::v-deep .module-nav { list-style: none; padding: 8px; margin: 0; }
::v-deep .module-item { display: flex; align-items: center; gap: 12px; padding: 12px 14px; border-radius: 10px; cursor: pointer; transition: all 0.25s ease; margin-bottom: 2px;
  &:hover { background: rgba(255,255,255,0.55); }
  // 选中态：婴儿蓝→淡粉的斜向渐变，呼应水彩天空背景
  &.active { background: linear-gradient(135deg, rgba(168,200,232,0.35), rgba(245,197,200,0.25)); border-left: 3px solid $accent-blue;
    .module-name { color: $accent-blue; font-weight: 600; }
    .module-icon { transform: scale(1.15); }
  }
  .module-icon { font-size: 22px; transition: transform 0.2s; flex-shrink: 0; }
  // min-width: 0 让 flex 子项内容可以正确省略，否则会被文字撑开
  .module-info { flex: 1; min-width: 0;
    .module-name { display: block; font-size: 14px; color: $text-main; transition: color 0.2s; }
    .module-count { font-size: 11px; color: $text-soft; }
  }
}

// ==================== 右侧内容区 ====================
.content-area { flex: 1; min-width: 0; }

// 模块标题卡片
.module-header { background: $glass-bg; backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px); border-radius: $radius; padding: 24px 28px; margin-bottom: 20px; box-shadow: $soft-shadow; border: 1px solid $glass-border;
  .module-title { font-size: 22px; font-weight: 700; color: $text-main; margin: 0 0 8px; letter-spacing: 1px; }
  .module-desc { font-size: 14px; color: $text-soft; margin: 0; line-height: 1.7; }
}

// ==================== 论坛风格文章列表 ====================
.forum-list { background: $glass-bg; backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px); border-radius: $radius; box-shadow: $soft-shadow; overflow: hidden; border: 1px solid $glass-border; }

.forum-item { display: flex; gap: 14px; padding: 16px 20px; border-bottom: 1px solid rgba(200,182,168,0.15); cursor: pointer; transition: all 0.25s;
  &:last-child { border-bottom: none; }
  &:hover { background: rgba(255,255,255,0.5); .forum-title { color: $accent-blue; } }
}

.forum-avatar { flex-shrink: 0; padding-top: 2px; }
.forum-body { flex: 1; min-width: 0; }

// 标题行：标题 + 草稿标签
.forum-title-line { display: flex; align-items: center; gap: 8px; margin-bottom: 6px;
  // 三件套：单行省略
  .forum-title { font-size: 15px; font-weight: 600; color: $text-main; transition: color 0.2s; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
}

.forum-excerpt { font-size: 13px; color: $text-soft; line-height: 1.5; margin-bottom: 8px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

// 元信息行：作者/时间/浏览/点赞/评论
.forum-meta { display: flex; align-items: center; gap: 16px; font-size: 12px; color: $text-soft;
  i { margin-right: 3px; font-size: 12px; color: $accent-lavender; }
  .meta-author { color: $text-main; }
}

// ==================== 分页 ====================
.article-pager { display: flex; justify-content: center; margin-top: 28px; }

// ==================== 文章详情（透明度略高保证长文阅读） ====================
.article-detail { background: rgba(255,253,250,0.86); backdrop-filter: blur(28px); -webkit-backdrop-filter: blur(28px); border-radius: $radius; padding: 32px 40px; box-shadow: $soft-shadow; border: 1px solid $glass-border;

  .detail-back { display: inline-flex; align-items: center; gap: 4px; color: $accent-blue; font-size: 13px; cursor: pointer; margin-bottom: 20px; padding: 6px 14px; border-radius: 12px; transition: all 0.2s; background: rgba(168,200,232,0.15);
    &:hover { background: rgba(168,200,232,0.3); }
  }

  .detail-title { font-size: 26px; font-weight: 700; color: $text-main; margin: 0 0 16px; line-height: 1.4; letter-spacing: 1px; }

  .detail-meta { display: flex; align-items: center; gap: 20px; font-size: 13px; color: $text-soft; padding-bottom: 20px; margin-bottom: 24px; border-bottom: 1px solid rgba(200,182,168,0.2);
    i { margin-right: 4px; color: $accent-lavender; }
  }

  // Markdown 渲染内容样式（::v-deep 穿透 v-html）
  .detail-content { font-size: 15px; line-height: 1.85; color: $text-main;
    ::v-deep h1 { font-size: 1.6em; font-weight: 700; color: $text-main; border-bottom: 2px solid rgba(168,200,232,0.4); padding-bottom: .3em; margin: 28px 0 16px; }
    ::v-deep h2 { font-size: 1.35em; font-weight: 700; color: $text-main; border-left: 4px solid $accent-blue; padding: 4px 0 4px 14px; margin: 28px 0 14px; }
    ::v-deep h3 { font-size: 1.15em; font-weight: 600; color: $text-main; margin: 20px 0 10px; }
    ::v-deep p { margin: 0 0 14px; }
    ::v-deep ul, ::v-deep ol { padding-left: 20px; margin: 0 0 14px; li { margin-bottom: 6px; } }
    ::v-deep code { color: $accent-coral; background: rgba(240,168,160,.12); padding: 2px 6px; border-radius: 4px; font-family: 'JetBrains Mono','Consolas',monospace; }
    // 代码块用暖灰紫底，不用纯黑（水彩风避免硬对比）
    ::v-deep pre { background: rgba(91,80,91,0.85); border-radius: 10px; padding: 20px 24px; code { color: #FFF6EE; background: none; } }
    ::v-deep blockquote { border-left: 4px solid $accent-lavender; background: rgba(200,182,232,.08); color: $text-soft; padding: 12px 20px; border-radius: 0 10px 10px 0; margin: 0 0 14px; }
    ::v-deep img { max-width: 100%; border-radius: 10px; box-shadow: 0 4px 16px rgba(200,182,168,0.2); }
    ::v-deep a { color: $accent-blue; }
  }
}

// ==================== 上一篇 / 下一篇 ====================
.detail-nav { display: flex; gap: 16px; margin-top: 32px; padding-top: 24px; border-top: 1px solid rgba(200,182,168,0.2); }

.nav-card { flex: 1; padding: 16px 20px; border-radius: 12px; background: rgba(255,255,255,0.55); cursor: pointer; transition: all 0.25s; border: 1px solid rgba(255,255,255,0.5);
  &.nav-placeholder { cursor: default; text-align: center; color: rgba(155,143,160,0.5); font-size: 13px; background: rgba(255,255,255,0.3); }
  &.nav-prev { text-align: left; }
  &.nav-next { text-align: right; }
  &:not(.nav-placeholder):hover { background: rgba(168,200,232,0.25); border-color: $accent-blue; transform: translateY(-2px); box-shadow: 0 4px 16px rgba(168,200,232,0.2); }
  .nav-label { display: block; font-size: 12px; color: $accent-blue; margin-bottom: 6px; }
  .nav-title { display: block; font-size: 14px; font-weight: 600; color: $text-main; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
}

// ==================== 响应式 ====================
@media (max-width: 768px) {
  .hero-section { padding: 60px 16px 24px; .hero-title { font-size: 30px; letter-spacing: 3px; } }
  .main-content-area { padding: 0 12px 40px;
    .content-wrapper { flex-direction: column; ::v-deep .category-sidebar { width: 100%; } }
  }
}
</style>
