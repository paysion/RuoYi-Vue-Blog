<template>
  <div class="gongkao-page">
    <!-- ==================== Hero 标题区 ==================== -->
    <section class="hero-section">
      <div class="hero-content">
        <h1 class="hero-title">{{ pageTitle }}</h1>
        <p class="hero-subtitle">{{ pageDesc || '模块化学习' }}</p>
      </div>
    </section>

    <!-- ==================== 主体：侧边栏 + 内容 + 评论侧栏 ==================== -->
    <main class="main-content-area">
      <div class="content-wrapper">
        <category-sidebar
          :tree-data="treeData"
          :active-id="activeId"
          @select="onModuleSelect"
        />

        <div ref="contentArea" class="content-area">
          <!-- 文章列表 -->
          <div v-if="!selectedArticle">
            <!-- 模块标题 -->
            <div v-if="currentModule" class="module-header">
              <h2 class="module-title">{{ currentModule.name }}</h2>
              <p class="module-desc">{{ currentModule.description }}</p>
            </div>

            <!-- 文章列表（青瓷墨色卡片式） -->
            <div v-loading="articleLoading" class="article-list">
              <article-list-item
                v-for="article in articleList"
                :key="article.id"
                :article="article"
                @select="goArticle"
              />
              <el-empty v-if="!articleLoading && articleList.length === 0" description="暂无文章" />
            </div>

            <!-- 分页（原生 .pager .pg，照抄原型） -->
            <div v-if="articleTotal > queryParams.pageSize" class="article-pager">
              <div class="pager">
                <button class="pg" :disabled="queryParams.pageNum <= 1" @click="onPrevPage">‹</button>
                <button v-for="p in pagerPages" :key="p" class="pg" :class="{ active: p === queryParams.pageNum }" @click="goPage(p)">{{ p }}</button>
                <button class="pg" :disabled="queryParams.pageNum >= pageCount" @click="onNextPage">›</button>
              </div>
            </div>
          </div>

          <!-- 文章详情 -->
          <div v-if="selectedArticle" v-loading="detailLoading" class="article-detail">
            <div class="detail-body">
              <div class="detail-back" @click="backToList">
                ‹ 返回列表
              </div>
              <h1 class="detail-title">{{ selectedArticle.title }}</h1>
              <div class="detail-meta">
                <span><i class="ico">👤</i> {{ selectedArticle.authorName || '匿名' }}</span>
                <span><i class="ico">🕐</i> {{ (selectedArticle.createTime || '').substring(0, 10) }}</span>
                <span><i class="ico">👁</i> {{ selectedArticle.viewCount || 0 }}</span>
                <span><i class="ico">★</i> {{ selectedArticle.likeCount || 0 }}</span>
              </div>
              <div class="detail-content markdown-body" v-html="renderedContent"></div>
            </div>

            <!-- 上一篇 / 下一篇：固定钉在正文区底部，不随正文滚动 -->
            <div class="detail-nav">
              <div v-if="prevArticle" class="nav-card nav-prev" @click="goArticle(prevArticle)">
                <span class="nav-label">‹ 上一篇</span>
                <span class="nav-title">{{ prevArticle.title }}</span>
              </div>
              <div v-else class="nav-card nav-placeholder">已是第一篇</div>
              <div v-if="nextArticle" class="nav-card nav-next" @click="goArticle(nextArticle)">
                <span class="nav-label">下一篇 ›</span>
                <span class="nav-title">{{ nextArticle.title }}</span>
              </div>
              <div v-else class="nav-card nav-placeholder">已是最后一篇</div>
            </div>
          </div>
        </div>

        <!-- 右侧评论侧栏：列表视图展示本模块最新评论；详情视图展示当前文章评论 + 输入框 -->
        <aside class="comment-aside" :class="{ 'is-latest': !selectedArticle }">
          <!-- 列表视图：本模块最新评论 -->
          <div v-if="!selectedArticle" class="comment-card">
            <h3 class="comment-title"><i class="ico">💬</i> 最新评论</h3>
            <div class="comment-list">
              <div v-for="c in latestComments" :key="c.id" class="comment-item" @click="goArticleById(c.articleId)">
                <div class="comment-avatar">{{ (c.userName || 'U').charAt(0) }}</div>
                <div class="comment-body">
                  <div class="comment-header">
                    <span class="comment-nick">{{ c.userName || '匿名用户' }}</span>
                    <span class="comment-time">{{ formatTime(c.createTime) }}</span>
                  </div>
                  <p class="comment-text">{{ c.content }}</p>
                  <p class="comment-article" v-if="c.articleTitle"><i class="ico">📄</i> {{ c.articleTitle }}</p>
                </div>
              </div>
              <div v-if="latestComments.length === 0" class="comment-empty">暂无评论，来抢沙发吧</div>
            </div>
          </div>

          <!-- 详情视图：当前文章评论 -->
          <div v-else class="comment-card">
            <h3 class="comment-title"><i class="ico">💬</i> 评论 ({{ commentTotal }})</h3>

            <!-- 评论输入 -->
            <div class="comment-form">
              <input v-model="commentForm.userName" class="fk-input" placeholder="昵称" />
              <textarea v-model="commentForm.content" class="fk-textarea" placeholder="说点什么吧..."></textarea>
              <div class="comment-form-footer">
                <button class="fk-btn" @click="submitComment">发表</button>
              </div>
            </div>

            <!-- 评论列表 -->
            <div class="comment-list">
              <div v-for="c in comments" :key="c.id" class="comment-item">
                <div class="comment-avatar">{{ (c.userName || 'U').charAt(0) }}</div>
                <div class="comment-body">
                  <div class="comment-header">
                    <span class="comment-nick">{{ c.userName || '匿名用户' }}</span>
                    <span class="comment-time">{{ formatTime(c.createTime) }}</span>
                  </div>
                  <p class="comment-text">{{ c.content }}</p>
                </div>
              </div>
              <div v-if="comments.length === 0" class="comment-empty">暂无评论，来说两句吧</div>
            </div>
          </div>
        </aside>
      </div>
    </main>
  </div>
</template>

<script>
import { getCategoryTreeByCode } from '@/api/blog_article/category'
import { listArticle, getArticle } from '@/api/blog_article/article'
import { listComments, addComment, listLatestComments } from '@/api/blog_comment/frontComment'
import { marked } from '@/utils/markdown'
import 'github-markdown-css/github-markdown.css'
import CategorySidebar from '../components/CategorySidebar'
import ArticleListItem from '../components/ArticleListItem'

const ICONS = ['📊', '🧩', '🔢', '📖', '💡', '✍️', '🎯', '🔥', '📝', '🎓', '📋', '🔍']

export default {
  name: 'GongKao',
  components: { CategorySidebar, ArticleListItem },
  data() {
    return {
      pageTitle: '模块学习',
      pageDesc: '',
      treeData: [],
      activeId: null,
      articleList: [],
      articleTotal: 0,
      articleLoading: false,
      selectedArticle: null,
      detailLoading: false,
      comments: [],
      commentTotal: 0,
      commentSubmitting: false,
      commentForm: { userName: '', content: '' },
      latestComments: [],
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
    },
    // 分页总页数 / 页码数组（原生 .pager .pg）
    pageCount() {
      return Math.ceil(this.articleTotal / this.queryParams.pageSize)
    },
    pagerPages() {
      return Array.from({ length: this.pageCount }, (_, i) => i + 1)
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
      this.loadLatestComments()
    },

    // 加载当前模块下的最新评论（右侧卡片用）
    async loadLatestComments() {
      const mod = this.currentModule
      if (!mod) return
      try {
        const res = await listLatestComments(mod.id, 8)
        this.latestComments = res.data || []
      } catch (e) {
        console.error('加载最新评论失败:', e)
        this.latestComments = []
      }
    },

    // 从最新评论卡片跳转到对应文章（评论只带 articleId，需先拉详情）
    async goArticleById(articleId) {
      if (!articleId) return
      this.detailLoading = true
      this.scrollContentToTop()
      try {
        const res = await getArticle(articleId)
        if (res.data) {
          this.selectedArticle = res.data
          this.loadComments()
        }
      } catch (e) {
        console.error('跳转文章失败:', e)
      } finally {
        this.detailLoading = false
      }
    },

    // 点击文章 → 原页面内联查看详情（侧边栏不动）
    async goArticle(article) {
      this.selectedArticle = { ...article, content: '' }
      this.detailLoading = true
      // 应用式布局下由内容区内部滚动回顶
      this.scrollContentToTop()
      try {
        const res = await getArticle(article.id)
        if (res.data) {
          this.selectedArticle = res.data
          this.loadComments()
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
      this.comments = []
      this.commentTotal = 0
    },

    // 加载当前文章的评论
    async loadComments() {
      if (!this.selectedArticle) return
      try {
        const res = await listComments(this.selectedArticle.id)
        this.comments = res.data || []
        this.commentTotal = res.total || 0
      } catch (e) {
        console.error('加载评论失败:', e)
      }
    },

    // 提交评论（暂匿名，后续接登录）
    async submitComment() {
      if (!this.commentForm.content.trim()) { this.$message.warning('请输入评论内容'); return }
      if (!this.commentForm.userName.trim()) { this.$message.warning('请输入昵称'); return }
      this.commentSubmitting = true
      try {
        await addComment({
          articleId: this.selectedArticle.id,
          userName: this.commentForm.userName,
          content: this.commentForm.content,
          parentId: '0'
        })
        this.commentForm.content = ''
        this.$message.success('评论成功')
        this.loadComments()
      } catch (e) {
        this.$message.error('评论失败')
      } finally {
        this.commentSubmitting = false
      }
    },

    // 格式化评论时间
    formatTime(t) {
      if (!t) return ''
      return String(t).replace('T', ' ').substring(0, 16)
    },

    // 应用式布局下内容区内部滚动：回到顶部（代替 window.scrollTo）
    scrollContentToTop() {
      const el = this.$refs.contentArea
      if (el) el.scrollTo({ top: 0, behavior: 'smooth' })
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
// 青瓷墨色主题 token（$gk-*）由 vue.config.js additionalData 全局注入；中性 token（圆角/字体）复用 $blog-*
// 布局完全对齐原型 gongkao-proto.css（B 套青瓷墨色），不使用 position:fixed 避免 layer stacking context 破坏 backdrop-filter

// ==================== RuoYi 全局样式隔离 ====================
// RuoYi index.scss 的全局 aside { background/padding/margin/font... } 会污染博客侧栏，
// 这里在页面根元素下统一清零，避免逐个子组件重复覆盖
.gongkao-page {
  ::v-deep aside {
    background: transparent;
    padding: 0;
    margin: 0;
    border-radius: 0;
    line-height: normal;
    font-size: inherit;
    font-family: inherit;
    color: inherit;
    -webkit-font-smoothing: auto;
    -moz-osx-font-smoothing: auto;
  }
}

// ==================== 页面根容器 ====================
// position:relative（非 fixed）不创建层叠上下文，::before 的 position:fixed 能脱离本元素，
// 侧栏 backdrop-filter 才能模糊到背景图而非遮罩层 —— 这是毛玻璃效果成立的关键
.gongkao-page {
  font-family: $blog-font-body;
  position: relative;
  height: 100vh;
  overflow: hidden;
  display: flex; flex-direction: column;
  background-image: $gk-bg-image;
  background-size: cover; background-position: center;
  // padding-top 给固定导航栏（64px）让位
  padding-top: 64px;
  &::before {
    content: ''; position: fixed; top: 0; left: 0; right: 0; bottom: 0;
    background: $gk-bg-overlay; z-index: 0; pointer-events: none;
  }
}

// ==================== Hero 标题区 ====================
.hero-section {
  position: relative; flex-shrink: 0;
  padding: 20px 24px 20px; max-width: 1360px; margin: 0 auto;
  .hero-content { text-align: center; }
  .hero-title { font-size: 36px; font-weight: 700; color: $gk-text-invert; margin: 0 0 8px; letter-spacing: 6px; font-family: $blog-font-kaiti; text-shadow: 0 2px 8px rgba(60,50,60,0.6), 0 4px 24px rgba(200,182,168,0.5); }
  .hero-subtitle { font-size: 15px; color: $gk-text-invert; letter-spacing: 3px; font-family: $blog-font-kaiti; margin: 0; text-shadow: 0 1px 6px rgba(60,50,60,0.55), 0 2px 12px rgba(200,182,168,0.4); }
}

// ==================== 主体：吃满剩余高度，三栏各自内部滚动 ====================
.main-content-area {
  position: relative; flex: 1 1 0; min-height: 0; overflow: hidden; padding: 0 24px 20px;
  .content-wrapper { height: 100%; max-width: 1560px; margin: 0 auto; display: flex; gap: 22px; align-items: stretch; }
}

// ==================== 中间内容区：主要滚动区 ====================
.content-area { flex: 1; min-width: 0; height: 100%; overflow-y: auto; overflow-x: hidden; margin: 0; }

// 模块标题卡片（毛玻璃）
.module-header {
  background: $gk-glass-bg; backdrop-filter: blur(18px); -webkit-backdrop-filter: blur(18px);
  border-radius: $blog-radius-lg; box-shadow: $gk-soft-shadow; border: 1px solid $gk-glass-border;
  padding: 22px 26px; margin-bottom: 20px;
  .module-title { font-size: 22px; font-weight: 700; color: $gk-text-main; margin: 0 0 8px; letter-spacing: 1px; }
  .module-desc { font-size: 14px; color: $gk-text-soft; margin: 0; line-height: 1.7; }
}

// ==================== 文章卡片列表 ====================
.article-list { display: flex; flex-direction: column; gap: 14px; }

// ==================== 分页 ====================
.article-pager { display: flex; justify-content: center; margin-top: 28px; }
.pager { display: inline-flex; gap: 6px; }
.pager .pg {
  min-width: 32px; height: 32px; padding: 0 8px; border-radius: 6px;
  border: 1px solid $gk-glass-border; cursor: pointer; font-size: 13px;
  background: rgba(255,255,255,0.5); color: $gk-text-main;
}
.pager .pg.active { background: $gk-accent-blue; color: #fff; border-color: transparent; }
.pager .pg:disabled { opacity: 0.4; cursor: default; }

// ==================== 文章详情：正文滚动、上一篇/下一篇钉底 ====================
.article-detail {
  height: 100%; display: flex; flex-direction: column; overflow: hidden;
  background: $gk-glass-bg; backdrop-filter: blur(18px); -webkit-backdrop-filter: blur(18px);
  border-radius: $blog-radius-lg; box-shadow: $gk-soft-shadow; border: 1px solid $gk-glass-border;

  .detail-body { flex: 1 1 0; min-height: 0; overflow-y: auto; overflow-x: hidden; padding: 32px 40px 24px; }

  .detail-back {
    display: inline-flex; align-items: center; gap: 4px; color: $gk-accent-blue; font-size: 13px;
    cursor: pointer; margin-bottom: 20px; padding: 6px 14px; border-radius: 12px;
    transition: background 0.2s; background: $gk-accent-soft;
    &:hover { background: rgba(74,124,116,0.22); }
  }

  .detail-title { font-size: 26px; font-weight: 700; color: $gk-text-main; margin: 0 0 16px; line-height: 1.4; letter-spacing: 1px; }

  .detail-meta {
    display: flex; align-items: center; gap: 20px; font-size: 13px; color: $gk-text-soft;
    padding-bottom: 20px; margin-bottom: 24px; border-bottom: 1px solid rgba(74,124,116,0.18); flex-wrap: wrap;
    i { margin-right: 4px; color: $gk-accent-lavender; }
  }

  .detail-content { font-size: 15px; line-height: 1.85; color: $gk-text-main; background: transparent;
    ::v-deep h1 { font-size: 1.6em; font-weight: 700; color: $gk-text-main; border-bottom: 2px solid rgba(74,124,116,0.4); padding-bottom: .3em; margin: 28px 0 16px; }
    ::v-deep h2 { font-size: 1.35em; font-weight: 700; color: $gk-text-main; border-left: 4px solid $gk-accent-blue; padding: 4px 0 4px 14px; margin: 28px 0 14px; }
    ::v-deep h3 { font-size: 1.15em; font-weight: 600; color: $gk-text-main; margin: 20px 0 10px; }
    ::v-deep p { margin: 0 0 14px; }
    ::v-deep ul, ::v-deep ol { padding-left: 20px; margin: 0 0 14px; li { margin-bottom: 6px; } }
    ::v-deep code { color: $gk-accent-coral; background: rgba(200,121,75,.12); padding: 2px 6px; border-radius: 4px; font-family: $blog-font-mono; }
    ::v-deep mark { color: $gk-text-main; background: rgba(74,124,116,0.28); padding: 2px 4px; border-radius: 3px; }
    ::v-deep pre { background: $gk-pre-bg; border-radius: 10px; padding: 20px 24px; margin: 0 0 14px; code { color: $gk-pre-text; background: none; } }
    ::v-deep blockquote { border-left: 4px solid $gk-accent-lavender; background: rgba(122,140,160,.10); color: $gk-text-soft; padding: 12px 20px; border-radius: 0 10px 10px 0; margin: 0 0 14px; }
    ::v-deep img { max-width: 100%; border-radius: 10px; box-shadow: 0 4px 16px rgba(60,80,72,0.2); }
    ::v-deep a { color: $gk-accent-blue; }
  }

  .detail-nav { flex-shrink: 0; display: flex; gap: 16px; padding: 18px 40px; border-top: 1px solid rgba(74,124,116,0.18); background: rgba(246,244,236,0.4); }
}

// ==================== 上一篇 / 下一篇 ====================
.nav-card {
  flex: 1; padding: 16px 20px; border-radius: 12px; background: $gk-accent-soft;
  cursor: pointer; transition: all 0.25s; border: 1px solid $gk-glass-border;
  &.nav-placeholder { cursor: default; text-align: center; color: rgba(107,120,114,0.5); font-size: 13px; background: rgba(246,244,236,0.4); }
  &.nav-prev { text-align: left; }
  &.nav-next { text-align: right; }
  &:not(.nav-placeholder):hover { background: rgba(74,124,116,0.22); border-color: $gk-accent-blue; transform: translateY(-2px); box-shadow: 0 4px 16px rgba(74,124,116,0.2); }
  .nav-label { display: block; font-size: 12px; color: $gk-accent-blue; margin-bottom: 6px; }
  .nav-title { display: block; font-size: 14px; font-weight: 600; color: $gk-text-main; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
}

// ==================== 右侧评论侧栏 ====================
.comment-aside {
  width: 230px; flex-shrink: 0; align-self: flex-start; height: 80%; overflow: hidden;
  &.is-latest .comment-card { background: $gk-sidebar-glass; }
}
.comment-card {
  height: 100%; display: flex; flex-direction: column;
  background: $gk-glass-bg; backdrop-filter: blur(18px); -webkit-backdrop-filter: blur(18px);
  border-radius: $blog-radius-lg; box-shadow: $gk-soft-shadow; border: 1px solid $gk-glass-border; padding: 20px;
  .comment-title {
    flex-shrink: 0; font-size: 16px; font-weight: 600; color: $gk-text-main; margin: 0 0 16px;
    display: flex; align-items: center; gap: 6px;
    i { color: $gk-accent-coral; font-size: 18px; }
  }
}

// 评论输入
.comment-form {
  flex-shrink: 0; margin-bottom: 20px; padding-bottom: 16px; border-bottom: 1px solid rgba(74,124,116,0.18);
  .comment-form-footer { display: flex; justify-content: flex-end; margin-top: 8px; }
}
.fk-input, .fk-textarea {
  width: 100%; font-family: inherit; font-size: 13px; color: $gk-text-main;
  background: rgba(255,255,255,0.5); border: 1px solid $gk-glass-border;
  border-radius: 6px; padding: 7px 10px; outline: none; box-sizing: border-box;
}
.fk-input { margin-bottom: 8px; height: 32px; }
.fk-textarea { resize: vertical; min-height: 64px; line-height: 1.5; }
.fk-input:focus, .fk-textarea:focus { border-color: $gk-accent-blue; }
.fk-btn {
  background: $gk-accent-blue; color: #fff; border: none;
  padding: 6px 16px; border-radius: 6px; font-size: 12px; font-weight: 600; cursor: pointer;
  &:hover { filter: brightness(1.05); }
}

.comment-list { flex: 1 1 auto; min-height: 0; display: flex; flex-direction: column; gap: 14px; overflow-y: auto; overflow-x: hidden; }

.comment-item {
  display: flex; gap: 10px;
  .comment-avatar { width: 32px; height: 32px; flex-shrink: 0; border-radius: 50%; background: $gk-accent-blue; color: #fff; font-weight: 600; font-size: 14px; display: flex; align-items: center; justify-content: center; }
  .comment-body { flex: 1; min-width: 0; }
  .comment-header { display: flex; align-items: center; gap: 10px; margin-bottom: 4px;
    .comment-nick { font-size: 13px; font-weight: 600; color: $gk-text-main; }
    .comment-time { font-size: 11px; color: $gk-text-soft; }
  }
  .comment-text { font-size: 13px; color: $gk-text-main; margin: 0; line-height: 1.6; word-break: break-word; }
  .comment-article { font-size: 12px; color: $gk-accent-blue; margin: 6px 0 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
    i { margin-right: 3px; }
  }
}
.comment-aside.is-latest .comment-item {
  cursor: pointer; padding: 6px 8px; margin: 0 -8px; border-radius: 8px; transition: background 0.2s;
  &:hover { background: $gk-accent-soft; }
}
.comment-empty { text-align: center; color: $gk-text-soft; font-size: 13px; padding: 20px 0; }

// ==================== 响应式：窄屏还原成普通滚动布局 ====================
@media (max-width: 900px) {
  .gongkao-page { height: auto; overflow: visible; padding-top: 64px; }
  .main-content-area {
    flex: none; overflow: visible; min-height: 0; padding: 0 16px 40px;
    .content-wrapper { height: auto; flex-direction: column; }
    .comment-aside { width: 100%; height: auto; overflow: visible; }
  }
  .comment-card { height: auto; }
  .comment-list { overflow: visible; }
  .content-area { height: auto; overflow: visible; }
}
@media (max-width: 768px) {
  .hero-section { padding: 16px 16px 16px; .hero-title { font-size: 28px; letter-spacing: 3px; } }
}
</style>
