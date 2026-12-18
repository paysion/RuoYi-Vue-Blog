<template>
  <div class="renmin-notes-page">
    <!-- 标题 -->
    <header class="notes-header">
      <h1 class="notes-title">时评笔记</h1>
      <p class="notes-sub">人民时评 · 批注与标记汇总</p>
    </header>

    <main v-loading="loading" class="notes-main">
      <!-- 批注 -->
      <section class="notes-section">
        <h2 class="section-title"><i class="el-icon-edit-outline"></i> 批注</h2>
        <div v-if="!loading && annotationGroups.length === 0" class="section-empty">暂无批注</div>
        <div v-for="g in annotationGroups" :key="g.tag" class="note-group">
          <span class="group-tag" :style="tagStyle(g.tag)">{{ tagLabel(g.tag) }}</span>
          <div v-for="item in g.items" :key="item.id" class="note-item">
            <div class="note-content">{{ item.content }}</div>
            <div class="note-source" @click="goArticle(item.articleId)">
              《{{ item.articleTitle }}》 <span class="note-date">{{ formatDate(item.publishTime) }}</span>
            </div>
          </div>
        </div>
      </section>

      <!-- 标记 -->
      <section class="notes-section">
        <h2 class="section-title"><i class="el-icon-highlighter"></i> 标记</h2>
        <div v-if="!loading && markerGroups.length === 0" class="section-empty">暂无标记</div>
        <div v-for="g in markerGroups" :key="g.markType" class="note-group">
          <span class="group-tag" :style="markerStyle(g.markType)">{{ markerLabel(g.markType) }}</span>
          <div v-for="item in g.items" :key="item.id" class="note-item">
            <div class="note-mark" :class="markerClass(item.markType)">{{ item.selectedText }}</div>
            <div class="note-source" @click="goArticle(item.articleId)">
              《{{ item.articleTitle }}》 <span class="note-date">{{ formatDate(item.publishTime) }}</span>
            </div>
          </div>
        </div>
      </section>
    </main>
  </div>
</template>

<script>
import { getRenminNoteSummary } from '@shared/api/blog_article/renmin'

// 批注语义标签（与详情页图例一致）
const TAG_META = {
  point: { label: '论点', bg: '#fff176', color: '#8d6e00' },
  issue: { label: '背景/问题', bg: '#ffcc80', color: '#e65100' },
  evidence: { label: '论据', bg: '#81d4fa', color: '#0277bd' },
  reason: { label: '原因', bg: '#f48fb1', color: '#c2185b' },
  meaning: { label: '意义', bg: '#ce93d8', color: '#7b1fa2' },
  quote: { label: '金句', bg: '#cdffb3', color: '#2e7d32' }
}
// 标记类型
const MARK_META = {
  bold: { label: '加粗' },
  underline: { label: '下划线' },
  wavy: { label: '波浪线' },
  'highlight-point': { label: '论点', bg: '#fff176', color: '#8d6e00' },
  'highlight-issue': { label: '背景/问题', bg: '#ffcc80', color: '#e65100' },
  'highlight-evidence': { label: '论据', bg: '#81d4fa', color: '#0277bd' },
  'highlight-reason': { label: '原因', bg: '#f48fb1', color: '#c2185b' },
  'highlight-meaning': { label: '意义', bg: '#ce93d8', color: '#7b1fa2' },
  'highlight-quote': { label: '金句', bg: '#cdffb3', color: '#2e7d32' }
}

export default {
  name: 'RenminReviewNotes',
  data() {
    return {
      loading: false,
      annotationGroups: [],
      markerGroups: []
    }
  },
  created() {
    this.load()
  },
  methods: {
    async load() {
      this.loading = true
      try {
        const res = await getRenminNoteSummary()
        if (res.code === 200 || res.code === 0) {
          this.annotationGroups = (res.data && res.data.annotations) || []
          this.markerGroups = (res.data && res.data.markers) || []
        }
      } catch (e) {
        console.error('加载我的笔记失败:', e)
      } finally {
        this.loading = false
      }
    },
    tagLabel(tag) { return (TAG_META[tag] || {}).label || tag },
    tagStyle(tag) { const m = TAG_META[tag]; return m ? { background: m.bg, color: m.color } : {} },
    markerLabel(mt) { return (MARK_META[mt] || {}).label || mt },
    markerStyle(mt) { const m = MARK_META[mt]; return m && m.bg ? { background: m.bg, color: m.color } : {} },
    markerClass(mt) {
      if (mt === 'bold') return 'mark-bold'
      if (mt === 'underline') return 'mark-underline'
      if (mt === 'wavy') return 'mark-wavy'
      return 'mark-highlight'
    },
    goArticle(id) {
      this.$router.push('/blog/renmin/' + id)
    },
    formatDate(t) {
      if (!t) return ''
      return String(t).replace('T', ' ').slice(0, 10)
    }
  }
}
</script>

<style lang="scss" scoped>
.renmin-notes-page { max-width: 900px; margin: 0 auto; padding: 88px 16px 60px; }

.notes-header { margin-bottom: 24px; padding-bottom: 16px; border-bottom: 3px double #333; }
.notes-title { font-family: 'STKaiti', 'KaiTi', 'STZhongsong', serif; font-size: 26px; font-weight: 700; letter-spacing: 3px; margin: 0; color: #1a1a1a; }
.notes-sub { margin: 6px 0 0; font-size: 13px; color: #8a8370; }

.notes-main { }
.notes-section { margin-bottom: 32px; }
.section-title { font-size: 16px; font-weight: 600; color: #1a1a1a; margin: 0 0 14px; }
.section-title i { color: #8a5a00; margin-right: 6px; }
.section-empty { font-size: 13px; color: #8a8370; padding: 16px 0; }

.note-group { margin-bottom: 18px; }
.group-tag { display: inline-block; font-size: 12px; padding: 3px 12px; border-radius: 12px; margin-bottom: 10px; }

.note-item { padding: 12px 0; border-bottom: 1px dashed #e5e7eb; }
.note-item:last-child { border-bottom: none; }
.note-content { font-size: 14px; line-height: 1.7; color: #333; }
.note-mark { font-size: 14px; line-height: 1.7; color: #333; padding: 4px 8px; border-radius: 4px; display: inline-block; }
.note-mark.mark-bold { font-weight: 700; }
.note-mark.mark-underline { text-decoration: underline; }
.note-mark.mark-wavy {
  background-image: url("data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='20' height='5' viewBox='0 0 20 5'><path d='M0 2.5 C2.5 1 7.5 1 10 2.5 C12.5 4 17.5 4 20 2.5' fill='none' stroke='%23e53935' stroke-width='1.5'/></svg>");
  background-repeat: repeat-x; background-position: left bottom; background-size: 20px 5px; padding-bottom: 5px;
}
.note-mark.mark-highlight { background: #fff9c4; }

.note-source { font-size: 12px; color: #8a8370; margin-top: 6px; cursor: pointer; }
.note-source:hover { color: #8a5a00; }
.note-date { margin-left: 6px; }
</style>
