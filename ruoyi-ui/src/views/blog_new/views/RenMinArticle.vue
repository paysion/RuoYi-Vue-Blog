<template>
  <div class="renmin-article-page" :style="{ backgroundImage: `url(${bgImg})` }">
    <div class="renmin-article-inner">
    <!-- 返回列表 -->
    <div class="back-row">
      <span class="back-btn" @click="goBack"><i class="el-icon-arrow-left"></i> 返回列表</span>
    </div>

    <!-- 顶部标题区：居中大标题 + 副标题 + 来源 + 右上 logo -->
    <header class="article-header">
      <div class="header-center">
        <h1 class="article-title">{{ cleanTitle }}</h1>
        <div class="article-subtitle" v-if="article.author">{{ article.author }}</div>
        <div class="article-source">《{{ article.source || '人民日报' }}》 {{ formatDate(article.publishTime) }} {{ edition }}</div>
      </div>
      <div class="header-logo">
        <div class="logo-box">人民日报</div>
        <div class="logo-sub">RENMIN RIBAO</div>
      </div>
    </header>

    <!-- 左右两栏 -->
    <div class="article-layout">
      <!-- 左栏：原文正文 -->
      <main v-loading="loading" class="article-content-col">
        <div v-if="article.id">
          <article class="article-content" v-html="sanitizedContent"></article>
        </div>
        <el-empty v-if="!loading && !article.id" description="文章不存在" />
      </main>

      <!-- 右栏：结构化批注 -->
      <aside class="annotation-col">
        <!-- 图例 -->
        <div class="legend">
          <span v-for="l in legend" :key="l.cls" class="legend-pill" :style="{ background: l.bg, color: l.color }">
            {{ l.label }}
          </span>
        </div>

        <!-- 中心论点 -->
        <div class="annot-block">
          <h2 class="annot-h1"># 中心论点</h2>
          <div class="annot-excerpt excerpt-center">{{ annotations.centerThesis }}</div>
        </div>

        <!-- 分论点 -->
        <div v-for="sp in annotations.subPoints" :key="sp.title" class="annot-block">
          <h2 class="annot-h2">{{ sp.title }}</h2>
          <div class="annot-excerpt">{{ sp.excerpt }}</div>
          <div class="annot-line"><span class="annot-kw">论据：</span>{{ sp.evidence }}</div>
          <div class="annot-line"><span class="annot-kw">意义：</span>{{ sp.meaning }}</div>
        </div>

        <!-- 总结升华 -->
        <div class="annot-block">
          <h2 class="annot-h1"># 总结升华</h2>
          <div class="annot-excerpt excerpt-summary">{{ annotations.summary }}</div>
        </div>
      </aside>
    </div>
    </div>
  </div>
</template>

<script>
import DOMPurify from 'dompurify'
import { getRenmin } from '@/api/blog_article/renmin'
import bgImg from '@/assets/images/renmin_article_bg.webp'

export default {
  name: 'RenMinArticle',
  data() {
    return {
      article: {},
      loading: false,
      bgImg,
      // 图例：6 类语义标签（浅色胶囊）
      legend: [
        { label: '论点', cls: 'point', bg: '#dbeafe', color: '#2563eb' },
        { label: '背景/问题', cls: 'issue', bg: '#ede9fe', color: '#7c3aed' },
        { label: '论据', cls: 'evidence', bg: '#fef08a', color: '#ca8a04' },
        { label: '原因', cls: 'reason', bg: '#e5e7eb', color: '#6b7280' },
        { label: '意义', cls: 'meaning', bg: '#c7d2fe', color: '#4f46e5' },
        { label: '金句', cls: 'quote', bg: '#fde68a', color: '#92400e' }
      ],
      // 结构化批注（静态示例，Phase 2 接真实数据）
      annotations: {
        centerThesis: '本文围绕「人民至上、生命至上」的救援理念展开，核心主张是在突发自然灾害面前必须坚持科学施救、防止次生灾害，把保障人民群众生命财产安全放在第一位。',
        subPoints: [
          {
            title: '# 分论点①',
            excerpt: '当务之急是千方百计搜救失联人员，转移安置受威胁群众、抓紧救治伤员。',
            evidence: '西藏日喀则吉隆口岸泥石流造成重大人员伤亡失联，救援力量第一时间赶赴现场。',
            meaning: '体现「人民至上」在应急处突中的首要地位。'
          },
          {
            title: '# 分论点②',
            excerpt: '要加强监测预警、科学施救，防止发生次生灾害。',
            evidence: '当前正值防汛关键期，各地区各部门要落实防汛防台风各项措施。',
            meaning: '科学性与系统性是降低次生风险的关键。'
          },
          {
            title: '# 分论点③',
            excerpt: '压实责任、排查隐患，坚决防范重特大灾害事故。',
            evidence: '习近平作出重要指示，要求坚持极限思维、底线思维。',
            meaning: '从制度层面筑牢防灾减灾的底线。'
          }
        ],
        summary: '面对极端天气与突发灾害，唯有坚持人民至上、科学施救、压实责任，才能在危机中守住人民群众的生命财产安全。'
      }
    }
  },
  computed: {
    sanitizedContent() {
      return DOMPurify.sanitize(this.cleanContent(this.article.content || ''), { USE_PROFILES: { html: true } })
    },
    // 剥离标题里的 "NN版 - " 前缀，得到纯标题
    cleanTitle() {
      return (this.article.title || '').replace(/^\d+版\s*-\s*/, '').trim()
    },
    // 提取版次（如 "01版"）
    edition() {
      const m = (this.article.title || '').match(/^(\d+版)/)
      return m ? m[1] : ''
    }
  },
  watch: {
    $route() { this.load() }
  },
  created() {
    this.load()
  },
  methods: {
    async load() {
      const id = this.$route.params.id
      if (!id) return
      this.loading = true
      try {
        const res = await getRenmin(id)
        if (res.code === 200 || res.code === 0) {
          this.article = res.data || {}
        } else {
          this.article = {}
        }
      } catch (e) {
        console.error('加载人民时评详情失败:', e)
        this.article = {}
      } finally {
        this.loading = false
      }
    },
    // 去前导日期 div + 解包 ozoom + 解 &nbsp;，得到干净正文 HTML
    cleanContent(html) {
      const doc = new DOMParser().parseFromString(html, 'text/html')
      const ozoom = doc.getElementById('ozoom')
      if (ozoom) {
        while (ozoom.firstChild) ozoom.parentNode.insertBefore(ozoom.firstChild, ozoom)
        ozoom.remove()
      }
      const first = doc.body.firstElementChild
      if (first && /^\d{4}年\d{1,2}月\d{1,2}日$/.test((first.textContent || '').trim())) {
        first.remove()
      }
      return doc.body.innerHTML.replace(/&nbsp;/g, ' ')
    },
    formatDate(t) {
      if (!t) return ''
      return String(t).replace('T', ' ').slice(0, 10)
    },
    goBack() {
      this.$router.push('/cloud-smoke/renmin')
    }
  }
}
</script>

<style lang="scss" scoped>
.renmin-article-page { width: 100%; min-height: 100vh; background-color: #fff; background-size: cover; background-position: center; background-repeat: no-repeat; background-attachment: fixed; }
.renmin-article-inner { max-width: 1200px; margin: 0 auto; padding: 88px 16px 60px; }

/* 返回列表 */
.back-row { margin-bottom: 12px; }
.back-btn { display: inline-flex; align-items: center; gap: 4px; font-size: 14px; color: #8a5a00; cursor: pointer; }
.back-btn:hover { color: #1a1a1a; }

/* ===== 顶部标题区 ===== */
.article-header { display: flex; justify-content: space-between; align-items: flex-start; padding: 16px 8px 20px; border-bottom: 3px double #333; margin-bottom: 20px; }
.header-center { flex: 1; text-align: center; padding: 0 20px; }
.article-title { font-family: 'STSong', 'SimSun', serif; font-size: 30px; font-weight: 700; line-height: 1.4; margin: 0 0 10px; color: #111; }
.article-subtitle { font-size: 15px; color: #555; margin-bottom: 8px; }
.article-source { font-size: 13px; color: #8a8370; }
.header-logo { width: 90px; flex-shrink: 0; text-align: center; }
.logo-box { width: 72px; height: 72px; margin: 0 auto 6px; border: 2px solid #b91c1c; color: #b91c1c; font-family: 'STKaiti', 'KaiTi', serif; font-size: 15px; font-weight: 700; display: flex; align-items: center; justify-content: center; line-height: 1.3; border-radius: 4px; }
.logo-sub { font-size: 10px; letter-spacing: 1px; color: #999; }

/* ===== 左右两栏 ===== */
.article-layout { display: flex; align-items: flex-start; }
.article-content-col { width: 70%; background: #f5efe0; padding: 28px 32px; border-right: 1px solid #e0d8c8; min-height: 60vh; box-sizing: border-box; }
.annotation-col { width: 30%; background: #fff; padding: 20px 18px; box-sizing: border-box; }

/* ===== 左栏正文 ===== */
.article-content { font-family: 'Songti SC', 'STZhongsong', 'SimSun', serif; font-size: 17px; line-height: 1.8; color: #1a1a1a; }
.article-content ::v-deep p { margin: 0 0 18px; }

/* 语义高亮类（Phase 2 正文标记使用）：荧光笔效果 */
.article-content ::v-deep span[class^='highlight-'] { border-radius: 3px; padding: 1px 5px; }
.article-content ::v-deep .highlight-point { background: #dbeafe; }     /* 论点：浅蓝 */
.article-content ::v-deep .highlight-issue { background: #ede9fe; }     /* 背景/问题：浅紫 */
.article-content ::v-deep .highlight-evidence { background: #fef08a; }  /* 论据：浅黄 */
.article-content ::v-deep .highlight-reason { background: #e5e7eb; }    /* 原因：浅灰 */
.article-content ::v-deep .highlight-meaning { background: #c7d2fe; }   /* 意义：浅灰蓝 */
.article-content ::v-deep .highlight-quote { background: #fde68a; }     /* 金句：浅棕黄 */

/* ===== 右栏结构化批注 ===== */
.legend { display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 20px; }
.legend-pill { font-size: 12px; padding: 3px 10px; border-radius: 12px; line-height: 1.6; }

.annot-block { padding: 16px 0; border-bottom: 1px dashed #e5e7eb; }
.annot-block:last-child { border-bottom: none; }
.annot-h1 { font-size: 15px; font-weight: 700; color: #111; margin: 0 0 10px; }
.annot-h2 { font-size: 14px; font-weight: 700; color: #111; margin: 0 0 8px; }
.annot-excerpt { font-size: 13px; line-height: 1.7; color: #333; background: #fef08a; border-radius: 4px; padding: 8px 10px; margin-bottom: 8px; }
.annot-excerpt.excerpt-center { background: #dbeafe; }
.annot-excerpt.excerpt-summary { background: #c7d2fe; }
.annot-line { font-size: 13px; line-height: 1.7; color: #4b5563; margin-bottom: 4px; }
.annot-kw { font-weight: 700; color: #8a5a00; }

@media (max-width: 768px) {
  .article-layout { flex-direction: column; }
  .article-content-col { width: 100%; border-right: none; }
  .annotation-col { width: 100%; }
}
</style>
