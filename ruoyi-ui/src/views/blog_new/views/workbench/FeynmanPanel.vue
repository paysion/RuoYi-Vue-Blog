<template>
  <div class="feynman-page">
    <!-- ==================== 左栏：待讲 / 知识树 ==================== -->
    <aside class="fp-side">
      <div class="fp-tabs">
        <div :class="{ on: tab === 'queue' }" @click="tab = 'queue'">待讲</div>
        <div :class="{ on: tab === 'tree' }" @click="switchToTree">知识树</div>
      </div>

      <div class="fp-side-body">
        <!-- ---------- 待讲：三组 ---------- -->
        <template v-if="tab === 'queue'">
          <!-- 接口失败与「真的没有待讲项」必须可区分：否则登录态失效时界面会显得一切正常 -->
          <div v-if="queueError" class="side-err">
            没取到队列数据 —— 这不是「没有待讲项」，而是请求失败了。
            <span class="retry" @click="loadQueue()">重试</span>
          </div>
          <template v-else>
            <div class="qgroup">待讲清的错题 · {{ queue.pendingWrongTotal }}</div>
            <div
              v-for="w in queue.pendingWrong"
              :key="'w' + w.id"
              class="qitem"
              @click="openFromQuestion(w.questionId)">
              <span class="dot coral">✗</span>
              <span class="txt">{{ stripHtml(w.stem) }}</span>
              <button class="btn mini coral">讲清它</button>
            </div>
            <div v-if="!queue.pendingWrong.length" class="empty-line">没有待讲清的错题</div>

            <div class="qgroup">今日到期 · {{ queue.dueTotal }}</div>
            <div
              v-for="c in queue.due"
              :key="'d' + c.id"
              class="qitem"
              :class="{ on: cardId === c.id }"
              @click="openFromKp(c.knowledgePointId)">
              <span class="dot" :style="{ color: dotColor(c.status) }">{{ dotIcon(c.status) }}</span>
              <span class="txt">{{ c.kpName }}</span>
              <span class="meta">{{ c.overdueDays > 0 ? '逾期' + c.overdueDays + '天' : '今天' }}</span>
            </div>
            <div v-if="!queue.due.length" class="empty-line">今天没有到期的卡</div>

            <div class="qgroup">未完成 · {{ queue.undone.length }}</div>
            <div
              v-for="c in queue.undone"
              :key="'u' + c.id"
              class="qitem"
              :class="{ on: cardId === c.id }"
              @click="openFromKp(c.knowledgePointId)">
              <span class="dot" style="color:#B7C3D0">◌</span>
              <span class="txt">{{ c.kpName }}</span>
              <span class="meta">复述中</span>
            </div>
            <div v-if="!queue.undone.length" class="empty-line">没有未完成的卡</div>
          </template>
        </template>

        <!-- ---------- 知识树 ---------- -->
        <template v-else>
          <div class="qgroup">公共大纲 · 只有叶子能建卡</div>
          <div v-if="treeError" class="side-err">
            没取到知识树 —— 请求失败了。
            <span class="retry" @click="loadTree()">重试</span>
          </div>
          <div v-else v-loading="treeLoading">
            <template v-for="lv1 in tree">
              <div :key="'t1' + lv1.id" class="tnode l1" @click="toggleNode(lv1)">
                <span class="arw">{{ isOpen(lv1) ? '▾' : '▸' }}</span>{{ lv1.name }}
                <span class="dot-st" :class="lv1.nodeStatus"></span>
              </div>
              <template v-if="isOpen(lv1)">
                <template v-for="lv2 in (lv1.children || [])">
                  <div :key="'t2' + lv2.id" class="tnode l2" @click="toggleNode(lv2)">
                    <span class="arw">{{ isOpen(lv2) ? '▾' : '▸' }}</span>{{ lv2.name }}
                    <span class="dot-st" :class="lv2.nodeStatus"></span>
                  </div>
                  <div
                    v-for="lv3 in (isOpen(lv2) ? (lv2.children || []) : [])"
                    :key="'t3' + lv3.id"
                    class="tnode l3"
                    :class="{ on: form.knowledgePointId === lv3.id }"
                    @click="openFromKp(lv3.id)">
                    {{ lv3.name }}
                    <span class="dot-st" :class="lv3.nodeStatus"></span>
                  </div>
                </template>
              </template>
            </template>
          </div>
        </template>
      </div>
    </aside>

    <!-- ==================== 右栏：卡片工作区 ==================== -->
    <main class="fp-main">
      <!-- 未选卡 -->
      <div v-if="mode === 'idle'" class="fp-idle">
        <div class="idle-title">🎯 讲台</div>
        <div class="idle-desc">
          费曼法：假装对面是个没考过公务员的人，用你自己的话把一个知识点讲清楚。<br>
          讲不顺的地方就是你要补的漏洞 —— 那才是这张卡真正的价值。
        </div>
        <div class="idle-steps">
          <span>① 用自己的话复述</span><span class="arw">→</span>
          <span>② 记下卡壳点</span><span class="arw">→</span>
          <span>③ 补漏后再讲一遍</span><span class="arw">→</span>
          <span>④ 自评掌握度</span>
        </div>
        <div class="idle-hint">从左边挑一张待讲的卡，或点「知识树」选一个知识点开始</div>
      </div>

      <template v-else>
        <!-- 卡头 -->
        <div class="fp-head">
          <div>
            <h2>{{ headTitle }}</h2>
            <div class="crumb">{{ headCrumb }}</div>
          </div>
          <div class="hright">
            <span class="badge" :class="form.status">{{ statusText(form.status) }}</span>
            <span class="stars big" @click="setMastery($event)">
              <i v-for="n in 5" :key="n" :class="{ on: n <= form.masteryLevel, ok: form.masteryLevel >= 4 && n <= form.masteryLevel }">●</i>
            </span>
          </div>
        </div>

        <div class="fp-body">
          <!-- 第 0 步：错题建卡，先自己说出这题考的是什么（自动挂载会剥夺这一步的价值） -->
          <div v-if="mode === 'draft'" class="picker">
            <div class="picker-h">
              第 0 步 · 这题考的是什么？
              <span class="hint">先自己说出来 —— 说不出，正是你要补的</span>
            </div>
            <div class="picker-sub">
              已按模块「{{ pickerModule || '全部' }}」预筛：
              <span class="hint">主卡只能 1 个（你觉得自己最缺的那个），其余知识点可以「关联」但不建卡</span>
            </div>
            <div class="picker-opts">
              <label v-for="c in kpCandidates" :key="c.id">
                <input type="radio" name="kp" :value="c.id" @change="pickLeaf(c)" />
                {{ c.name }}
                <span class="p-path">{{ c.path }}</span>
              </label>
            </div>
            <div v-if="!kpCandidates.length" class="empty-line">
              该模块下没找到叶子知识点 · 去「数据 → 知识点大纲」确认大纲
            </div>
          </div>

          <!-- 关联题目：默认折叠；正确答案与解析再折叠一层，逼你先自己讲 -->
          <details v-if="questionToShow" class="rel-q">
            <summary>
              关联题目 · {{ questionSource }}
              <span class="caret">▾</span>
            </summary>
            <div class="qm">
              <div class="stem" v-html="questionToShow.stem"></div>
              <div class="opts">{{ optionSummary(questionToShow) }}</div>
              <div class="answer-row">
                <span v-if="sourceAnswer" class="mine">
                  我的答案 <b class="bad">{{ sourceAnswer }}</b> ✗
                </span>
                <span v-if="!revealedAnswer" class="locked" @click="revealedAnswer = true">
                  🔒 正确答案与解析（先自己讲完再看）
                </span>
                <span v-else class="revealed">
                  正确答案 <b class="ok">{{ questionToShow.answer }}</b>
                </span>
              </div>
              <div v-if="revealedAnswer && questionToShow.analysis" class="analysis" v-html="questionToShow.analysis"></div>
            </div>
          </details>

          <!-- ① 第一次复述 -->
          <div class="step">
            <div class="step-h">
              <span class="n">1</span>
              <span class="t">第一次复述</span>
              <span class="hint">假装对面是个没考过公务员的人，不许用题干原文</span>
              <span class="right">{{ charCount(form.myExplanation) }} 字</span>
            </div>
            <textarea
              v-model="form.myExplanation"
              class="editor"
              :readonly="mode === 'review'"
              placeholder="削弱题的骨架是「论点 + 论据 → 结论」。要削弱，就找它中间跳掉的那一步…"></textarea>
            <div v-if="mode === 'review'" class="locked-note">
              首次复述是这张卡的基线，写入后不可改 —— 它是你以后对照「有没有真的进步」的锚点
            </div>
          </div>

          <!-- ② 卡壳点 -->
          <div class="step">
            <div class="step-h">
              <span class="n">2</span>
              <span class="t">哪里卡住了？</span>
              <span class="hint">卡壳不是失败，是这张卡最有价值的信息</span>
            </div>
            <div class="stuck-chips">
              <span
                v-for="c in stuckOptions"
                :key="c"
                :class="{ on: form.stuckPoints.indexOf(c) >= 0 }"
                @click="toggleStuck(c)">{{ c }}</span>
            </div>
            <textarea
              v-model="form.stuckPoints"
              class="editor short"
              placeholder="比如：我知道要切断因果，但说不清「另有他因」和「因果倒置」的区别…"></textarea>
          </div>

          <!-- ③ 二次复述 -->
          <div class="step">
            <div class="step-h">
              <span class="n">3</span>
              <span class="t">二次复述（补完漏再讲一遍）</span>
              <span class="right">{{ charCount(form.secondExplanation) }} 字</span>
            </div>
            <div v-if="mode === 'review' && card && card.myExplanation" class="baseline">
              <div class="baseline-h" @click="showBaseline = !showBaseline">
                {{ showBaseline ? '▾' : '▸' }} 对照首次复述（基线）
              </div>
              <div v-if="showBaseline" class="baseline-body" v-html="card.myExplanation"></div>
            </div>
            <textarea
              v-model="form.secondExplanation"
              class="editor"
              placeholder="把①里讲不顺的地方补上，用最直白的话重讲一次…"></textarea>
          </div>

          <!-- ④ 掌握度与状态 -->
          <div class="step">
            <div class="step-h">
              <span class="n">4</span>
              <span class="t">现在能讲清了吗？</span>
              <span class="hint">选「已掌握」或掌握度 4 分以上，需要第 3 步非空（服务端会校验）</span>
            </div>
            <div class="row">
              <div class="row-label">掌握度</div>
              <div class="stars big" @click="setMastery($event)">
                <i v-for="n in 5" :key="n" :class="{ on: n <= form.masteryLevel, ok: form.masteryLevel >= 4 && n <= form.masteryLevel }">●</i>
              </div>
            </div>
            <div class="row">
              <div class="row-label">状态</div>
              <div class="stuck-chips">
                <span :class="{ on: form.status === 'draft' }" @click="form.status = 'draft'">复述中</span>
                <span :class="{ on: form.status === 'stuck' }" @click="form.status = 'stuck'">卡壳</span>
                <span :class="{ on: form.status === 'review' }" @click="form.status = 'review'">需复习</span>
                <span :class="{ on: form.status === 'mastered' }" @click="form.status = 'mastered'">已掌握</span>
              </div>
            </div>
            <div class="sched">
              <template v-if="lastSaved">
                已保存 · 下次复习：<b>{{ lastSaved.nextReviewTime || '不排期' }}</b>
                <span class="hint">（共复习 {{ lastSaved.reviewCount }} 次）</span>
              </template>
              <template v-else>
                排期由服务端按「状态 + 掌握度 + 复习次数」计算，保存后显示
              </template>
            </div>
          </div>

          <!-- 复习时间线 -->
          <div v-if="card && card.reviewHistory && card.reviewHistory.length" class="step">
            <div class="step-h">
              <span class="t">复习时间线</span>
              <span class="hint">最近在上，用来回看「上次是怎么讲的、这次改进了什么」</span>
            </div>
            <div class="timeline">
              <div v-for="(r, i) in card.reviewHistory" :key="r.id" class="tl-item">
                <div class="tl-h">
                  <span class="tl-idx">{{ i === 0 ? '最近一次' : '第 ' + (card.reviewHistory.length - i) + ' 次' }}</span>
                  <span class="tl-time">{{ r.reviewTime }}</span>
                  <span class="badge small" :class="r.status">{{ statusText(r.status) }}</span>
                  <span class="tl-mastery">掌握度 {{ r.masteryLevel }}</span>
                </div>
                <div class="tl-body">{{ plainText(r.explanationHtml) }}</div>
                <div v-if="r.stuckPoints" class="tl-stuck">卡壳：{{ r.stuckPoints }}</div>
              </div>
            </div>
          </div>
        </div>

        <!-- 底部操作 -->
        <div class="fp-foot">
          <button class="btn" :disabled="submitting || mode === 'draft'" @click="save()">
            {{ submitting ? '保存中…' : '保存' }}
          </button>
          <button class="btn ghost" :disabled="submitting || mode === 'draft'" @click="save(true)">
            保存并讲下一张 →
          </button>
          <div class="right">
            <span v-if="mode === 'create'">新建卡片</span>
            <span v-else-if="mode === 'review'">复习模式 · 已复习 {{ (card && card.reviewCount) || 0 }} 次</span>
          </div>
        </div>
      </template>
    </main>
  </div>
</template>

<script>
import { getFeynmanQueue, getCardByKp, getCard, addCard, reviewCard } from '@/api/blog_workbench/feynman'
import { getKpTree, listLinkedQuestions } from '@/api/blog_workbench/kp'
import { getQuestion } from '@/api/blog_workbench/xingce'
import { stripHtml } from '../../utils/xingce'

/**
 * 工作台 · 讲台（费曼学习法核心）
 *
 * 三个模式必须分清，不是一个表单：
 *   draft  错题建卡：先让用户说出「这题考的是什么」，再落到具体知识点
 *   create 主动建卡：知识树点叶子，该知识点还没有卡
 *   review 复习：该知识点已有卡 —— 首次复述只读（基线锚点），主编辑区是二次复述
 *
 * 入口用路由 query（?questionId= / ?kpId=）而不是父子传参：可分享、刷新不丢，
 * 且配合 keep-alive 只需 watch $route.query 一处。
 */
export default {
  name: 'FeynmanPanel',
  data() {
    return {
      tab: 'queue',
      loading: false,
      queue: { due: [], undone: [], pendingWrong: [], dueTotal: 0, pendingWrongTotal: 0 },
      queueError: false,
      tree: [],
      treeLoading: false,
      treeError: false,
      openNodes: {},
      // 当前编辑状态
      mode: 'idle',
      cardId: null,
      card: null,
      question: null,
      // 该知识点下已挂的题目（建卡模式下用来展示练兵题）
      linkedQuestions: [],
      sourceAnswer: '',
      revealedAnswer: false,
      showBaseline: false,
      pickerModule: '',
      form: this.blankForm(),
      submitting: false,
      lastSaved: null,
      // 上一次处理过的 query，避免 replace 时重复触发
      handledQuery: '',
      stuckOptions: ['概念不清', '步骤断了', '术语糊弄', '算不出来', '记不住']
    }
  },
  computed: {
    headTitle() {
      if (this.mode === 'draft') {
        return this.question ? '待定卡 · 先说出这题考的是什么' : '待定卡'
      }
      return this.kpName || (this.card && this.card.kpName) || '—'
    },
    headCrumb() {
      if (this.mode === 'draft') {
        return '来源：错题触发 · 选完知识点后这张卡就立起来了'
      }
      return (this.card && this.card.kpPath) || this.kpPath || ''
    },
    kpName() {
      const id = this.form.knowledgePointId
      if (!id) {
        return ''
      }
      const leaf = this.findLeaf(id)
      return leaf ? leaf.name : ''
    },
    kpPath() {
      const id = this.form.knowledgePointId
      if (!id) {
        return ''
      }
      const leaf = this.findLeaf(id)
      return leaf ? leaf.path : ''
    },
    // 待展示的题目：「这道题是这么问的」区。
    // 建卡模式下没有卡，但该知识点可能已经挂过题（在「知识点大纲 → 题目挂载」里挂的），
    // 那些正是讲这张卡时的练兵材料，必须显示出来。
    questionToShow() {
      if (this.mode === 'draft') {
        return this.question
      }
      if (this.card && this.card.questions && this.card.questions.length) {
        return this.card.questions[0]
      }
      if (this.linkedQuestions.length) {
        return this.linkedQuestions[0]
      }
      return this.question
    },
    questionSource() {
      if (this.mode === 'draft') {
        return '触发这张卡的错题'
      }
      return (this.card && this.card.questions && this.card.questions.length)
        ? '这道题是这么问的'
        : '该知识点下已挂的题目'
    },
    //
    // 知识点选择器候选：按题目所属模块预筛出叶子，附带父路径便于区分
    kpCandidates() {
      const leaves = this.collectLeaves(this.tree)
      if (!this.pickerModule) {
        return leaves
      }
      return leaves.filter(c => c.module === this.pickerModule)
    }
  },
  created() {
    this.loadQueue()
    this.loadTree().then(() => this.handleQuery(this.$route.query))
  },
  watch: {
    // keep-alive 下组件常驻，从「今日」「刷题」跳进来时只会变 query，不会重新 created
    '$route.query': function (q) {
      this.handleQuery(q)
    }
  },
  methods: {
    stripHtml,

    blankForm() {
      return {
        knowledgePointId: null,
        myExplanation: '',
        stuckPoints: '',
        secondExplanation: '',
        status: 'draft',
        masteryLevel: 0
      }
    },

    // ---------- 数据加载 ----------
    loadQueue() {
      this.loading = true
      this.queueError = false
      getFeynmanQueue()
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            this.queue = Object.assign(
              { due: [], undone: [], pendingWrong: [], dueTotal: 0, pendingWrongTotal: 0 },
              res.data || {}
            )
          } else {
            // RuoYi 把鉴权/业务错误也返回 HTTP 200，code 在 body 里
            this.queueError = true
          }
        })
        .catch(() => {
          this.queueError = true
        })
        .finally(() => {
          this.loading = false
        })
    },

    loadTree() {
      this.treeLoading = true
      this.treeError = false
      return getKpTree()
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            this.tree = res.data || []
          } else {
            this.treeError = true
          }
        })
        .catch(() => {
          this.treeError = true
        })
        .finally(() => {
          this.treeLoading = false
        })
    },

    // ---------- 路由 query → 打开对应的卡 ----------
    handleQuery(q) {
      const key = (q.questionId || '') + '|' + (q.kpId || '')
      if (!key.trim() || key === '|') {
        return
      }
      if (key === this.handledQuery) {
        return
      }
      this.handledQuery = key
      if (q.questionId) {
        // ua 是刷题页带过来的「我选的选项」，用来在题目区显示「我的答案 A ✗」
        this.openFromQuestion(Number(q.questionId), q.ua)
      } else if (q.kpId) {
        this.openFromKp(Number(q.kpId))
      }
    },

    // 错题建卡：先把题取回来，再让用户选知识点
    openFromQuestion(questionId, userAnswer) {
      this.revealedAnswer = false
      this.showBaseline = false
      this.card = null
      this.cardId = null
      this.lastSaved = null
      this.form = this.blankForm()
      getQuestion(questionId)
        .then(res => {
          if (res.code !== 0 && res.code !== 200) {
            return
          }
          this.question = res.data
          this.mode = 'draft'
          this.sourceAnswer = userAnswer || ''
          this.pickerModule = this.moduleNameOf(res.data.moduleId)
        })
        .catch(() => {})
    },

    // 选完知识点：已有卡进复习，无卡进建卡
    openFromKp(kpId) {
      this.revealedAnswer = false
      this.showBaseline = false
      this.lastSaved = null
      getCardByKp(kpId)
        .then(res => {
          // 无卡时 RuoYi 会省略 data 字段（不是 data:null），所以用 || null
          const card = res.data || null
          if (card) {
            this.enterReview(card)
          } else {
            this.enterCreate(kpId)
          }
        })
        .catch(() => {})
    },

    enterCreate(kpId) {
      const keepQuestion = this.question
      this.form = this.blankForm()
      this.form.knowledgePointId = kpId
      this.card = null
      this.cardId = null
      this.mode = 'create'
      // 从错题进来的话保留题目，建卡时顺手把它挂到该知识点下
      this.question = keepQuestion
      this.loadLinkedQuestions(kpId)
      // 内部选择同步到地址栏，刷新不丢
      this.syncQuery({ kpId: String(kpId) })
    },

    // 建卡模式下取该知识点已挂的题（在「知识点大纲 → 题目挂载」里挂的）
    loadLinkedQuestions(kpId) {
      this.linkedQuestions = []
      listLinkedQuestions(kpId)
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            this.linkedQuestions = res.data || []
          }
        })
        .catch(() => {})
    },

    enterReview(card) {
      this.card = card
      this.cardId = card.id
      this.mode = 'review'
      this.question = null
      this.linkedQuestions = []
      this.form = {
        knowledgePointId: card.knowledgePointId,
        myExplanation: card.myExplanation || '',
        stuckPoints: card.stuckPoints || '',
        secondExplanation: '',
        status: card.status || 'review',
        masteryLevel: card.masteryLevel || 0
      }
      this.syncQuery({ kpId: String(card.knowledgePointId) })
    },

    // 只改地址栏、不新增历史记录，避免用户按后退要按很多次
    syncQuery(query) {
      const cur = this.$route.query || {}
      if (String(cur.kpId || '') === String(query.kpId || '')) {
        return
      }
      this.handledQuery = (query.questionId || '') + '|' + (query.kpId || '')
      this.$router.replace({ query: query }).catch(() => {})
    },

    // 错题进建卡时把题目的卷内答案带出来（作答内容在提交响应里，这里只标注错误）
    moduleNameOf(moduleId) {
      const map = { 1: '常识', 2: '言语', 3: '数量', 4: '判断', 5: '资料', 6: '政治' }
      return map[moduleId] || ''
    },

    // ---------- 知识点树 ----------
    collectLeaves(nodes, path, acc) {
      const list = acc || []
      const trail = path || []
      ;(nodes || []).forEach(n => {
        const next = trail.concat(n.name)
        const children = n.children || []
        if (!children.length) {
          list.push({
            id: n.id,
            name: n.name,
            module: n.module,
            path: next.slice(0, -1).join(' / ')
          })
        } else {
          this.collectLeaves(children, next, list)
        }
      })
      return list
    },

    findLeaf(id) {
      return this.collectLeaves(this.tree).find(c => c.id === id) || null
    },

    isOpen(node) {
      return !!this.openNodes[node.id]
    },

    toggleNode(node) {
      this.$set(this.openNodes, node.id, !this.openNodes[node.id])
    },

    switchToTree() {
      this.tab = 'tree'
      if (!this.tree.length) {
        this.loadTree()
      }
    },

    // 从选择器里选定叶子 → 走 openFromKp（有卡就复习、无卡就建卡）
    pickLeaf(c) {
      this.openFromKp(c.id)
    },

    // ---------- 表单交互 ----------
    setMastery(ev) {
      const box = ev.currentTarget
      const idx = Array.prototype.indexOf.call(box.querySelectorAll('i'), ev.target)
      if (idx >= 0) {
        this.form.masteryLevel = idx + 1
      }
    },

    toggleStuck(text) {
      const parts = this.form.stuckPoints ? this.form.stuckPoints.split('；').filter(Boolean) : []
      const i = parts.indexOf(text)
      if (i >= 0) {
        parts.splice(i, 1)
      } else {
        parts.push(text)
      }
      this.form.stuckPoints = parts.join('；')
    },

    // ---------- 保存 ----------
    save(andNext) {
      if (this.submitting || this.mode === 'draft') {
        return
      }
      const payload = {
        knowledgePointId: this.form.knowledgePointId,
        myExplanation: this.form.myExplanation,
        stuckPoints: this.form.stuckPoints,
        secondExplanation: this.form.secondExplanation,
        status: this.form.status,
        masteryLevel: this.form.masteryLevel
      }
      this.submitting = true
      const req = this.mode === 'create'
        ? addCard(Object.assign({ source: this.question && this.mode === 'create' && this.question.id ? 'wrongbook' : 'manual', sourceQuestionId: this.question ? this.question.id : null }, payload))
        : reviewCard(this.cardId, payload)

      req
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            const saved = res.data
            this.lastSaved = saved
            this.$message.success('已保存')
            // 刷新队列：待讲少一张、状态点更新
            this.loadQueue()
            this.loadTree()
            if (andNext) {
              const next = this.nextInQueue(saved)
              if (next) {
                this.openFromKp(next.knowledgePointId)
              } else {
                this.$message.info('队列已清空')
              }
            } else if (this.mode === 'create') {
              // 新建完切到复习模式，让用户看到刚算出来的排期与时间线
              this.enterReview(saved)
            } else {
              this.card = saved
              this.form.secondExplanation = ''
            }
          }
        })
        .catch(() => {
          // request.js 已弹提示（含服务端的防自欺校验文案），保留当前输入让用户改
        })
        .finally(() => {
          this.submitting = false
        })
    },

    nextInQueue(saved) {
      const pool = [].concat(this.queue.due, this.queue.undone)
      return pool.find(c => c.knowledgePointId !== saved.knowledgePointId) || null
    },

    // ---------- 展示辅助 ----------
    charCount(html) {
      return this.plainText(html).length
    },

    plainText(html) {
      return stripHtml(html || '').replace(/\s+/g, '')
    },

    optionSummary(q) {
      return stripHtml(q.options || '').slice(0, 80)
    },

    statusText(s) {
      return { draft: '复述中', stuck: '卡壳', review: '需复习', mastered: '已掌握' }[s] || s
    },

    dotIcon(s) {
      return { draft: '◌', stuck: '⚠', review: '◐', mastered: '●' }[s] || '◌'
    },

    dotColor(s) {
      return { draft: '#B7C3D0', stuck: '#C8794B', review: '#B8860B', mastered: '#5B9B6B' }[s] || '#B7C3D0'
    }
  }
}
</script>

<style lang="scss" scoped>
.feynman-page {
  @include wb-bleed;
  flex-direction: row;
  height: 100%;
  min-height: 0;
}

// ==================== 左栏 ====================
.fp-side {
  width: 280px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  min-height: 0;
  background: rgba(246, 244, 236, 0.5);
  backdrop-filter: blur(18px);
  border-right: 1px solid $gk-glass-border;
}

.fp-tabs {
  display: flex;
  flex-shrink: 0;
  border-bottom: 1px solid $gk-glass-border;
  div {
    flex: 1;
    text-align: center;
    padding: 14px 0;
    font-size: 13.5px;
    color: $gk-text-soft;
    cursor: pointer;
    border-bottom: 2px solid transparent;
    transition: all 0.2s;
    &.on { color: $gk-accent-blue; font-weight: 600; border-bottom-color: $gk-accent-blue; }
  }
}

.fp-side-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 8px 10px 20px;
}

.qgroup {
  font-size: 11.5px;
  color: #5A6560;
  letter-spacing: 1.5px;
  padding: 15px 4px 7px;
  &:first-child { padding-top: 6px; }
}

.qitem {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  border-radius: 10px;
  cursor: pointer;
  font-size: 13px;
  color: $gk-text-main;
  transition: all 0.18s;
  margin-bottom: 3px;
  &:hover { background: $gk-accent-soft; }
  &.on { background: linear-gradient(135deg, rgba(74, 124, 116, 0.2), rgba(200, 121, 75, 0.12)); box-shadow: inset 2px 0 0 $gk-accent-blue; }
  .dot { font-size: 11px; width: 14px; text-align: center; flex-shrink: 0; }
  .txt { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .meta { font-size: 11px; color: $gk-text-soft; flex-shrink: 0; }
  .btn { flex-shrink: 0; }
}

.tnode {
  padding: 8px 6px;
  border-radius: 8px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13.5px;
  color: $gk-text-main;
  &:hover { background: $gk-accent-soft; }
  &.on { background: rgba(74, 124, 116, 0.18); font-weight: 600; }
  &.l1 { font-weight: 600; }
  &.l2 { padding-left: 20px; }
  &.l3 { padding-left: 36px; font-size: 13px; }
  .arw { font-size: 9px; color: $gk-text-soft; width: 10px; }
  .dot-st {
    width: 9px;
    height: 9px;
    border-radius: 50%;
    margin-left: auto;
    flex-shrink: 0;
    background: transparent;
    border: 1px solid rgba(122, 140, 160, 0.6);
    &.draft { background: #B7C3D0; border-color: transparent; }
    &.stuck { background: $gk-accent-coral; border-color: transparent; }
    &.review { background: #B8860B; border-color: transparent; }
    &.mastered { background: #5B9B6B; border-color: transparent; }
  }
}

.empty-line {
  font-size: 12.5px;
  color: $gk-text-soft;
  padding: 6px 12px;
  line-height: 1.8;
}

// 接口失败提示（刻意与「空列表」不同：空列表是灰字，这里是橙框 + 重试）
.side-err {
  margin: 8px 6px;
  padding: 10px 12px;
  font-size: 12.5px;
  line-height: 1.8;
  color: $gk-accent-coral;
  background: rgba(200, 121, 75, 0.1);
  border: 1px solid rgba(200, 121, 75, 0.32);
  border-radius: 10px;
  .retry {
    color: $gk-accent-blue;
    cursor: pointer;
    font-weight: 600;
    margin-left: 4px;
    text-decoration: underline;
  }
}

// ==================== 右栏 ====================
.fp-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.fp-idle {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  gap: 14px;
  padding: 40px;
  .idle-title { font-size: 26px; font-weight: 700; font-family: $blog-font-kaiti; letter-spacing: 4px; color: $gk-text-main; }
  .idle-desc { font-size: 14px; line-height: 2; color: $gk-text-soft; }
  .idle-steps {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
    justify-content: center;
    font-size: 12.5px;
    color: $gk-accent-blue;
    .arw { opacity: 0.5; }
  }
  .idle-hint { font-size: 12.5px; color: $gk-text-soft; }
}

.fp-head {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 18px 22px 14px;
  flex-shrink: 0;
  border-bottom: 1px solid $gk-glass-border;
  h2 { font-size: 19px; font-family: $blog-font-kaiti; letter-spacing: 1px; color: $gk-text-main; }
  .crumb { font-size: 12px; color: $gk-text-soft; margin-top: 5px; }
  .hright { margin-left: auto; display: flex; align-items: center; gap: 14px; }
}

.fp-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 18px 22px 26px;
}

.badge {
  font-size: 11.5px;
  padding: 3px 10px;
  border-radius: 20px;
  font-weight: 600;
  &.small { font-size: 11px; padding: 1px 8px; }
  &.draft { background: rgba(122, 140, 160, 0.2); color: #5E7186; }
  &.stuck { background: rgba(200, 121, 75, 0.2); color: $gk-accent-coral; }
  &.review { background: rgba(184, 134, 11, 0.18); color: #B8860B; }
  &.mastered { background: rgba(91, 155, 107, 0.18); color: #5B9B6B; }
}

.stars {
  font-size: 12px;
  letter-spacing: 2px;
  color: #B8860B;
  cursor: pointer;
  user-select: none;
  &.big { font-size: 16px; }
  i {
    font-style: normal;
    opacity: 0.25;
    &.on { opacity: 1; }
    &.ok { color: #5B9B6B; }
  }
}

// ---------- 第 0 步：知识点选择 ----------
.picker {
  background: rgba(200, 121, 75, 0.1);
  border: 1px solid rgba(200, 121, 75, 0.3);
  border-radius: $blog-radius;
  padding: 16px 18px;
  margin-bottom: 18px;
}
.picker-h {
  font-size: 14px;
  font-weight: 700;
  color: $gk-text-main;
  .hint { font-weight: 400; font-size: 12px; color: $gk-text-soft; margin-left: 8px; }
}
.picker-sub { margin: 8px 0; font-size: 12.5px; color: $gk-text-soft; .hint { margin-left: 6px; } }
.picker-opts {
  display: flex;
  flex-direction: column;
  gap: 3px;
  label {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 13.5px;
    padding: 7px 10px;
    border-radius: 8px;
    cursor: pointer;
    color: $gk-text-main;
    &:hover { background: rgba(255, 255, 255, 0.6); }
    input { accent-color: $gk-accent-blue; }
    .p-path { font-size: 11.5px; color: $gk-text-soft; margin-left: auto; }
  }
}

// ---------- 关联题目 ----------
.rel-q {
  background: rgba(255, 255, 255, 0.4);
  border: 1px solid $gk-glass-border;
  border-radius: $blog-radius;
  margin-bottom: 18px;
  overflow: hidden;
  summary {
    padding: 12px 16px;
    font-size: 13.5px;
    cursor: pointer;
    user-select: none;
    color: $gk-text-main;
    .caret { color: $gk-text-soft; margin-left: 4px; }
  }
  .qm {
    padding: 0 16px 16px;
    .stem { font-size: 13.5px; line-height: 1.85; color: $gk-text-main; ::v-deep img { max-width: 100%; } }
    .opts { font-size: 12.5px; color: $gk-text-soft; margin-top: 8px; word-break: break-all; }
    .answer-row { margin-top: 10px; display: flex; gap: 10px; align-items: center; font-size: 12.5px; flex-wrap: wrap; }
    .mine b { &.bad { color: $gk-accent-coral; } }
    .revealed b { &.ok { color: #5B9B6B; } }
    .analysis { margin-top: 10px; font-size: 13px; line-height: 1.8; color: $gk-text-main; }
  }
}
.locked {
  background: rgba(122, 140, 160, 0.14);
  border-radius: 8px;
  padding: 6px 11px;
  color: #5E7186;
  cursor: pointer;
  user-select: none;
}

// ---------- 四步 ----------
.step {
  padding: 16px 0;
  border-bottom: 1px dashed rgba(74, 124, 116, 0.16);
  &:last-of-type { border-bottom: none; }
}
.step-h {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
  .n {
    width: 22px;
    height: 22px;
    flex-shrink: 0;
    border-radius: 50%;
    background: $gk-accent-blue;
    color: #fff;
    font-size: 12px;
    font-weight: 700;
    display: flex;
    align-items: center;
    justify-content: center;
  }
  .t { font-size: 14.5px; font-weight: 700; color: $gk-text-main; }
  .hint { font-size: 12px; color: $gk-text-soft; }
  .right { margin-left: auto; font-size: 12px; color: $gk-text-soft; }
}

.editor {
  width: 100%;
  min-height: 110px;
  border: 1px solid $gk-glass-border;
  border-radius: $blog-radius;
  background: rgba(255, 255, 255, 0.5);
  padding: 13px 15px;
  font-size: 14.5px;
  line-height: 1.9;
  color: $gk-text-main;
  font-family: inherit;
  outline: none;
  resize: vertical;
  &:focus { border-color: $gk-accent-blue; }
  &.short { min-height: 64px; margin-top: 10px; }
  &:read-only { background: rgba(122, 140, 160, 0.1); color: $gk-text-soft; }
}

.locked-note {
  margin-top: 8px;
  font-size: 12px;
  color: $gk-text-soft;
  background: rgba(122, 140, 160, 0.12);
  border-radius: 8px;
  padding: 8px 12px;
  line-height: 1.7;
}

.stuck-chips {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  span {
    padding: 6px 14px;
    border-radius: 20px;
    font-size: 12.5px;
    cursor: pointer;
    background: rgba(255, 255, 255, 0.5);
    border: 1px solid $gk-glass-border;
    color: $gk-text-main;
    transition: all 0.2s;
    &.on { background: rgba(200, 121, 75, 0.2); border-color: $gk-accent-coral; color: $gk-accent-coral; font-weight: 600; }
  }
}

.baseline {
  background: rgba(122, 140, 160, 0.1);
  border-radius: $blog-radius;
  margin-bottom: 10px;
  overflow: hidden;
  .baseline-h { padding: 9px 13px; font-size: 12.5px; color: $gk-text-soft; cursor: pointer; user-select: none; }
  .baseline-body { padding: 0 13px 12px; font-size: 13.5px; line-height: 1.85; color: $gk-text-main; border-top: 1px dashed rgba(74, 124, 116, 0.18); padding-top: 10px; }
}

.row { display: flex; align-items: center; gap: 16px; margin-bottom: 10px; }
.row-label { font-size: 13.5px; color: $gk-text-main; width: 46px; flex-shrink: 0; }

.sched {
  margin-top: 12px;
  background: rgba(74, 124, 116, 0.1);
  border-radius: 10px;
  padding: 10px 14px;
  font-size: 13px;
  color: $gk-text-main;
  b { color: $gk-accent-blue; }
  .hint { color: $gk-text-soft; font-size: 12px; }
}

// ---------- 复习时间线 ----------
.timeline { display: flex; flex-direction: column; gap: 10px; }
.tl-item {
  background: rgba(255, 255, 255, 0.42);
  border: 1px solid $gk-glass-border;
  border-radius: $blog-radius;
  padding: 12px 14px;
}
.tl-h {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: $gk-text-soft;
  margin-bottom: 8px;
  .tl-idx { font-weight: 700; color: $gk-accent-blue; }
  .tl-mastery { margin-left: auto; }
}
.tl-body { font-size: 13.5px; line-height: 1.8; color: $gk-text-main; }
.tl-stuck {
  margin-top: 8px;
  font-size: 12.5px;
  color: $gk-accent-coral;
  background: rgba(200, 121, 75, 0.1);
  border-radius: 8px;
  padding: 7px 11px;
}

// ---------- 底部 ----------
.fp-foot {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 15px 22px;
  flex-shrink: 0;
  border-top: 1px solid $gk-glass-border;
  background: rgba(255, 255, 255, 0.34);
  .right { margin-left: auto; font-size: 12.5px; color: $gk-text-soft; }
}

// ---------- 按钮 ----------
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
  &.coral { background: $gk-accent-coral; }
}
</style>
