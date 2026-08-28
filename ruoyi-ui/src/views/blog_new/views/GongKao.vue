<template>
  <div class="gongkao-page" :style="{ backgroundImage: `url(${heroBg})` }">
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

        <div class="content-area">
          <!-- 文章列表 -->
          <div v-if="!selectedArticle">
            <!-- 模块标题 -->
            <div v-if="currentModule" class="module-header">
              <h2 class="module-title">{{ currentModule.name }}</h2>
              <p class="module-desc">{{ currentModule.description }}</p>
            </div>

            <!-- 文章列表（紧凑文字列表） -->
            <div v-loading="articleLoading" class="article-list">
              <article-list-item
                v-for="article in articleList"
                :key="article.id"
                :article="article"
                @select="goArticle"
              />
              <el-empty v-if="!articleLoading && articleList.length === 0" description="暂无文章" />
            </div>

            <!-- 分页 -->
            <div v-if="articleTotal > queryParams.pageSize" class="article-pager">
              <el-pagination
                background
                layout="prev, pager, next"
                :total="articleTotal"
                :page-size="queryParams.pageSize"
                :current-page.sync="queryParams.pageNum"
                @current-change="getArticleList"
              />
            </div>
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

        <!-- 右侧评论侧栏：列表视图展示本模块最新评论；详情视图展示当前文章评论 + 输入框 -->
        <aside class="comment-aside" :class="{ 'is-latest': !selectedArticle }">
          <!-- 列表视图：本模块最新评论 -->
          <div v-if="!selectedArticle" class="comment-card">
            <h3 class="comment-title"><i class="el-icon-chat-dot-round"></i> 最新评论</h3>
            <div class="comment-list">
              <div v-for="c in latestComments" :key="c.id" class="comment-item" @click="goArticleById(c.articleId)">
                <el-avatar :size="32" :src="c.userAvatar" class="comment-avatar">{{ (c.userName || 'U').charAt(0) }}</el-avatar>
                <div class="comment-body">
                  <div class="comment-header">
                    <span class="comment-nick">{{ c.userName || '匿名用户' }}</span>
                    <span class="comment-time">{{ formatTime(c.createTime) }}</span>
                  </div>
                  <p class="comment-text">{{ c.content }}</p>
                  <p class="comment-article" v-if="c.articleTitle"><i class="el-icon-document"></i> {{ c.articleTitle }}</p>
                </div>
              </div>
              <div v-if="latestComments.length === 0" class="comment-empty">暂无评论，来抢沙发吧</div>
            </div>
          </div>

          <!-- 详情视图：当前文章评论 -->
          <div v-else class="comment-card">
            <h3 class="comment-title"><i class="el-icon-chat-dot-round"></i> 评论 ({{ commentTotal }})</h3>

            <!-- 评论输入 -->
            <div class="comment-form">
              <el-input v-model="commentForm.userName" size="small" placeholder="昵称" style="margin-bottom: 8px" />
              <el-input v-model="commentForm.content" type="textarea" :rows="3" size="small" placeholder="说点什么吧..." />
              <div class="comment-form-footer">
                <el-button type="primary" size="mini" @click="submitComment" :loading="commentSubmitting">发表</el-button>
              </div>
            </div>

            <!-- 评论列表 -->
            <div class="comment-list">
              <div v-for="c in comments" :key="c.id" class="comment-item">
                <el-avatar :size="32" :src="c.userAvatar" class="comment-avatar">{{ (c.userName || 'U').charAt(0) }}</el-avatar>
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
import heroBg from '../img/article_bg.jpg'
import defaultCover from '@/assets/images/default-list-bg.jpg'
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
      window.scrollTo({ top: 0, behavior: 'smooth' })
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
      // scrollTo顶部，避免文章详情内容过长时用户需要手动滚动
      window.scrollTo({ top: 0, behavior: 'smooth' })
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
// 三栏统一的毛玻璃层：透明度与模糊度一致，避免两侧栏与主区色系割裂
$glass-bg: rgba(255,253,250,0.62);
$glass-border: rgba(255,255,255,0.6);
$soft-shadow: 0 8px 32px rgba(200,182,168,0.18);
$radius: 16px;
// 统一的 hover/选中淡色（共用 CSS 变量，便于子组件穿透）
$accent-soft: rgba(168,200,232,0.12);
// 侧栏专用：更透的 pastel 渐变，色调对齐页面 ::before 遮罩（peach→blue→pink），让侧栏与总体背景融合而非浮在上面
$sidebar-glass-bg: linear-gradient(135deg, rgba(255,246,238,0.28) 0%, rgba(200,216,232,0.26) 50%, rgba(245,197,200,0.22) 100%);

// ==================== 共享毛玻璃面板（三栏统一引用） ====================
.glass-panel {
  background: $glass-bg;
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-radius: $radius;
  box-shadow: $soft-shadow;
  border: 1px solid $glass-border;
}

// ==================== 页面根容器 ====================
.gongkao-page { font-family: 'Microsoft YaHei','PingFang SC',sans-serif; min-height: 100vh; background-size: cover; background-position: center; background-attachment: fixed; position: relative;
  // fixed 伪元素：三色 pastel 渐变遮罩，叠在背景图上统一色调，不压暗
  &::before { content: ''; position: fixed; inset: 0; background: linear-gradient(135deg, rgba(255,246,238,0.25) 0%, rgba(200,216,232,0.2) 50%, rgba(245,197,200,0.18) 100%); z-index: 0; }
}

// ==================== Hero 标题区 ====================
.hero-section { position: relative; z-index: 1; padding: 90px 24px 36px; max-width: 1360px; margin: 0 auto;
  .hero-content { text-align: center; }
  // 多层文字阴影：深色打底保证对比度 + 暖色晕染保持风格
  .hero-title { font-size: 40px; font-weight: 700; color: $text-white; margin: 0 0 10px; letter-spacing: 6px; font-family: 'STKaiti','KaiTi',serif; text-shadow: 0 2px 8px rgba(60,50,60,0.6), 0 4px 24px rgba(200,182,168,0.5); }
  .hero-subtitle { font-size: 15px; color: $text-white; letter-spacing: 3px; font-family: 'STKaiti','KaiTi',serif; margin: 0; text-shadow: 0 1px 6px rgba(60,50,60,0.55), 0 2px 12px rgba(200,182,168,0.4); }
}

// ==================== 主体布局 ====================
.main-content-area { position: relative; z-index: 1; padding: 0 24px 60px; min-height: 60vh;
  .content-wrapper { max-width: 1550px; margin: 0 auto; display: flex; gap: 24px; }
}

// ==================== 侧边栏（::v-deep 穿透到子组件 CategorySidebar） ====================
// sticky + align-self 提到外层，与右侧 .comment-aside 机制一致：
// 外层既负责 sticky 固定，又通过 align-self: flex-start 不被 flex 拉伸，避免下方留白
::v-deep .category-sidebar {
  width: 240px; flex-shrink: 0; align-self: flex-start; position: sticky; top: 84px;
  // @extend 无法穿透 ::v-deep 边界，这里显式声明毛玻璃；用 $sidebar-glass-bg 与页面 pastel 背景融合
  .sidebar-inner { overflow: hidden; background: $sidebar-glass-bg; backdrop-filter: blur(20px); -webkit-backdrop-filter: blur(20px); border-radius: $radius; box-shadow: $soft-shadow; border: 1px solid $glass-border; }
  .sidebar-title { padding: 16px 18px; font-size: 14px; font-weight: 600; color: $text-main; border-bottom: 1px solid rgba(200,182,168,0.18); display: flex; align-items: center; gap: 8px;
    i { color: $accent-blue; font-size: 16px; }
  }
}

::v-deep .module-nav { list-style: none; padding: 8px; margin: 0; }
::v-deep .module-item { display: flex; align-items: center; gap: 12px; padding: 12px 14px; border-radius: 10px; cursor: pointer; transition: background 0.25s ease; margin-bottom: 2px;
  // hover 与主区列表项保持同色系（accent-blue 淡色），不再用纯白
  &:hover { background: $accent-soft; }
  // 选中态：婴儿蓝→淡粉的斜向渐变，收敛在选项内部（不外溢到侧栏背景）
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

// 模块标题卡片（复用毛玻璃面板）
.module-header { @extend .glass-panel; padding: 24px 28px; margin-bottom: 20px;
  .module-title { font-size: 22px; font-weight: 700; color: $text-main; margin: 0 0 8px; letter-spacing: 1px; }
  .module-desc { font-size: 14px; color: $text-soft; margin: 0; line-height: 1.7; }
}

// ==================== 紧凑文字列表 ====================
// 不再使用大块毛玻璃容器，列表项透明 + 下分隔线，整体更轻
.article-list { border-radius: $radius; overflow: hidden; }

// ==================== 分页 ====================
.article-pager { display: flex; justify-content: center; margin-top: 28px; }

// ==================== 文章详情 ====================
.article-detail { @extend .glass-panel; padding: 32px 40px;

  .detail-back { display: inline-flex; align-items: center; gap: 4px; color: $accent-blue; font-size: 13px; cursor: pointer; margin-bottom: 20px; padding: 6px 14px; border-radius: 12px; transition: background 0.2s; background: $accent-soft;
    &:hover { background: rgba(168,200,232,0.24); }
  }

  .detail-title { font-size: 26px; font-weight: 700; color: $text-main; margin: 0 0 16px; line-height: 1.4; letter-spacing: 1px; }

  .detail-meta { display: flex; align-items: center; gap: 20px; font-size: 13px; color: $text-soft; padding-bottom: 20px; margin-bottom: 24px; border-bottom: 1px solid rgba(200,182,168,0.2);
    i { margin-right: 4px; color: $accent-lavender; }
  }

  // Markdown 渲染内容样式（::v-deep 穿透 v-html）
  // github-markdown-css 默认给 .markdown-body 设了白底，会和外层毛玻璃 padding 形成割裂的"A4 纸裁切"感，这里覆盖为透明
  .detail-content { font-size: 15px; line-height: 1.85; color: $text-main; background: transparent;
    ::v-deep h1 { font-size: 1.6em; font-weight: 700; color: $text-main; border-bottom: 2px solid rgba(168,200,232,0.4); padding-bottom: .3em; margin: 28px 0 16px; }
    ::v-deep h2 { font-size: 1.35em; font-weight: 700; color: $text-main; border-left: 4px solid $accent-blue; padding: 4px 0 4px 14px; margin: 28px 0 14px; }
    ::v-deep h3 { font-size: 1.15em; font-weight: 600; color: $text-main; margin: 20px 0 10px; }
    ::v-deep p { margin: 0 0 14px; }
    ::v-deep ul, ::v-deep ol { padding-left: 20px; margin: 0 0 14px; li { margin-bottom: 6px; } }
    ::v-deep code { color: $accent-coral; background: rgba(240,168,160,.12); padding: 2px 6px; border-radius: 4px; font-family: 'JetBrains Mono','Consolas',monospace; }
    ::v-deep mark { color: $text-main; background: rgba(168,200,232,0.3); padding: 2px 4px; border-radius: 3px; }
    // 代码块用暖灰紫底，不用纯黑（水彩风避免硬对比）
    ::v-deep pre { background: rgba(91,80,91,0.85); border-radius: 10px; padding: 20px 24px; code { color: #FFF6EE; background: none; } }
    ::v-deep blockquote { border-left: 4px solid $accent-lavender; background: rgba(200,182,232,.08); color: $text-soft; padding: 12px 20px; border-radius: 0 10px 10px 0; margin: 0 0 14px; }
    ::v-deep img { max-width: 100%; border-radius: 10px; box-shadow: 0 4px 16px rgba(200,182,168,0.2); }
    ::v-deep a { color: $accent-blue; }
  }
}

// ==================== 上一篇 / 下一篇 ====================
.detail-nav { display: flex; gap: 16px; margin-top: 32px; padding-top: 24px; border-top: 1px solid rgba(200,182,168,0.2); }

// ==================== 评论侧栏 ====================
// 与左侧 category-sidebar 同宽（240px），保持三栏视觉对称
// align-self: flex-start 避免 flex 拉伸使 aside 撑到与中间内容区等高，导致卡片下方留大量空白
.comment-aside { width: 240px; flex-shrink: 0; align-self: flex-start; position: sticky; top: 84px; }
.comment-card { @extend .glass-panel; padding: 20px; max-height: calc(100vh - 120px); overflow-y: auto; background: $sidebar-glass-bg;
  .comment-title { font-size: 16px; font-weight: 600; color: $text-main; margin: 0 0 16px; display: flex; align-items: center; gap: 6px;
    i { color: $accent-coral; font-size: 18px; }
  }
}

.comment-form { margin-bottom: 20px; padding-bottom: 16px; border-bottom: 1px solid rgba(200,182,168,0.18);
  .comment-form-footer { display: flex; justify-content: flex-end; margin-top: 8px; }
}

.comment-list { display: flex; flex-direction: column; gap: 14px; }
.comment-item { display: flex; gap: 10px;
  // 头像渐变收敛为单色婴儿蓝，避免与主区色系冲突
  .comment-avatar { flex-shrink: 0; background: $accent-blue; color: #fff; font-weight: 600; }
  .comment-body { flex: 1; min-width: 0; }
  .comment-header { display: flex; align-items: center; gap: 10px; margin-bottom: 4px;
    .comment-nick { font-size: 13px; font-weight: 600; color: $text-main; }
    .comment-time { font-size: 11px; color: $text-soft; }
  }
  .comment-text { font-size: 13px; color: $text-main; margin: 0; line-height: 1.6; word-break: break-word; }
  // 列表视图右侧评论卡片中的评论项可点击跳转到对应文章
  .comment-article { font-size: 12px; color: $accent-blue; margin: 6px 0 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
    i { margin-right: 3px; }
  }
}
// 列表视图中的评论卡片：评论项可点击，hover 与主区列表同色系
.comment-aside.is-latest .comment-item { cursor: pointer; padding: 6px 8px; margin: 0 -8px; border-radius: 8px; transition: background 0.2s;
  &:hover { background: $accent-soft; }
}
.comment-empty { text-align: center; color: $text-soft; font-size: 13px; padding: 20px 0; }

.nav-card { flex: 1; padding: 16px 20px; border-radius: 12px; background: $accent-soft; cursor: pointer; transition: all 0.25s; border: 1px solid $glass-border;
  &.nav-placeholder { cursor: default; text-align: center; color: rgba(155,143,160,0.5); font-size: 13px; background: rgba(255,255,255,0.25); }
  &.nav-prev { text-align: left; }
  &.nav-next { text-align: right; }
  &:not(.nav-placeholder):hover { background: rgba(168,200,232,0.25); border-color: $accent-blue; transform: translateY(-2px); box-shadow: 0 4px 16px rgba(168,200,232,0.2); }
  .nav-label { display: block; font-size: 12px; color: $accent-blue; margin-bottom: 6px; }
  .nav-title { display: block; font-size: 14px; font-weight: 600; color: $text-main; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
}

// ==================== 响应式 ====================
@media (max-width: 1100px) {
  // 中等屏：两侧栏同步收窄，保持对称
  ::v-deep .category-sidebar,
  .comment-aside { width: 220px; }
}
@media (max-width: 900px) {
  // 窄屏：三栏堆叠为单列
  .main-content-area { padding: 0 16px 40px;
    .content-wrapper { flex-direction: column; }
    ::v-deep .category-sidebar { width: 100%; }
    .comment-aside { width: 100%; position: static; }
  }
}
@media (max-width: 768px) {
  .hero-section { padding: 60px 16px 24px; .hero-title { font-size: 30px; letter-spacing: 3px; } }
}
</style>
