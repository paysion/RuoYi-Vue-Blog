<template>
  <div class="xz-detail-page">
    <div class="detail-inner">
      <!-- 顶部：返回 + 标题 + 元信息 -->
      <header class="detail-header">
        <div class="header-top">
          <span class="back-link" @click="goBack"><i class="el-icon-arrow-left"></i> 返回往年真题</span>
        </div>
        <div class="paper-heading">
          <h1 class="paper-title">{{ paper.title || '试卷不存在' }}</h1>
          <div class="paper-meta">
            <span v-if="paper.year" class="meta-tag">{{ paper.year }}</span>
            <span class="meta-tag green">行测</span>
            <span>共 <b>{{ totalCount }}</b> 题</span>
          </div>
        </div>
      </header>

      <!-- 三栏：左 题目模块 / 中 题目 / 右 批注 -->
      <main class="detail-layout">
        <!-- 左栏：题目模块（点击跳转到该模块第一题） -->
        <aside class="col col-left">
          <div class="col-head">📚 题目模块</div>
          <div class="col-body">
            <div v-for="m in moduleNav" :key="m.name" class="module-item"
                 :class="{ active: m.name === activeModule }"
                 @click="jumpToModule(m.name)">
              <span class="module-name">{{ m.name }}</span>
              <span class="module-count">{{ m.count }}</span>
            </div>
            <div v-if="moduleNav.length === 0" class="module-empty">本卷暂无模块</div>
          </div>
        </aside>

        <!-- 中栏：题目卡片列表（按卷内题号顺序竖向渲染，唯一滚动区之一） -->
        <section class="col col-mid">
          <div v-loading="loading" class="col-body">
            <div class="question-list">
              <div v-for="(q, idx) in displayQuestions" :key="q.id" :id="'q-' + q.id" class="question-card">
                <!-- 资料分析材料：同一材料只在其首题前渲染一次 -->
                <div v-if="q.showMaterial" class="material-block">
                  <div class="material-title">📄 {{ q.materialTitle }}</div>
                  <div class="material-content" v-html="q.materialHtml"></div>
                </div>

                <div class="q-head">
                  <span class="q-no">{{ q.seq != null ? '第 ' + q.seq + ' 题' : '第 ' + (idx + 1) + ' 题' }}</span>
                  <span v-if="q.moduleName" class="q-module">{{ q.moduleName }}</span>
                </div>

                <div class="q-stem" v-html="q.stemHtml"></div>

                <div v-if="q.optionsList.length" class="q-options">
                  <div v-for="opt in q.optionsList" :key="opt.letter" class="q-option">
                    <span class="opt-letter">{{ opt.letter }}</span>
                    <span class="opt-text" v-html="opt.textHtml"></span>
                  </div>
                </div>

                <!-- 答案默认隐藏，点击「查看答案」展开（阅卷定位：先做题后对答案） -->
                <div class="answer-toggle" @click="toggleAnswer(q.id)">
                  <i class="el-icon-view"></i> {{ revealed[q.id] ? '收起答案' : '查看答案' }}
                </div>
                <transition name="reveal-fade">
                  <div v-if="revealed[q.id]" class="answer-panel">
                    <div class="q-answer">
                      <span class="a-label">答案</span>
                      <span class="a-value">{{ q.answer }}</span>
                    </div>
                    <div v-if="q.analysis && q.analysis.trim()" class="q-analysis">
                      <span class="a-label">解析</span>
                      <span class="a-text" v-html="q.analysisHtml"></span>
                    </div>
                  </div>
                </transition>
              </div>
            </div>

            <!-- 空状态 -->
            <div v-if="!loading && totalCount === 0" class="empty-state">
              <i class="el-icon-document empty-icon"></i>
              <div class="empty-title">本卷暂无题目</div>
              <div class="empty-tip">可登录后到 工作台 → 真题爬取 触发同步</div>
            </div>
          </div>
        </section>

        <!-- 右栏：批注（整卷级，登录后保存，复用人民时评批注存储） -->
        <aside class="col col-right">
          <div class="col-head"><span class="icon">◇</span> 批注标签</div>
          <div class="col-body">
            <div class="legend">
              <span v-for="l in legend" :key="l.cls" class="legend-pill" :style="{ background: l.bg, color: l.color }">
                {{ l.label }}
              </span>
            </div>
            <button type="button" class="annot-add" @click="openAdd">＋ 添加批注</button>

            <div class="annot-section-title"><span class="icon">▤</span> 批注列表</div>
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
            <el-empty v-if="annotations.length === 0" :description="hasToken ? '暂无批注' : '登录后可添加批注'" :image-size="60" />
          </div>
        </aside>
      </main>

      <!-- 添加/编辑批注弹窗 -->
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
    </div>

    <!-- 底部模块导航（仅移动端显示，点击/上拉展开，点击模块跳转对应题目） -->
    <div v-if="moduleNav.length" class="module-sheet" :class="{ open: sheetOpen }">
      <div class="sheet-handle" @pointerdown="onHandlePointerDown">
        <span class="handle-bar"></span>
        <span class="handle-text">{{ activeModule }} · 共 {{ totalCount }} 题 / {{ moduleNav.length }} 模块</span>
        <i class="el-icon-arrow-up handle-arrow" :class="{ 'arrow-open': sheetOpen }"></i>
      </div>
      <div class="sheet-panel">
        <div class="sheet-title">模块导航</div>
        <div class="module-chips">
          <div v-for="m in moduleNav" :key="m.name" class="module-chip"
               :class="{ active: m.name === activeModule }"
               @click="jumpToModule(m.name)">
            <span class="chip-name">{{ m.name }}</span>
            <span class="chip-count">{{ m.count }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import DOMPurify from 'dompurify'
import { getPaperQuestions, listAnnotations, addAnnotation, updateAnnotation, delAnnotation } from '@/api/blog_xingce/paper'

// HTML 净化：题干/选项/材料/解析均为服务端已清洗的 HTML，仍多一层兜底防注入
function sanitize(h) {
  return DOMPurify.sanitize(h || '', { USE_PROFILES: { html: true } })
}

// 解析选项 JSON 数组 -> [{ letter, textHtml }]；若原文已带「A.」前缀则去掉，避免双字母
function parseOptions(optionsStr) {
  let arr = []
  try {
    arr = JSON.parse(optionsStr || '[]')
  } catch (e) {
    arr = []
  }
  if (!Array.isArray(arr)) arr = []
  const letters = ['A', 'B', 'C', 'D', 'E', 'F', 'G', 'H']
  return arr.map((text, i) => {
    const s = String(text == null ? '' : text)
    const m = s.match(/^([A-H])[\.、．]\s*/i)
    const letter = m ? m[1].toUpperCase() : (letters[i] || String(i + 1))
    const body = m ? s.slice(m[0].length) : s
    return { letter, textHtml: sanitize(body) }
  })
}

export default {
  name: 'XingceZhentiDetail',
  data() {
    return {
      paper: {},
      questions: [],
      loading: false,
      revealed: {},      // 按题 id 记录「答案/解析」是否展开（默认隐藏）
      sheetOpen: false,  // 底部模块导航抽屉是否展开（仅移动端）
      activeModule: '',  // 当前定位的模块名（导航高亮 + 把手文案）
      // ===== 批注（整卷级，登录后保存） =====
      annotations: [],
      dialogVisible: false,
      form: { id: null, articleId: null, tag: 'mistake', content: '', sortOrder: 0 },
      // 图例：行测 4 类语义标签
      legend: [
        { label: '易错题', cls: 'mistake', bg: '#f3c1c1', color: '#8f3d3d' },
        { label: '秒杀技巧', cls: 'trick', bg: '#eee4a5', color: '#746528' },
        { label: '高频考点', cls: 'hotspot', bg: '#bddde7', color: '#416e7b' },
        { label: '待重做', cls: 'redo', bg: '#d9c6e5', color: '#6d557c' }
      ]
    }
  },
  computed: {
    hasToken() {
      return !!this.$store.state.user.token
    },
    totalCount() {
      return this.questions.length
    },
    // 预计算渲染所需字段：材料去重 + 净化后的 HTML + 解析后的选项
    displayQuestions() {
      let prevMaterialId = null
      return this.questions.map(q => {
        const showMaterial = !!(q.materialContent && q.materialContent.trim()) &&
          q.materialId !== prevMaterialId
        prevMaterialId = q.materialId
        return {
          ...q,
          showMaterial,
          materialHtml: sanitize(q.materialContent),
          materialTitle: q.materialTitle || '资料分析材料',
          stemHtml: sanitize(q.stem),
          optionsList: parseOptions(q.options),
          analysisHtml: sanitize(q.analysis)
        }
      })
    },
    // 模块导航（左栏 + 底部抽屉共用）：由 questions 按首次出现顺序聚合（moduleName 兜底「常识」）
    moduleNav() {
      const order = []
      const count = {}
      for (const q of this.questions) {
        const m = q.moduleName || '常识'
        if (!(m in count)) { count[m] = 0; order.push(m) }
        count[m]++
      }
      return order.map(name => ({ name, count: count[name] }))
    },
    // 模块名 → 该模块第一题 id（用于跳转锚点）
    moduleFirstId() {
      const map = {}
      for (const q of this.questions) {
        const m = q.moduleName || '常识'
        if (!(m in map)) map[m] = q.id
      }
      return map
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
        const res = await getPaperQuestions(id)
        if (res.code === 200 || res.code === 0) {
          this.paper = res.paper || {}
          this.questions = res.questions || []
        } else {
          this.paper = {}
          this.questions = []
        }
        this.activeModule = this.moduleNav.length ? this.moduleNav[0].name : ''
        this.loadAnnotations()
      } catch (e) {
        console.error('加载行测真题详情失败:', e)
        this.paper = {}
        this.questions = []
      } finally {
        this.loading = false
      }
    },
    goBack() {
      this.$router.push('/blog/xingce/zhenti')
    },
    // 展开/收起某题的答案与解析（默认隐藏）
    toggleAnswer(id) {
      this.$set(this.revealed, id, !this.revealed[id])
    },
    // 点击模块（左栏/底部抽屉）→ 滚到该模块第一题
    jumpToModule(name) {
      this.activeModule = name
      const id = this.moduleFirstId[name]
      if (id != null) {
        const el = document.getElementById('q-' + id)
        if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
      }
      this.sheetOpen = false
    },
    // 把手的「拉取」手势：上拉展开、下拉收起；无位移（轻点）则 toggle
    onHandlePointerDown(e) {
      const startY = e.clientY
      const startOpen = this.sheetOpen
      let dragged = false
      const onMove = (ev) => {
        const dy = startY - ev.clientY
        if (Math.abs(dy) > 6) dragged = true
        if (dy > 40 && !startOpen) this.sheetOpen = true
        else if (dy < -40 && startOpen) this.sheetOpen = false
      }
      const onUp = () => {
        if (!dragged) this.sheetOpen = !this.sheetOpen
        window.removeEventListener('pointermove', onMove)
        window.removeEventListener('pointerup', onUp)
        window.removeEventListener('pointercancel', onUp)
      }
      window.addEventListener('pointermove', onMove)
      window.addEventListener('pointerup', onUp)
      window.addEventListener('pointercancel', onUp)
    },

    // ===== 批注（登录守卫：未登录可看，保存时引导登录） =====
    requireLogin() {
      if (this.hasToken) return true
      this.$confirm('保存批注需要先登录，是否前往登录？', '提示', {
        type: 'warning', confirmButtonText: '去登录', cancelButtonText: '取消'
      }).then(() => {
        this.$router.push('/login?redirect=' + encodeURIComponent(this.$route.fullPath))
      }).catch(() => {})
      return false
    },
    async loadAnnotations() {
      this.annotations = []
      if (!this.hasToken || !this.paper.id) return
      try {
        const res = await listAnnotations(this.paper.id)
        this.annotations = (res.data || []).filter(Boolean)
      } catch (e) { this.annotations = [] }
    },
    tagLabel(cls) { const c = this.legend.find(l => l.cls === cls); return c ? c.label : cls },
    tagStyle(cls) { const c = this.legend.find(l => l.cls === cls); return c ? { background: c.bg, color: c.color } : {} },
    openAdd() {
      if (!this.requireLogin()) return
      this.form = { id: null, articleId: this.paper.id, tag: 'mistake', content: '', sortOrder: this.annotations.length }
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
.xz-detail-page {
  width: 100%;
  height: 100vh;
  overflow: hidden;           // 整页无滚动条，滚动在各栏内部
  background: #F5F5F7;
  color: #2b2b2f;
}

.detail-inner {
  width: min(1680px, 100%);   // 阅读区居中限宽，宽屏两侧留白
  height: 100%;
  margin: 0 auto;
  padding: 24px 24px 20px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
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
  &:hover { color: #4f6ef2; }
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
  b { color: #4f6ef2; }

  .meta-tag {
    font-size: 12px;
    padding: 3px 10px;
    border-radius: 999px;
    background: rgba(79, 110, 242, 0.08);
    color: #4f6ef2;
    &.green { background: rgba(52, 168, 83, 0.10); color: #2f9e52; }
  }
}

/* ===== 三栏布局：左右定宽，中栏弹性；各栏独立滚动 ===== */
.detail-layout {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 250px minmax(0, 1fr) 310px;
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
  .icon { color: #4f6ef2; font-family: sans-serif; font-size: 16px; }
}

.col-body {
  flex: 1;
  min-height: 0;
  // padding: 0 20px 0 18px;
  overflow-y: auto;

  &::-webkit-scrollbar { width: 6px; }
  &::-webkit-scrollbar-thumb { background: rgba(0, 0, 0, 0.14); border-radius: 3px; }
  &::-webkit-scrollbar-track { background: transparent; }
}

/* ===== 左栏：题目模块 ===== */
.module-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 11px 12px;
  margin: 4px 0;
  border-radius: 10px;
  font-size: 14px;
  color: #555;
  cursor: pointer;
  transition: all 0.2s ease;

  &:hover { background: rgba(79, 110, 242, 0.08); color: #4f6ef2; }
  &.active { background: #4f6ef2; color: #fff; }
}

.module-name { font-weight: 500; }

.module-count {
  font-size: 12px;
  padding: 1px 9px;
  border-radius: 999px;
  background: rgba(0, 0, 0, 0.05);
  color: #999;
}
.module-item.active .module-count { background: rgba(255, 255, 255, 0.28); color: #fff; }

.module-empty {
  padding: 20px 12px;
  font-size: 13px;
  color: #b0b0b6;
  text-align: center;
}

/* ===== 中栏：题目列表 ===== */
.question-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 120px;
  padding: 16px 2px 20px;
}

.question-card {
  padding: 20px 24px;
  background: rgba(255, 255, 255, 0.80);
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 16px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.05);
}

/* 资料分析材料块 */
.material-block {
  margin: -4px 0 16px;
  padding: 14px 16px;
  background: rgba(79, 110, 242, 0.05);
  border-left: 3px solid #4f6ef2;
  border-radius: 8px;
}

.material-title {
  font-size: 14px;
  font-weight: 600;
  color: #4f6ef2;
  margin-bottom: 8px;
}

.material-content {
  font-size: 15px;
  line-height: 1.9;
  color: #3a3a3f;
  font-family: 'LXGW WenKai', 'STKaiti', 'KaiTi', serif;
  ::v-deep p { margin: 0 0 0.8em; text-align: justify; text-indent: 2em; }
  ::v-deep img { max-width: 100%; height: auto; }
  ::v-deep table { max-width: 100%; border-collapse: collapse; }
  ::v-deep td, ::v-deep th { border: 1px solid #d8d8dd; padding: 4px 8px; }
}

.q-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.q-no {
  font-size: 15px;
  font-weight: 700;
  color: #2b2b2f;
}

.q-module {
  font-size: 12px;
  padding: 2px 10px;
  border-radius: 999px;
  background: rgba(79, 110, 242, 0.10);
  color: #4f6ef2;
}

.q-stem {
  font-size: 16px;
  line-height: 1.85;
  color: #2b2b2f;
  font-family: 'LXGW WenKai', 'STKaiti', 'KaiTi', serif;
  ::v-deep p { margin: 0 0 0.6em; text-align: justify; }
  ::v-deep img { max-width: 100%; height: auto; }
}

.q-options {
  margin-top: 12px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.q-option {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 8px 12px;
  border-radius: 8px;
  background: rgba(0, 0, 0, 0.025);
}

.opt-letter {
  flex-shrink: 0;
  width: 22px;
  height: 22px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: #eef1fe;
  color: #4f6ef2;
  font-size: 13px;
  font-weight: 600;
}

.opt-text {
  font-size: 15px;
  line-height: 1.6;
  color: #444;
  ::v-deep img { max-width: 100%; height: auto; }
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 80px 20px;
  color: #86868b;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 16px;

  .empty-icon { font-size: 52px; opacity: 0.5; }
  .empty-title { font-size: 16px; }
  .empty-tip { font-size: 13px; }
}

/* ===== 答案展开按钮 ===== */
.answer-toggle {
  margin-top: 14px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 14px;
  border-radius: 999px;
  border: 1px solid rgba(52, 168, 83, 0.28);
  background: rgba(52, 168, 83, 0.08);
  color: #2f9e52;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s ease;
  &:hover { background: rgba(52, 168, 83, 0.16); }
}

.answer-panel { margin-top: 0; }

.q-answer {
  margin-top: 14px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  border-radius: 8px;
  background: rgba(79, 110, 242, 0.08);
}

.a-label {
  flex-shrink: 0;
  font-size: 12px;
  font-weight: 600;
  padding: 2px 10px;
  border-radius: 999px;
  background: rgba(79, 110, 242, 0.12);
  color: #4f6ef2;
}

.a-value {
  font-size: 15px;
  font-weight: 600;
  color: #4f6ef2;
}

.q-analysis {
  margin-top: 10px;
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 10px 14px;
  border-radius: 8px;
  background: rgba(0, 0, 0, 0.03);

  .a-label {
    background: rgba(107, 120, 114, 0.14);
    color: #5a6560;
  }
}

.a-text {
  font-size: 14px;
  line-height: 1.8;
  color: #5a6560;
  font-family: 'LXGW WenKai', 'STKaiti', 'KaiTi', serif;
  ::v-deep p { margin: 0 0 0.4em; }
}

.reveal-fade-enter-active, .reveal-fade-leave-active { transition: opacity 0.25s ease, transform 0.25s ease; }
.reveal-fade-enter, .reveal-fade-leave-to { opacity: 0; transform: translateY(-6px); }

/* ===== 右栏：批注 ===== */
.legend { display: flex; flex-wrap: wrap; gap: 7px; }

.legend-pill {
  font-size: 12px;
  padding: 5px 10px;
  border-radius: 999px;
  border: 1px solid rgba(0, 0, 0, 0.06);
}

.annot-add {
  width: 100%;
  height: 38px;
  margin-top: 14px;
  border: 1px dashed rgba(79, 110, 242, 0.4);
  border-radius: 10px;
  background: transparent;
  color: #4f6ef2;
  cursor: pointer;
  font-size: 13px;
  transition: background 0.2s ease;
  &:hover { background: rgba(79, 110, 242, 0.06); }
}

.annot-section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 22px 0 4px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.05em;
  .icon { color: #4f6ef2; font-family: sans-serif; font-size: 16px; }
}

.annot-item {
  padding: 13px 0;
  border-bottom: 1px dashed rgba(0, 0, 0, 0.08);
  &:last-child { border-bottom: none; }
}

.annot-item-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.annot-tag { font-size: 12px; padding: 3px 10px; border-radius: 999px; }

.annot-ops i {
  font-size: 14px;
  color: #b9b9be;
  cursor: pointer;
  margin-left: 8px;
  &:hover { color: #4f6ef2; }
}

.annot-content { font-size: 13px; line-height: 1.7; color: #444; }

.tag-pill { font-size: 12px; padding: 2px 8px; border-radius: 999px; }

/* ===== 底部模块导航（仅移动端显示） ===== */
.module-sheet {
  position: fixed;
  left: 0; right: 0; bottom: 0;
  z-index: 900;
  max-width: min(1680px, 100%);
  margin: 0 auto;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-top: 1px solid rgba(0, 0, 0, 0.08);
  box-shadow: 0 -8px 30px rgba(0, 0, 0, 0.08);
}

.sheet-handle {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 52px;
  padding: 0 20px;
  cursor: pointer;
  user-select: none;
  touch-action: none; // 让 pointermove 能捕获上拉/下拉手势
  -webkit-tap-highlight-color: transparent;
}

.handle-bar {
  width: 36px; height: 4px; border-radius: 3px;
  background: #d0d0d6;
  flex-shrink: 0;
}

.handle-text {
  flex: 1;
  font-size: 13px;
  color: #86868b;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.handle-arrow { color: #86868b; font-size: 14px; transition: transform 0.25s ease; }
.handle-arrow.arrow-open { transform: rotate(180deg); }

.sheet-panel {
  max-height: 0;
  overflow: hidden;
  transition: max-height 0.28s ease, padding 0.28s ease;
  padding: 0 20px;
}
.module-sheet.open .sheet-panel { max-height: 180px; padding: 0 20px 18px; }

.sheet-title { font-size: 12px; color: #b0b0b6; margin-bottom: 10px; }

.module-chips {
  display: flex;
  gap: 10px;
  overflow-x: auto;
  padding-bottom: 4px;
  -webkit-overflow-scrolling: touch;
}

.module-chip {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 14px;
  border-radius: 999px;
  background: rgba(0, 0, 0, 0.04);
  color: #555;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s ease;
  &:hover { background: rgba(79, 110, 242, 0.10); }
  &.active { background: #4f6ef2; color: #fff; }
}

.chip-name { white-space: nowrap; }
.chip-count {
  font-size: 12px;
  padding: 0 6px;
  border-radius: 999px;
  background: rgba(0, 0, 0, 0.06);
  color: #999;
}
.module-chip.active .chip-count { background: rgba(255, 255, 255, 0.28); color: #fff; }

/* 桌面端：左栏已承担模块导航，隐藏底部抽屉 */
@media (min-width: 1001px) {
  .module-sheet { display: none; }
}

/* ===== 移动端回退：单列纵向滚动，隐藏左右两栏，保留底部抽屉 ===== */
@media (max-width: 1000px) {
  .xz-detail-page { height: auto; min-height: 100vh; overflow: visible; }
  .detail-inner { height: auto; padding: 16px 12px 120px; }
  .detail-layout { grid-template-columns: 1fr; }
  .col-left, .col-right { display: none; }
  .col { overflow: visible; }
  .col-body { overflow: visible; max-height: none; }
  .question-card { padding: 16px; }
}
</style>
