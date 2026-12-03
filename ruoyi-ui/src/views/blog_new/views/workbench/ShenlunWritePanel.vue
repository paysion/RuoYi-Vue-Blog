<template>
  <div class="write-page">
    <div class="view-title">写作与复盘</div>
    <div class="view-sub">
      写 → 标出我缺什么 → 对照复盘 → 沉淀成素材卡。四步与讲台刻意同构：
      讲台是「讲清一个知识点」，这里是「讲清一道题该写什么」。
    </div>

    <div class="stepper">
      <div :class="{ on: step >= 1 }" @click="step = 1"><b>STEP 1</b>写</div>
      <div :class="{ on: step >= 2 }" @click="step = 2"><b>STEP 2</b>标我缺什么</div>
      <div :class="{ on: step >= 3 }" @click="step = 3"><b>STEP 3</b>对照复盘</div>
      <div :class="{ on: step >= 4 }" @click="step = 4"><b>STEP 4</b>沉淀</div>
    </div>

    <div v-if="loadError" class="side-err">
      没取到申论卷列表 —— 请求失败了。<span class="retry" @click="loadPapers()">重试</span>
    </div>

    <!-- ==================== STEP 1 · 写 ==================== -->
    <div class="card">
      <div class="card-h">STEP 1 · 作答<span class="cnt">{{ articleId ? '草稿 #' + articleId : '新稿' }}</span></div>

      <div class="pick-row">
        <label>选题</label>
        <select v-model="paperId" @change="onPaperChange">
          <option :value="null">自拟题目</option>
          <option v-for="p in papers" :key="p.id" :value="p.id">{{ p.title }}</option>
        </select>
        <label>题号</label>
        <input v-model="questionNo" placeholder="如 3" style="width:80px" />
        <button class="btn mini ghost" :disabled="!paperId" @click="toggleReq">
          {{ showReq ? '收起' : '看作答要求' }}
        </button>
      </div>

      <details v-if="paperId && requirementsHtml" :open="showReq" class="req-box">
        <summary>本卷作答要求（来自真题精读的同一份数据）</summary>
        <div class="req-body" v-html="requirementsHtml"></div>
      </details>

      <div class="pick-row">
        <label>标题</label>
        <input v-model="form.title" placeholder="自拟题目，或写「2023 国考 · 第 3 题」" />
      </div>

      <textarea v-model="form.content" class="editor" placeholder="开头：……
分论点一：……
分论点二：……
分论点三：……"></textarea>
      <div class="editor-foot">
        <span class="wc">约 {{ wordCount }} 字</span>
        <span v-if="lastSavedAt" class="saved">已保存 {{ lastSavedAt }}</span>
        <span class="right"></span>
        <button class="btn mini" :disabled="saving || !form.content.trim()" @click="saveDraft(false)">
          {{ saving ? '保存中…' : '存草稿' }}
        </button>
        <button class="btn mini ghost" :disabled="saving || !form.content.trim()" @click="saveDraft(true)">标记完成</button>
      </div>

      <!-- 本卷已有的稿：接着写 -->
      <div v-if="myArticles.length" class="mine">
        <div class="mine-h">本卷已有 {{ myArticles.length }} 篇稿</div>
        <div v-for="a in myArticles" :key="a.id" class="mine-item" :class="{ on: a.id === articleId }" @click="loadArticle(a)">
          <span class="mi-title">{{ a.title || '（无标题）' }}</span>
          <span class="tag">{{ a.status === '1' ? '完成' : '草稿' }}</span>
          <span class="mi-meta">{{ (a.wordCount || 0) }} 字 · {{ (a.updateTime || '').slice(0, 16) }}</span>
          <i class="el-icon-delete mi-del" @click.stop="removeArticle(a)"></i>
        </div>
      </div>
    </div>

    <!-- ==================== STEP 2 · 标我缺什么 ==================== -->
    <div class="card">
      <div class="card-h">
        STEP 2 · 标我缺什么
        <span class="cnt">采分点来自精读标记</span>
      </div>
      <div v-if="!paperId" class="empty-line">先在上面选一套卷 —— 采分点清单来自你在「真题精读」里划的标记</div>
      <template v-else>
        <div v-if="markersError" class="side-err">
          没取到精读标记 —— 请求失败了。<span class="retry" @click="loadMarkers()">重试</span>
        </div>
        <template v-else>
          <div v-if="!markers.length" class="empty-line">
            你还没精读过这套卷 —— 先去「真题精读」把该写的采分点划出来，它们会自动出现在这里
          </div>
          <div v-else>
            <div class="score-hint">写完逐条核对：这些是你在精读时划出的「该写到的东西」</div>
            <div v-for="m in markers" :key="m.id" class="score-item" :class="{ hit: checked[m.id] }">
              <input type="checkbox" :checked="!!checked[m.id]" @change="toggleCheck(m)" />
              <span class="sc-dot" :class="m.markType"></span>
              <span class="sc-text">{{ m.selectedText }}</span>
            </div>
            <div class="score-sum">已写进稿子：{{ checkedCount }} / {{ markers.length }}</div>
          </div>
        </template>
      </template>
    </div>

    <!-- ==================== STEP 3 · 对照复盘 ==================== -->
    <div class="card">
      <div class="card-h">STEP 3 · 对照复盘</div>
      <div class="cmp">
        <div class="box">
          <h4>我的稿</h4>
          <div class="cmp-text">{{ form.content || '（还没写）' }}</div>
        </div>
        <div class="box">
          <h4>对照物（我精读时划的采分点）</h4>
          <div v-if="!markers.length" class="empty-line">没有对照物 —— 先去精读这套卷</div>
          <div v-else class="cmp-text">
            <div v-for="m in markers" :key="m.id" class="cmp-mk">
              <span class="sc-dot" :class="m.markType"></span>{{ m.selectedText }}
              <span v-if="!checked[m.id]" class="miss">← 没写进去</span>
            </div>
          </div>
        </div>
      </div>
      <div class="rv-grid">
        <div class="rv-item"><label>立意</label><input v-model="rv.yili" placeholder="中心论点是什么，立住了吗" /></div>
        <div class="rv-item"><label>漏了什么</label><input v-model="rv.lou" placeholder="材料里有而我没想到的点" /></div>
        <div class="rv-item"><label>结构问题</label><input v-model="rv.jiegou" placeholder="分论点是否并列/递进清晰" /></div>
        <div class="rv-item"><label>下次改什么</label><input v-model="rv.xiaci" placeholder="下一稿必须改掉的一件事" /></div>
      </div>
      <div class="editor-foot">
        <span class="right"></span>
        <button class="btn mini" :disabled="savingRv || !hasRv" @click="saveReview">
          {{ savingRv ? '保存中…' : '保存复盘（存成一篇复盘笔记）' }}
        </button>
      </div>
    </div>

    <!-- ==================== STEP 4 · 沉淀 ==================== -->
    <div class="card">
      <div class="card-h">STEP 4 · 沉淀成素材卡</div>
      <div class="empty-line" style="margin-bottom:12px">
        把这次补上的好句 / 案例 / 论证框架做成卡片 —— 下次写同类题时能调出来。
      </div>
      <div class="pick-row">
        <label>标题</label>
        <input v-model="mat.title" placeholder="如：「千村示范、万村整治」二十年接力" />
      </div>
      <div class="pick-row">
        <label>类别</label>
        <select v-model="mat.tags" style="max-width:200px">
          <option v-for="c in categories" :key="c" :value="c">{{ c }}</option>
        </select>
      </div>
      <textarea v-model="mat.content" class="editor short" placeholder="卡片内容：句子本身 + 可用在什么主题上"></textarea>
      <div class="editor-foot">
        <span class="right"></span>
        <button class="btn mini" :disabled="savingMat || !mat.title.trim()" @click="saveMaterial">
          {{ savingMat ? '保存中…' : '存为素材卡' }}
        </button>
        <button class="btn mini ghost" @click="goName('GongkaoWorkbenchCards')">去素材卡看看 →</button>
      </div>
    </div>
  </div>
</template>

<script>
import { listPaper, getPaper, listMarkers } from '@/api/blog_shenlun/paper'
import { listArticle, addArticle, updateArticle, delArticle, addMaterial } from '@/api/blog_workbench/shenlun'
import { stripHtml } from '../../utils/xingce'

/** 素材卡类别：预置一组考公高频话题，不做自由输入 —— 自由输入会把标签碎成几十个同义词 */
const CATEGORIES = ['未分类', '基层治理', '数字政府', '生态文明', '乡村振兴',
  '文化自信', '民生保障', '科技创新', '法治建设', '党建']

/**
 * 工作台 · 写作与复盘
 *
 * 四步与讲台刻意同构（讲台讲清一个知识点，这里讲清一道题该写什么）。
 *
 * 关键设计：STEP 2 的「采分点清单」不是对照范文，而是**你精读这套卷时划出的标记**。
 * 原因是 59 套申论真题的 answer_html 全为空 —— 没有参考答案可对照。
 * 用自己划的句子当标尺，零新表、零爬虫依赖，而且比对着范文抄更主动。
 */
export default {
  name: 'ShenlunWritePanel',
  data() {
    return {
      step: 1,
      // 选题
      papers: [],
      loadError: false,
      paperId: null,
      questionNo: '',
      requirementsHtml: '',
      showReq: false,
      markers: [],
      markersError: false,
      checked: {},
      // 稿
      articleId: null,
      form: { title: '', content: '' },
      saving: false,
      lastSavedAt: '',
      myArticles: [],
      // 复盘
      rv: { yili: '', lou: '', jiegou: '', xiaci: '' },
      savingRv: false,
      // 沉淀
      mat: { title: '', content: '', tags: '未分类' },
      savingMat: false,
      categories: CATEGORIES
    }
  },
  computed: {
    wordCount() {
      return stripHtml(this.form.content || '').replace(/\s+/g, '').length
    },
    checkedCount() {
      return this.markers.filter(m => this.checked[m.id]).length
    },
    hasRv() {
      return !!(this.rv.yili || this.rv.lou || this.rv.jiegou || this.rv.xiaci)
    }
  },
  created() {
    this.loadPapers()
  },
  methods: {
    loadPapers() {
      this.loadError = false
      listPaper()
        .then(res => {
          if (res.code === 200 || res.code === 0) {
            this.papers = res.data || []
          } else {
            this.loadError = true
          }
        })
        .catch(() => {
          this.loadError = true
        })
    },

    onPaperChange() {
      this.articleId = null
      this.form = { title: '', content: '' }
      this.checked = {}
      this.markers = []
      this.requirementsHtml = ''
      if (!this.paperId) {
        return
      }
      const p = this.papers.find(x => x.id === this.paperId)
      this.form.title = p ? p.title : ''
      // 作答要求要单独取卷详情：列表接口只返回元信息，不含 question_html 正文
      getPaper(this.paperId)
        .then(res => {
          if (res.code === 200 || res.code === 0) {
            this.requirementsHtml = (res.data && res.data.questionHtml) || ''
          }
        })
        .catch(() => {})
      this.loadMarkers()
      this.loadMyArticles()
    },

    loadMarkers() {
      this.markersError = false
      this.markers = []
      if (!this.paperId) {
        return
      }
      listMarkers(this.paperId)
        .then(res => {
          if (res.code === 200 || res.code === 0) {
            this.markers = (res.data || []).filter(Boolean)
          } else {
            this.markersError = true
          }
        })
        .catch(() => {
          this.markersError = true
        })
    },

    loadMyArticles() {
      this.myArticles = []
      if (!this.paperId) {
        return
      }
      listArticle({ pageNum: 1, pageSize: 50, paperId: this.paperId, articleType: 'practice' })
        .then(res => {
          if (res.code === 200 || res.code === 0) {
            this.myArticles = res.rows || []
          }
        })
        .catch(() => {})
    },

    toggleReq() {
      this.showReq = !this.showReq
    },

    toggleCheck(m) {
      this.$set(this.checked, m.id, !this.checked[m.id])
    },

    loadArticle(a) {
      this.articleId = a.id
      this.form = { title: a.title || '', content: stripHtml(a.content || '') }
      this.questionNo = a.questionNo || ''
      this.step = 1
    },

    // 存草稿 / 标记完成，都是同一篇 practice 稿
    saveDraft(done) {
      this.saving = true
      const payload = {
        title: this.form.title || '（无标题）',
        content: this.form.content,
        articleType: 'practice',
        status: done ? '1' : '0',
        paperId: this.paperId,
        questionNo: this.questionNo || null,
        wordCount: this.wordCount
      }
      const req = this.articleId
        ? updateArticle(Object.assign({ id: this.articleId }, payload))
        : addArticle(payload)
      req
        .then(res => {
          if (res.code === 200 || res.code === 0) {
            // 新建时后端返回创建后的实体，必须把 id 记下来 —— 否则第二次保存会再建一篇重复的稿
            if (!this.articleId && res.data && res.data.id) {
              this.articleId = res.data.id
            }
            this.lastSavedAt = new Date().toTimeString().slice(0, 5)
            this.$message.success(done ? '已标记完成' : '已存草稿')
            this.loadMyArticles()
          }
        })
        .catch(() => {})
        .finally(() => {
          this.saving = false
        })
    },

    removeArticle(a) {
      this.$confirm(`删除「${a.title || '（无标题）'}」？`, '提示', { type: 'warning' })
        .then(() => delArticle(a.id))
        .then(res => {
          if (res && (res.code === 200 || res.code === 0)) {
            this.$message.success('已删除')
            if (this.articleId === a.id) {
              this.articleId = null
              this.form = { title: '', content: '' }
            }
            this.loadMyArticles()
          }
        })
        .catch(() => {})
    },

    // 复盘存成另一篇 review 类型的文章：复盘笔记本身就是「一篇文章」，不必新建表
    saveReview() {
      this.savingRv = true
      const parts = []
      if (this.rv.yili) { parts.push('立意：' + this.rv.yili) }
      if (this.rv.lou) { parts.push('漏了什么：' + this.rv.lou) }
      if (this.rv.jiegou) { parts.push('结构问题：' + this.rv.jiegou) }
      if (this.rv.xiaci) { parts.push('下次改什么：' + this.rv.xiaci) }
      parts.push('— 采分点核对：' + this.checkedCount + ' / ' + this.markers.length + ' 写进稿子')
      const payload = {
        title: (this.form.title || '复盘') + ' · 复盘',
        content: parts.join('\n'),
        articleType: 'review',
        status: '1',
        paperId: this.paperId,
        questionNo: this.questionNo || null,
        wordCount: parts.join('').length
      }
      addArticle(payload)
        .then(res => {
          if (res.code === 200 || res.code === 0) {
            this.$message.success('复盘已保存')
            this.rv = { yili: '', lou: '', jiegou: '', xiaci: '' }
          }
        })
        .catch(() => {})
        .finally(() => {
          this.savingRv = false
        })
    },

    saveMaterial() {
      this.savingMat = true
      addMaterial({
        title: this.mat.title,
        content: this.mat.content,
        tags: this.mat.tags,
        source: this.paperId ? ((this.papers.find(p => p.id === this.paperId) || {}).title || '') : '写作复盘沉淀',
        paperId: this.paperId
      })
        .then(res => {
          if (res.code === 200 || res.code === 0) {
            this.$message.success('已存为素材卡')
            this.mat = { title: '', content: '', tags: '未分类' }
          }
        })
        .catch(() => {})
        .finally(() => {
          this.savingMat = false
        })
    },

    goName(name) {
      this.$router.push({ name: name }).catch(() => {})
    }
  }
}
</script>

<style lang="scss" scoped>
.write-page {
  @include wb-pane;
  overflow-y: auto;
}

.view-title {
  font-size: 26px;
  font-weight: 700;
  font-family: $blog-font-kaiti;
  color: $gk-text-main;
  letter-spacing: 3px;
}
.view-sub {
  font-size: 13.5px;
  color: $gk-text-soft;
  margin: 6px 0 20px;
  line-height: 1.9;
  max-width: 820px;
}

.stepper {
  display: flex;
  margin-bottom: 20px;
  div {
    flex: 1;
    text-align: center;
    padding: 10px 6px;
    font-size: 13px;
    color: $gk-text-soft;
    cursor: pointer;
    border-top: 2px solid rgba(74, 124, 116, 0.2);
    b { display: block; font-size: 10.5px; letter-spacing: 1px; margin-bottom: 3px; opacity: 0.7; }
    &.on { color: $gk-accent-blue; font-weight: 600; border-top-color: $gk-accent-blue; }
  }
}

.card {
  background: rgba(255, 255, 255, 0.42);
  border: 1px solid $gk-glass-border;
  border-radius: $blog-radius-lg;
  padding: 18px 20px;
  margin-bottom: 16px;
}
.card-h {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 15px;
  font-weight: 700;
  color: $gk-text-main;
  margin-bottom: 14px;
  .cnt { margin-left: auto; font-size: 12px; font-weight: 400; color: $gk-text-soft; }
}

.pick-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
  flex-wrap: wrap;
  label { font-size: 13px; color: $gk-text-soft; flex-shrink: 0; }
  input, select {
    padding: 8px 12px;
    border-radius: 9px;
    border: 1px solid $gk-glass-border;
    background: rgba(255, 255, 255, 0.7);
    outline: none;
    font-size: 13px;
    color: $gk-text-main;
    &:focus { border-color: $gk-accent-blue; }
  }
  input { flex: 1; min-width: 160px; max-width: 460px; }
  select { max-width: 420px; }
}

.req-box {
  background: rgba(255, 255, 255, 0.5);
  border: 1px solid $gk-glass-border;
  border-radius: $blog-radius;
  margin-bottom: 12px;
  summary {
    padding: 10px 14px;
    font-size: 12.5px;
    color: $gk-text-soft;
    cursor: pointer;
  }
  .req-body {
    padding: 0 14px 14px;
    font-size: 13.5px;
    line-height: 1.9;
    color: $gk-text-main;
    max-height: 240px;
    overflow-y: auto;
    ::v-deep img { display: none; }
  }
}

.editor {
  width: 100%;
  min-height: 220px;
  border: 1px solid $gk-glass-border;
  border-radius: $blog-radius;
  background: rgba(255, 255, 255, 0.6);
  padding: 14px 16px;
  font-size: 15px;
  line-height: 2;
  color: $gk-text-main;
  font-family: $blog-font-wenkai;
  outline: none;
  resize: vertical;
  &:focus { border-color: $gk-accent-blue; }
  &.short { min-height: 90px; font-size: 14px; }
}
.editor-foot {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 10px;
  .wc { font-size: 12.5px; color: $gk-text-soft; }
  .saved { font-size: 12px; color: #5B9B6B; }
  .right { margin-left: auto; }
}

// 本卷已有的稿
.mine { margin-top: 16px; border-top: 1px dashed rgba(74, 124, 116, 0.18); padding-top: 12px; }
.mine-h { font-size: 12.5px; color: $gk-text-soft; margin-bottom: 8px; }
.mine-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 12px;
  border-radius: 10px;
  cursor: pointer;
  font-size: 13.5px;
  color: $gk-text-main;
  &:hover { background: $gk-accent-soft; }
  &.on { background: rgba(74, 124, 116, 0.18); font-weight: 600; }
  .mi-title { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .mi-meta { font-size: 11.5px; color: $gk-text-soft; }
  .mi-del { color: #b9b9be; padding: 3px; &:hover { color: #b91c1c; } }
}

// 采分点清单
.score-hint { font-size: 12.5px; color: $gk-text-soft; margin-bottom: 10px; }
.score-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.5);
  margin-bottom: 8px;
  font-size: 13.5px;
  line-height: 1.75;
  color: $gk-text-main;
  input { margin-top: 4px; accent-color: $gk-accent-blue; flex-shrink: 0; }
  &.hit { background: rgba(91, 155, 107, 0.14); }
}
.score-sum { font-size: 12.5px; color: $gk-text-soft; margin-top: 10px; }
.sc-dot {
  width: 9px;
  height: 9px;
  border-radius: 3px;
  flex-shrink: 0;
  margin-top: 6px;
  background: #eee4a5;
  &.issue { background: #efd0a8; }
  &.evidence { background: #bddde7; }
  &.reason { background: #e9bfd0; }
  &.meaning { background: #d9c6e5; }
  &.quote { background: #c8e3b9; }
  &.bold, &.underline, &.wavy { background: #c9ccd4; }
}
.sc-text { flex: 1; min-width: 0; }

// 对照
.cmp { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.box {
  background: rgba(255, 255, 255, 0.5);
  border-radius: $blog-radius;
  padding: 14px 16px;
  h4 { font-size: 12.5px; color: $gk-text-soft; font-weight: 600; margin-bottom: 8px; letter-spacing: 1px; }
}
.cmp-text {
  font-size: 13.5px;
  line-height: 1.9;
  color: $gk-text-main;
  max-height: 240px;
  overflow-y: auto;
  white-space: pre-wrap;
}
.cmp-mk { margin-bottom: 8px; padding-left: 14px; position: relative;
  .sc-dot { position: absolute; left: 0; top: 7px; margin-top: 0; }
}
.miss { color: $gk-accent-coral; font-size: 12px; }

.rv-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-top: 16px;
}
.rv-item {
  display: flex;
  align-items: center;
  gap: 10px;
  label { font-size: 12.5px; color: $gk-text-soft; width: 66px; flex-shrink: 0; }
  input {
    flex: 1;
    min-width: 0;
    padding: 9px 13px;
    border-radius: 10px;
    border: 1px solid $gk-glass-border;
    background: rgba(255, 255, 255, 0.6);
    outline: none;
    font-size: 13.5px;
    color: $gk-text-main;
    &:focus { border-color: $gk-accent-blue; }
  }
}

.tag {
  display: inline-block;
  font-size: 11px;
  padding: 1px 8px;
  border-radius: 20px;
  background: $gk-accent-soft;
  color: $gk-accent-blue;
  flex-shrink: 0;
}
.empty-line { font-size: 13px; color: $gk-text-soft; padding: 8px 4px; line-height: 1.8; }
.side-err {
  margin: 8px 0;
  padding: 10px 12px;
  font-size: 12.5px;
  line-height: 1.8;
  color: $gk-accent-coral;
  background: rgba(200, 121, 75, 0.1);
  border: 1px solid rgba(200, 121, 75, 0.32);
  border-radius: 10px;
  .retry { color: $gk-accent-blue; cursor: pointer; font-weight: 600; margin-left: 4px; text-decoration: underline; }
}
.btn {
  padding: 9px 18px;
  border-radius: $blog-radius-sm;
  border: none;
  cursor: pointer;
  font-size: 14px;
  font-weight: 600;
  background: $gk-accent-blue;
  color: #fff;
  transition: all 0.2s;
  &:hover:not(:disabled) { filter: brightness(1.06); }
  &:disabled { opacity: 0.45; cursor: default; }
  &.ghost { background: transparent; color: $gk-accent-blue; border: 1px solid $gk-accent-blue; }
  &.mini { padding: 6px 13px; font-size: 13px; border-radius: 8px; }
}

@media (max-width: 1000px) {
  .cmp, .rv-grid { grid-template-columns: 1fr; }
}
</style>
