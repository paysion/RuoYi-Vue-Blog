<template>
  <div class="blog-home">
    <!-- ==================== Hero 静态背景首屏 ==================== -->
    <section class="hero-section">
      <div class="hero-bg-single" :style="{ backgroundImage: `url(${shouyeBg})` }"></div>
      <div class="hero-overlay"></div>
      <div class="hero-content">
        <h1 class="hero-title">阿胜の小站</h1>
        <div class="hero-subtitle">
          <span class="typing-text">{{ typedText }}</span>
          <span class="typing-cursor" :class="{ blink: isTypingDone }">|</span>
        </div>
        <!-- 毛玻璃名言卡：一言 hitokoto，失败回退内置名言 -->
        <div class="hero-quote" :class="{ 'quote-loading': quoteLoading }">
          <button class="quote-refresh" :class="{ spinning: quoteRefreshing }" title="换一句" @click="refreshQuote">
            <i class="el-icon-refresh"></i>
          </button>
          <!--<div class="quote-label"><i class="el-icon-collection-tag"></i><span class="quote-source">一言 · hitokoto</span></div>-->
          <p class="quote-text">{{ quote.hitokoto }}</p>
          <span class="quote-author">—— {{ quote.from || '佚名' }}</span>
        </div>
      </div>
      <div class="scroll-hint" @click="scrollToContent">
        <span class="scroll-text">往下看</span><i class="el-icon-arrow-down scroll-arrow"></i>
      </div>
      <!-- 三层错峰流动波浪（借鉴 chortle.asia） -->
      <div class="waves-container">
        <svg class="waves" xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" viewBox="0 24 150 28" preserveAspectRatio="none" shape-rendering="auto">
          <defs>
            <path id="cs-wave-path" d="M-160 44c30 0 58-18 88-18s 58 18 88 18 58-18 88-18 58 18 88 18 v44h-352z" />
          </defs>
          <g class="parallax">
            <use xlink:href="#cs-wave-path" x="48" y="0" fill="rgba(255,255,255,0.25)" />
            <use xlink:href="#cs-wave-path" x="48" y="3" fill="rgba(255,255,255,0.45)" />
            <use xlink:href="#cs-wave-path" x="48" y="5" fill="#F5F5F7" />
          </g>
        </svg>
      </div>
    </section>

    <!-- 主体 -->
    <main class="main-content-area">
      <div class="content-wrapper">
        <div class="left-column">
          <div class="article-list">
            <article-card
              v-for="(article, idx) in articleList"
              :key="article.id"
              :article="article"
              :reverse="idx % 2 === 1"
              :cover-placeholder="defaultCover"
              @select="goArticle"
            />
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
        <!--主页右侧用户卡片：top-group 随页面滚走，sticky-group 吸顶跟随（借鉴 chortle.asia）-->
        <div class="right-column">
          <div class="sidebar-top-group">
            <profile-card
              :user-name="userName"
              :user-bio="userBio"
              :avatar-url="userAvatar"
              :stats="stats"
              @to-profile="goProfile"
            />
          </div>
          <div class="sidebar-sticky-group">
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
      </div>
    </main>
  </div>
</template>

<script>
import { listArticle, getStatistics, getUserProfile } from '@/views/blog/api/article'
import axios from 'axios'
import shouyeBg from '@/views/blog_new/img/shouye_bg_01.png'
import defaultCover from '@/assets/images/default-list-bg.jpg'
import ArticleCard from '../components/ArticleCard'
import ProfileCard from '../components/ProfileCard'

export default {
  name: 'BlogHome',
  components: { ArticleCard, ProfileCard },
  data() {
    return {
      // 打字机循环句子列表：打印完当前句停留后自动切下一条
      phrases: ['实迷途其未远　觉今是而昨非', '学习如逆水行舟　不进则退'],
      phraseIndex: 0, typedText: '', typingIndex: 0, isTypingDone: false,
      // 一言 hitokoto：接口失败时回退内置名言，保证名言卡永不空白
      quote: { hitokoto: '生活不是等待风暴过去，而是学会在雨中翩翩起舞。', from: '内置名言' },
      quoteLoading: false, quoteRefreshing: false,
      fallbackQuotes: [
        { hitokoto: '山不过来，我就过去。', from: '古兰经' },
        { hitokoto: '纸上得来终觉浅，绝知此事要躬行。', from: '陆游《冬夜读书示子聿》' },
        { hitokoto: '路漫漫其修远兮，吾将上下而求索。', from: '屈原《离骚》' },
        { hitokoto: 'Stay hungry, stay foolish.', from: 'Stewart Brand' },
        { hitokoto: '宝剑锋从磨砺出，梅花香自苦寒来。', from: '《警世贤文》' },
        { hitokoto: '千里之行，始于足下。', from: '老子《道德经》' },
        { hitokoto: '不积跬步，无以至千里。', from: '荀子《劝学》' },
        { hitokoto: '代码如诗，写完方知。', from: '佚名' }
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
      shouyeBg,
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
    this.fetchQuote()
    this.getArticleList()
    // 已登录时才拉取统计数据，避免未登录触发 401 弹窗
    if (this.$store.state.user.token) this.getStatisticsData()
    // 已登录时才拉取个人资料简介，避免未登录触发 401 弹窗
    if (this.$store.state.user.token) this.loadProfileBio()
  },
  /** 挂载后启动需要 DOM 的打字机效果 */
  mounted() {
    this.startTyping()
  },
  beforeDestroy() {
    clearTimeout(this.typingTimer)
  },
  methods: {
    /**
     * 拉取一言（hitokoto）名言：失败或超时回退内置随机名言，保证名言卡不空白
     * c=i&c=k 限定诗词/文学类，max_length 控制长度适配卡片
     */
    fetchQuote() {
      this.quoteLoading = true
      axios.get('https://v1.hitokoto.cn/?c=i&c=k&max_length=30', { timeout: 5000 })
        .then(res => {
          const data = res.data || {}
          if (data.hitokoto) {
            this.quote = { hitokoto: data.hitokoto, from: data.from || '' }
          } else {
            this.useFallbackQuote()
          }
        })
        .catch(() => this.useFallbackQuote())
        .finally(() => { this.quoteLoading = false })
    },
    /** 接口不可用时随机取一条内置名言兜底 */
    useFallbackQuote() {
      const pool = this.fallbackQuotes.filter(q => q.hitokoto !== this.quote.hitokoto)
      this.quote = pool[Math.floor(Math.random() * pool.length)] || this.fallbackQuotes[0]
    },
    /** 点击刷新按钮：按钮旋转 180° 动画 + 换一句 */
    refreshQuote() {
      if (this.quoteRefreshing || this.quoteLoading) return
      this.quoteRefreshing = true
      this.fetchQuote()
      setTimeout(() => { this.quoteRefreshing = false }, 400)
    },
    /** 打字机效果：逐字打印当前句子，打印完后停留片刻自动切下一条循环播放 */
    startTyping() {
      const current = this.phrases[this.phraseIndex]
      if (this.typingIndex < current.length) {
        this.typedText += current.charAt(this.typingIndex)
        this.typingIndex++
        this.isTypingDone = false
        this.typingTimer = setTimeout(() => this.startTyping(), 120)
      } else {
        // 当前句打印完成：点亮光标停留片刻，再切换到下一条
        this.isTypingDone = true
        this.typingTimer = setTimeout(() => this.nextPhrase(), 2500)
      }
    },
    /** 切换到下一条句子并重新开始打印 */
    nextPhrase() {
      this.phraseIndex = (this.phraseIndex + 1) % this.phrases.length
      this.typedText = ''
      this.typingIndex = 0
      this.isTypingDone = false
      this.typingTimer = setTimeout(() => this.startTyping(), 200)
    },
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
    /** 进入个人主页（未登录则弹出登录框） */
    goProfile() {
      if (this.$store.state.user.token) {
        this.$router.push('/blog/profile')
      } else {
        this.$store.dispatch('blogLogin/open')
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
      this.$router.push({ name: 'BlogArticle', params: { id: article.id }, query: { cover: article.cover || '' } })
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
// 主题 token（$blog-*）由 vue.config.js additionalData 全局注入，此处不再重复定义局部色值
.blog-home {
  font-family: 'Microsoft YaHei','PingFang SC',sans-serif;
}

.hero-section { position: relative; width: 100%; min-height: 100vh; display: flex; align-items: center; justify-content: center; overflow: hidden;
  .hero-bg-single { position: absolute; inset: 0; background-size: cover; background-position: center; background-repeat: no-repeat; z-index: 0; }
  .hero-overlay { position: absolute; inset: 0; background: linear-gradient(to bottom,rgba(0,0,0,0.22) 0%,rgba(0,0,0,0.05) 30%,rgba(0,0,0,0.18) 75%,rgba(0,0,0,0.38) 100%); z-index: 1; }
  .hero-content { position: relative; z-index: 2; width: 100%; text-align: center; padding: 0 24px; }
  .hero-title { font-size: 56px; font-weight: 800; color: #fff; margin: 0 0 20px; letter-spacing: 10px; font-family: 'STKaiti','KaiTi',serif; text-shadow: 0 4px 30px rgba(0,0,0,0.5); }
  .hero-subtitle { font-size: 36px; color: rgba(255,255,255,0.9); letter-spacing: 4px; font-family: 'STKaiti','KaiTi',serif; min-height: 48px; }
  .typing-cursor { font-weight: 300; color: $blog-accent-coral-deep; animation: blink 0.8s infinite; }
  .scroll-hint { position: absolute; bottom: 15vh; left: 50%; transform: translateX(-50%); z-index: 3; display: flex; flex-direction: column; align-items: center; gap: 4px; cursor: pointer; &:hover { opacity: 0.8; } .scroll-text { font-size: 11px; color: rgba(255,255,255,0.6); letter-spacing: 2px; } .scroll-arrow { font-size: 16px; color: rgba(255,255,255,0.6); animation: bounce-down 1.5s infinite; } }
  @keyframes bounce-down { 0%,100% { transform: translateY(0); } 50% { transform: translateY(6px); } }
}

@keyframes blink { 0%,50% { opacity: 1; } 51%,100% { opacity: 0; } }

/* 毛玻璃名言卡（借鉴 chortle.asia） */
.hero-section .hero-quote {
  position: relative; margin: 32px auto 0; width: 480px; text-align: left;
  background: rgba(255,255,255,0.18); backdrop-filter: blur(12px); -webkit-backdrop-filter: blur(12px);
  border: 1px solid rgba(255,255,255,0.3); border-radius: 16px; padding: 16px 48px 16px 20px; color: #fff;
  transition: transform 0.3s, box-shadow 0.3s, opacity 0.3s;
  &.quote-loading { opacity: 0.6; }
  .quote-label { display: flex; align-items: center; gap: 6px; margin-bottom: 8px; font-size: 12px; opacity: 0.8;
    .quote-icon { font-size: 14px; } .quote-source { font-weight: 500; } }
  .quote-text { margin: 0; font-size: 15px; line-height: 1.6; color: #fff; text-shadow: 0 1px 4px rgba(0,0,0,0.15); }
  .quote-author { display: block; margin-top: 8px; font-size: 12px; opacity: 0.7; color: rgba(255,255,255,0.8); text-align: right; }
  .quote-refresh { position: absolute; right: 12px; top: 12px; width: 28px; height: 28px; border: none; border-radius: 50%;
    background: rgba(255,255,255,0.2); color: #fff; cursor: pointer; display: flex; align-items: center; justify-content: center;
    transition: background 0.2s, transform 0.4s; i { font-size: 14px; }
    &:hover { background: rgba(255,255,255,0.35); } &.spinning { transform: rotate(180deg); } }
}

/* Hero 底部渐隐过渡：与内容区底色平滑融合（借鉴 chortle.asia） */
.hero-section::after {
  content: ''; position: absolute; bottom: 0; left: 0; right: 0; height: 140px;
  background: linear-gradient(to bottom, transparent, #F5F5F7); pointer-events: none; z-index: 3;
}

/* 三层错峰流动波浪（借鉴 chortle.asia） */
.waves-container { position: absolute; left: 0; bottom: 0; width: 100%; height: 14vh; min-height: 70px; max-height: 120px; pointer-events: none; overflow: hidden; z-index: 2; }
.waves { position: relative; width: 100%; height: 100%; margin-bottom: -7px; will-change: transform; transform: translateZ(0); backface-visibility: hidden; }
.parallax > use { animation: move-forever 25s cubic-bezier(0.55, 0.5, 0.45, 0.5) infinite; }
.parallax > use:nth-child(1) { animation-delay: -2s; animation-duration: 7s; }
.parallax > use:nth-child(2) { animation-delay: -3s; animation-duration: 10s; }
.parallax > use:nth-child(3) { animation-delay: -4s; animation-duration: 13s; }
@keyframes move-forever {
  0% { transform: translate3d(-90px, 0, 0); }
  100% { transform: translate3d(85px, 0, 0); }
}

.main-content-area { background: $blog-bg-page; padding: 0 24px 60px; background-image: radial-gradient(ellipse at 15% 10%,rgba($blog-accent-lavender,0.03) 0%,transparent 50%), radial-gradient(ellipse at 85% 80%,rgba($blog-accent-blue,0.03) 0%,transparent 50%), radial-gradient(circle at 50% 50%,rgba(0,0,0,0.008) 0%,transparent 70%);
  .content-wrapper { max-width: 1200px; margin: 0 auto; display: flex; gap: 24px; padding-top: 24px; }
  .left-column { flex: 1; min-width: 0; }
  .right-column { width: 340px; flex-shrink: 0; display: flex; flex-direction: column; gap: 20px; }
  /* 侧边栏分组：资料卡随页面滚走，评论卡吸顶跟随（借鉴 chortle.asia） */
  .sidebar-top-group { display: flex; flex-direction: column; gap: 20px; }
  .sidebar-sticky-group { position: sticky; top: 76px; display: flex; flex-direction: column; gap: 20px; }
}

.article-list { display: flex; flex-direction: column; gap: 24px; }

.pagination-wrap { display: flex; justify-content: center; margin-top: 28px; }

.comments-card { border-radius: $blog-radius-lg; background: $blog-card-bg-solid; padding: 20px; border: 1px solid $blog-glass-border; box-shadow: $blog-shadow-card; transition: border-color 0.3s, box-shadow 0.3s;
  &:hover { border-color: rgba($blog-accent-blue,0.35); box-shadow: $blog-shadow-hover; }
  .card-title { font-size: 16px; font-weight: 700; color: $blog-text-strong; margin: 0 0 16px; display: flex; align-items: center; gap: 6px; i { color: $blog-accent-coral; font-size: 18px; } }
  .comment-list { display: flex; flex-direction: column; gap: 14px; }
  .comment-item { display: flex; gap: 10px; padding-bottom: 12px; border-bottom: 1px solid $blog-border-soft; &:last-child { border-bottom: none; padding-bottom: 0; } .comment-avatar { flex-shrink: 0; } }
  .comment-content { flex: 1; min-width: 0;
    .comment-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; .comment-name { font-size: 13px; font-weight: 600; color: $blog-text-strong; } .comment-date { font-size: 11px; color: $blog-text-soft; } }
    .comment-text { font-size: 12px; color: $blog-text-main; margin: 0; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
  }
  .no-comments { text-align: center; color: $blog-text-soft; font-size: 13px; padding: 12px 0; }
}

@media (max-width: 1024px) { .main-content-area .content-wrapper .right-column { width: 280px; } .hero-section .hero-title { font-size: 40px; } }
@media (max-width: 768px) {
  .hero-section { min-height: 70vh; .hero-title { font-size: 28px; letter-spacing: 4px; } .hero-subtitle { font-size: 24px; letter-spacing: 2px; } .scroll-hint { bottom: 44px; }
    .hero-quote { width: 90%; margin-top: 24px; padding: 14px 40px 14px 16px; .quote-text { font-size: 14px; } } }
  .main-content-area { padding: 0 12px 40px; .content-wrapper { flex-direction: column; gap: 16px; .right-column { width: 100%; order: -1; } .sidebar-sticky-group { position: static; } } }
}
</style>
