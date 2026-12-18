<template>
  <div class="renmin-article-page">
    <header class="renmin-detail-topbar">
      <button type="button" class="detail-top-btn detail-back-btn" @click="goBack">
        <i class="el-icon-arrow-left"></i> 返回人民时评
      </button>
      <button v-if="article.id" type="button" class="detail-top-btn detail-archive-btn" @click="toggleArchive">
        <i :class="article.archived === '1' ? 'el-icon-folder-remove' : 'el-icon-folder-add'"></i>
        <span>{{ article.archived === '1' ? '取消归档' : '归档' }}</span>
      </button>
    </header>

    <div class="renmin-detail-shell">
      <section class="renmin-detail-heading">
        <h1 class="article-title">{{ cleanTitle }}</h1>
        <div class="article-meta">
          <span v-if="article.author">{{ article.author }}</span>
          <span v-if="article.publishTime">{{ formatDate(article.publishTime) }}</span>
          <span>{{ article.source || '人民日报' }}</span>
          <span v-if="edition">{{ edition }}</span>
        </div>
      </section>

      <main class="renmin-detail-layout">
        <article v-loading="loading" class="article-paper">
          <div
            v-if="article.id"
            class="article-content"
            ref="articleContent"
            v-html="sanitizedContent"
            @mouseup="handleSelection"></div>
          <el-empty v-if="!loading && !article.id" description="文章不存在" />
          <div v-if="article.id" class="article-footer">
            <span>最后更新于 {{ footerUpdated }}</span>
            <a v-if="article.sourceUrl" :href="article.sourceUrl" target="_blank" rel="noopener">阅读原文 ↗</a>
          </div>
        </article>

        <aside class="renmin-sidebar" aria-label="批注标签与研读批注">
          <div class="sidebar-head">
            <div class="sidebar-title-row">
              <h2 class="section-title"><span class="section-icon">◇</span> 批注标签</h2>
              <span class="notes-total"><strong>{{ annotations.length }}</strong> 条批注</span>
            </div>

            <div class="tag-filter-grid" role="group" aria-label="按批注标签筛选">
              <button
                v-for="l in legend"
                :key="l.cls"
                type="button"
                class="tag-filter-btn"
                :class="{ 'is-active': activeTag === l.cls }"
                :aria-pressed="activeTag === l.cls ? 'true' : 'false'"
                @click="toggleTag(l.cls)">
                <i class="tag-dot" :style="{ background: l.dot }"></i>
                <span>{{ l.label }}</span>
                <em>{{ tagCount(l.cls) }}</em>
              </button>
            </div>

            <button type="button" class="annotation-button" @click="openAdd">
              <span class="plus">＋</span> 添加批注
            </button>
          </div>

          <div class="notes-status">
            <span>{{ filterStatusLabel }}</span>
            <strong>{{ filterStatusCount }}</strong>
          </div>

          <div class="annotation-list">
            <article v-for="a in filteredAnnotations" :key="a.id" class="annot-card">
              <div class="annot-item-head">
                <span class="annot-tag" :style="tagStyle(a.tag)">{{ tagLabel(a.tag) }}</span>
                <span class="annot-ops">
                  <button
                    type="button"
                    class="annot-op"
                    title="上移"
                    aria-label="上移批注"
                    :disabled="!canMove(a, -1)"
                    @click="move(a, -1)"><i class="el-icon-top"></i></button>
                  <button
                    type="button"
                    class="annot-op"
                    title="下移"
                    aria-label="下移批注"
                    :disabled="!canMove(a, 1)"
                    @click="move(a, 1)"><i class="el-icon-bottom"></i></button>
                  <button
                    type="button"
                    class="annot-op"
                    title="编辑"
                    aria-label="编辑批注"
                    @click="openEdit(a)"><i class="el-icon-edit"></i></button>
                  <button
                    type="button"
                    class="annot-op annot-op-danger"
                    title="删除"
                    aria-label="删除批注"
                    @click="remove(a)"><i class="el-icon-delete"></i></button>
                </span>
              </div>
              <div class="annot-content">{{ a.content }}</div>
            </article>

            <el-empty
              v-if="filteredAnnotations.length === 0"
              :description="annotations.length ? '该标签下暂无批注' : '暂无批注'"
              :image-size="58" />
          </div>
        </aside>
      </main>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑批注' : '添加批注'"
      width="min(420px, calc(100vw - 32px))"
      append-to-body>
      <el-form label-width="52px">
        <el-form-item label="标签">
          <el-radio-group v-model="form.tag">
            <el-radio v-for="c in legend" :key="c.cls" :value="c.cls">
              <span class="tag-pill" :style="{ background: c.bg, color: c.color }">{{ c.label }}</span>
            </el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="内容">
          <el-input type="textarea" v-model="form.content" :rows="4" placeholder="输入批注内容" />
        </el-form-item>
      </el-form>
      <template #footer><span>
        <el-button size="small" @click="dialogVisible = false">取消</el-button>
        <el-button size="small" type="primary" @click="saveAnnotation">保存</el-button>
      </span></template>
    </el-dialog>

    <div v-if="toolbar.show" class="mark-toolbar" :style="{ left: toolbar.x + 'px', top: toolbar.y + 'px' }">
      <button type="button" class="tb-btn" title="加粗" @mousedown.prevent @click="applyMark('bold')"><b>B</b></button>
      <button type="button" class="tb-btn" title="下划线" @mousedown.prevent @click="applyMark('underline')"><u>U</u></button>
      <button type="button" class="tb-btn" title="波浪线" @mousedown.prevent @click="applyMark('wavy')"><span class="tb-wavy">A</span></button>
      <span
        v-for="c in legend"
        :key="c.cls"
        class="tb-color"
        :style="{ background: c.bg }"
        :title="c.label"
        @mousedown.prevent
        @click="applyMark('highlight-' + c.cls)"></span>
      <button type="button" class="tb-btn tb-clear" title="清除标记" @mousedown.prevent @click="clearMarks">清除</button>
    </div>
  </div>
</template>
<script>
import DOMPurify from 'dompurify'
import { getRenmin, listMarkers, addMarker, delMarker, listAnnotations, addAnnotation, updateAnnotation, delAnnotation, archiveRenmin, unarchiveRenmin } from '@shared/api/blog_article/renmin'
import { getSelectionOffsets, applyMarkers } from '@shared/utils/textMarker'
import { archiveConfirmText, unarchiveConfirm } from '@shared/utils/renminArchive'
// 霞鹜文楷 web 字体（常规 + 加粗，unicode-range 按需加载）
import 'lxgw-wenkai-webfont/lxgwwenkai-regular.css'
import 'lxgw-wenkai-webfont/lxgwwenkai-bold.css'

export default {
  name: 'RenminReviewDetail',
  data() {
    return {
      article: {},
      loading: false,
      markers: [],
      annotations: [],
      activeTag: '',
      toolbar: { show: false, x: 0, y: 0, start: null, end: null, text: '' },
      dialogVisible: false,
      form: { id: null, articleId: null, tag: 'point', content: '', sortOrder: 0 },
      // 图例：6 类语义标签（低饱和 pastel，与正文高亮同步）
      legend: [
        { label: '论点', cls: 'point', bg: '#eee4a5', dot: '#d3bf58', color: '#746528' },
        { label: '背景/问题', cls: 'issue', bg: '#efd0a8', dot: '#d6a86c', color: '#8b5e2d' },
        { label: '论据', cls: 'evidence', bg: '#bddde7', dot: '#76b4c4', color: '#416e7b' },
        { label: '原因', cls: 'reason', bg: '#e9bfd0', dot: '#d697b4', color: '#86546a' },
        { label: '意义', cls: 'meaning', bg: '#d9c6e5', dot: '#b79aca', color: '#6d557c' },
        { label: '金句', cls: 'quote', bg: '#c8e3b9', dot: '#8fc27c', color: '#507443' }
      ]
    }
  },
  computed: {
    sanitizedContent() {
      return DOMPurify.sanitize(this.cleanContent(this.article.content || ''), { USE_PROFILES: { html: true } })
    },
    cleanTitle() {
      return (this.article.title || '').replace(/^\d+版\s*-\s*/, '').trim()
    },
    edition() {
      const m = (this.article.title || '').match(/^(\d+版)/)
      return m ? m[1] : ''
    },
    footerUpdated() {
      return this.formatDate(this.article.updateTime || this.article.fetchTime || this.article.publishTime)
    },
    filteredAnnotations() {
      if (!this.activeTag) return this.annotations
      return this.annotations.filter(item => item.tag === this.activeTag)
    },
    filterStatusLabel() {
      if (!this.activeTag) return '全部批注'
      const current = this.legend.find(item => item.cls === this.activeTag)
      return current ? current.label : '全部批注'
    },
    filterStatusCount() {
      if (!this.activeTag) return `${this.annotations.length} 条`
      return `${this.filteredAnnotations.length} 条 / 共 ${this.annotations.length} 条`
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
      this.activeTag = ''
      this.loading = true
      try {
        const res = await getRenmin(id)
        if (res.code === 200 || res.code === 0) {
          this.article = res.data || {}
          this.loadMarkers()
          this.loadAnnotations()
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
      this.$router.push('/blog/renmin')
    },
    // 归档 / 取消归档（均先确认，取消归档按文章年龄分级提示）
    async toggleArchive() {
      const id = this.article.id
      const isArchived = this.article.archived === '1'
      const title = this.cleanTitle || this.article.title || ''
      let cfg = null
      if (!isArchived) {
        // 归档：统一确认
        try {
          await this.$confirm(archiveConfirmText(title), '归档文章', {
            type: 'warning', confirmButtonText: '确认归档', cancelButtonText: '取消'
          })
        } catch (e) { return }
      } else {
        // 取消归档：按文章年龄分级
        cfg = unarchiveConfirm(title, this.article.publishTime)
        try {
          await this.$confirm(cfg.message, '取消归档', {
            type: cfg.type, confirmButtonText: '确定', cancelButtonText: '取消'
          })
        } catch (e) { return }
      }
      try {
        const res = isArchived ? await unarchiveRenmin(id) : await archiveRenmin(id)
        if (res.code === 200 || res.code === 0) {
          this.article.archived = isArchived ? '0' : '1'
          this.$message.success(isArchived
            ? (cfg && cfg.date ? `已取消归档。该文发布于 ${cfg.date}，可到该日期的「今日时评」查看` : '已取消归档')
            : '已归档')
        } else {
          this.$message.error(res.msg || '操作失败')
        }
      } catch (e) {
        console.error('归档操作失败:', e)
        this.$message.error('操作失败，请稍后重试')
      }
    },

    // ===== 正文标记 =====
    // 选中文字 → 弹出工具栏
    handleSelection() {
      const sel = window.getSelection()
      const container = this.$refs.articleContent
      if (!sel || sel.isCollapsed || !container || !container.contains(sel.anchorNode)) {
        this.toolbar.show = false
        return
      }
      const range = sel.getRangeAt(0)
      const off = getSelectionOffsets(container, range)
      if (!off) { this.toolbar.show = false; return }
      const rect = range.getBoundingClientRect()
      this.toolbar = { show: true, x: rect.left + rect.width / 2, y: rect.top, start: off.start, end: off.end, text: off.text }
    },
    // 应用一个标记
    async applyMark(markType) {
      const off = this.toolbar
      if (!off || off.start == null) return
      const data = { articleId: this.article.id, markType, startOffset: off.start, endOffset: off.end, selectedText: off.text }
      try {
        const res = await addMarker(data)
        if (res.code === 200 || res.code === 0) {
          this.markers.push(res.data)
          this.toolbar.show = false
          this.renderMarkers()
        }
      } catch (e) { console.error('添加标记失败', e) }
    },
    // 清除选区范围内的所有标记
    async clearMarks() {
      const off = this.toolbar
      if (!off || off.start == null) return
      const toDelete = this.markers.filter(m => m.startOffset < off.end && m.endOffset > off.start)
      for (const m of toDelete) {
        try { await delMarker(m.id) } catch (e) { console.error('删除标记失败', e) }
      }
      this.markers = this.markers.filter(m => !toDelete.includes(m))
      this.toolbar.show = false
      this.renderMarkers()
    },
    // 重置正文为无标记原文，再按偏移重新包裹
    renderMarkers() {
      this.$nextTick(() => {
        const container = this.$refs.articleContent
        if (!container) return
        container.innerHTML = this.sanitizedContent
        applyMarkers(container, this.markers)
      })
    },
    async loadMarkers() {
      try {
        const res = await listMarkers(this.article.id)
        this.markers = (res.data || []).filter(Boolean)
        this.renderMarkers()
      } catch (e) { this.markers = [] }
    },

    // ===== 批注 =====
    async loadAnnotations() {
      try {
        const res = await listAnnotations(this.article.id)
        this.annotations = (res.data || []).filter(Boolean)
      } catch (e) { this.annotations = [] }
    },
    tagLabel(cls) { const c = this.legend.find(l => l.cls === cls); return c ? c.label : cls },
    tagStyle(cls) { const c = this.legend.find(l => l.cls === cls); return c ? { background: c.bg, color: c.color } : {} },
    openAdd() {
      this.form = { id: null, articleId: this.article.id, tag: this.activeTag || 'point', content: '', sortOrder: this.annotations.length }
      this.dialogVisible = true
    },
    openEdit(a) {
      this.form = { id: a.id, articleId: a.articleId, tag: a.tag, content: a.content, sortOrder: a.sortOrder }
      this.dialogVisible = true
    },
    async saveAnnotation() {
      const f = this.form
      if (!f.content || !f.content.trim()) { this.$message.warning('内容不能为空'); return }
      try {
        if (f.id) {
          await updateAnnotation({ id: f.id, tag: f.tag, content: f.content, sortOrder: f.sortOrder })
        } else {
          await addAnnotation({ articleId: f.articleId, tag: f.tag, content: f.content, sortOrder: f.sortOrder })
        }
        this.dialogVisible = false
        await this.loadAnnotations()
      } catch (e) { console.error('保存批注失败', e) }
    },
    async remove(a) {
      try {
        await delAnnotation(a.id)
        await this.loadAnnotations()
      } catch (e) { console.error('删除批注失败', e) }
    },
    tagCount(cls) {
      return this.annotations.filter(item => item.tag === cls).length
    },
    toggleTag(cls) {
      this.activeTag = this.activeTag === cls ? '' : cls
    },
    canMove(annotation, direction) {
      const index = this.filteredAnnotations.findIndex(item => item.id === annotation.id)
      const target = index + direction
      return index >= 0 && target >= 0 && target < this.filteredAnnotations.length
    },
    async move(annotation, direction) {
      const index = this.filteredAnnotations.findIndex(item => item.id === annotation.id)
      const targetIndex = index + direction
      if (index < 0 || targetIndex < 0 || targetIndex >= this.filteredAnnotations.length) return
      const target = this.filteredAnnotations[targetIndex]
      const previousOrder = annotation.sortOrder
      const targetOrder = target.sortOrder
      annotation.sortOrder = targetOrder
      target.sortOrder = previousOrder
      this.annotations = [...this.annotations].sort((a, b) => Number(a.sortOrder) - Number(b.sortOrder))
      try {
        await Promise.all([
          updateAnnotation({ id: annotation.id, sortOrder: annotation.sortOrder }),
          updateAnnotation({ id: target.id, sortOrder: target.sortOrder })
        ])
      } catch (e) {
        console.error('排序失败', e)
        await this.loadAnnotations()
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.renmin-article-page {
  min-height: 100vh;
  width: 100%;
  color: #2f3a36;
  background:
    radial-gradient(circle at 8% 6%, rgba(201, 220, 210, 0.76), transparent 31%),
    radial-gradient(circle at 92% 0%, rgba(236, 221, 200, 0.72), transparent 30%),
    linear-gradient(135deg, #f5f6f0 0%, #edf2ed 54%, #f4efe5 100%);
  background-attachment: fixed;
  font-family: 'Microsoft YaHei', 'PingFang SC', 'Noto Sans CJK SC', sans-serif;
  -webkit-font-smoothing: antialiased;
}

.renmin-detail-topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  min-height: 54px;
  padding: 10px 24px;
  border-bottom: 1px solid rgba(74, 124, 116, 0.13);
  background: rgba(248, 248, 243, 0.8);
  backdrop-filter: blur(14px);
}

.detail-top-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 32px;
  padding: 6px 10px;
  border: 1px solid rgba(74, 124, 116, 0.17);
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.57);
  font-family: inherit;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  transition: background 0.18s ease, border-color 0.18s ease;
}

.detail-back-btn { color: #53645e; }
.detail-archive-btn { color: #4a7c74; }
.detail-top-btn:hover {
  border-color: rgba(74, 124, 116, 0.32);
  background: rgba(255, 255, 255, 0.82);
}

.renmin-detail-shell {
  width: min(1120px, calc(100% - 48px));
  margin: 0 auto;
  padding-bottom: 28px;
}

.renmin-detail-heading {
  width: min(860px, 100%);
  margin: 0 auto;
  padding: 20px 0 16px;
  text-align: center;
}

.article-title {
  margin: 0;
  color: #2f3a36;
  font-family: 'STZhongsong', 'Songti SC', serif;
  font-size: clamp(24px, 2.8vw, 31px);
  font-weight: 700;
  line-height: 1.42;
  letter-spacing: 0.025em;
  text-wrap: balance;
}

.article-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 7px 14px;
  margin-top: 10px;
  color: #7a8882;
  font-size: 11px;
}

.renmin-detail-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 304px;
  gap: 16px;
  align-items: start;
}

.article-paper {
  min-width: 0;
  overflow: hidden;
  border: 1px solid rgba(74, 124, 116, 0.13);
  border-radius: 16px;
  background: rgba(255, 253, 248, 0.92);
  box-shadow: 0 14px 38px rgba(56, 76, 68, 0.085);
}

.article-content {
  padding: 29px clamp(23px, 4vw, 43px) 20px;
  color: #47554f;
  font-family: 'LXGW WenKai', '霞鹜文楷', 'STKaiti', 'KaiTi', serif;
  font-size: 16.5px;
  line-height: 1.95;
  letter-spacing: 0.01em;
}

.article-content :deep(p) {
  margin: 0 0 1.05em;
  text-align: justify;
  word-break: break-word;
}

.article-content :deep(blockquote) {
  margin: 18px 0 12px;
  padding: 13px 16px;
  color: #3e5e57;
  border-left: 3px solid #6f9b92;
  border-radius: 0 10px 10px 0;
  background: rgba(74, 124, 116, 0.08);
  font-family: 'STZhongsong', 'Songti SC', serif;
  line-height: 1.78;
}

.article-content :deep(img) {
  max-width: 100%;
  height: auto;
}

.article-content :deep(span[class^='highlight-']) {
  padding: 1px 3px;
  border-radius: 4px;
  -webkit-box-decoration-break: clone;
  box-decoration-break: clone;
}

.article-content :deep(.highlight-point) {
  background: rgba(211, 191, 88, 0.22);
  border-bottom: 1px solid rgba(183, 158, 48, 0.46);
}

.article-content :deep(.highlight-issue) {
  background: rgba(214, 168, 108, 0.2);
  border-bottom: 1px solid rgba(190, 132, 64, 0.42);
}

.article-content :deep(.highlight-evidence) {
  background: rgba(118, 180, 196, 0.2);
  border-bottom: 1px solid rgba(78, 146, 165, 0.45);
}

.article-content :deep(.highlight-reason) {
  background: rgba(214, 151, 180, 0.2);
  border-bottom: 1px solid rgba(184, 102, 140, 0.4);
}

.article-content :deep(.highlight-meaning) {
  background: rgba(183, 154, 202, 0.2);
  border-bottom: 1px solid rgba(143, 111, 167, 0.42);
}

.article-content :deep(.highlight-quote) {
  background: rgba(143, 194, 124, 0.22);
  border-bottom: 1px solid rgba(100, 154, 81, 0.42);
}

.article-content :deep(.marker-bold) { font-weight: 700; }
.article-content :deep(.marker-underline) { text-decoration: underline; }
.article-content :deep(.marker-wavy) {
  background-image: url("data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='20' height='5' viewBox='0 0 20 5'><path d='M0 2.5 C2.5 1 7.5 1 10 2.5 C12.5 4 17.5 4 20 2.5' fill='none' stroke='%23e53935' stroke-width='1.5'/></svg>");
  background-repeat: repeat-x;
  background-position: left bottom;
  background-size: 20px 5px;
  padding-bottom: 5px;
}

.article-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin: 0 clamp(23px, 4vw, 43px);
  padding: 14px 0 17px;
  color: #91a09a;
  border-top: 1px solid rgba(74, 124, 116, 0.11);
  font-size: 10px;
}

.article-footer a {
  color: #4a7c74;
  font-weight: 700;
  text-decoration: none;
}

.article-footer a:hover { color: #315f58; }

.renmin-sidebar {
  min-width: 0;
  overflow: hidden;
  border: 1px solid rgba(74, 124, 116, 0.14);
  border-radius: 16px;
  background: rgba(252, 251, 246, 0.9);
  box-shadow: 0 14px 36px rgba(56, 76, 68, 0.08);
  backdrop-filter: blur(12px);
}

.sidebar-head {
  padding: 16px 16px 14px;
  border-bottom: 1px solid rgba(74, 124, 116, 0.11);
}

.sidebar-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.section-title {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  min-width: 0;
  margin: 0;
  color: #33443f;
  font-size: 14px;
  font-weight: 700;
  line-height: 1.25;
}

.section-icon { color: #4a7c74; font-family: sans-serif; font-size: 15px; }

.notes-total {
  color: #8b9892;
  font-size: 10px;
  white-space: nowrap;
}

.notes-total strong { color: #3d685f; font-size: 12px; }

.tag-filter-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 6px;
  margin-top: 12px;
}

.tag-filter-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
  min-height: 30px;
  padding: 5px 8px;
  color: #65736d;
  border: 1px solid rgba(74, 124, 116, 0.11);
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.5);
  font-family: inherit;
  font-size: 10.5px;
  text-align: left;
  cursor: pointer;
  transition: border-color 0.16s ease, background 0.16s ease, color 0.16s ease;
}

.tag-filter-btn:hover { border-color: rgba(74, 124, 116, 0.24); }

.tag-filter-btn.is-active {
  color: #315f58;
  border-color: rgba(74, 124, 116, 0.36);
  background: rgba(74, 124, 116, 0.1);
  box-shadow: inset 0 0 0 1px rgba(74, 124, 116, 0.08);
}

.tag-dot {
  width: 8px;
  height: 8px;
  flex: 0 0 auto;
  border-radius: 50%;
}

.tag-filter-btn span {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tag-filter-btn em {
  margin-left: auto;
  color: #9aa6a1;
  font-size: 10px;
  font-style: normal;
}

.annotation-button {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  width: 100%;
  min-height: 34px;
  margin-top: 11px;
  color: #fff;
  border: 0;
  border-radius: 10px;
  background: #4a7c74;
  box-shadow: 0 6px 15px rgba(58, 103, 95, 0.16);
  font-family: inherit;
  font-size: 11.5px;
  font-weight: 800;
  cursor: pointer;
}

.annotation-button:hover { background: #3f6d66; }
.annotation-button .plus { font-size: 14px; line-height: 1; }

.notes-status {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 11px 16px 0;
  color: #7d8a84;
  font-size: 10px;
}

.notes-status strong { color: #456e66; font-size: 10.5px; }

.annotation-list {
  display: grid;
  gap: 9px;
  padding: 10px 14px 15px;
}

.annot-card {
  padding: 12px 12px 13px;
  border: 1px solid rgba(74, 124, 116, 0.11);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.58);
  transition: border-color 0.16s ease, box-shadow 0.16s ease;
}

.annot-card:hover { border-color: rgba(74, 124, 116, 0.22); }
.annot-item-head { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-bottom: 7px; }
.annot-tag {
  display: inline-flex;
  align-items: center;
  min-height: 22px;
  padding: 3px 7px;
  border-radius: 999px;
  font-size: 10px;
  font-weight: 800;
}

.annot-ops { display: inline-flex; align-items: center; gap: 1px; }
.annot-op {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  padding: 0;
  color: #a0ada7;
  border: 0;
  border-radius: 6px;
  background: transparent;
  cursor: pointer;
}

.annot-op:hover { color: #4a7c74; background: rgba(74, 124, 116, 0.08); }
.annot-op:disabled { opacity: 0.35; cursor: not-allowed; }
.annot-op-danger:hover { color: #b35e52; background: rgba(179, 94, 82, 0.08); }

.annot-content {
  color: #52615b;
  font-size: 11.8px;
  line-height: 1.68;
  word-break: break-word;
}

.annotation-list :deep(.el-empty) {
  padding: 16px 0 10px;
}

.tag-pill {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 999px;
}

.mark-toolbar {
  position: fixed;
  transform: translate(-50%, -130%);
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px 8px;
  border: 1px solid rgba(74, 124, 116, 0.2);
  border-radius: 11px;
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 12px 30px rgba(45, 78, 70, 0.16);
  z-index: 1000;
}

.tb-btn {
  padding: 4px 8px;
  color: #52625c;
  border: 0;
  border-radius: 6px;
  background: transparent;
  font-size: 14px;
  cursor: pointer;
}

.tb-btn:hover { background: rgba(74, 124, 116, 0.09); }
.tb-wavy { text-decoration: underline wavy #e53935; }

.tb-color {
  display: inline-block;
  width: 16px;
  height: 16px;
  border: 1px solid rgba(0, 0, 0, 0.08);
  border-radius: 50%;
  cursor: pointer;
}

.tb-clear { color: #b35e52; font-size: 12px; }

@media (min-width: 901px) {
  .renmin-article-page {
    display: flex;
    flex-direction: column;
    height: 100vh;
    height: 100dvh;
    min-height: 0;
    overflow: hidden;
  }

  .renmin-detail-topbar { flex: 0 0 auto; }

  .renmin-detail-shell {
    display: flex;
    flex: 1;
    flex-direction: column;
    min-height: 0;
    box-sizing: border-box;
  }

  .renmin-detail-heading { flex: 0 0 auto; }

  .renmin-detail-layout {
    flex: 1;
    min-height: 0;
    grid-template-rows: minmax(0, 1fr);
    align-items: stretch;
  }

  .article-paper {
    display: flex;
    flex-direction: column;
    min-height: 0;
    overflow: hidden;
  }

  .article-content {
    flex: 1 1 auto;
    min-height: 0;
    overflow-x: hidden;
    overflow-y: auto;
    overscroll-behavior: contain;
    scrollbar-width: thin;
    scrollbar-color: rgba(74, 124, 116, 0.34) transparent;
  }

  .article-content::-webkit-scrollbar { width: 8px; }
  .article-content::-webkit-scrollbar-track { background: transparent; }
  .article-content::-webkit-scrollbar-thumb {
    border: 2px solid transparent;
    border-radius: 999px;
    background: rgba(74, 124, 116, 0.3);
    background-clip: padding-box;
  }
  .article-content::-webkit-scrollbar-thumb:hover {
    background: rgba(74, 124, 116, 0.48);
    background-clip: padding-box;
  }

  .article-footer { flex: 0 0 auto; }

  .renmin-sidebar {
    align-self: start;
    max-height: 100%;
    overflow-x: hidden;
    overflow-y: auto;
    overscroll-behavior: contain;
    scrollbar-width: thin;
    scrollbar-color: rgba(74, 124, 116, 0.28) transparent;
  }
}

@media (max-width: 900px) {
  .renmin-detail-layout { grid-template-columns: minmax(0, 1fr); }
  .renmin-sidebar { overflow: visible; }
}

@media (max-width: 720px) {
  .renmin-detail-topbar { padding: 10px 18px; }
  .renmin-detail-shell { width: calc(100% - 36px); }
}

@media (max-width: 540px) {
  .renmin-detail-topbar { padding: 10px 16px; }
  .detail-top-btn { padding: 6px 8px; font-size: 11px; }
  .renmin-detail-shell { width: calc(100% - 32px); padding-bottom: 20px; }
  .renmin-detail-heading { padding: 16px 0 14px; }
  .article-title { font-size: 22px; }
  .article-meta { gap: 5px 10px; font-size: 10px; }
  .renmin-detail-layout { gap: 12px; }
  .article-content {
    padding: 22px 17px 18px;
    font-size: 15px;
    line-height: 1.9;
  }
  .article-content :deep(p) { margin-bottom: 0.95em; text-align: left; }
  .article-content :deep(blockquote) { padding: 11px 13px; }
  .article-footer { margin: 0 17px; padding: 12px 0 15px; align-items: flex-start; flex-direction: column; gap: 6px; }
  .sidebar-head { padding: 15px 14px 13px; }
  .notes-status { padding: 10px 14px 0; }
  .annotation-list { padding: 10px 12px 13px; }
}
</style>
