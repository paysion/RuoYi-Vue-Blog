<template>
  <div class="renmin-article-page" :style="pageStyle">
    <div class="page">
      <!-- 顶部标题区：返回/归档 + 居中大标题 + 右下报纸印章 -->
      <header class="article-header">
        <div class="header-top">
          <button type="button" class="back-link" @click="goBack"><i class="el-icon-arrow-left"></i> 返回列表</button>
          <button v-if="article.id" type="button" class="archive-btn" @click="toggleArchive">
            <i :class="article.archived === '1' ? 'el-icon-folder-remove' : 'el-icon-folder-add'"></i>
            <span>{{ article.archived === '1' ? '取消归档' : '归档' }}</span>
          </button>
        </div>

        <div class="article-heading">
          <h1 class="article-title">{{ cleanTitle }}</h1>
          <div class="article-meta">
            <span v-if="article.author">{{ article.author }}</span>
            <span v-if="article.publishTime">{{ formatDate(article.publishTime) }}</span>
            <span>{{ article.source || '人民日报' }}</span>
            <span v-if="edition">{{ edition }}</span>
          </div>
        </div>

        <div class="newspaper-mark">人民日报</div>
      </header>

      <!-- 左右两栏 -->
      <main class="article-layout">
        <!-- 左栏：原文正文纸张 -->
        <article v-loading="loading" class="article-paper">
          <div v-if="article.id" class="article-content" ref="articleContent" v-html="sanitizedContent" @mouseup="handleSelection"></div>
          <el-empty v-if="!loading && !article.id" description="文章不存在" />
          <div v-if="article.id" class="article-footer">
            <span>最后更新于 {{ footerUpdated }}</span>
            <a v-if="article.sourceUrl" :href="article.sourceUrl" target="_blank" rel="noopener">阅读原文</a>
          </div>
        </article>

        <!-- 右栏：结构化批注 -->
        <aside class="sidebar">
          <!-- 图例 + 添加批注 -->
          <section class="sidebar-section">
            <h2 class="section-title"><span class="icon">◇</span>批注标签</h2>
            <div class="legend">
              <span v-for="l in legend" :key="l.cls" class="legend-pill" :style="{ background: l.bg, color: l.color }">
                {{ l.label }}
              </span>
            </div>
            <button type="button" class="annotation-button" @click="openAdd">＋ 添加批注</button>
          </section>

          <!-- 批注条目列表 -->
          <section class="sidebar-section">
            <h2 class="section-title"><span class="icon">▤</span>批注列表</h2>
            <div v-for="(a, i) in annotations" :key="a.id" class="annot-item">
              <div class="annot-item-head">
                <span class="annot-tag" :style="tagStyle(a.tag)">{{ tagLabel(a.tag) }}</span>
                <span class="annot-ops">
                  <i class="el-icon-top" title="上移" @click="move(i, -1)"></i>
                  <i class="el-icon-bottom" title="下移" @click="move(i, 1)"></i>
                  <i class="el-icon-edit" title="编辑" @click="openEdit(a)"></i>
                  <i class="el-icon-delete" title="删除" @click="remove(a)"></i>
                </span>
              </div>
              <div class="annot-content">{{ a.content }}</div>
            </div>
            <el-empty v-if="annotations.length === 0" description="暂无批注" :image-size="60" />
          </section>
        </aside>
      </main>

      <!-- 添加/编辑弹窗 -->
      <el-dialog :visible.sync="dialogVisible" :title="form.id ? '编辑批注' : '添加批注'" width="420px" append-to-body>
        <el-form label-width="52px">
          <el-form-item label="标签">
            <el-radio-group v-model="form.tag">
              <el-radio v-for="c in legend" :key="c.cls" :label="c.cls">
                <span class="tag-pill" :style="{ background: c.bg, color: c.color }">{{ c.label }}</span>
              </el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="内容">
            <el-input type="textarea" v-model="form.content" :rows="4" placeholder="输入批注内容" />
          </el-form-item>
        </el-form>
        <span slot="footer">
          <el-button size="small" @click="dialogVisible = false">取消</el-button>
          <el-button size="small" type="primary" @click="saveAnnotation">保存</el-button>
        </span>
      </el-dialog>

      <!-- 浮动标记工具栏 -->
      <div v-if="toolbar.show" class="mark-toolbar" :style="{ left: toolbar.x + 'px', top: toolbar.y + 'px' }">
        <button class="tb-btn" title="加粗" @mousedown.prevent @click="applyMark('bold')"><b>B</b></button>
        <button class="tb-btn" title="下划线" @mousedown.prevent @click="applyMark('underline')"><u>U</u></button>
        <button class="tb-btn" title="波浪线" @mousedown.prevent @click="applyMark('wavy')"><span style="text-decoration: underline wavy #e53935;">A</span></button>
        <span v-for="c in legend" :key="c.cls" class="tb-color" :style="{ background: c.bg }"
              :title="c.label" @mousedown.prevent @click="applyMark('highlight-' + c.cls)"></span>
        <button class="tb-btn tb-clear" title="清除标记" @mousedown.prevent @click="clearMarks">清除</button>
      </div>
    </div>
  </div>
</template>

<script>
import DOMPurify from 'dompurify'
import { getRenmin, listMarkers, addMarker, delMarker, listAnnotations, addAnnotation, updateAnnotation, delAnnotation, archiveRenmin, unarchiveRenmin } from '@/api/blog_article/renmin'
import { getSelectionOffsets, applyMarkers } from '@/utils/textMarker'
import { archiveConfirmText, unarchiveConfirm } from '@/utils/renminArchive'
// import bgImg from '@/assets/images/renmin_article_bg.webp'
import bgImg from '@/views/blog_new/img/article_bg_05.png'
// 霞鹜文楷 web 字体（常规 + 加粗，unicode-range 按需加载）
import 'lxgw-wenkai-webfont/lxgwwenkai-regular.css'
import 'lxgw-wenkai-webfont/lxgwwenkai-bold.css'

export default {
  name: 'RenminReviewDetail',
  data() {
    return {
      article: {},
      loading: false,
      bgImg,
      markers: [],
      annotations: [],
      toolbar: { show: false, x: 0, y: 0, start: null, end: null, text: '' },
      dialogVisible: false,
      form: { id: null, articleId: null, tag: 'point', content: '', sortOrder: 0 },
      // 图例：6 类语义标签（低饱和 pastel，与正文高亮同步）
      legend: [
        { label: '论点', cls: 'point', bg: '#eee4a5', color: '#746528' },
        { label: '背景/问题', cls: 'issue', bg: '#efd0a8', color: '#8b5e2d' },
        { label: '论据', cls: 'evidence', bg: '#bddde7', color: '#416e7b' },
        { label: '原因', cls: 'reason', bg: '#e9bfd0', color: '#86546a' },
        { label: '意义', cls: 'meaning', bg: '#d9c6e5', color: '#6d557c' },
        { label: '金句', cls: 'quote', bg: '#c8e3b9', color: '#507443' }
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
    // 页面背景：暖纸色调遮罩 + 背景图（配合背景图营造氛围，正文纸张近不透明）
    pageStyle() {
      return { backgroundImage: `linear-gradient(rgba(238, 231, 216, 0.28), rgba(238, 231, 216, 0.28)), url(${this.bgImg})` }
    },
    footerUpdated() {
      return this.formatDate(this.article.updateTime || this.article.fetchTime || this.article.publishTime)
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
      this.form = { id: null, articleId: this.article.id, tag: 'point', content: '', sortOrder: this.annotations.length }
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
    async move(index, dir) {
      const target = index + dir
      if (target < 0 || target >= this.annotations.length) return
      const a = this.annotations[index]
      const b = this.annotations[target]
      const temp = a.sortOrder
      a.sortOrder = b.sortOrder
      b.sortOrder = temp
      this.annotations.splice(index, 1)
      this.annotations.splice(target, 0, a)
      try {
        await updateAnnotation({ id: a.id, sortOrder: a.sortOrder })
        await updateAnnotation({ id: b.id, sortOrder: b.sortOrder })
      } catch (e) { console.error('排序失败', e) }
    }
  }
}
</script>

<style lang="scss" scoped>
.renmin-article-page {
  // 暖纸张主题变量
  --rp-page-bg: #eee7d8;
  --rp-paper: #fbf8ef;
  --rp-side: #f5f0e5;
  --rp-paper-deep: #eee7d8;
  --rp-ink: #403b34;
  --rp-ink-dark: #29251f;
  --rp-ink-light: #918675;
  --rp-line: #d8cebc;
  --rp-gold: #a7894e;
  --rp-gold-light: #eadc9f;
  --rp-shadow: 0 14px 40px rgba(79, 62, 38, 0.08), 0 2px 8px rgba(79, 62, 38, 0.04);

  width: 100%;
  height: 100vh;
  overflow: hidden;
  background-color: var(--rp-page-bg);
  background-size: cover;
  background-position: center top;
  background-repeat: no-repeat;
  background-attachment: fixed;
  font-family: 'Noto Serif SC', 'Source Han Serif SC', 'Songti SC', 'STSong', 'SimSun', serif;
  color: var(--rp-ink);
}

.page {
  width: min(1180px, calc(100% - 48px));
  height: 100%;
  box-sizing: border-box;
  margin: 0 auto;
  padding: 28px 0 24px;
  display: flex;
  flex-direction: column;
}

/* ===== 顶部标题区 ===== */
.article-header {
  position: relative;
  flex-shrink: 0;
  padding: 0 4px 18px;
  border-bottom: 1px solid rgba(83, 70, 51, 0.65);
}

.header-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  min-height: 24px;
}

.back-link,
.archive-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  min-height: 30px;
  box-sizing: border-box;
  padding: 5px 10px;
  border: 1px solid rgba(64, 54, 38, 0.62);
  border-radius: 3px;
  background: rgba(251, 248, 239, 0.94);
  color: var(--rp-ink-dark);
  box-shadow: 0 1px 3px rgba(53, 42, 26, 0.12);
  font-family: 'Noto Sans SC', 'Microsoft YaHei', sans-serif;
  font-size: 13px;
  font-weight: 600;
  line-height: 1;
  cursor: pointer;
  transition: background 0.2s ease, border-color 0.2s ease, box-shadow 0.2s ease;
}
.back-link:hover,
.archive-btn:hover {
  background: #fffdf7;
  border-color: var(--rp-gold);
  box-shadow: 0 2px 5px rgba(53, 42, 26, 0.16);
}
.back-link:focus-visible,
.archive-btn:focus-visible {
  outline: 2px solid var(--rp-gold);
  outline-offset: 2px;
}

.archive-btn {
  font-size: 12px;
}

.article-heading {
  position: relative;
  text-align: center;
  padding: 14px 120px 0;
}

.article-title {
  margin: 0;
  color: var(--rp-ink-dark);
  font-size: clamp(25px, 2.2vw, 32px);
  font-weight: 600;
  letter-spacing: 0.08em;
  line-height: 1.5;
}

.article-meta {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 14px;
  margin-top: 8px;
  color: var(--rp-ink-light);
  font-family: 'Noto Sans SC', 'Microsoft YaHei', sans-serif;
  font-size: 12px;
}

/* 报纸视觉印章 */
.newspaper-mark {
  position: absolute;
  right: 10px;
  bottom: 18px;
  width: 60px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid #bd5d52;
  color: #bd5d52;
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 12px;
  letter-spacing: 0.12em;
  background: rgba(251, 248, 239, 0.55);

  &::after {
    content: 'RENMIN RIBAO';
    position: absolute;
    top: calc(100% + 4px);
    left: 50%;
    transform: translateX(-50%);
    width: max-content;
    color: #a69b88;
    font-family: Arial, sans-serif;
    font-size: 6px;
    letter-spacing: 0.12em;
  }
}

/* ===== 主体两栏 ===== */
.article-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 270px;
  grid-template-rows: minmax(0, 1fr);
  gap: 18px;
  align-items: stretch;
  flex: 1;
  min-height: 0;
  margin-top: 14px;
}

/* ===== 正文纸张 ===== */
.article-paper {
  position: relative;
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  overflow: hidden;
  background: rgba(251, 248, 239, 0.985);
  border: 1px solid rgba(121, 101, 70, 0.14);
  border-radius: 3px;
  box-shadow: var(--rp-shadow);
}

.article-content {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 38px 48px 32px;
  color: var(--rp-ink);
  font-family: 'LXGW WenKai', '霞鹜文楷', 'STKaiti', 'KaiTi', serif;
  font-size: 18px;
  line-height: 2.08;
  letter-spacing: 0.025em;
}

.article-content ::v-deep p {
  margin: 0 0 1.45em;
  text-align: justify;
  text-indent: 2em;
}

/* 语义高亮：低饱和报纸划线（非荧光色块） */
.article-content ::v-deep span[class^='highlight-'] {
  border-radius: 3px;
  padding: 1px 4px;
}
.article-content ::v-deep .highlight-point { background: #eee4a5; }
.article-content ::v-deep .highlight-issue { background: #efd0a8; }
.article-content ::v-deep .highlight-evidence { background: #bddde7; }
.article-content ::v-deep .highlight-reason { background: #e9bfd0; }
.article-content ::v-deep .highlight-meaning { background: #d9c6e5; }
.article-content ::v-deep .highlight-quote { background: #c8e3b9; }
/* 加粗/下划线标记 */
.article-content ::v-deep .marker-bold { font-weight: 700; }
.article-content ::v-deep .marker-underline { text-decoration: underline; }
.article-content ::v-deep .marker-wavy {
  background-image: url("data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='20' height='5' viewBox='0 0 20 5'><path d='M0 2.5 C2.5 1 7.5 1 10 2.5 C12.5 4 17.5 4 20 2.5' fill='none' stroke='%23e53935' stroke-width='1.5'/></svg>");
  background-repeat: repeat-x;
  background-position: left bottom;
  background-size: 20px 5px;
  padding-bottom: 5px;
}

/* ===== 正文底部 ===== */
.article-footer {
  flex-shrink: 0;
  padding: 18px 48px 28px;
  border-top: 1px solid var(--rp-line);
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: var(--rp-ink-light);
  font-family: 'Noto Sans SC', 'Microsoft YaHei', sans-serif;
  font-size: 12px;

  a {
    color: var(--rp-gold);
    text-decoration: none;
  }
  a:hover { color: var(--rp-ink-dark); }
}

/* ===== 侧栏 ===== */
.sidebar {
  min-height: 0;
  overflow-y: auto;
  background: rgba(245, 240, 229, 0.985);
  border: 1px solid rgba(121, 101, 70, 0.14);
  border-radius: 3px;
  box-shadow: var(--rp-shadow);
}

.sidebar-section {
  padding: 22px 20px;
}
.sidebar-section + .sidebar-section {
  border-top: 1px solid var(--rp-line);
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0 0 16px;
  color: #4c453a;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.05em;
}
.section-title .icon { color: var(--rp-gold); font-family: sans-serif; font-size: 16px; }

/* 图例胶囊 */
.legend { display: flex; flex-wrap: wrap; gap: 7px; }
.legend-pill {
  font-size: 12px;
  padding: 5px 10px;
  border-radius: 999px;
  border: 1px solid rgba(150, 132, 95, 0.16);
}

/* 添加批注按钮 */
.annotation-button {
  width: 100%;
  height: 40px;
  margin-top: 18px;
  border: 1px solid #cfc4ae;
  border-radius: 3px;
  background: transparent;
  color: #756a59;
  cursor: pointer;
  font-family: 'Noto Sans SC', 'Microsoft YaHei', sans-serif;
  font-size: 13px;
  transition: background 0.2s ease, border-color 0.2s ease;
}
.annotation-button:hover { background: var(--rp-paper-deep); border-color: #b9a98d; }

/* 批注条目 */
.annot-item { padding: 13px 0; border-bottom: 1px dashed rgba(216, 206, 188, 0.8); }
.annot-item:last-child { border-bottom: none; }
.annot-item-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 6px; }
.annot-tag { font-size: 12px; padding: 3px 10px; border-radius: 999px; }
.annot-ops i { font-size: 14px; color: #9aa3b2; cursor: pointer; margin-left: 8px; }
.annot-ops i:hover { color: var(--rp-gold); }
.annot-content { font-size: 13px; line-height: 1.7; color: #333; }

/* 弹窗标签胶囊 */
.tag-pill { font-size: 12px; padding: 2px 8px; border-radius: 999px; }

/* ===== 浮动标记工具栏 ===== */
.mark-toolbar {
  position: fixed;
  transform: translate(-50%, -130%);
  display: flex;
  align-items: center;
  gap: 4px;
  background: #fff;
  border: 1px solid var(--rp-line);
  border-radius: 6px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
  padding: 6px 8px;
  z-index: 1000;
}
.tb-btn { border: none; background: transparent; cursor: pointer; font-size: 14px; padding: 4px 8px; border-radius: 4px; color: #333; }
.tb-btn:hover { background: var(--rp-paper-deep); }
.tb-color { width: 16px; height: 16px; border-radius: 3px; cursor: pointer; display: inline-block; border: 1px solid rgba(0, 0, 0, 0.08); }
.tb-clear { color: #b91c1c; font-size: 12px; }

/* ===== 移动端适配 ===== */
@media (max-width: 900px) {
  .renmin-article-page { height: auto; min-height: 100vh; overflow: visible; }
  .page { width: min(100% - 24px, 760px); height: auto; display: block; padding-top: 18px; }
  .article-layout { grid-template-columns: 1fr; grid-template-rows: auto; flex: none; align-items: start; }
  .article-paper { overflow: visible; }
  .article-content { flex: none; overflow: visible; }
  .sidebar { min-height: 0; overflow: visible; }
  .article-heading { padding-left: 50px; padding-right: 50px; }
  .newspaper-mark { display: none; }
}

@media (max-width: 600px) {
  .renmin-article-page { background-attachment: scroll; }
  .page { width: calc(100% - 14px); padding-bottom: 30px; }
  .article-title { font-size: 22px; letter-spacing: 0.04em; }
  .article-heading { padding-left: 8px; padding-right: 8px; }
  .article-content { padding: 28px 20px 40px; font-size: 15px; line-height: 2; }
  .article-footer { padding-left: 20px; padding-right: 20px; }
  .article-content ::v-deep p { text-align: left; }
  .sidebar-section { padding: 18px; }
}
</style>
