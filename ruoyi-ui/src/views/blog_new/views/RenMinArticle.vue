<template>
  <div class="renmin-article-page" :style="{ backgroundImage: `url(${bgImg})` }">
    <div class="renmin-article-inner">
    <!-- 返回列表 + 归档操作 -->
    <div class="back-row">
      <span class="back-btn" @click="goBack"><i class="el-icon-arrow-left"></i> 返回列表</span>
      <button v-if="article.id" type="button" class="ops-btn" @click="toggleArchive">
        <i :class="article.archived === '1' ? 'el-icon-folder-remove' : 'el-icon-folder-add'"></i>
        <span>{{ article.archived === '1' ? '取消归档' : '归档' }}</span>
      </button>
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
          <article class="article-content" ref="articleContent" v-html="sanitizedContent" @mouseup="handleSelection"></article>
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

        <!-- 添加批注 -->
        <el-button class="annot-add" size="small" icon="el-icon-plus" @click="openAdd">添加批注</el-button>

        <!-- 批注条目列表 -->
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
      </aside>
    </div>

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
import bgImg from '@/views/blog_new/img/article_bg_04.png'
// 霞鹜文楷 web 字体（常规 + 加粗，unicode-range 按需加载）
import 'lxgw-wenkai-webfont/lxgwwenkai-regular.css'
import 'lxgw-wenkai-webfont/lxgwwenkai-bold.css'

export default {
  name: 'RenMinArticle',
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
      // 图例：6 类语义标签（浅色胶囊）
      legend: [
        { label: '论点', cls: 'point', bg: '#fff176', color: '#8d6e00' },
        { label: '背景/问题', cls: 'issue', bg: '#ffcc80', color: '#e65100' },
        { label: '论据', cls: 'evidence', bg: '#81d4fa', color: '#0277bd' },
        { label: '原因', cls: 'reason', bg: '#f48fb1', color: '#c2185b' },
        { label: '意义', cls: 'meaning', bg: '#ce93d8', color: '#7b1fa2' },
        { label: '金句', cls: 'quote', bg: '#cdffb3', color: '#2e7d32' }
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
.renmin-article-page { width: 100%; height: 100vh; overflow: hidden; background-color: #fff; background-size: cover; background-position: center; background-repeat: no-repeat; background-attachment: fixed; }
.renmin-article-inner { max-width: 1200px; margin: 0 auto; height: 100%; overflow: hidden; box-sizing: border-box; padding: 32px 16px 24px; display: flex; flex-direction: column; }

/* 返回列表 */
.back-row { margin-bottom: 12px; display: flex; align-items: center; justify-content: space-between; }
.back-btn { display: inline-flex; align-items: center; gap: 4px; font-size: 14px; color: #8a5a00; cursor: pointer; }
.back-btn:hover { color: #1a1a1a; }
.ops-btn {
  display: inline-flex; align-items: center; gap: 4px;
  background: #faf6ee; border: 1px solid #d8cfb8; border-radius: 4px;
  padding: 3px 10px; font-size: 13px; line-height: 1; font-family: inherit;
  color: #8a8370; cursor: pointer; transition: background .2s, color .2s, border-color .2s;
}
.ops-btn:hover { border-color: #8a5a00; color: #1a1a1a; }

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
.article-layout { display: flex; align-items: stretch; flex: 1; min-height: 0; }
.article-content-col { width: 70%; background: #f5efe0; padding: 28px 32px; border-right: 1px solid #e0d8c8; box-sizing: border-box; overflow-y: auto; height: 100%; }
.annotation-col { width: 30%; background: #fff; padding: 20px 18px; box-sizing: border-box; overflow-y: auto; height: 100%; }

/* ===== 左栏正文 ===== */
.article-content { font-family: 'LXGW WenKai', '霞鹜文楷', 'STKaiti', 'KaiTi', serif; font-size: 17px; line-height: 1.8; color: #1a1a1a; }
.article-content ::v-deep p { margin: 0 0 18px; }

/* 语义高亮类：荧光笔效果 */
.article-content ::v-deep span[class^='highlight-'] { border-radius: 3px; padding: 1px 5px; }
.article-content ::v-deep .highlight-point { background: #fff176; }
.article-content ::v-deep .highlight-issue { background: #ffcc80; }
.article-content ::v-deep .highlight-evidence { background: #81d4fa; }
.article-content ::v-deep .highlight-reason { background: #f48fb1; }
.article-content ::v-deep .highlight-meaning { background: #ce93d8; }
.article-content ::v-deep .highlight-quote { background: #cdffb3; }
/* 加粗/下划线标记 */
.article-content ::v-deep .marker-bold { font-weight: 700; }
.article-content ::v-deep .marker-underline { text-decoration: underline; }
.article-content ::v-deep .marker-wavy { background-image: url("data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='20' height='5' viewBox='0 0 20 5'><path d='M0 2.5 C2.5 1 7.5 1 10 2.5 C12.5 4 17.5 4 20 2.5' fill='none' stroke='%23e53935' stroke-width='1.5'/></svg>"); background-repeat: repeat-x; background-position: left bottom; background-size: 20px 5px; padding-bottom: 5px; }

/* ===== 浮动标记工具栏 ===== */
.mark-toolbar { position: fixed; transform: translate(-50%, -130%); display: flex; align-items: center; gap: 4px;
  background: #fff; border: 1px solid #e0d8c8; border-radius: 6px; box-shadow: 0 4px 16px rgba(0,0,0,.12);
  padding: 6px 8px; z-index: 1000; }
.tb-btn { border: none; background: transparent; cursor: pointer; font-size: 14px; padding: 4px 8px; border-radius: 4px; color: #333; }
.tb-btn:hover { background: #f0e9d6; }
.tb-color { width: 16px; height: 16px; border-radius: 3px; cursor: pointer; display: inline-block; border: 1px solid rgba(0,0,0,.08); }
.tb-clear { color: #b91c1c; font-size: 12px; }

/* ===== 右栏批注 ===== */
.legend { display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 20px; }
.legend-pill { font-size: 12px; padding: 3px 10px; border-radius: 12px; line-height: 1.6; }

.annot-add { width: 100%; margin-bottom: 12px; }
.annot-item { padding: 12px 0; border-bottom: 1px dashed #e5e7eb; }
.annot-item:last-child { border-bottom: none; }
.annot-item-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 6px; }
.annot-tag { font-size: 12px; padding: 2px 10px; border-radius: 12px; }
.annot-ops i { font-size: 14px; color: #9aa3b2; cursor: pointer; margin-left: 8px; }
.annot-ops i:hover { color: #8a5a00; }
.annot-content { font-size: 13px; line-height: 1.7; color: #333; }
.tag-pill { font-size: 12px; padding: 2px 8px; border-radius: 12px; }

@media (max-width: 768px) {
  .renmin-article-page { height: auto; min-height: 100vh; overflow: visible; }
  .renmin-article-inner { height: auto; overflow: visible; }
  .article-layout { flex-direction: column; flex: none; }
  .article-content-col { width: 100%; border-right: none; height: auto; overflow: visible; }
  .annotation-col { width: 100%; height: auto; overflow: visible; }
}
</style>
