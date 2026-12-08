<template>
  <div class="blog-home">
    <!-- ==================== Hero 静态背景首屏 ==================== -->
    <section class="hero-section">
      <img
        class="hero-bg-single"
        :src="shouyeBg"
        alt=""
        aria-hidden="true"
        fetchpriority="high"
        decoding="async"
        draggable="false"
      >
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

    <!-- TODO: 首页主体内容待重新设计，暂不展示文章列表、个人资料卡和最新回复。 -->
  </div>
</template>

<script>
import axios from 'axios'
import shouyeBg from '@/views/blog_new/img/shouye_bg_01.webp'

export default {
  name: 'BlogHome',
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
      shouyeBg
    }
  },
  /** 实例创建后拉取首页名言 */
  created() {
    this.fetchQuote()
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
  .hero-bg-single { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; object-position: center; z-index: 0; }
  .hero-overlay { position: absolute; inset: 0; background: linear-gradient(to bottom,rgba(0,0,0,0.22) 0%,rgba(0,0,0,0.05) 30%,rgba(0,0,0,0.18) 75%,rgba(0,0,0,0.38) 100%); z-index: 1; }
  .hero-content { position: relative; z-index: 2; width: 100%; box-sizing: border-box; text-align: center; padding: 0 24px; }
  .hero-title { font-size: 56px; font-weight: 800; color: #fff; margin: 0 0 20px; letter-spacing: 10px; font-family: 'STKaiti','KaiTi',serif; text-shadow: 0 4px 30px rgba(0,0,0,0.5); }
  .hero-subtitle { font-size: 36px; color: rgba(255,255,255,0.9); letter-spacing: 4px; font-family: 'STKaiti','KaiTi',serif; min-height: 48px; }
  .typing-cursor { font-weight: 300; color: $blog-accent-coral-deep; animation: blink 0.8s infinite; }
}

@keyframes blink { 0%,50% { opacity: 1; } 51%,100% { opacity: 0; } }

/* 毛玻璃名言卡（借鉴 chortle.asia） */
.hero-section .hero-quote {
  position: relative; margin: 32px auto 0; width: 480px; text-align: left;
  max-width: calc(100% - 48px); box-sizing: border-box;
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

@media (max-width: 1024px) { .hero-section .hero-title { font-size: 40px; } }
@media (max-width: 768px) {
  .hero-section { min-height: 70vh; .hero-title { font-size: 28px; letter-spacing: 4px; }
    .hero-subtitle { font-size: 20px; line-height: 1.6; letter-spacing: 1px; }
    .hero-quote { width: calc(100% - 32px); max-width: none; margin-top: 24px; padding: 14px 40px 14px 16px; .quote-text { font-size: 14px; } } }
}
</style>
