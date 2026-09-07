<template>
  <div class="cloud-smoke-home">
    <!-- ==================== Hero 轮播背景 ==================== -->
    <section class="hero-section">
      <div class="hero-bg-track" :style="{ transform: `translateX(-${carouselIndex * 100}%)` }">
        <div v-for="(slide, i) in carouselSlides" :key="i" class="hero-bg-slide" :style="{ backgroundImage: `url(${slide.bg})` }">
          <div class="slide-info">
            <span class="slide-category">{{ slide.category }}</span>
            <h2 class="slide-title">{{ slide.title }}</h2>
            <div class="slide-meta">
              <span><i class="el-icon-view"></i> {{ slide.views }}</span>
              <span><i class="el-icon-chat-dot-round"></i> {{ slide.comments }}</span>
              <span><i class="el-icon-date"></i> {{ slide.date }}</span>
            </div>
          </div>
        </div>
      </div>
      <div class="hero-overlay"></div>
      <div class="hero-content">
        <h1 class="hero-title">云烟博客</h1>
        <div class="hero-subtitle">
          <span class="typing-text">{{ typedText }}</span>
          <span class="typing-cursor" :class="{ blink: isTypingDone }">|</span>
        </div>
      </div>
      <div class="scroll-hint" @click="scrollToContent">
        <span class="scroll-text">往下看</span><i class="el-icon-arrow-down scroll-arrow"></i>
      </div>
      <button class="carousel-arrow carousel-prev" @click="prevSlide">&#8249;</button>
      <button class="carousel-arrow carousel-next" @click="nextSlide">&#8250;</button>
      <div class="carousel-dots">
        <span v-for="(_, i) in carouselSlides" :key="i" class="dot" :class="{ active: carouselIndex === i }" @click="carouselIndex = i"></span>
      </div>
    </section>

    <!-- 波浪 -->
    <div class="wave-divider">
      <svg viewBox="0 0 1440 100" preserveAspectRatio="none">
        <path d="M0,40 C240,100 480,0 720,40 C960,80 1200,0 1440,40 L1440,100 L0,100 Z" fill="#F5F5F7" />
      </svg>
    </div>

    <!-- 主体 -->
    <main class="main-content-area">
      <div class="content-wrapper">
        <div class="left-column">
          <div class="article-list">
            <div v-for="(article, idx) in articleList"
                 :key="article.id"
                 class="article-card"
                 :class="{ 'article-reverse': idx % 2 === 1 }"
                 @click="goArticle(article)">
              <div class="article-cover" :style="{ backgroundImage: `url(${article.cover || defaultCover})` }">
                <div class="cover-overlay"><span class="cover-read">READ MORE</span></div>
              </div>
              <div class="article-info">
                <div class="article-meta-top">
                  <span class="meta-date"><i class="el-icon-date"></i> {{ formatDate(article.createTime) }}</span>
                  <span class="meta-views"><i class="el-icon-view"></i> {{ article.viewCount || 0 }}</span>
                  <span class="meta-category"><i class="el-icon-collection-tag"></i> {{ article.categoryName || '未分类' }}</span>
                </div>
                <h3 class="article-title">{{ article.title }}</h3>
                <p class="article-summary">{{ article.summary || '暂无摘要' }}</p>
                <div class="article-footer"><span class="read-link">阅读全文 <i class="el-icon-arrow-right"></i></span></div>
              </div>
            </div>
            <el-empty v-if="!loading && articleList.length === 0" description="暂无文章" />
            <div class="pagination-wrap" v-if="total > 0">
              <el-pagination
                background
                @size-change="handleSizeChange"
                @current-change="handleCurrentChange"
                :current-page="queryParams.pageNum"
                :page-size="queryParams.pageSize"
                :page-sizes="[5, 10, 20]"
                layout="total, prev, pager, next, jumper"
                :total="total">
              </el-pagination>
            </div>
          </div>
        </div>
        <!--主页右侧用户卡片-->
        <div class="right-column">
          <div class="profile-card">
            <div class="profile-decor"></div>
            <div class="profile-body">
              <el-avatar :size="72" :src="userAvatar" class="profile-avatar" @click="goProfile" title="进入个人中心">{{ userInitial }}</el-avatar>
              <div class="profile-name">{{ userName }}</div>
              <p class="profile-bio">{{ userBio }}</p>
              <div class="profile-stats">
                <div class="stat-item"><span class="stat-num">{{ stats.articles }}</span><span class="stat-label">文章</span></div>
                <div class="stat-item"><span class="stat-num">{{ stats.comments }}</span><span class="stat-label">评论</span></div>
                <div class="stat-item"><span class="stat-num">{{ stats.tags }}</span><span class="stat-label">标签</span></div>
              </div>
            </div>
          </div>
          <div class="comments-card">
            <h3 class="card-title"><i class="el-icon-chat-dot-round"></i> 最新回复</h3>
            <div class="comment-list">
              <div v-for="comment in latestComments" :key="comment.id" class="comment-item">
                <el-avatar :size="32" :src="comment.avatar" class="comment-avatar">{{ comment.name.charAt(0) }}</el-avatar>
                <div class="comment-content">
                  <div class="comment-header">
                    <span class="comment-name">{{ comment.name }}</span><span class="comment-date">{{ comment.date }}</span>
                  </div>
                  <p class="comment-text">{{ comment.content }}</p>
                </div>
              </div>
              <div v-if="latestComments.length === 0" class="no-comments">暂无评论</div>
            </div>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>

<script>
import { listArticle, getStatistics, getUserProfile } from '@/views/blog/api/article'
import bg1 from '@/assets/images/bg-1.png'
import bg2 from '@/assets/images/bg-2.png'
import bg3 from '@/assets/images/bg-3.png'
import defaultCover from '@/assets/images/default-list-bg.jpg'

export default {
  name: 'CloudSmokeHome',
  data() {
    return {
      fullText: '实迷途其未远　觉今是而昨非', typedText: '', typingIndex: 0, isTypingDone: false,
      carouselIndex: 0, carouselTimer: null,
      carouselSlides: [
        { bg: bg1, title: '云烟个人简介', category: '个人', views: 1280, date: '2024-12-01', comments: 36 },
        { bg: bg2, title: '技术分享专栏', category: '技术', views: 2560, date: '2024-11-15', comments: 52 },
        { bg: bg3, title: '生活随笔记录', category: '生活', views: 980, date: '2024-10-20', comments: 18 }
      ],
      articleList: [], loading: false,
      total: 0,
      queryParams: { pageNum: 1, pageSize: 5 },
      // 数据统计，文章数量，标签数量，评论数量
      stats: {
        articles: 0,
        comments: 0,
        tags: 0 },
      // 最新评论
      latestComments: [],
      defaultCover,
      // 资料卡：已登录时由个人主页接口填充真实信息，否则回退 store / 默认文案
      userAvatarUrl: '',
      userNameText: '',
      userBioText: '云烟博客一直在努力'
    }
  },
  computed: {
    userAvatar() {
      const baseUrl = process.env.VUE_APP_BASE_API || ''
      const avatar = this.userAvatarUrl || this.$store.state.user.avatar
      if (!avatar) return ''
      return avatar.startsWith('http') ? avatar : baseUrl + avatar
    },
    userName() {
      return this.userNameText || this.$store.state.user.nickName || this.$store.state.user.name || '用户'
    },
    userInitial() { return this.userName.charAt(0).toUpperCase() },
    userBio() { return this.userBioText }
  },
  /** 实例创建后即拉取文章列表与统计数据（无需依赖 DOM） */
  created() {
    this.getArticleList()
    this.getStatisticsData()
    // 已登录时才拉取个人资料简介，避免未登录触发 401 弹窗
    if (this.$store.state.user.token) this.loadProfileBio()
  },
  /** 挂载后启动需要 DOM 的打字机与轮播效果 */
  mounted() {
    this.startTyping()
    this.startCarousel()
  },
  beforeDestroy() {
    clearInterval(this.carouselTimer); clearInterval(this.typingTimer)
  },
  methods: {
    /** 打字机效果：逐字展示 fullText，完成后停止并点亮光标 */
    startTyping() {
      if (this.typingIndex >= this.fullText.length) { this.isTypingDone = true; return }
      this.typedText += this.fullText.charAt(this.typingIndex); this.typingIndex++
      setTimeout(() => this.startTyping(), 120)
    },
    /** 启动轮播定时器，每 4 秒切换一张 */
    startCarousel() { this.carouselTimer = setInterval(() => this.nextSlide(), 4000) },
    /** 上一张：循环到末尾并重置定时器 */
    prevSlide() { this.carouselIndex = this.carouselIndex === 0 ? this.carouselSlides.length - 1 : this.carouselIndex - 1; this.resetCarouselTimer() },
    /** 下一张：循环到首张并重置定时器 */
    nextSlide() { this.carouselIndex = (this.carouselIndex + 1) % this.carouselSlides.length; this.resetCarouselTimer() },
    /** 重置轮播定时器，避免手动切换后立即跳转 */
    resetCarouselTimer() { clearInterval(this.carouselTimer); this.startCarousel() },
    /**
     * 拉取文章列表（分页）
     */
    async getArticleList() {
      this.loading = true
      try {
        const res = await listArticle({ pageNum: this.queryParams.pageNum, pageSize: this.queryParams.pageSize })
        if (res.code === 0 || res.code === 200) {
          this.articleList = res.rows || res.data || []
          this.total = res.total || 0
        }
      } catch (error) {
        console.error('加载文章列表失败:', error)
      } finally {
        this.loading = false
      }
    },
    /**
     * 拉取统计数据并按后台 ArticleStatisticsDTO 字段映射
     * DTO 字段：articleCount / viewCount / likeCount / draftCount / tagCount / commentCount
     * 个人资料卡片展示 文章 / 评论 / 标签 三项，分别取 articleCount / commentCount / tagCount
     * 未登录（接口 401）时静默失败，统计保持为 0
     */
    async getStatisticsData() {
      try {
        const res = await getStatistics()
        if (res.code === 0 || res.code === 200) {
          const data = res.data || res
          this.stats = {
            articles: data.articleCount ?? 0,
            comments: data.commentCount ?? 0,
            tags: data.tagCount ?? 0
          }
        }
      } catch (error) {
        // 未登录或接口异常，统计保持默认 0
        console.error('加载统计数据失败:', error)
      }
    },
    /**
     * 拉取个人主页聚合数据，填充资料卡的名字/头像/简介（自洽，不依赖 GetInfo）
     * 仅在已登录时调用；接口异常时静默回退 store / 默认文案
     */
    async loadProfileBio() {
      try {
        const res = await getUserProfile()
        if (res.code === 0 || res.code === 200) {
          const data = res.data || res
          const user = data.user || {}
          this.userBioText = user.remark || this.userBioText
          this.userNameText = user.nickName || this.userNameText
          if (user.avatar) this.userAvatarUrl = user.avatar
        }
      } catch (error) {
        console.error('加载个人简介失败:', error)
      }
    },
    /** 进入个人主页（未登录则引导登录） */
    goProfile() {
      if (this.$store.state.user.token) {
        this.$router.push('/cloud-smoke/profile')
      } else {
        this.$router.push('/login?redirect=' + encodeURIComponent('/cloud-smoke/profile'))
      }
    },
    /** 平滑滚动到主体内容区 */
    scrollToContent() { const el = this.$el.querySelector('.main-content-area'); if (el) el.scrollIntoView({ behavior: 'smooth' }) },
    /** 切换每页条数：重置到第一页并重新拉取列表 */
    handleSizeChange(size) {
      this.queryParams.pageSize = size
      this.queryParams.pageNum = 1
      this.getArticleList()
    },
    /** 切换页码：重新拉取列表并滚动到主体区 */
    handleCurrentChange(page) {
      this.queryParams.pageNum = page
      this.getArticleList()
      this.$nextTick(() => {
        const el = this.$el.querySelector('.main-content-area')
        if (el) el.scrollIntoView({ behavior: 'smooth' })
      })
    },
    /** 跳转到文章详情页 */
    goArticle(article) {
      this.$router.push({ name: 'CloudSmokeArticle', params: { id: article.id }, query: { cover: article.cover || '' } })
    },
    /** 格式化时间为 YYYY-MM-DD */
    formatDate(time) {
      if (!time) return ''
      const d = new Date(time)
      return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
    }
  }
}
</script>

<style lang="scss" scoped>
$bg-light: #F5F5F7; $card-dark: #1A2A3A; $accent-red: #E64545; $accent-orange: #FF6B4A;
$accent-green: #2FBF71; $accent-purple: #8B5CF6; $accent-blue: #3B82F6;
$text-white: #FFFFFF; $text-gray: #9CA3AF; $radius: 14px;

.cloud-smoke-home { font-family: 'Microsoft YaHei','PingFang SC',sans-serif; }

.hero-section { position: relative; width: 100%; height: 500px; display: flex; align-items: center; justify-content: center; overflow: hidden;
  .hero-bg-track { position: absolute; inset: 0; display: flex; transition: transform 0.7s cubic-bezier(0.4,0,0.2,1); }
  .hero-bg-slide { min-width: 100%; height: 100%; background-size: cover; background-position: center; position: relative; }
  .slide-info { position: absolute; bottom: 70px; left: 48px; z-index: 4; color: $text-white;
    .slide-category { display: inline-block; background: rgba($accent-purple,0.6); backdrop-filter: blur(4px); padding: 3px 14px; border-radius: 20px; font-size: 12px; margin-bottom: 8px; }
    .slide-title { font-size: 26px; font-weight: 700; margin: 6px 0 10px; text-shadow: 0 2px 8px rgba(0,0,0,0.4); }
    .slide-meta { display: flex; gap: 20px; font-size: 13px; color: rgba(255,255,255,0.8); i { margin-right: 4px; color: $accent-orange; } }
  }
  .hero-overlay { position: absolute; inset: 0; background: linear-gradient(to bottom,rgba(0,0,0,0.35) 0%,rgba(0,0,0,0.2) 35%,rgba(0,0,0,0.5) 80%,rgba(0,0,0,0.65) 100%); z-index: 1; }
  .hero-content { position: relative; z-index: 2; text-align: center; padding: 0 24px; margin-top: -40px; }
  .hero-title { font-size: 56px; font-weight: 800; color: $text-white; margin: 0 0 20px; letter-spacing: 10px; font-family: 'STKaiti','KaiTi',serif; text-shadow: 0 4px 30px rgba(0,0,0,0.5); }
  .hero-subtitle { font-size: 18px; color: rgba(255,255,255,0.9); letter-spacing: 4px; font-family: 'STKaiti','KaiTi',serif; min-height: 28px; }
  .typing-cursor { font-weight: 300; color: $accent-orange; animation: blink 0.8s infinite; }
  .scroll-hint { position: absolute; bottom: 54px; left: 50%; transform: translateX(-50%); z-index: 3; display: flex; flex-direction: column; align-items: center; gap: 4px; cursor: pointer; &:hover { opacity: 0.8; } .scroll-text { font-size: 11px; color: rgba(255,255,255,0.6); letter-spacing: 2px; } .scroll-arrow { font-size: 16px; color: rgba(255,255,255,0.6); animation: bounce-down 1.5s infinite; } }
  @keyframes bounce-down { 0%,100% { transform: translateY(0); } 50% { transform: translateY(6px); } }
  .carousel-arrow { position: absolute; top: 50%; transform: translateY(-50%); width: 44px; height: 44px; border-radius: 50%; border: none; background: rgba(255,255,255,0.12); backdrop-filter: blur(8px); color: $text-white; font-size: 24px; cursor: pointer; display: flex; align-items: center; justify-content: center; transition: all 0.3s; z-index: 3; &:hover { background: rgba(255,255,255,0.28); } &.carousel-prev { left: 24px; } &.carousel-next { right: 24px; } }
  .carousel-dots { position: absolute; bottom: 30px; left: 50%; transform: translateX(calc(-50% + 40px)); display: flex; gap: 10px; z-index: 3; .dot { width: 10px; height: 10px; border-radius: 50%; background: rgba(255,255,255,0.45); cursor: pointer; transition: all 0.3s; &.active { background: $text-white; width: 28px; border-radius: 5px; } } }
}

@keyframes blink { 0%,50% { opacity: 1; } 51%,100% { opacity: 0; } }

.wave-divider { width: 100%; height: 60px; margin-top: -1px; position: relative; z-index: 3; svg { width: 100%; height: 100%; } }

.main-content-area { background: $bg-light; padding: 0 24px 60px; background-image: radial-gradient(ellipse at 15% 10%,rgba($accent-purple,0.03) 0%,transparent 50%), radial-gradient(ellipse at 85% 80%,rgba($accent-blue,0.03) 0%,transparent 50%), radial-gradient(circle at 50% 50%,rgba(0,0,0,0.008) 0%,transparent 70%);
  .content-wrapper { max-width: 1200px; margin: 0 auto; display: flex; gap: 24px; padding-top: 24px; }
  .left-column { flex: 1; min-width: 0; }
  .right-column { width: 340px; flex-shrink: 0; display: flex; flex-direction: column; gap: 20px; }
}

.article-list { display: flex; flex-direction: column; gap: 24px; }

.pagination-wrap { display: flex; justify-content: center; margin-top: 28px; }

.article-card { display: flex; border-radius: $radius; overflow: hidden; background: $card-dark; cursor: pointer; transition: all 0.35s cubic-bezier(0.4,0,0.2,1); box-shadow: 0 2px 12px rgba(0,0,0,0.08);
  &:hover { transform: translateY(-4px); box-shadow: 0 12px 36px rgba(0,0,0,0.2); .article-cover .cover-overlay { opacity: 1; } }
  &.article-reverse { flex-direction: row-reverse; }
  .article-cover { width: 42%; min-height: 200px; background-size: cover; background-position: center; flex-shrink: 0; position: relative;
    .cover-overlay { position: absolute; inset: 0; background: rgba(0,0,0,0.4); display: flex; align-items: center; justify-content: center; opacity: 0; transition: opacity 0.3s;
      .cover-read { color: #fff; font-size: 14px; font-weight: 700; letter-spacing: 3px; border: 1px solid rgba(255,255,255,0.7); padding: 8px 20px; border-radius: 20px; }
    }
  }
  .article-info { flex: 1; padding: 24px 28px; display: flex; flex-direction: column; justify-content: center; background: linear-gradient(135deg,$card-dark 0%,#1e2d3d 100%); }
  .article-meta-top { display: flex; align-items: center; gap: 16px; font-size: 12px; color: $text-gray; margin-bottom: 12px;
    .meta-category { margin-left: auto; color: $accent-green; i { color: $accent-green; } } i { margin-right: 4px; font-size: 13px; }
  }
  .article-title { font-size: 18px; font-weight: 700; color: $text-white; margin: 0 0 12px; line-height: 1.4; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
  .article-summary { font-size: 13px; color: $text-gray; line-height: 1.7; margin: 0; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
  .article-footer { margin-top: 14px; padding-top: 12px; border-top: 1px solid rgba(255,255,255,0.06);
    .read-link { font-size: 12px; color: $accent-orange; display: inline-flex; align-items: center; gap: 4px; transition: gap 0.3s; i { font-size: 11px; } } &:hover .read-link { gap: 8px; }
  }
}

.profile-card { border-radius: $radius; overflow: hidden; background: #fff; box-shadow: 0 2px 12px rgba(0,0,0,0.06); transition: all 0.3s;
  .profile-decor { height: 80px; background: radial-gradient(circle at 20% 50%,$accent-orange 6px,transparent 6px), radial-gradient(circle at 40% 30%,$accent-blue 8px,transparent 8px), radial-gradient(circle at 55% 70%,$accent-green 5px,transparent 5px), radial-gradient(circle at 70% 25%,$accent-purple 7px,transparent 7px), radial-gradient(circle at 85% 55%,$accent-red 5px,transparent 5px), radial-gradient(circle at 10% 80%,#FBBF24 4px,transparent 4px), linear-gradient(135deg,#1a1a2e 0%,#16213e 50%,#0f3460 100%); position: relative;
    &::after { content: ''; position: absolute; inset: 0; background: repeating-linear-gradient(45deg,transparent,transparent 8px,rgba(255,255,255,0.03) 8px,rgba(255,255,255,0.03) 9px); }
  }
  .profile-body { padding: 0 24px 24px; text-align: center; margin-top: -36px; position: relative;
    .profile-avatar { border: 3px solid #fff; box-shadow: 0 4px 12px rgba(0,0,0,0.1); cursor: pointer; transition: transform 0.2s;
      &:hover { transform: scale(1.05); } }
    .profile-name { margin-top: 12px; font-size: 18px; font-weight: 700; display: inline-block; background: $accent-blue; color: #fff; padding: 2px 16px; border-radius: 20px; }
    .profile-bio { margin: 10px 0 16px; font-size: 13px; color: #8c8c8c; }
    .profile-stats { display: flex; justify-content: center; gap: 32px; padding-top: 14px; border-top: 1px solid #f0f0f0;
      .stat-item { text-align: center; .stat-num { display: block; font-size: 22px; font-weight: 700; color: #1a1a1a; } .stat-label { font-size: 12px; color: $text-gray; } }
    }
  }
}

.comments-card { border-radius: $radius; background: #fff; padding: 20px; box-shadow: 0 2px 12px rgba(0,0,0,0.06);
  .card-title { font-size: 16px; font-weight: 700; color: #1a1a1a; margin: 0 0 16px; display: flex; align-items: center; gap: 6px; i { color: $accent-red; font-size: 18px; } }
  .comment-list { display: flex; flex-direction: column; gap: 14px; }
  .comment-item { display: flex; gap: 10px; padding-bottom: 12px; border-bottom: 1px solid #f5f5f5; &:last-child { border-bottom: none; padding-bottom: 0; } .comment-avatar { flex-shrink: 0; } }
  .comment-content { flex: 1; min-width: 0;
    .comment-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; .comment-name { font-size: 13px; font-weight: 600; color: #1a1a1a; } .comment-date { font-size: 11px; color: $text-gray; } }
    .comment-text { font-size: 12px; color: #6b7280; margin: 0; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
  }
  .no-comments { text-align: center; color: $text-gray; font-size: 13px; padding: 12px 0; }
}

@media (max-width: 1024px) { .main-content-area .content-wrapper .right-column { width: 280px; } .hero-section .hero-title { font-size: 40px; } }
@media (max-width: 768px) {
  .hero-section { height: 360px; .hero-title { font-size: 28px; letter-spacing: 4px; } .hero-subtitle { font-size: 14px; letter-spacing: 2px; } .slide-info { left: 16px; bottom: 60px; .slide-title { font-size: 18px; } .slide-meta { font-size: 11px; gap: 12px; } } .scroll-hint { bottom: 44px; } .carousel-arrow { width: 34px; height: 34px; font-size: 18px; &.carousel-prev { left: 10px; } &.carousel-next { right: 10px; } } }
  .main-content-area { padding: 0 12px 40px; .content-wrapper { flex-direction: column; gap: 16px; .right-column { width: 100%; order: -1; } } }
  .article-card { flex-direction: column; .article-cover { width: 100%; height: 160px; min-height: auto; } }
}
</style>
