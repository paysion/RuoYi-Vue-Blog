<template>
  <div class="cloud-smoke-article">
    <!-- ==================== 导航栏 ==================== -->
    <header class="navbar" :class="{ 'navbar-scrolled': isScrolled }">
      <div class="navbar-inner" @click="$router.push('/cloud-smoke')">
        <div class="nav-left">
          <span class="logo-icon">☁️</span>
          <span class="logo-text">云烟博客</span>
        </div>
      </div>
    </header>

    <!-- ==================== Hero 封面背景 ==================== -->
    <section class="hero-section" :style="{ backgroundImage: `url(${coverUrl})` }">
      <div class="hero-overlay"></div>
      <div class="hero-content">
        <h1 class="hero-title">{{ article.title || '文章标题' }}</h1>
        <div class="hero-meta">
          <span><i class="el-icon-view"></i> {{ article.viewCount || 0 }} 阅读</span>
          <span class="meta-sep">·</span>
          <span><i class="el-icon-date"></i> {{ formatDate(article.createTime) }}</span>
          <span class="meta-sep">·</span>
          <span><i class="el-icon-chat-dot-round"></i> {{ article.commentCount || 0 }} 评论</span>
        </div>
      </div>
    </section>

    <!-- 波浪分割线 -->
    <div class="wave-divider">
      <svg viewBox="0 0 1440 100" preserveAspectRatio="none">
        <path d="M0,40 C240,100 480,0 720,40 C960,80 1200,0 1440,40 L1440,100 L0,100 Z" fill="#F5F5F7" />
      </svg>
    </div>

    <!-- ==================== 主体内容区 ==================== -->
    <main class="main-content-area">
      <div class="content-wrapper">
        <!-- 左栏 -->
        <div class="left-column">
          <div class="breadcrumb">
            <span @click="$router.push('/cloud-smoke')">首页</span>
            <i class="el-icon-arrow-right"></i>
            <span>{{ article.categoryName || '文章' }}</span>
            <i class="el-icon-arrow-right"></i>
            <span class="current">正文</span>
          </div>

          <div class="article-body">
            <div v-if="article.content" class="content markdown-body" v-html="renderedContent"></div>
            <el-empty v-else description="暂无内容" />
          </div>

          <div v-if="article.categoryName" class="article-tags">
            <span class="tag">{{ article.categoryName }}</span>
          </div>
        </div>

        <!-- 右栏 -->
        <div class="right-column">
          <div class="profile-card">
            <div class="profile-decor"></div>
            <div class="profile-body">
              <el-avatar :size="72" :src="authorAvatar" class="profile-avatar">{{ authorInitial }}</el-avatar>
              <div class="profile-name">{{ article.authorName || '匿名用户' }}</div>
              <p class="profile-bio">文章作者</p>
              <div class="profile-stats">
                <div class="stat-item"><span class="stat-num">{{ article.viewCount || 0 }}</span><span class="stat-label">阅读</span></div>
                <div class="stat-item"><span class="stat-num">{{ article.likeCount || 0 }}</span><span class="stat-label">点赞</span></div>
                <div class="stat-item"><span class="stat-num">{{ article.commentCount || 0 }}</span><span class="stat-label">评论</span></div>
              </div>
            </div>
          </div>

          <div class="back-card" @click="$router.push('/cloud-smoke')">
            <i class="el-icon-arrow-left"></i> 返回首页
          </div>
        </div>
      </div>
    </main>

    <!-- 返回顶部 -->
    <transition name="fade">
      <div v-show="showBackTop" class="back-to-top" @click="scrollToTop"><i class="el-icon-caret-top"></i></div>
    </transition>
  </div>
</template>

<script>
import defaultArticleBg from '@/assets/images/default-article-bg.jpg'
import { getArticleDetail } from '../api/article'
import { marked } from 'marked'
import 'github-markdown-css/github-markdown.css'

export default {
  name: 'CloudSmokeArticle',
  data() {
    return {
      article: {},
      loading: true,
      isScrolled: false,
      showBackTop: false
    }
  },
  computed: {
    coverUrl() {
      return this.$route.query.cover || defaultArticleBg
    },
    renderedContent() {
      if (!this.article.content) return ''
      return marked(this.article.content)
    },
    authorAvatar() {
      if (!this.article.authorAvatar) return ''
      const baseUrl = process.env.VUE_APP_BASE_API || ''
      return this.article.authorAvatar.startsWith('http') ? this.article.authorAvatar : baseUrl + this.article.authorAvatar
    },
    authorInitial() {
      return (this.article.authorName || 'U').charAt(0).toUpperCase()
    }
  },
  mounted() {
    this.loadArticle()
    window.addEventListener('scroll', this.handleScroll)
  },
  beforeDestroy() {
    window.removeEventListener('scroll', this.handleScroll)
  },
  methods: {
    async loadArticle() {
      const id = this.$route.params.id
      if (!id) { this.$message.error('文章不存在'); this.$router.push('/cloud-smoke'); return }
      try {
        const res = await getArticleDetail(id)
        if (res.code === 0 || res.code === 200) {
          this.article = res.data || res
        } else {
          this.$message.error(res.msg || '加载失败')
          this.$router.push('/cloud-smoke')
        }
      } catch (e) {
        console.error('加载文章失败:', e)
        this.$message.error('加载文章失败')
      } finally {
        this.loading = false
      }
    },
    handleScroll() {
      this.isScrolled = window.scrollY > 60
      this.showBackTop = window.scrollY > 400
    },
    scrollToTop() {
      window.scrollTo({ top: 0, behavior: 'smooth' })
    },
    formatDate(time) {
      if (!time) return ''
      const d = new Date(time)
      return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
    }
  }
}
</script>

<style lang="scss" scoped>
$bg-light: #F5F5F7; $accent-blue: #3B82F6; $accent-orange: #FF6B4A;
$accent-purple: #8B5CF6; $accent-red: #E64545; $accent-green: #2FBF71;
$text-white: #FFFFFF; $text-gray: #9CA3AF; $radius: 14px;

.cloud-smoke-article { min-height: 100vh; background: $bg-light; font-family: 'Microsoft YaHei','PingFang SC',sans-serif; }

.navbar { position: fixed; top: 0; left: 0; right: 0; z-index: 1000; height: 64px; background: rgba(20,25,35,0.75); backdrop-filter: blur(16px); -webkit-backdrop-filter: blur(16px); border-bottom: 1px solid rgba(255,255,255,0.08); transition: all 0.3s;
  &.navbar-scrolled { background: rgba(20,25,35,0.95); box-shadow: 0 2px 20px rgba(0,0,0,0.3); }
  .navbar-inner { max-width: 1200px; margin: 0 auto; height: 100%; display: flex; align-items: center; padding: 0 24px; cursor: pointer; }
  .nav-left { display: flex; align-items: center; gap: 8px; .logo-icon { font-size: 24px; } .logo-text { font-size: 20px; font-weight: 700; color: $text-white; font-family: 'STKaiti','KaiTi',serif; letter-spacing: 2px; } }
}

.hero-section { position: relative; width: 100%; height: 420px; display: flex; align-items: center; justify-content: center; overflow: hidden; background-size: cover; background-position: center;
  .hero-overlay { position: absolute; inset: 0; background: linear-gradient(to bottom,rgba(0,0,0,0.4) 0%,rgba(0,0,0,0.2) 35%,rgba(0,0,0,0.55) 100%); z-index: 1; }
  .hero-content { position: relative; z-index: 2; text-align: center; padding: 0 24px; }
  .hero-title { font-size: 36px; font-weight: 800; color: $text-white; margin: 0 0 16px; letter-spacing: 4px; text-shadow: 0 4px 24px rgba(0,0,0,0.5); }
  .hero-meta { display: flex; align-items: center; justify-content: center; gap: 8px; font-size: 14px; color: rgba(255,255,255,0.85); i { margin-right: 4px; color: $accent-orange; } .meta-sep { margin: 0 6px; color: rgba(255,255,255,0.4); } }
}

.wave-divider { width: 100%; height: 50px; margin-top: -1px; position: relative; z-index: 3; svg { width: 100%; height: 100%; } }

.main-content-area { background: $bg-light; padding: 0 24px 60px;
  .content-wrapper { max-width: 1200px; margin: 0 auto; display: flex; gap: 24px; padding-top: 20px; }
  .left-column { flex: 1; min-width: 0; }
  .right-column { width: 300px; flex-shrink: 0; display: flex; flex-direction: column; gap: 20px; }
}

.breadcrumb { display: flex; align-items: center; gap: 8px; font-size: 13px; color: $text-gray; margin-bottom: 20px; span { cursor: pointer; &:hover { color: $accent-blue; } } i { font-size: 11px; } .current { color: #333; cursor: default; } }

.article-body { margin-bottom: 24px; background: #fff; border-radius: $radius; box-shadow: 0 2px 16px rgba(0,0,0,0.06); overflow: hidden;
  &::before { content: ''; display: block; height: 3px; background: linear-gradient(90deg,$accent-orange 0%,$accent-blue 35%,$accent-purple 65%,$accent-green 100%); }
  .content { padding: 36px 40px; }
}

// ===== 品牌色覆盖 github-markdown-css =====
::v-deep .markdown-body {
  font-size: 15px; line-height: 1.85; color: #374151;
  a { color: $accent-blue; &:hover { color: #2563EB; } }
  h1 { font-size: 1.7em; font-weight: 700; color: #111827; border-bottom: 2px solid #e5e7eb; padding-bottom: .3em; }
  h2 { font-size: 1.35em; font-weight: 700; color: #111827; border-left: 4px solid $accent-blue; padding: 4px 0 4px 14px; border-bottom: none; }
  h3 { font-size: 1.15em; font-weight: 600; color: #1f2937; }
  h4, h5, h6 { font-weight: 600; color: #374151; }
  code { color: #e8590c; background-color: rgba(232,89,12,.08); font-family: 'JetBrains Mono','Fira Code','Consolas',monospace; }
  pre { background: #1a1a2e; border-radius: 8px; padding: 20px 24px;
    code { color: #e5e7eb; background: none; font-size: 13px; line-height: 1.65; }
  }
  blockquote { border-left: 4px solid $accent-purple; background: rgba($accent-purple,.04); color: #6b7280; padding: 12px 20px; border-radius: 0 6px 6px 0; }
  table { border-radius: 8px; overflow: hidden; }
  th { background: #f8fafc; font-weight: 600; color: #374151; }
  tr:nth-child(even) { background: #f9fafb; }
  li > strong { color: inherit; }
  img { border-radius: 10px; box-shadow: 0 2px 12px rgba(0,0,0,.08); }
  hr { height: 2px; background: linear-gradient(90deg,transparent,#e5e7eb 20%,#e5e7eb 80%,transparent); border: none; }
}

.article-tags { margin-bottom: 20px; display: flex; .tag { display: inline-block; background: linear-gradient(135deg,$accent-purple,$accent-blue); color: #fff; padding: 4px 14px; border-radius: 20px; font-size: 13px; } }

.profile-card { border-radius: $radius; overflow: hidden; background: #fff; box-shadow: 0 2px 12px rgba(0,0,0,0.06);
  .profile-decor { height: 64px; background: radial-gradient(circle at 20% 50%,$accent-orange 6px,transparent 6px), radial-gradient(circle at 40% 30%,$accent-blue 8px,transparent 8px), radial-gradient(circle at 55% 70%,$accent-green 5px,transparent 5px), radial-gradient(circle at 70% 25%,$accent-purple 7px,transparent 7px), radial-gradient(circle at 85% 55%,$accent-red 5px,transparent 5px), linear-gradient(135deg,#1a1a2e 0%,#16213e 50%,#0f3460 100%); }
  .profile-body { padding: 0 20px 20px; text-align: center; margin-top: -36px; position: relative;
    .profile-avatar { border: 3px solid #fff; box-shadow: 0 4px 12px rgba(0,0,0,0.1); }
    .profile-name { margin-top: 10px; font-size: 16px; font-weight: 700; color: #1a1a1a; }
    .profile-bio { margin: 6px 0 14px; font-size: 12px; color: #8c8c8c; }
    .profile-stats { display: flex; justify-content: center; gap: 28px; padding-top: 12px; border-top: 1px solid #f0f0f0;
      .stat-item { text-align: center; .stat-num { display: block; font-size: 20px; font-weight: 700; color: #1a1a1a; } .stat-label { font-size: 11px; color: $text-gray; } }
    }
  }
}

.back-card { border-radius: $radius; background: #fff; padding: 18px; text-align: center; font-size: 14px; color: $accent-blue; cursor: pointer; box-shadow: 0 2px 12px rgba(0,0,0,0.06); transition: all 0.2s; &:hover { background: $accent-blue; color: #fff; } i { margin-right: 6px; } }

.back-to-top { position: fixed; bottom: 40px; right: 40px; width: 44px; height: 44px; border-radius: 50%; background: rgba($accent-blue,0.85); color: #fff; display: flex; align-items: center; justify-content: center; font-size: 22px; cursor: pointer; z-index: 500; box-shadow: 0 4px 14px rgba($accent-blue,0.35); transition: all 0.3s; &:hover { background: $accent-blue; transform: translateY(-2px); } }
.fade-enter-active,.fade-leave-active { transition: opacity 0.3s; } .fade-enter,.fade-leave-to { opacity: 0; }

@media (max-width: 768px) {
  .hero-section { height: 320px; .hero-title { font-size: 26px; } .hero-meta { font-size: 12px; gap: 4px; } }
  .main-content-area { padding: 0 12px 40px; .content-wrapper { flex-direction: column; .right-column { width: 100%; } } }
  .article-body .content { padding: 24px 18px; }
  .back-to-top { bottom: 20px; right: 16px; width: 38px; height: 38px; font-size: 18px; }
}
</style>
