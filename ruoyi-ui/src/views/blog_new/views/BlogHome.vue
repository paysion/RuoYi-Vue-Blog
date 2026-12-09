<template>
  <div class="blog-home">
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
        <div class="hero-quote" :class="{ 'quote-loading': quoteLoading }">
          <button class="quote-refresh" :class="{ spinning: quoteRefreshing }" title="换一句" @click="refreshQuote">
            <i class="el-icon-refresh"></i>
          </button>
          <p class="quote-text">{{ quote.hitokoto }}</p>
          <span class="quote-author">—— {{ quote.from || '佚名' }}</span>
        </div>
      </div>
      <div class="waves-container">
        <svg class="waves" xmlns="http://www.w3.org/2000/svg" viewBox="0 24 150 28" preserveAspectRatio="none">
          <defs>
            <path id="cs-wave-path" d="M-160 44c30 0 58-18 88-18s58 18 88 18 58-18 88-18 58 18 88 18v44h-352z" />
          </defs>
          <g class="parallax">
            <use xlink:href="#cs-wave-path" x="48" y="0" fill="rgba(255,255,255,0.25)" />
            <use xlink:href="#cs-wave-path" x="48" y="3" fill="rgba(255,255,255,0.45)" />
            <use xlink:href="#cs-wave-path" x="48" y="5" fill="#F5F5F7" />
          </g>
        </svg>
      </div>
    </section>

    <main class="home-feed">
      <div class="feed-shell">
        <header class="feed-intro">
          <div>
            <span class="feed-kicker">RECENT &amp; NOTES</span>
            <h2>继续读，继续想</h2>
            <p>技术实践、行测方法和申论积累，都从这里进入。</p>
          </div>
          <div class="feed-total">
            <strong>{{ feed.totalArticles || 0 }}</strong>
            <span>篇公开文章</span>
          </div>
        </header>

        <nav class="channel-row" aria-label="内容频道">
          <button
            v-for="channel in channels"
            :key="channel.title"
            type="button"
            class="channel-item"
            @click="goChannel(channel)"
          >
            <span class="channel-index">{{ channel.index }}</span>
            <span class="channel-copy">
              <b>{{ channel.title }}</b>
              <small>{{ channel.description }}</small>
            </span>
            <i class="el-icon-arrow-right"></i>
          </button>
        </nav>

        <div v-if="loadError" class="load-error">
          <span>内容没有加载出来，请检查服务后重试。</span>
          <button type="button" @click="loadHome">重新加载</button>
        </div>

        <div v-else v-loading="loading" class="feed-layout">
          <section class="latest-column">
            <div class="section-heading">
              <div>
                <span class="section-kicker">NEWEST</span>
                <h3>最新文章</h3>
              </div>
              <button type="button" class="text-link" @click="goChannel(channels[0])">查看技术笔记</button>
            </div>

            <div v-if="feed.latestArticles && feed.latestArticles.length" class="latest-list">
              <article
                v-for="(article, index) in feed.latestArticles"
                :key="article.id"
                class="article-row"
                tabindex="0"
                role="link"
                @click="goArticle(article.id)"
                @keydown.enter="goArticle(article.id)"
              >
                <div class="article-order">{{ String(index + 1).padStart(2, '0') }}</div>
                <div class="article-copy">
                  <div class="article-meta">
                    <span>{{ article.categoryName || '随笔' }}</span>
                    <span>{{ formatDate(article.createTime) }}</span>
                    <span>{{ article.authorName || '阿胜' }}</span>
                  </div>
                  <h4>{{ article.title }}</h4>
                  <p>{{ article.summary || '打开文章，继续阅读正文。' }}</p>
                  <div class="article-footer">
                    <div class="article-tags">
                      <span v-for="tag in (article.tags || []).slice(0, 3)" :key="tag.id">{{ tag.name }}</span>
                    </div>
                    <div class="article-stats">
                      <span><i class="el-icon-view"></i>{{ article.viewCount || 0 }}</span>
                      <span><i class="el-icon-star-on"></i>{{ article.likeCount || 0 }}</span>
                      <span><i class="el-icon-chat-dot-round"></i>{{ article.commentCount || 0 }}</span>
                    </div>
                  </div>
                </div>
              </article>
            </div>

            <el-empty v-else-if="!loading" description="还没有公开文章" :image-size="88" />
          </section>

          <aside class="side-column">
            <section class="side-section">
              <div class="section-heading compact">
                <div>
                  <span class="section-kicker">POPULAR</span>
                  <h3>热门阅读</h3>
                </div>
              </div>
              <button
                v-for="(article, index) in feed.popularArticles || []"
                :key="article.id"
                type="button"
                class="popular-row"
                @click="goArticle(article.id)"
              >
                <span class="popular-rank" :class="{ top: index < 3 }">{{ index + 1 }}</span>
                <span class="popular-copy">
                  <b>{{ article.title }}</b>
                  <small>{{ article.viewCount || 0 }} 次阅读 · {{ article.likeCount || 0 }} 赞</small>
                </span>
              </button>
              <div v-if="!(feed.popularArticles || []).length && !loading" class="side-empty">暂无热门文章</div>
            </section>

            <section class="side-section comment-section">
              <div class="section-heading compact">
                <div>
                  <span class="section-kicker">DISCUSSION</span>
                  <h3>最新讨论</h3>
                </div>
              </div>
              <button
                v-for="comment in feed.latestComments || []"
                :key="comment.id"
                type="button"
                class="comment-row"
                @click="goArticle(comment.articleId)"
              >
                <span class="comment-avatar">{{ (comment.userName || '匿').slice(0, 1) }}</span>
                <span class="comment-copy">
                  <b>{{ comment.userName || '匿名用户' }}</b>
                  <span>{{ comment.content }}</span>
                  <small>{{ comment.articleTitle }} · {{ formatDate(comment.createTime) }}</small>
                </span>
              </button>
              <div v-if="!(feed.latestComments || []).length && !loading" class="side-empty">还没有讨论，等你来留下第一句。</div>
            </section>
          </aside>
        </div>
      </div>
    </main>
  </div>
</template>

<script>
import axios from 'axios'
import shouyeBg from '@/views/blog_new/img/shouye_bg_01.webp'
import { getHomeFeed } from '@/api/blog_article/article'

export default {
  name: 'BlogHome',
  data() {
    return {
      phrases: ['实迷途其未远　觉今是而昨非', '学习如逆水行舟　不进则退'],
      phraseIndex: 0,
      typedText: '',
      typingIndex: 0,
      isTypingDone: false,
      quote: { hitokoto: '生活不是等待风暴过去，而是学会在雨中翩翩起舞。', from: '内置名言' },
      quoteLoading: false,
      quoteRefreshing: false,
      fallbackQuotes: [
        { hitokoto: '山不过来，我就过去。', from: '古兰经' },
        { hitokoto: '纸上得来终觉浅，绝知此事要躬行。', from: '陆游《冬夜读书示子聿》' },
        { hitokoto: '路漫漫其修远兮，吾将上下而求索。', from: '屈原《离骚》' },
        { hitokoto: 'Stay hungry, stay foolish.', from: 'Stewart Brand' },
        { hitokoto: '宝剑锋从磨砺出，梅花香自苦寒来。', from: '《警世贤文》' },
        { hitokoto: '千里之行，始于足下。', from: '老子《道德经》' },
        { hitokoto: '不积跬步，无以至千里。', from: '荀子《劝学》' }
      ],
      shouyeBg,
      loading: false,
      loadError: false,
      feed: {
        totalArticles: 0,
        latestArticles: [],
        popularArticles: [],
        latestComments: []
      },
      channels: [
        { index: '01', title: '技术笔记', description: '工程实践与问题复盘', route: { name: 'TechArticleList' } },
        { index: '02', title: '行测模块', description: '方法、题型与资料分析', route: { name: 'XingceModuleList' } },
        { index: '03', title: '申论积累', description: '模块知识与时评笔记', route: { name: 'ShenlunModuleList' } }
      ]
    }
  },
  created() {
    this.fetchQuote()
    this.loadHome()
  },
  mounted() {
    this.startTyping()
  },
  beforeDestroy() {
    clearTimeout(this.typingTimer)
  },
  methods: {
    async loadHome() {
      this.loading = true
      this.loadError = false
      try {
        const res = await getHomeFeed({ latestLimit: 6, popularLimit: 5 })
        if (res.code !== 0 && res.code !== 200) {
          throw new Error(res.msg || '首页加载失败')
        }
        this.feed = {
          totalArticles: res.data.totalArticles || 0,
          latestArticles: res.data.latestArticles || [],
          popularArticles: res.data.popularArticles || [],
          latestComments: res.data.latestComments || []
        }
      } catch (error) {
        console.error('加载首页内容失败:', error)
        this.loadError = true
      } finally {
        this.loading = false
      }
    },
    goArticle(id) {
      this.$router.push({ name: 'ArticleDetail', params: { id } }).catch(() => {})
    },
    goChannel(channel) {
      if (!channel || !channel.route) return
      this.$router.push(channel.route).catch(() => {})
    },
    formatDate(value) {
      if (!value) return ''
      return String(value).replace('T', ' ').slice(0, 10)
    },
    fetchQuote() {
      this.quoteLoading = true
      axios.get('https://v1.hitokoto.cn/?c=i&c=k&max_length=30', { timeout: 5000 })
        .then(res => {
          const data = res.data || {}
          this.quote = data.hitokoto
            ? { hitokoto: data.hitokoto, from: data.from || '' }
            : this.pickFallbackQuote()
        })
        .catch(() => {
          this.quote = this.pickFallbackQuote()
        })
        .finally(() => {
          this.quoteLoading = false
        })
    },
    pickFallbackQuote() {
      const pool = this.fallbackQuotes.filter(item => item.hitokoto !== this.quote.hitokoto)
      return pool[Math.floor(Math.random() * pool.length)] || this.fallbackQuotes[0]
    },
    refreshQuote() {
      if (this.quoteRefreshing || this.quoteLoading) return
      this.quoteRefreshing = true
      this.fetchQuote()
      setTimeout(() => {
        this.quoteRefreshing = false
      }, 400)
    },
    startTyping() {
      const current = this.phrases[this.phraseIndex]
      if (this.typingIndex < current.length) {
        this.typedText += current.charAt(this.typingIndex)
        this.typingIndex += 1
        this.isTypingDone = false
        this.typingTimer = setTimeout(this.startTyping, 120)
      } else {
        this.isTypingDone = true
        this.typingTimer = setTimeout(this.nextPhrase, 2500)
      }
    },
    nextPhrase() {
      this.phraseIndex = (this.phraseIndex + 1) % this.phrases.length
      this.typedText = ''
      this.typingIndex = 0
      this.isTypingDone = false
      this.typingTimer = setTimeout(this.startTyping, 200)
    }
  }
}
</script>

<style lang="scss" scoped>
.blog-home {
  min-height: 100vh;
  overflow: hidden;
  font-family: $blog-font-body;
  color: $blog-text-main;
  background: #f5f5f7;
}

.hero-section {
  position: relative;
  display: flex;
  min-height: 78vh;
  align-items: center;
  justify-content: center;
  overflow: hidden;

  .hero-bg-single {
    position: absolute;
    inset: 0;
    width: 100%;
    height: 100%;
    object-fit: cover;
    object-position: center;
    z-index: 0;
  }

  .hero-overlay {
    position: absolute;
    inset: 0;
    z-index: 1;
    background: linear-gradient(to bottom, rgba(10, 18, 24, 0.3), rgba(10, 18, 24, 0.08) 42%, rgba(10, 18, 24, 0.46));
  }

  .hero-content {
    position: relative;
    z-index: 2;
    width: 100%;
    box-sizing: border-box;
    padding: 0 24px 70px;
    text-align: center;
  }

  .hero-title {
    margin: 0 0 20px;
    color: #fff;
    font-family: $blog-font-kaiti;
    font-size: 56px;
    font-weight: 800;
    letter-spacing: 10px;
    text-shadow: 0 4px 30px rgba(0, 0, 0, 0.5);
  }

  .hero-subtitle {
    min-height: 48px;
    color: rgba(255, 255, 255, 0.94);
    font-family: $blog-font-kaiti;
    font-size: 34px;
    letter-spacing: 4px;
    text-shadow: 0 2px 16px rgba(0, 0, 0, 0.36);
  }

  .typing-cursor {
    color: #f0b09a;
    font-weight: 300;
    animation: blink 0.8s infinite;
  }

  .hero-quote {
    position: relative;
    width: 480px;
    max-width: calc(100% - 48px);
    box-sizing: border-box;
    margin: 30px auto 0;
    padding: 16px 48px 16px 20px;
    border: 1px solid rgba(255, 255, 255, 0.3);
    border-radius: 8px;
    background: rgba(255, 255, 255, 0.16);
    color: #fff;
    text-align: left;
    backdrop-filter: blur(12px);
    -webkit-backdrop-filter: blur(12px);
    transition: opacity 0.3s ease;

    &.quote-loading { opacity: 0.6; }

    .quote-text {
      margin: 0;
      font-family: $blog-font-wenkai;
      font-size: 15px;
      line-height: 1.7;
    }

    .quote-author {
      display: block;
      margin-top: 8px;
      color: rgba(255, 255, 255, 0.74);
      font-size: 12px;
      text-align: right;
    }

    .quote-refresh {
      position: absolute;
      top: 12px;
      right: 12px;
      display: grid;
      width: 28px;
      height: 28px;
      place-items: center;
      padding: 0;
      border: 0;
      border-radius: 50%;
      background: rgba(255, 255, 255, 0.2);
      color: #fff;
      cursor: pointer;
      transition: background 0.2s ease, transform 0.4s ease;

      &:hover { background: rgba(255, 255, 255, 0.34); }
      &.spinning { transform: rotate(180deg); }
    }
  }
}

.hero-section::after {
  content: '';
  position: absolute;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 3;
  height: 110px;
  background: linear-gradient(to bottom, transparent, #f5f5f7);
  pointer-events: none;
}

.waves-container {
  position: absolute;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 2;
  height: 12vh;
  min-height: 64px;
  max-height: 110px;
  overflow: hidden;
  pointer-events: none;
}

.waves {
  position: relative;
  width: 100%;
  height: 100%;
  margin-bottom: -7px;
}

.parallax > use {
  animation: move-forever 25s cubic-bezier(0.55, 0.5, 0.45, 0.5) infinite;
}

.parallax > use:nth-child(1) { animation-delay: -2s; animation-duration: 7s; }
.parallax > use:nth-child(2) { animation-delay: -3s; animation-duration: 10s; }
.parallax > use:nth-child(3) { animation-delay: -4s; animation-duration: 13s; }

.home-feed {
  padding: 20px 24px 96px;
}

.feed-shell {
  width: min(1180px, 100%);
  margin: 0 auto;
}

.feed-intro {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 32px;
  padding: 20px 0 28px;
  border-bottom: 1px solid rgba(61, 75, 70, 0.14);

  .feed-kicker,
  .section-kicker {
    display: block;
    margin-bottom: 8px;
    color: #5c8178;
    font-family: $blog-font-mono;
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 2px;
  }

  h2 {
    margin: 0 0 8px;
    color: #23302c;
    font-family: $blog-font-kaiti;
    font-size: 36px;
    line-height: 1.2;
    letter-spacing: 2px;
  }

  p {
    margin: 0;
    color: #7a817e;
    font-size: 14px;
  }
}

.feed-total {
  display: flex;
  align-items: baseline;
  gap: 8px;
  flex: none;
  color: #8a918e;

  strong {
    color: #34443f;
    font-family: $blog-font-mono;
    font-size: 34px;
    line-height: 1;
  }

  span { font-size: 13px; }
}

.channel-row {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  padding: 22px 0;
  border-bottom: 1px solid rgba(61, 75, 70, 0.12);
}

.channel-item {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 14px;
  padding: 16px 18px;
  border: 1px solid rgba(61, 75, 70, 0.12);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.58);
  color: #33423d;
  text-align: left;
  cursor: pointer;
  transition: border-color 0.2s ease, background 0.2s ease, transform 0.2s ease;

  &:hover,
  &:focus-visible {
    border-color: rgba(74, 124, 116, 0.36);
    background: #fff;
    outline: none;
    transform: translateY(-2px);
  }

  .channel-index {
    color: #9aa9a4;
    font-family: $blog-font-mono;
    font-size: 12px;
  }

  .channel-copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: 4px;

    b {
      font-family: $blog-font-wenkai;
      font-size: 16px;
    }

    small {
      overflow: hidden;
      color: #818985;
      font-size: 12px;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  > i { color: #91a19b; }
}

.feed-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: 56px;
  min-height: 480px;
  padding-top: 34px;
}

.section-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  padding-bottom: 14px;
  border-bottom: 1px solid rgba(61, 75, 70, 0.14);

  h3 {
    margin: 0;
    color: #26332f;
    font-family: $blog-font-kaiti;
    font-size: 24px;
    letter-spacing: 1px;
  }

  &.compact {
    align-items: flex-start;
    padding-bottom: 12px;
  }
}

.text-link {
  padding: 0;
  border: 0;
  background: transparent;
  color: #557f75;
  font-size: 12px;
  cursor: pointer;

  &:hover { color: #2f6257; }
}

.article-row {
  display: grid;
  grid-template-columns: 44px minmax(0, 1fr);
  gap: 18px;
  padding: 26px 4px 24px;
  border-bottom: 1px solid rgba(61, 75, 70, 0.1);
  cursor: pointer;
  transition: padding 0.2s ease, background 0.2s ease;

  &:hover,
  &:focus-visible {
    padding-right: 14px;
    padding-left: 14px;
    background: rgba(255, 255, 255, 0.62);
    outline: none;

    h4 { color: #3f7468; }
  }

  .article-order {
    padding-top: 3px;
    color: #a0aaa6;
    font-family: $blog-font-mono;
    font-size: 12px;
  }

  .article-meta {
    display: flex;
    flex-wrap: wrap;
    gap: 8px 14px;
    color: #8b928f;
    font-size: 11px;
  }

  h4 {
    margin: 9px 0 8px;
    color: #293631;
    font-family: $blog-font-wenkai;
    font-size: 21px;
    line-height: 1.45;
    transition: color 0.2s ease;
  }

  p {
    display: -webkit-box;
    overflow: hidden;
    margin: 0;
    color: #747c78;
    font-size: 13.5px;
    line-height: 1.8;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
  }
}

.article-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  margin-top: 14px;
}

.article-tags,
.article-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;

  span {
    color: #73817c;
    font-size: 11px;
  }
}

.article-tags span {
  padding: 2px 8px;
  border-radius: 4px;
  background: rgba(92, 129, 120, 0.09);
  color: #5a796f;
}

.article-stats span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.side-column {
  border-left: 1px solid rgba(61, 75, 70, 0.12);
  padding-left: 32px;
}

.side-section + .side-section {
  margin-top: 34px;
}

.popular-row,
.comment-row {
  display: flex;
  width: 100%;
  gap: 12px;
  padding: 14px 0;
  border: 0;
  border-bottom: 1px solid rgba(61, 75, 70, 0.09);
  background: transparent;
  color: inherit;
  text-align: left;
  cursor: pointer;

  &:hover,
  &:focus-visible {
    outline: none;
    .popular-copy b,
    .comment-copy b { color: #3f7468; }
  }
}

.popular-rank {
  display: grid;
  width: 24px;
  height: 24px;
  flex: none;
  place-items: center;
  border-radius: 4px;
  background: rgba(92, 129, 120, 0.09);
  color: #7b8883;
  font-family: $blog-font-mono;
  font-size: 11px;

  &.top {
    background: rgba(190, 115, 83, 0.12);
    color: #a86145;
  }
}

.popular-copy,
.comment-copy {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 5px;

  b {
    overflow: hidden;
    color: #34423d;
    font-size: 13px;
    font-weight: 600;
    line-height: 1.55;
    text-overflow: ellipsis;
    transition: color 0.2s ease;
  }

  small {
    overflow: hidden;
    color: #929995;
    font-size: 10.5px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.comment-avatar {
  display: grid;
  width: 28px;
  height: 28px;
  flex: none;
  place-items: center;
  border: 1px solid rgba(92, 129, 120, 0.16);
  border-radius: 50%;
  background: #fff;
  color: #5c766e;
  font-size: 11px;
  font-weight: 700;
}

.comment-copy {
  > span {
    display: -webkit-box;
    overflow: hidden;
    color: #747c78;
    font-size: 12px;
    line-height: 1.65;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
  }
}

.side-empty {
  padding: 18px 0;
  color: #9aa19e;
  font-size: 12px;
}

.load-error {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-top: 30px;
  padding: 16px 18px;
  border-left: 3px solid #b96f51;
  background: rgba(185, 111, 81, 0.08);
  color: #8d4e37;
  font-size: 13px;

  button {
    flex: none;
    padding: 5px 12px;
    border: 1px solid rgba(185, 111, 81, 0.28);
    border-radius: 6px;
    background: transparent;
    color: #8d4e37;
    cursor: pointer;
  }
}

@keyframes blink {
  0%, 50% { opacity: 1; }
  51%, 100% { opacity: 0; }
}

@keyframes move-forever {
  0% { transform: translate3d(-90px, 0, 0); }
  100% { transform: translate3d(85px, 0, 0); }
}

@media (max-width: 960px) {
  .feed-layout {
    grid-template-columns: minmax(0, 1fr) 280px;
    gap: 34px;
  }

  .side-column { padding-left: 24px; }
}

@media (max-width: 760px) {
  .hero-section {
    min-height: 70vh;

    .hero-title {
      font-size: 30px;
      letter-spacing: 4px;
    }

    .hero-subtitle {
      font-size: 20px;
      line-height: 1.6;
      letter-spacing: 1px;
    }

    .hero-quote {
      width: calc(100% - 32px);
      margin-top: 24px;
      padding: 14px 40px 14px 16px;
    }
  }

  .home-feed { padding: 16px 16px 64px; }

  .feed-intro {
    align-items: flex-start;
    padding-top: 10px;

    h2 { font-size: 29px; }

    .feed-total {
      flex-direction: column;
      align-items: flex-end;
      gap: 2px;

      strong { font-size: 26px; }
    }
  }

  .channel-row {
    grid-template-columns: 1fr;
    gap: 8px;
  }

  .feed-layout {
    display: block;
  }

  .side-column {
    margin-top: 38px;
    padding-left: 0;
    border-left: 0;
  }

  .article-row {
    grid-template-columns: 30px minmax(0, 1fr);
    gap: 10px;

    h4 { font-size: 18px; }
  }

  .article-footer {
    align-items: flex-start;
    flex-direction: column;
    gap: 9px;
  }
}
</style>
