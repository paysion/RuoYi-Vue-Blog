<template>
  <div class="reader" :class="{ 'is-embedded': embedded }">
    <div class="detail-inner">
      <!-- 顶部：返回 + 居中标题 + 元信息 -->
      <header class="detail-header">
        <div class="header-top">
          <span class="back-link" @click="$emit('back')"><i class="el-icon-arrow-left"></i> {{ backLabel }}</span>
        </div>
        <div class="paper-heading">
          <h1 class="paper-title">{{ paper.title || '试卷不存在' }}</h1>
          <div class="paper-meta">
            <span v-if="paper.year" class="meta-tag">{{ paper.year }}</span>
            <span v-if="paper.province" class="meta-tag green">{{ paper.province }}</span>
            <span>来源：公开真题库</span>
          </div>
        </div>
      </header>

      <!-- 三栏：左 作答要求 / 中 材料 / 右 标记与批注 -->
      <main class="detail-layout">
        <!-- 左栏：作答要求（从整卷 HTML 自动识别切分） -->
        <aside class="col col-left">
          <div class="col-head">📝 作答要求</div>
          <div class="col-body">
            <div v-if="questionHtml" class="paper-content question-content" v-html="questionHtml"></div>
            <div v-else class="split-hint">未从本卷识别出「作答要求」小节，全文请在中间材料栏阅读。</div>
          </div>
        </aside>

        <!-- 中栏：材料（唯一滚动区） -->
        <section class="col col-mid">
          <div class="mid-toolbar">
            <div class="mid-tab" :class="{ on: midTab === 'paper' }" @click="midTab = 'paper'">试卷</div>
            <div class="mid-tab" :class="{ on: midTab === 'answer', disabled: !hasAnswer }"
                 @click="hasAnswer && (midTab = 'answer')">
              参考答案{{ hasAnswer ? '' : '（未收录）' }}
            </div>
          </div>
          <div v-loading="loading" class="col-body">
            <!-- 试卷：材料正文，支持划选标记 -->
            <div v-if="midTab === 'paper' && materialHtml"
                 ref="materialContent"
                 class="paper-content material-content"
                 v-html="materialHtml"
                 @mouseup="handleSelection"></div>

            <!-- 参考答案（answer_html 有数据时可用，当前数据源未收录） -->
            <div v-if="midTab === 'answer'" class="paper-content material-content">
              <template v-if="hasAnswer">
                <div v-html="answerContent"></div>
              </template>
              <el-empty v-else description="本卷暂无参考答案（数据源未收录，待后续补充）" :image-size="80" />
            </div>

            <el-empty v-if="!loading && !materialHtml && !questionHtml" description="试卷内容为空" :image-size="80" />
          </div>
          <div v-if="midTab === 'paper' && materialHtml" class="select-hint">✋ 划选文字可添加标记{{ hasToken ? '' : '（登录后可保存）' }}</div>
        </section>

        <!-- 右栏：标记 + 批注（原位内联编辑，登录后可保存） -->
        <aside class="col col-right">
          <div class="col-head"><span class="icon">◇</span> 标记与批注</div>
          <div class="col-body">
            <!-- 已划的标记：给出清单，便于回看自己标了哪些句子 -->
            <div v-if="markers.length" class="mk-block">
              <div class="annot-section-title"><span class="icon">▤</span> 标记（{{ markers.length }}）</div>
              <div v-for="m in markers" :key="m.id" class="mk-item">
                <span class="mk-dot" :class="m.markType"></span>
                <span class="mk-text">{{ m.selectedText }}</span>
                <i class="el-icon-delete mk-del" title="删除标记" @click="removeMarker(m)"></i>
              </div>
            </div>

            <!-- 添加批注：按钮原位展开编辑框，不打断阅读 -->
            <div v-if="editor.visible && !editor.id" class="annot-editor">
              <el-input ref="editorInput" type="textarea" v-model="editor.content" :autosize="{ minRows: 4, maxRows: 12 }"
                        :maxlength="1000" show-word-limit aria-label="批注内容" placeholder="输入批注内容…" />
              <div class="annot-editor-ops">
                <el-button size="mini" @click="cancelEdit">取消</el-button>
                <el-button size="mini" type="primary" @click="saveAnnotation">保存</el-button>
              </div>
            </div>
            <button v-else type="button" class="annot-add" @click="openAdd">＋ 添加批注</button>

            <div class="annot-section-title"><span class="icon">▤</span> 批注列表</div>
            <div v-for="(a, i) in annotations" :key="a.id" class="annot-item">
              <div class="annot-item-head">
                <span class="annot-ops">
                  <i class="el-icon-top" title="上移" aria-label="上移" @click="move(i, -1)"></i>
                  <i class="el-icon-bottom" title="下移" aria-label="下移" @click="move(i, 1)"></i>
                  <i class="el-icon-edit" title="编辑" aria-label="编辑" @click="openEdit(a)"></i>
                  <i class="el-icon-delete" title="删除" aria-label="删除" @click="remove(a)"></i>
                </span>
              </div>
              <!-- 编辑态：内容原地变为编辑框 -->
              <div v-if="editor.visible && editor.id === a.id" class="annot-editor">
                <el-input ref="editorInput" type="textarea" v-model="editor.content" :autosize="{ minRows: 4, maxRows: 12 }"
                        :maxlength="1000" show-word-limit aria-label="批注内容" placeholder="输入批注内容…" />
                <div class="annot-editor-ops">
                  <el-button size="mini" @click="cancelEdit">取消</el-button>
                  <el-button size="mini" type="primary" @click="saveAnnotation">保存</el-button>
                </div>
              </div>
              <div v-else class="annot-content">{{ a.content }}</div>
            </div>
            <el-empty v-if="annotations.length === 0" :description="hasToken ? '暂无批注' : '登录后可添加批注'" :image-size="60" />
          </div>
        </aside>
      </main>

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
import { getPaper, listMarkers, addMarker, delMarker, listAnnotations, addAnnotation, updateAnnotation, delAnnotation } from '@/api/blog_shenlun/paper'
import { getSelectionOffsets, applyMarkers } from '@/utils/textMarker'
import 'lxgw-wenkai-webfont/lxgwwenkai-regular.css'
import 'lxgw-wenkai-webfont/lxgwwenkai-bold.css'

/**
 * 申论真题三栏阅读器（作答要求 / 材料 / 标记与批注）
 *
 * 从 ShenlunPaperDetail.vue 抽出来的复用组件，两个入口：
 *   - 独立页 /blog/shenlun/papers/:paperId（外层薄壳传入 paperId，外观与抽取前完全一致）
 *   - 工作台「真题精读」内嵌（embedded=true，配色由蓝切青瓷绿，高度由 100vh 改 100%）
 *
 * 抽取时必须改掉两处隐患：
 *   1) 原来 watch 的是**整个 $route 对象** —— 任何 query/hash 变化都会重载整卷 HTML 并重渲染。
 *      嵌套路由后 URL 一带 query 就会疯狂重载，所以改成 watch paperId。
 *   2) 原来返回是 $router.push 死路径，改成 emit('back') 交给调用方决定去哪。
 *
 * 强调色用 CSS 变量承载：默认仍是原来的 #4f6ef2，独立页外观零变化；
 * 内嵌到青瓷墨色的工作台里时切成 #4A7C74，避免蓝色成为刺眼的异物。
 * 底色与字体（纸感 + 文楷）保持不动 —— 那是长时间阅读的有意设计。
 */
export default {
  name: 'ShenlunReader',
  props: {
    /** 申论真题卷ID */
    paperId: { type: [String, Number], default: null },
    /** 是否内嵌在工作台里（影响高度与强调色） */
    embedded: { type: Boolean, default: false },
    /** 返回链接文案 */
    backLabel: { type: String, default: '返回往年真题' }
  },
  data() {
    return {
      paper: {},
      loading: false,
      materialHtml: '',   // 中栏：材料部分（自动切分）
      questionHtml: '',   // 左栏：作答要求部分（自动切分）
      midTab: 'paper',    // 中栏 tab：paper 试卷 / answer 参考答案
      markers: [],
      annotations: [],
      toolbar: { show: false, x: 0, y: 0, start: null, end: null, text: '' },
      // 批注内联编辑器：visible 开启；id 为空表示新增，否则为编辑对应条目
      editor: { visible: false, id: null, articleId: null, content: '', sortOrder: 0 },
      // 图例：6 类语义标签（与人民时评一致）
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
    hasToken() {
      return !!this.$store.state.user.token
    },
    hasAnswer() {
      return !!(this.paper.answerHtml && this.paper.answerHtml.trim())
    },
    answerContent() {
      return DOMPurify.sanitize(this.paper.answerHtml || '', { USE_PROFILES: { html: true } })
    }
  },
  watch: {
    // 只盯 paperId。原来盯整个 $route，会在 URL 任何变化时重载整卷
    paperId: {
      immediate: true,
      handler(val) {
        if (val) {
          this.load()
        }
      }
    }
  },
  methods: {
    async load() {
      const id = this.paperId
      if (!id) return
      this.loading = true
      this.midTab = 'paper'
      this.cancelEdit()
      try {
        const res = await getPaper(id)
        if (res.code === 200 || res.code === 0) {
          this.paper = res.data || {}
          this.useSplitFields()
          this.loadMarkers()
          this.loadAnnotations()
        } else {
          this.paper = {}
        }
      } catch (e) {
        console.error('加载申论真题详情失败:', e)
        this.paper = {}
      } finally {
        this.loading = false
      }
    },

    // ===== 渲染服务端清洗好的切分字段（material_html / question_html，爬虫入库时生成） =====
    // 说明：两个字段皆空（如未跑 reclean 的旧数据）时兜底整卷放中栏，不影响阅读。
    useSplitFields() {
      this.materialHtml = ''
      this.questionHtml = ''
      const sanitize = h => DOMPurify.sanitize(h || '', { USE_PROFILES: { html: true } })
      if (this.paper.materialHtml && this.paper.materialHtml.trim()) {
        this.materialHtml = sanitize(this.paper.materialHtml)
      }
      if (this.paper.questionHtml && this.paper.questionHtml.trim()) {
        this.questionHtml = sanitize(this.paper.questionHtml)
      }
      if (!this.materialHtml && !this.questionHtml) {
        this.materialHtml = sanitize(this.paper.contentHtml)
      }
      this.$nextTick(() => this.renderMarkers())
    },

    // ===== 登录守卫：未登录可看可划选，保存时直接弹登录框 =====
    // 弹窗不离开当前页，划选文本与已写的批注草稿都不会丢，登录后重新点保存即可
    requireLogin() {
      if (this.hasToken) return true
      this.$store.dispatch('blogLogin/open')
      return false
    },

    // ===== 正文标记（仅中栏材料区） =====
    handleSelection() {
      const sel = window.getSelection()
      const container = this.$refs.materialContent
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
    async applyMark(markType) {
      if (!this.requireLogin()) { this.toolbar.show = false; return }
      const off = this.toolbar
      if (!off || off.start == null) return
      const data = { articleId: this.paper.id, markType, startOffset: off.start, endOffset: off.end, selectedText: off.text }
      try {
        const res = await addMarker(data)
        if (res.code === 200 || res.code === 0) {
          this.markers.push(res.data)
          this.toolbar.show = false
          this.renderMarkers()
        }
      } catch (e) { console.error('添加标记失败', e) }
    },
    async clearMarks() {
      if (!this.requireLogin()) { this.toolbar.show = false; return }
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
    // 从右栏标记清单里删一条
    async removeMarker(m) {
      if (!this.requireLogin()) return
      try {
        await delMarker(m.id)
        this.markers = this.markers.filter(x => x.id !== m.id)
        this.renderMarkers()
      } catch (e) { console.error('删除标记失败', e) }
    },
    renderMarkers() {
      this.$nextTick(() => {
        const container = this.$refs.materialContent
        if (!container) return
        container.innerHTML = this.materialHtml
        applyMarkers(container, this.markers)
      })
    },
    async loadMarkers() {
      this.markers = []
      if (!this.hasToken) return
      try {
        const res = await listMarkers(this.paper.id)
        this.markers = (res.data || []).filter(Boolean)
        this.renderMarkers()
      } catch (e) { this.markers = [] }
    },

    // ===== 批注 =====
    async loadAnnotations() {
      this.annotations = []
      if (!this.hasToken) return
      try {
        const res = await listAnnotations(this.paper.id)
        this.annotations = (res.data || []).filter(Boolean)
      } catch (e) { this.annotations = [] }
    },
    // 打开新增：按钮原位展开编辑框（tag 固定 'point'，满足数据库非空约束，前端不再展示标签）
    openAdd() {
      if (!this.requireLogin()) return
      this.editor = { visible: true, id: null, articleId: this.paper.id, content: '', sortOrder: this.annotations.length }
      this.focusEditor()
    },
    // 打开编辑：对应条目内容原地变为编辑框
    openEdit(a) {
      this.editor = { visible: true, id: a.id, articleId: a.articleId, content: a.content, sortOrder: a.sortOrder }
      this.focusEditor()
    },
    focusEditor() {
      this.$nextTick(() => {
        const el = this.$refs.editorInput
        const input = Array.isArray(el) ? el[0] : el
        if (input && input.focus) input.focus()
      })
    },
    cancelEdit() {
      this.editor = { visible: false, id: null, articleId: null, content: '', sortOrder: 0 }
    },
    async saveAnnotation() {
      const f = this.editor
      if (!f.content || !f.content.trim()) { this.$message.warning('内容不能为空'); return }
      try {
        if (f.id) {
          await updateAnnotation({ id: f.id, content: f.content, sortOrder: f.sortOrder })
        } else {
          await addAnnotation({ articleId: f.articleId, tag: 'point', content: f.content, sortOrder: f.sortOrder })
        }
        this.cancelEdit()
        await this.loadAnnotations()
      } catch (e) { console.error('保存批注失败', e) }
    },
    async remove(a) {
      try {
        await this.$confirm('确定删除该批注？', '提示', { type: 'warning' })
      } catch (e) { return }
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
// 强调色由变量承载：默认沿用原来的蓝，内嵌到工作台时被覆写为青瓷绿。
// 底色 / 字体不动 —— 纸感 + 文楷是长时间阅读的有意设计。
.reader {
  --reader-accent: #4f6ef2;
  --reader-accent-soft: rgba(79, 110, 242, 0.08);
  --reader-accent-line: rgba(79, 110, 242, 0.4);
  width: 100%;
  height: 100vh;
  overflow: hidden;           // 整页无滚动条，滚动在各栏内部
  background: #F5F5F7;
  color: #2b2b2f;

  // 内嵌：高度交出去（父级是 flex 列容器），强调色换青瓷绿
  &.is-embedded {
    --reader-accent: #4A7C74;
    --reader-accent-soft: rgba(74, 124, 116, 0.10);
    --reader-accent-line: rgba(74, 124, 116, 0.4);
    height: 100%;
    min-height: 0;
    background: transparent;
  }
}

.detail-inner {
  width: min(1600px, 100%);   // 阅读区居中限宽，宽屏两侧留白
  height: 100%;
  margin: 0 auto;
  padding: 24px 24px 20px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
}

.reader.is-embedded .detail-inner {
  width: 100%;
  padding: 16px 18px 14px;
}

/* ===== 顶部标题区 ===== */
.detail-header {
  flex-shrink: 0;
  margin-bottom: 16px;
}

.header-top { min-height: 24px; }

.back-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #86868b;
  font-size: 14px;
  cursor: pointer;
  transition: color 0.2s ease;
  &:hover { color: var(--reader-accent); }
}

.paper-heading { text-align: center; }

.paper-title {
  margin: 6px 0 10px;
  font-size: 24px;
  font-weight: 600;
  line-height: 1.5;
  color: #2b2b2f;
  font-family: 'LXGW WenKai', 'STKaiti', 'KaiTi', serif;
}

.paper-meta {
  display: flex;
  justify-content: center;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  font-size: 13px;
  color: #86868b;

  .meta-tag {
    font-size: 12px;
    padding: 3px 10px;
    border-radius: 999px;
    background: var(--reader-accent-soft);
    color: var(--reader-accent);
    &.green { background: rgba(52, 168, 83, 0.10); color: #2f9e52; }
  }
}

/* ===== 三栏布局：左右定宽，中栏弹性；各栏独立滚动 ===== */
.detail-layout {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 280px minmax(0, 1fr) 320px;
  gap: 16px;
  align-items: stretch;
}

.col {
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(14px);
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 16px;
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.06);
}

.col-head {
  flex-shrink: 0;
  padding: 14px 20px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.05em;
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
  display: flex;
  align-items: center;
  gap: 8px;
  .icon { color: var(--reader-accent); font-family: sans-serif; font-size: 16px; }
}

.col-body {
  flex: 1;
  min-height: 0;
  padding: 0 20px 0 18px;
  overflow-y: auto;

  &::-webkit-scrollbar { width: 6px; }
  &::-webkit-scrollbar-thumb { background: rgba(0, 0, 0, 0.14); border-radius: 3px; }
  &::-webkit-scrollbar-track { background: transparent; }
}

.split-hint {
  color: #86868b;
  font-size: 13px;
  line-height: 1.8;
  padding: 12px;
  background: var(--reader-accent-soft);
  border-radius: 8px;
}

/* 中栏工具条：试卷 / 参考答案 tab */
.mid-toolbar {
  flex-shrink: 0;
  padding: 10px 20px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
  display: flex;
  align-items: center;
  gap: 10px;
}

.mid-tab {
  padding: 7px 18px;
  border-radius: 10px;
  font-size: 14px;
  cursor: pointer;
  color: #86868b;
  border: 1px solid transparent;
  transition: all 0.15s;

  &.on { color: var(--reader-accent); background: var(--reader-accent-soft); font-weight: 600; }
  &.disabled { color: #b9b9be; cursor: not-allowed; }
}

.select-hint {
  margin-top: 14px;
  padding: 8px 12px;
  border-radius: 8px;
  background: var(--reader-accent-soft);
  color: #86868b;
  font-size: 12.5px;
}

/* 试卷内容（材料 + 作答要求通用）：整卷 HTML 渲染与图片自适应 */
.paper-content {
  font-size: 18px;
  line-height: 2.05;
  color: #2b2b2f;
  font-family: 'LXGW WenKai', 'STKaiti', 'KaiTi', serif;

  ::v-deep p { margin: 0 0 1.2em; text-align: justify; text-indent: 2em; }
  ::v-deep img { max-width: 100%; height: auto; }
  ::v-deep table { max-width: 100%; border-collapse: collapse; }
  ::v-deep td, ::v-deep th { border: 1px solid #d8d8dd; padding: 4px 8px; }
  // gkzhenti 行测式题号布局保底（左题号右题干）
  ::v-deep .left { flex-shrink: 0; font-weight: 600; }
  ::v-deep .right { flex: 1; min-width: 0; }
}

.material-content {
  max-width: 880px;   // 正文行宽上限，宽屏栏内居中
  margin: 0 auto;
}

.question-content {
  font-size: 14px;
  line-height: 1.9;

  ::v-deep p { text-indent: 0; }
  ::v-deep img { display: none; }   // 作答要求栏不放图表
}

/* 语义高亮与标记样式（与人民时评一致） */
.material-content ::v-deep span[class^='highlight-'] { border-radius: 3px; padding: 1px 4px; }
.material-content ::v-deep .highlight-point { background: #eee4a5; }
.material-content ::v-deep .highlight-issue { background: #efd0a8; }
.material-content ::v-deep .highlight-evidence { background: #bddde7; }
.material-content ::v-deep .highlight-reason { background: #e9bfd0; }
.material-content ::v-deep .highlight-meaning { background: #d9c6e5; }
.material-content ::v-deep .highlight-quote { background: #c8e3b9; }
.material-content ::v-deep .marker-bold { font-weight: 700; }
.material-content ::v-deep .marker-underline { text-decoration: underline; }
.material-content ::v-deep .marker-wavy {
  background-image: url("data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='20' height='5' viewBox='0 0 20 5'><path d='M0 2.5 C2.5 1 7.5 1 10 2.5 C12.5 4 17.5 4 20 2.5' fill='none' stroke='%23e53935' stroke-width='1.5'/></svg>");
  background-repeat: repeat-x;
  background-position: left bottom;
  background-size: 20px 5px;
  padding-bottom: 5px;
}

/* ===== 右栏：标记清单 + 批注 ===== */
.mk-block { margin-top: 12px; }
.mk-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 8px 4px;
  border-bottom: 1px dashed rgba(0, 0, 0, 0.06);
  font-size: 13px;
  line-height: 1.7;
  .mk-dot {
    width: 9px;
    height: 9px;
    border-radius: 3px;
    flex-shrink: 0;
    margin-top: 5px;
    background: #eee4a5;
    &.issue { background: #efd0a8; }
    &.evidence { background: #bddde7; }
    &.reason { background: #e9bfd0; }
    &.meaning { background: #d9c6e5; }
    &.quote { background: #c8e3b9; }
    &.bold, &.underline, &.wavy { background: #c9ccd4; }
  }
  .mk-text { flex: 1; min-width: 0; color: #3a3a40; word-break: break-word; }
  .mk-del {
    color: #b9b9be;
    cursor: pointer;
    flex-shrink: 0;
    padding: 2px;
    &:hover { color: #b91c1c; }
  }
}

.annot-add {
  width: 100%;
  height: 38px;
  margin-top: 14px;
  border: 1px dashed var(--reader-accent-line);
  border-radius: 10px;
  background: transparent;
  color: var(--reader-accent);
  cursor: pointer;
  font-size: 13px;
  transition: background 0.2s ease, border-color 0.2s ease;
  &:hover {
    background: var(--reader-accent-soft);
    border-color: var(--reader-accent);
  }
}

/* 内联编辑卡片：新增时占按钮原位，编辑时替换条目内容 */
.annot-editor {
  padding: 10px 12px 12px;
  margin-top: 14px;
  border: 1px solid var(--reader-accent-line);
  border-radius: 10px;
  background: var(--reader-accent-soft);
  box-shadow: 0 2px 8px rgba(79, 110, 242, 0.06);
  &:focus-within {
    border-color: var(--reader-accent);
    box-shadow: 0 0 0 2px rgba(79, 110, 242, 0.15);
  }
}

.annot-editor ::v-deep .el-textarea__inner {
  border: none;
  background: transparent;
  padding: 6px 8px 20px;   // 底部留出字数统计空间，避免文字与计数重叠
  font-size: 13px;
  line-height: 1.7;
  color: #444;
  // 焦点态由外层卡片的 :focus-within 呈现，替代内层 outline；高度交给 autosize，不再手调 resize
  &:focus { outline: none; }
}

/* 字数统计：去掉 Element 默认白底，融入浅色卡片 */
.annot-editor ::v-deep .el-input__count {
  background: transparent;
  color: #a0a3ab;
  &.is-outside { box-shadow: none; }
}

.annot-editor-ops {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 8px;
}

.annot-section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 22px 0 4px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.05em;
  .icon { color: var(--reader-accent); font-family: sans-serif; font-size: 16px; }
}

.annot-item {
  padding: 12px 8px;
  margin: 0 -8px;
  border-bottom: 1px dashed rgba(0, 0, 0, 0.06);
  border-radius: 8px;
  transition: background 0.15s ease;
  &:hover { background: var(--reader-accent-soft); }
  &:last-child { border-bottom: none; }
}

.annot-item-head {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  margin-bottom: 4px;
}

.annot-ops i {
  font-size: 14px;
  color: #b9b9be;
  cursor: pointer;
  margin-left: 4px;
  padding: 3px;
  border-radius: 6px;
  transition: color 0.15s ease, background 0.15s ease;
  &:hover { color: var(--reader-accent); background: var(--reader-accent-soft); }
  &.el-icon-delete:hover { color: #b91c1c; background: rgba(185, 28, 28, 0.08); }
}

.annot-content {
  font-size: 13.5px;
  line-height: 1.75;
  color: #3a3a40;
  white-space: pre-wrap;   // 保留批注中的段落换行与空格
  word-break: break-word;
}

/* 编辑态卡片在条目内时去掉多余上边距与负边距影响 */
.annot-item .annot-editor { margin-top: 0; }

/* ===== 浮动标记工具栏 ===== */
.mark-toolbar {
  position: fixed;
  transform: translate(-50%, -130%);
  display: flex;
  align-items: center;
  gap: 4px;
  background: #fff;
  border: 1px solid rgba(0, 0, 0, 0.08);
  border-radius: 6px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
  padding: 6px 8px;
  z-index: 1000;
}

.tb-btn {
  border: none;
  background: transparent;
  cursor: pointer;
  font-size: 14px;
  padding: 4px 8px;
  border-radius: 4px;
  color: #333;
  &:hover { background: var(--reader-accent-soft); }
}

.tb-color {
  width: 16px;
  height: 16px;
  border-radius: 3px;
  cursor: pointer;
  display: inline-block;
  border: 1px solid rgba(0, 0, 0, 0.08);
}

.tb-clear { color: #b91c1c; font-size: 12px; }

/* ===== 移动端回退：单列纵向滚动 ===== */
@media (max-width: 1000px) {
  .reader { height: auto; min-height: 100vh; overflow: visible; }
  .reader.is-embedded { min-height: 0; }
  .detail-inner { height: auto; }
  .detail-layout { grid-template-columns: 1fr; }
  .col { overflow: visible; }
  .col-body { overflow: visible; max-height: none; }
}
</style>
