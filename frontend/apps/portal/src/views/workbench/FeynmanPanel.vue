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
            <template v-for="lv1 in tree" :key="'lv1-' + lv1.id">
              <div class="tnode l1" @click="toggleNode(lv1)">
                <span class="arw">{{ isOpen(lv1) ? '▾' : '▸' }}</span>{{ lv1.name }}
                <span class="dot-st" :class="lv1.nodeStatus"></span>
              </div>
              <template v-if="isOpen(lv1)">
                <template v-for="lv2 in (lv1.children || [])" :key="'lv2-' + lv2.id">
                  <div class="tnode l2" @click="toggleNode(lv2)">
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
      <!-- 保存后的学习小结：让一次完整的讲清过程有结果、有回声 -->
      <div v-if="saveSummary" class="completion-overlay">
        <div class="completion-card">
          <div class="completion-kicker">本次讲台小结</div>
          <h2>{{ saveSummary.title }}</h2>
          <div class="completion-result">
            <span class="badge" :class="saveSummary.status">{{ statusText(saveSummary.status) }}</span>
            <span>累计复习 {{ saveSummary.reviewCount }} 次</span>
          </div>

          <div class="completion-grid">
            <div>
              <span>掌握度变化</span>
              <b>{{ saveSummary.masteryChange }}</b>
            </div>
            <div>
              <span>下次复习</span>
              <b>{{ formatDateTime(saveSummary.nextReviewTime) }}</b>
            </div>
            <div>
              <span>今日完成</span>
              <b>{{ saveSummary.todayText }}</b>
            </div>
            <div>
              <span>当前知识点</span>
              <b>{{ saveSummary.kpName || '未命名知识点' }}</b>
            </div>
          </div>

          <div v-if="saveSummary.stuckPoints || (saveSummary.stuckTags && saveSummary.stuckTags.length)" class="completion-stuck">
            <span>本次仍卡在这里</span>
            <template v-if="saveSummary.stuckTags && saveSummary.stuckTags.length">
              <b v-for="tag in saveSummary.stuckTags" :key="tag" class="inline-tag">{{ tag }}</b>
            </template>
            {{ saveSummary.stuckPoints }}
          </div>
          <div class="completion-advice">{{ saveSummary.advice }}</div>

          <div class="completion-actions">
            <button class="btn" @click="closeSummary">返回当前卡片</button>
            <button v-if="saveSummary.nextKpId" class="btn ghost" @click="continueNext">
              继续讲下一张
            </button>
            <button v-else class="btn ghost" @click="backToIdle">回到讲台</button>
          </div>
        </div>
      </div>

      <!-- 未选卡 -->
      <div v-if="mode === 'idle'" class="fp-idle">
        <div class="idle-stage">
          <div class="idle-head">
            <div>
              <div class="idle-eyebrow">今日讲台</div>
              <div class="idle-title">{{ idleTitle }}</div>
              <div class="idle-desc">{{ idleDesc }}</div>
            </div>
            <div class="idle-today">
              <b>{{ todayStudy.completed || 0 }}</b>
              <span>
                {{ todayStudy.actions ? '张卡 · ' + todayStudy.actions + ' 次复述' : '今天已完成复述' }}
              </span>
            </div>
          </div>

          <div v-if="queueError" class="idle-error">
            待办没有取到，先确认登录状态或后端服务。
            <span @click="loadQueue()">重新加载</span>
          </div>
          <div v-else class="idle-actions">
            <button class="btn idle-primary" @click="startPrimary">{{ primaryAction.label }}</button>
            <button class="btn ghost" @click="switchToTree">从知识树选一个</button>
          </div>

          <div class="idle-metrics">
            <button
              class="idle-metric due"
              :disabled="!queue.dueTotal"
              @click="openQueueCard(queue.due)">
              <span class="metric-num">{{ queue.dueTotal || 0 }}</span>
              <span class="metric-label">今日到期</span>
              <small>{{ queue.dueTotal ? '先复习再往下练' : '今天没有到期卡' }}</small>
            </button>
            <button
              class="idle-metric wrong"
              :disabled="!queue.pendingWrongTotal"
              @click="openQueueWrong(queue.pendingWrong)">
              <span class="metric-num">{{ queue.pendingWrongTotal || 0 }}</span>
              <span class="metric-label">待讲错题</span>
              <small>{{ queue.pendingWrongTotal ? '错题不欠账' : '错题都讲过了' }}</small>
            </button>
            <button
              class="idle-metric undone"
              :disabled="!queue.undone.length"
              @click="openQueueCard(queue.undone)">
              <span class="metric-num">{{ queue.undone.length || 0 }}</span>
              <span class="metric-label">未完成卡片</span>
              <small>{{ queue.undone.length ? '补完这一步就闭环' : '没有半途而废的卡' }}</small>
            </button>
          </div>

          <div v-if="lastStudy" class="idle-recent">
            <div>
              <span>上次讲到</span>
              <b>{{ lastStudy.kpName }}</b>
              <small>{{ formatDateTime(lastStudy.time) }} · {{ statusText(lastStudy.status) }}</small>
            </div>
            <button class="btn ghost mini" @click="continueLast">继续上次</button>
          </div>

          <div class="idle-flow">
            <span>① 用自己的话复述</span><span>→</span>
            <span>② 记下卡壳点</span><span>→</span>
            <span>③ 补漏后再讲一遍</span><span>→</span>
            <span>④ 保存并安排复习</span>
          </div>
        </div>
      </div>

      <template v-else>
        <!-- 卡头 -->
        <div class="fp-head">
          <div>
            <h2>{{ headTitle }}</h2>
            <div class="crumb">{{ headCrumb }}</div>
            <div v-if="kpDescription" class="kp-desc">
              <b>概念提示</b>
              <span>{{ kpDescription }}</span>
            </div>
          </div>
          <div class="hright">
            <button
              v-if="mode === 'review' && !saveSummary"
              class="btn ghost mini edit-card"
              @click="editingCard ? cancelEditCard() : startEditCard()">
              {{ editingCard ? '取消编辑' : '编辑卡片' }}
            </button>
            <span v-if="draftSavedAt" class="draft-state">草稿已保存 {{ formatTime(draftSavedAt) }}</span>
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
          <div v-else-if="mode !== 'draft'" class="rel-q-empty">
            <div>
              <b>当前知识点还没有挂载例题</b>
              <span>挂一道资料分析题后，就能把抽象公式和材料、选项、解析对应起来。</span>
            </div>
            <button class="btn ghost mini" @click="goLinkQuestion">去挂一道题</button>
          </div>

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
              :readonly="mode === 'review' && !editingCard"
              :placeholder="explanationPlaceholder"></textarea>
            <div v-if="mode === 'review' && !editingCard" class="locked-note">
              基线默认锁定，避免一时冲动改写；确需修正可点右上角「编辑卡片」，历史复述仍会保留。
            </div>
            <div v-else-if="mode === 'review' && editingCard" class="locked-note editing">
              正在修正卡片当前内容；已经保存的旧复述仍保留在下方时间线。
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
                :class="{ on: form.stuckTags.indexOf(c) >= 0 }"
                @click="toggleStuck(c)">{{ c }}</span>
            </div>
            <textarea
              v-model="form.stuckPoints"
              class="editor short"
              :placeholder="stuckPlaceholder"></textarea>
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
              :placeholder="secondExplanationPlaceholder"></textarea>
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
                <span :class="{ on: form.status === 'draft' }" @click="setStatus('draft')">复述中</span>
                <span :class="{ on: form.status === 'stuck' }" @click="setStatus('stuck')">卡壳</span>
                <span :class="{ on: form.status === 'review' }" @click="setStatus('review')">需复习</span>
                <span :class="{ on: form.status === 'mastered' }" @click="setStatus('mastered')">已掌握</span>
              </div>
            </div>
            <div class="self-assess-hint">
              <b>{{ scheduleHint }}</b>
              <span>1星1天 · 2星2天 · 3星4天 · 4星7天 · 5星15天；卡壳固定1天，复述中不排期。</span>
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
                <div v-if="timelineStuckTags(r).length" class="tl-tags">
                  <span v-for="tag in timelineStuckTags(r)" :key="tag">{{ tag }}</span>
                </div>
                <div v-if="stripLegacyStuckTags(r.stuckPoints)" class="tl-stuck">补充：{{ stripLegacyStuckTags(r.stuckPoints) }}</div>
              </div>
            </div>
          </div>
        </div>

        <!-- 底部操作 -->
        <div class="fp-foot">
          <button class="btn" :disabled="submitting || mode === 'draft'" @click="save()">
            {{ submitting ? '保存中…' : (editingCard ? '保存修正' : '保存') }}
          </button>
          <button class="btn ghost" :disabled="submitting || mode === 'draft'" @click="save(true)">
            保存并讲下一张 →
          </button>
          <div class="right">
            <span v-if="mode === 'create'">新建卡片</span>
            <span v-else-if="mode === 'review'">复习模式 · 已复习 {{ (card && card.reviewCount) || 0 }} 次</span>
            <span class="draft-hint">编辑内容会自动保存为草稿</span>
          </div>
        </div>
      </template>
    </main>
  </div>
</template>

<script>
import { getFeynmanQueue, getCardByKp, getCard, addCard, updateCard, reviewCard } from '@shared/api/blog_workbench/feynman'
import { getKpTree, listLinkedQuestions } from '@shared/api/blog_workbench/kp'
import { getQuestion } from '@shared/api/blog_workbench/xingce'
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
      editingCard: false,
      editSnapshot: null,
      pickerModule: '',
      form: this.blankForm(),
      submitting: false,
      lastSaved: null,
      saveSummary: null,
      lastStudy: null,
      todayStudy: {},
      draftSavedAt: null,
      draftTimer: null,
      draftInitializing: false,
      draftDirty: false,
      hasUnsavedDraft: false,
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
    primaryAction() {
      if (this.queueError) {
        return { type: 'retry', label: '重新加载待办' }
      }
      if (this.queue.dueTotal) {
        return { type: 'due', label: `开始复习 ${this.queue.dueTotal} 张到期卡` }
      }
      if (this.queue.pendingWrongTotal) {
        return { type: 'wrong', label: `讲清 ${this.queue.pendingWrongTotal} 道待讲错题` }
      }
      if (this.queue.undone.length) {
        return { type: 'undone', label: `继续 ${this.queue.undone.length} 张未完成卡` }
      }
      if (this.lastStudy) {
        return { type: 'last', label: `继续上次：${this.lastStudy.kpName}` }
      }
      return { type: 'tree', label: '从知识树开始第一张卡' }
    },
    idleTitle() {
      if (this.queueError) {
        return '先把待办取回来'
      }
      if (this.queue.dueTotal) {
        return '先把今天该复习的讲清'
      }
      if (this.queue.pendingWrongTotal) {
        return '从一道错题开始讲清'
      }
      if (this.queue.undone.length) {
        return '把没讲完的卡补完整'
      }
      if (this.lastStudy) {
        return '接着上次继续讲'
      }
      return '从一张卡开始讲清'
    },
    idleDesc() {
      if (this.queueError) {
        return '待办数据暂时不可用。重新加载不会影响已经自动保存的草稿。'
      }
      if (this.queue.dueTotal) {
        return `今天有 ${this.queue.dueTotal} 张卡到期。先复习，再处理错题和未完成卡片。`
      }
      if (this.queue.pendingWrongTotal) {
        return `还有 ${this.queue.pendingWrongTotal} 道错题没有讲清。挑一道，用自己的话说出它真正考什么。`
      }
      if (this.queue.undone.length) {
        return `有 ${this.queue.undone.length} 张卡停在复述中途。补上卡壳点和二次复述，就能形成一次完整闭环。`
      }
      return '假装对面是个没考过公务员的人，用自己的话讲清楚。讲不顺的地方，就是下一次要补的漏洞。'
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
    kpDescription() {
      const leaf = this.findLeaf(this.form.knowledgePointId)
      return (leaf && leaf.description) || ''
    },
    explanationPlaceholder() {
      const leaf = this.findLeaf(this.form.knowledgePointId) || {}
      if (leaf.module === '资料') {
        return '例如：先说题目问的是哪一年，再判断求基期量、基期比重还是基期平均数。基期量可以现期减增长量，也可以现期除以 1 加增长率…'
      }
      if (leaf.module === '判断') {
        return '例如：削弱题的骨架是「论点 + 论据 → 结论」。要削弱，就找它中间跳掉的那一步…'
      }
      return '假装对面是个没考过公务员的人，先用一句话说清它解决什么问题，再按步骤讲下去…'
    },
    stuckPlaceholder() {
      const leaf = this.findLeaf(this.form.knowledgePointId) || {}
      if (leaf.module === '资料') {
        return '比如：公式会背，但看到增长量时没想到可以直接相减；或者不会根据选项差距选择估算…'
      }
      return '比如：知道大概方向，但中间某一步说不清，或者只能背术语、不能用自己的话解释…'
    },
    secondExplanationPlaceholder() {
      const leaf = this.findLeaf(this.form.knowledgePointId) || {}
      if (leaf.module === '资料') {
        return '把公式、适用条件、易错时间和计算取舍补完整，再用最直白的话重讲一次…'
      }
      return '把第一次讲不顺的地方补上，用最直白的话重讲一次…'
    },
    scheduleHint() {
      const status = this.form.status
      if (status === 'draft') {
        return '当前：复述中，暂不排期'
      }
      if (status === 'stuck') {
        return '当前：卡壳，固定 1 天后复习'
      }
      const level = Number(this.form.masteryLevel || 0)
      if (!level) {
        return '当前：掌握度为 0，保存后暂不排期'
      }
      const baseDays = [0, 1, 2, 4, 7, 15][Math.min(level, 5)]
      const reviewCount = this.card ? (this.card.reviewCount || 0) : (this.form.secondExplanation ? 2 : 1)
      const days = status === 'mastered' && reviewCount >= 3 ? Math.round(baseDays * 1.5) : baseDays
      return `当前预计：${days} 天后复习（以服务端保存结果为准）`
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
    this.loadLocalStudyState()
    this.loadQueue()
    this.loadTree().then(() => this.handleQuery(this.$route.query))
  },
  mounted() {
    window.addEventListener('beforeunload', this.handleBeforeUnload)
  },
  beforeUnmount() {
    window.removeEventListener('beforeunload', this.handleBeforeUnload)
    if (this.draftTimer) {
      clearTimeout(this.draftTimer)
    }
  },
  watch: {
    // keep-alive 下组件常驻，从「今日」「刷题」跳进来时只会变 query，不会重新 created
    '$route.query': function (q) {
      this.handleQuery(q)
    },
    form: {
      deep: true,
      handler() {
        if (this.draftInitializing || this.mode === 'idle' || this.mode === 'draft') {
          return
        }
        this.draftDirty = true
        this.scheduleDraftPersist()
      }
    }
  },
  methods: {
    stripHtml,

    // ---------- 本地学习状态 ----------
    userStorageKey() {
      const user = this.$store.state.user || {}
      return String(user.name || user.id || 'anonymous').replace(/[^\w-]/g, '_')
    },

    storageKey(kind, suffix) {
      return ['blog', 'feynman', kind, this.userStorageKey(), suffix].filter(Boolean).join(':')
    },

    localDateKey() {
      const d = new Date()
      const month = String(d.getMonth() + 1).padStart(2, '0')
      const day = String(d.getDate()).padStart(2, '0')
      return d.getFullYear() + '-' + month + '-' + day
    },

    readStorage(key) {
      try {
        const raw = window.localStorage.getItem(key)
        return raw ? JSON.parse(raw) : null
      } catch (e) {
        return null
      }
    },

    writeStorage(key, value) {
      try {
        window.localStorage.setItem(key, JSON.stringify(value))
      } catch (e) {
        // 私人浏览器或存储空间不足时不影响正常保存
      }
    },

    removeStorage(key) {
      try {
        window.localStorage.removeItem(key)
      } catch (e) {
        // 忽略本地存储不可用
      }
    },

    loadLocalStudyState() {
      this.lastStudy = this.readStorage(this.storageKey('recent'))
      this.todayStudy = this.readStorage(this.storageKey('today', this.localDateKey())) || {}
    },

    resetDraftTracking() {
      this.draftSavedAt = null
      this.hasUnsavedDraft = false
      this.draftDirty = false
      if (this.draftTimer) {
        clearTimeout(this.draftTimer)
        this.draftTimer = null
      }
    },

    draftKey(kpId) {
      return this.storageKey('draft', String(kpId || ''))
    },

    restoreDraft(kpId, mode) {
      if (!kpId) {
        return
      }
      const draft = this.readStorage(this.draftKey(kpId))
      if (!draft || draft.mode !== mode) {
        return
      }
      const hasContent = draft.myExplanation || draft.secondExplanation || draft.stuckPoints ||
        (Array.isArray(draft.stuckTags) && draft.stuckTags.length)
      if (!hasContent && !draft.masteryLevel && (!draft.status || draft.status === 'draft')) {
        return
      }
      this.draftInitializing = true
      if (mode === 'create') {
        this.form.myExplanation = draft.myExplanation || ''
      }
      this.form.stuckPoints = draft.stuckPoints || ''
      this.form.stuckTags = Array.isArray(draft.stuckTags) ? draft.stuckTags : []
      this.form.secondExplanation = draft.secondExplanation || ''
      this.form.status = draft.status || this.form.status
      this.form.masteryLevel = draft.masteryLevel || 0
      this.draftSavedAt = draft.savedAt
      this.draftDirty = true
      this.hasUnsavedDraft = true
      this.$nextTick(() => {
        this.draftInitializing = false
      })
      this.$message.info('已恢复上次未保存的草稿')
    },

    scheduleDraftPersist() {
      if (this.draftInitializing) {
        return
      }
      if (this.draftTimer) {
        clearTimeout(this.draftTimer)
      }
      this.draftTimer = setTimeout(() => {
        this.persistDraft()
      }, 500)
    },

    flushPendingDraft() {
      if (!this.draftDirty) {
        return
      }
      if (this.draftTimer) {
        clearTimeout(this.draftTimer)
        this.draftTimer = null
      }
      this.persistDraft()
    },

    persistDraft() {
      if (!this.draftDirty) {
        return
      }
      const kpId = this.form.knowledgePointId
      if (!kpId || (this.mode !== 'create' && this.mode !== 'review')) {
        return
      }
      const hasContent = this.form.myExplanation || this.form.secondExplanation || this.form.stuckPoints ||
        this.form.stuckTags.length
      if (!hasContent && !this.form.masteryLevel && this.form.status === 'draft') {
        this.removeStorage(this.draftKey(kpId))
        this.resetDraftTracking()
        return
      }
      const savedAt = new Date().toISOString()
      this.writeStorage(this.draftKey(kpId), {
        mode: this.mode,
        knowledgePointId: kpId,
        myExplanation: this.form.myExplanation,
        secondExplanation: this.form.secondExplanation,
        stuckPoints: this.form.stuckPoints,
        stuckTags: this.form.stuckTags,
        status: this.form.status,
        masteryLevel: this.form.masteryLevel,
        savedAt: savedAt
      })
      this.draftSavedAt = savedAt
      this.hasUnsavedDraft = true
    },

    clearDraft(kpId) {
      if (kpId) {
        this.removeStorage(this.draftKey(kpId))
      }
      this.resetDraftTracking()
    },

    handleBeforeUnload(ev) {
      if (!this.hasUnsavedDraft) {
        return
      }
      ev.preventDefault()
      ev.returnValue = ''
    },

    // ---------- 表单 ----------
    blankForm() {
      return {
        knowledgePointId: null,
        myExplanation: '',
        stuckPoints: '',
        stuckTags: [],
        secondExplanation: '',
        status: 'draft',
        masteryLevel: 0
      }
    },

    setStatus(status) {
      this.form.status = status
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

    // ---------- 讲台首屏 ----------
    startPrimary() {
      const type = this.primaryAction.type
      if (type === 'retry') {
        this.loadQueue()
      } else if (type === 'due') {
        this.openQueueCard(this.queue.due)
      } else if (type === 'wrong') {
        this.openQueueWrong(this.queue.pendingWrong)
      } else if (type === 'undone') {
        this.openQueueCard(this.queue.undone)
      } else if (type === 'last') {
        this.continueLast()
      } else {
        this.switchToTree()
      }
    },

    openQueueCard(cards) {
      if (cards && cards.length) {
        this.openFromKp(cards[0].knowledgePointId)
      }
    },

    openQueueWrong(wrongList) {
      if (wrongList && wrongList.length) {
        this.openFromQuestion(wrongList[0].questionId)
      }
    },

    continueLast() {
      if (!this.lastStudy || !this.lastStudy.cardId) {
        this.switchToTree()
        return
      }
      getCard(this.lastStudy.cardId)
        .then(res => {
          if ((res.code === 0 || res.code === 200) && res.data) {
            this.enterReview(res.data)
          } else {
            this.$message.warning('上次的卡片已不可用，请从待讲列表重新选择')
          }
        })
        .catch(() => {})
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
      this.flushPendingDraft()
      this.resetDraftTracking()
      this.saveSummary = null
      this.revealedAnswer = false
      this.showBaseline = false
      this.editingCard = false
      this.editSnapshot = null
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
      this.flushPendingDraft()
      this.resetDraftTracking()
      this.saveSummary = null
      this.revealedAnswer = false
      this.showBaseline = false
      this.editingCard = false
      this.editSnapshot = null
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
      this.draftInitializing = true
      const keepQuestion = this.question
      this.form = this.blankForm()
      this.form.knowledgePointId = kpId
      this.card = null
      this.cardId = null
      this.mode = 'create'
      // 从错题进来的话保留题目，建卡时顺手把它挂到该知识点下
      this.question = keepQuestion
      this.loadLinkedQuestions(kpId)
      this.restoreDraft(kpId, 'create')
      this.$nextTick(() => {
        this.draftInitializing = false
      })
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
      this.draftInitializing = true
      this.editingCard = false
      this.editSnapshot = null
      this.card = card
      this.cardId = card.id
      this.mode = 'review'
      this.question = null
      this.linkedQuestions = []
      this.form = {
        knowledgePointId: card.knowledgePointId,
        myExplanation: card.myExplanation || '',
        stuckPoints: this.stripLegacyStuckTags(card.stuckPoints),
        stuckTags: this.timelineStuckTags(card),
        secondExplanation: '',
        status: card.status || 'review',
        masteryLevel: card.masteryLevel || 0
      }
      this.restoreDraft(card.knowledgePointId, 'review')
      this.$nextTick(() => {
        this.draftInitializing = false
      })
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
            questionType: n.questionType,
            description: n.description,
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
      this.openNodes[node.id] = !this.openNodes[node.id]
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
      const tags = this.form.stuckTags.slice()
      const i = tags.indexOf(text)
      if (i >= 0) {
        tags.splice(i, 1)
      } else {
        tags.push(text)
      }
      this.form.stuckTags = tags
    },

    parseStuckTags(raw) {
      if (Array.isArray(raw)) {
        return raw
      }
      if (!raw) {
        return []
      }
      try {
        const parsed = JSON.parse(raw)
        return Array.isArray(parsed) ? parsed.filter(Boolean) : []
      } catch (e) {
        return []
      }
    },

    legacyStuckTags(text) {
      const source = String(text || '')
      return this.stuckOptions.filter(tag =>
        new RegExp('(^|；)' + tag + '(?=；|$)').test(source)
      )
    },

    timelineStuckTags(row) {
      const tags = this.parseStuckTags(row && row.stuckTags)
        .concat(this.legacyStuckTags(row && row.stuckPoints))
      return tags.filter((tag, index) => tag && tags.indexOf(tag) === index)
    },

    stripLegacyStuckTags(text) {
      let cleaned = String(text || '')
      this.stuckOptions.forEach(tag => {
        cleaned = cleaned.replace(new RegExp('(^|；)' + tag + '(?=；|$)', 'g'), '$1')
      })
      return cleaned.replace(/^；+|；+$/g, '').replace(/；{2,}/g, '；').trim()
    },

    startEditCard() {
      this.editSnapshot = {
        myExplanation: this.form.myExplanation,
        stuckPoints: this.form.stuckPoints,
        stuckTags: this.form.stuckTags.slice(),
        status: this.form.status,
        masteryLevel: this.form.masteryLevel
      }
      this.editingCard = true
    },

    cancelEditCard() {
      if (this.editSnapshot) {
        this.draftInitializing = true
        this.form.myExplanation = this.editSnapshot.myExplanation
        this.form.stuckPoints = this.editSnapshot.stuckPoints
        this.form.stuckTags = this.editSnapshot.stuckTags.slice()
        this.form.status = this.editSnapshot.status
        this.form.masteryLevel = this.editSnapshot.masteryLevel
        this.clearDraft(this.form.knowledgePointId)
        this.$nextTick(() => {
          this.draftInitializing = false
        })
      }
      this.editingCard = false
      this.editSnapshot = null
    },

    goLinkQuestion() {
      const kpId = this.form.knowledgePointId
      if (!kpId) {
        return
      }
      this.$router.push({
        name: 'GongkaoWorkbenchKp',
        query: { kpId: String(kpId), tab: 'link' }
      }).catch(() => {})
    },

    // ---------- 保存 ----------
    save(andNext) {
      if (this.submitting || this.mode === 'draft') {
        return
      }
      const before = {
        hasCard: !!this.card,
        status: this.card ? this.card.status : '',
        masteryLevel: this.card ? (this.card.masteryLevel || 0) : 0,
        reviewCount: this.card ? (this.card.reviewCount || 0) : 0
      }
      const payload = {
        knowledgePointId: this.form.knowledgePointId,
        myExplanation: this.form.myExplanation,
        stuckPoints: this.form.stuckPoints,
        stuckTags: JSON.stringify(this.form.stuckTags || []),
        secondExplanation: this.form.secondExplanation,
        status: this.form.status,
        masteryLevel: this.form.masteryLevel
      }
      this.submitting = true
      const editMode = this.editingCard
      const req = editMode
        ? updateCard(Object.assign({ id: this.cardId, secondExplanation: this.card ? this.card.secondExplanation : '' }, payload))
        : (this.mode === 'create'
          ? addCard(Object.assign({ source: this.question && this.question.id ? 'wrongbook' : 'manual', sourceQuestionId: this.question ? this.question.id : null }, payload))
          : reviewCard(this.cardId, payload))

      req
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            const saved = res.data
            if (editMode) {
              this.clearDraft(this.form.knowledgePointId)
              this.lastSaved = saved
              this.enterReview(saved)
              this.loadTree()
              this.$message.success('卡片已更新，历史复述仍保留在时间线')
              return
            }
            const next = andNext ? this.nextInQueue(saved) : null
            this.clearDraft(this.form.knowledgePointId)
            this.recordStudy(saved, this.mode === 'create' ? (saved.reviewCount || 1) : 1)
            this.lastSaved = saved
            this.saveSummary = this.buildSaveSummary(saved, before, next)
            this.enterReview(saved)
            this.$message.success('已保存')
            // 刷新队列：待讲少一张、状态点更新
            this.loadQueue()
            this.loadTree()
          }
        })
        .catch(() => {
          // request.js 已弹提示（含服务端的防自欺校验文案），保留当前输入让用户改
        })
        .finally(() => {
          this.submitting = false
        })
    },

    buildSaveSummary(saved, before, next) {
      const afterMastery = saved.masteryLevel || 0
      const masteryChange = before.hasCard
        ? before.masteryLevel + ' → ' + afterMastery
        : '首张基线 · ' + afterMastery + ' 分'
      let advice = '这张卡已经进入复习队列。到下次复习时，先尝试不看资料再讲一遍。'
      if (saved.status === 'stuck') {
        advice = '这次找到了卡壳点，它比“看起来会了”更有价值。下次复习先补这一段，再尝试完整复述。'
      } else if (saved.status === 'mastered') {
        advice = '这次已经能独立讲清。之后仍会安排间隔复习，用来确认不是短暂记住。'
      } else if (saved.status === 'draft') {
        advice = '这张卡还在复述中。下次可以从卡壳点和未讲顺的地方继续。'
      }
      const completed = this.todayStudy.completed || 0
      const actions = this.todayStudy.actions || 0
      return {
        cardId: saved.id,
        kpName: saved.kpName || this.kpName,
        knowledgePointId: saved.knowledgePointId,
        status: saved.status,
        reviewCount: saved.reviewCount || 0,
        nextReviewTime: saved.nextReviewTime,
        stuckPoints: saved.stuckPoints,
        stuckTags: this.parseStuckTags(saved.stuckTags),
        masteryChange: masteryChange,
        todayText: completed + ' 张 / ' + actions + ' 次',
        title: saved.status === 'mastered' ? '这张卡，你讲清了' : '这次讲台有结果了',
        advice: advice,
        nextKpId: next ? next.knowledgePointId : null
      }
    },

    recordStudy(saved, actionCount) {
      const now = new Date().toISOString()
      const recent = {
        cardId: saved.id,
        knowledgePointId: saved.knowledgePointId,
        kpName: saved.kpName || this.kpName,
        status: saved.status,
        masteryLevel: saved.masteryLevel,
        time: now
      }
      this.lastStudy = recent
      this.writeStorage(this.storageKey('recent'), recent)

      const todayKey = this.storageKey('today', this.localDateKey())
      const today = this.readStorage(todayKey) || { completed: 0, actions: 0, cardIds: [] }
      const cardIds = Array.isArray(today.cardIds) ? today.cardIds.slice() : []
      if (cardIds.indexOf(saved.id) < 0) {
        cardIds.push(saved.id)
      }
      this.todayStudy = {
        completed: cardIds.length,
        actions: (today.actions || 0) + (actionCount || 1),
        cardIds: cardIds,
        updatedAt: now
      }
      this.writeStorage(todayKey, this.todayStudy)
    },

    closeSummary() {
      this.saveSummary = null
    },

    continueNext() {
      const kpId = this.saveSummary && this.saveSummary.nextKpId
      this.saveSummary = null
      if (kpId) {
        this.openFromKp(kpId)
      }
    },

    backToIdle() {
      this.saveSummary = null
      this.mode = 'idle'
      this.card = null
      this.cardId = null
      this.question = null
      this.linkedQuestions = []
      this.resetDraftTracking()
      this.$router.replace({ query: {} }).catch(() => {})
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

    formatDateTime(value) {
      if (!value) {
        return '暂不排期'
      }
      const date = new Date(value)
      if (isNaN(date.getTime())) {
        return String(value).replace('T', ' ').slice(0, 16)
      }
      const month = String(date.getMonth() + 1).padStart(2, '0')
      const day = String(date.getDate()).padStart(2, '0')
      const hour = String(date.getHours()).padStart(2, '0')
      const minute = String(date.getMinutes()).padStart(2, '0')
      return date.getFullYear() + '-' + month + '-' + day + ' ' + hour + ':' + minute
    },

    formatTime(value) {
      if (!value) {
        return ''
      }
      const d = new Date(value)
      if (isNaN(d.getTime())) {
        return ''
      }
      return String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0')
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
  font-size: 12.5px;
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
  font-size: 13.5px;
  color: $gk-text-main;
  transition: all 0.18s;
  margin-bottom: 3px;
  &:hover { background: $gk-accent-soft; }
  &.on { background: linear-gradient(135deg, rgba(74, 124, 116, 0.2), rgba(200, 121, 75, 0.12)); box-shadow: inset 2px 0 0 $gk-accent-blue; }
  .dot { font-size: 11px; width: 14px; text-align: center; flex-shrink: 0; }
  .txt { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .meta { font-size: 12px; color: $gk-text-soft; flex-shrink: 0; }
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
  font-size: 13px;
  color: $gk-text-soft;
  padding: 6px 12px;
  line-height: 1.8;
}

// 接口失败提示（刻意与「空列表」不同：空列表是灰字，这里是橙框 + 重试）
.side-err {
  margin: 8px 6px;
  padding: 10px 12px;
  font-size: 13px;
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
  position: relative;
}

.fp-idle {
  flex: 1;
  display: flex;
  align-items: flex-start;
  justify-content: flex-start;
  padding: 36px;
  overflow-y: auto;
}

.idle-stage {
  width: min(850px, 100%);
  margin: auto;
  padding: 30px 32px 24px;
  border: 1px solid $gk-glass-border;
  border-radius: $blog-radius-lg;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.72), rgba(246, 244, 236, 0.46)),
    radial-gradient(500px 240px at 100% 0%, rgba(200, 121, 75, 0.12), transparent 65%);
  box-shadow: 0 18px 50px rgba(60, 80, 72, 0.09);
}

.idle-head {
  display: flex;
  align-items: flex-start;
  gap: 24px;
}

.idle-eyebrow {
  margin-bottom: 8px;
  font-size: 12.5px;
  font-weight: 700;
  letter-spacing: 2px;
  color: $gk-accent-blue;
}

.idle-title {
  font-size: 27px;
  line-height: 1.35;
  font-weight: 700;
  font-family: $blog-font-kaiti;
  letter-spacing: 2px;
  color: $gk-text-main;
}

.idle-desc {
  max-width: 600px;
  margin-top: 10px;
  font-size: 14.5px;
  line-height: 1.9;
  color: $gk-text-soft;
}

.idle-today {
  flex-shrink: 0;
  min-width: 138px;
  padding: 14px 16px;
  text-align: center;
  border-radius: 12px;
  background: rgba(74, 124, 116, 0.1);
  b {
    display: block;
    font-size: 30px;
    line-height: 1;
    color: $gk-accent-blue;
  }
  span {
    display: block;
    margin-top: 7px;
    font-size: 12.5px;
    color: $gk-text-soft;
  }
}

.idle-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 24px;
}

.idle-primary {
  min-width: 230px;
  padding: 12px 22px;
  font-size: 15px;
  box-shadow: 0 8px 22px rgba(74, 124, 116, 0.18);
}

.idle-error {
  margin-top: 22px;
  padding: 13px 16px;
  font-size: 13.5px;
  line-height: 1.7;
  color: $gk-accent-coral;
  background: rgba(200, 121, 75, 0.1);
  border: 1px solid rgba(200, 121, 75, 0.28);
  border-radius: 10px;
  span {
    margin-left: 8px;
    font-weight: 700;
    cursor: pointer;
    text-decoration: underline;
  }
}

.idle-metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-top: 24px;
}

.idle-metric {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
  padding: 16px 16px 14px;
  text-align: left;
  border: 1px solid $gk-glass-border;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.48);
  cursor: pointer;
  transition: all 0.18s;
  &:hover:not(:disabled) {
    transform: translateY(-1px);
    border-color: rgba(74, 124, 116, 0.38);
    box-shadow: 0 8px 22px rgba(60, 80, 72, 0.08);
  }
  &:disabled {
    cursor: default;
    opacity: 0.62;
  }
  .metric-num {
    font-size: 24px;
    line-height: 1;
    font-weight: 700;
    color: $gk-text-main;
  }
  .metric-label {
    font-size: 13.5px;
    font-weight: 700;
    color: $gk-text-main;
  }
  small {
    margin-top: 2px;
    font-size: 12.5px;
    line-height: 1.6;
    color: $gk-text-soft;
  }
  &.due .metric-num { color: #B8860B; }
  &.wrong .metric-num { color: $gk-accent-coral; }
  &.undone .metric-num { color: #5E7186; }
}

.idle-recent {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 14px;
  padding: 12px 14px;
  border-radius: 10px;
  background: rgba(74, 124, 116, 0.08);
  > div {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }
  span {
    font-size: 12.5px;
    color: $gk-text-soft;
  }
  b {
    font-size: 13.5px;
    color: $gk-text-main;
  }
  small {
    font-size: 12px;
    color: $gk-text-soft;
  }
  .btn { margin-left: auto; flex-shrink: 0; }
}

.idle-flow {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px dashed rgba(74, 124, 116, 0.18);
  font-size: 12.5px;
  line-height: 1.7;
  color: $gk-text-soft;
  span:nth-child(even) {
    color: $gk-accent-blue;
    opacity: 0.55;
  }
}

// ---------- 学习小结 ----------
.completion-overlay {
  position: absolute;
  z-index: 8;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 28px;
  background: rgba(225, 232, 226, 0.78);
  backdrop-filter: blur(7px);
}

.completion-card {
  width: min(680px, 100%);
  max-height: 100%;
  overflow-y: auto;
  padding: 28px 30px 26px;
  border: 1px solid rgba(74, 124, 116, 0.22);
  border-radius: $blog-radius-lg;
  background: rgba(250, 249, 244, 0.97);
  box-shadow: 0 26px 70px rgba(48, 70, 61, 0.22);
  h2 {
    margin: 8px 0 12px;
    font-size: 25px;
    line-height: 1.4;
    font-family: $blog-font-kaiti;
    letter-spacing: 1px;
    color: $gk-text-main;
  }
}

.completion-kicker {
  font-size: 12.5px;
  font-weight: 700;
  letter-spacing: 2px;
  color: $gk-accent-blue;
}

.completion-result {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: $gk-text-soft;
}

.completion-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  margin: 20px 0 14px;
  > div {
    min-width: 0;
    padding: 13px 14px;
    border: 1px solid $gk-glass-border;
    border-radius: 10px;
    background: rgba(255, 255, 255, 0.54);
  }
  span {
    display: block;
    margin-bottom: 5px;
    font-size: 12.5px;
    color: $gk-text-soft;
  }
  b {
    display: block;
    overflow: hidden;
    font-size: 14px;
    color: $gk-text-main;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.completion-stuck {
  padding: 11px 13px;
  border-radius: 9px;
  background: rgba(200, 121, 75, 0.1);
  font-size: 13px;
  line-height: 1.75;
  color: $gk-text-main;
  span {
    display: block;
    margin-bottom: 3px;
    font-size: 12px;
    font-weight: 700;
    color: $gk-accent-coral;
  }
  .inline-tag {
    display: inline-block;
    margin: 0 6px 3px 0;
    padding: 2px 8px;
    border-radius: 10px;
    background: rgba(200, 121, 75, 0.16);
    color: $gk-accent-coral;
    font-size: 12px;
    font-weight: 600;
  }
}

.completion-advice {
  margin-top: 12px;
  font-size: 13.5px;
  line-height: 1.85;
  color: $gk-text-soft;
}

.completion-actions {
  display: flex;
  gap: 12px;
  margin-top: 20px;
}

.fp-head {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 18px 22px 14px;
  flex-shrink: 0;
  border-bottom: 1px solid $gk-glass-border;
  h2 { font-size: 19px; font-family: $blog-font-kaiti; letter-spacing: 1px; color: $gk-text-main; }
  .crumb { font-size: 13px; line-height: 1.6; color: $gk-text-soft; margin-top: 5px; }
  .kp-desc {
    display: flex;
    align-items: flex-start;
    gap: 8px;
    max-width: 760px;
    margin-top: 8px;
    padding: 8px 11px;
    border-radius: 9px;
    background: rgba(74, 124, 116, 0.08);
    font-size: 12.5px;
    line-height: 1.75;
    color: $gk-text-soft;
    b {
      flex-shrink: 0;
      color: $gk-accent-blue;
    }
  }
  .hright { margin-left: auto; display: flex; align-items: center; gap: 14px; }
}

.draft-state {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 9px;
  border-radius: 20px;
  font-size: 12px;
  color: $gk-accent-blue;
  background: rgba(74, 124, 116, 0.1);
  white-space: nowrap;
  &::before {
    content: '';
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: $gk-accent-blue;
  }
}

.fp-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 18px 22px 26px;
}

.badge {
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 20px;
  font-weight: 600;
  &.small { font-size: 11.5px; padding: 2px 8px; }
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
    .p-path { font-size: 12px; color: $gk-text-soft; margin-left: auto; }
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
    .stem { font-size: 13.5px; line-height: 1.85; color: $gk-text-main; :deep(img) { max-width: 100%; } }
    .opts { font-size: 13px; color: $gk-text-soft; margin-top: 8px; word-break: break-all; }
    .answer-row { margin-top: 10px; display: flex; gap: 10px; align-items: center; font-size: 13px; flex-wrap: wrap; }
    .mine b { &.bad { color: $gk-accent-coral; } }
    .revealed b { &.ok { color: #5B9B6B; } }
    .analysis { margin-top: 10px; font-size: 13px; line-height: 1.8; color: $gk-text-main; }
  }
}
.rel-q-empty {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 13px 16px;
  margin-bottom: 18px;
  border: 1px dashed rgba(74, 124, 116, 0.3);
  border-radius: $blog-radius;
  background: rgba(74, 124, 116, 0.06);
  > div {
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 4px;
  }
  b { font-size: 13.5px; color: $gk-text-main; }
  span { font-size: 12.5px; line-height: 1.7; color: $gk-text-soft; }
  .btn { margin-left: auto; flex-shrink: 0; }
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
  .hint { font-size: 12.5px; line-height: 1.6; color: $gk-text-soft; }
  .right { margin-left: auto; font-size: 12.5px; color: $gk-text-soft; }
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
  font-size: 12.5px;
  color: $gk-text-soft;
  background: rgba(122, 140, 160, 0.12);
  border-radius: 8px;
  padding: 8px 12px;
  line-height: 1.7;
  &.editing {
    color: $gk-accent-blue;
    background: rgba(74, 124, 116, 0.1);
  }
}

.stuck-chips {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  span {
    padding: 6px 14px;
    border-radius: 20px;
    font-size: 13px;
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
  .baseline-h { padding: 9px 13px; font-size: 13px; color: $gk-text-soft; cursor: pointer; user-select: none; }
  .baseline-body { padding: 0 13px 12px; font-size: 13.5px; line-height: 1.85; color: $gk-text-main; border-top: 1px dashed rgba(74, 124, 116, 0.18); padding-top: 10px; }
}

.row { display: flex; align-items: center; gap: 16px; margin-bottom: 10px; }
.row-label { font-size: 13.5px; color: $gk-text-main; width: 46px; flex-shrink: 0; }

.self-assess-hint {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  margin: 2px 0 0 62px;
  padding: 9px 12px;
  border-radius: 9px;
  background: rgba(74, 124, 116, 0.07);
  font-size: 12.5px;
  line-height: 1.7;
  color: $gk-text-soft;
  b { flex-shrink: 0; color: $gk-accent-blue; }
}

.sched {
  margin-top: 12px;
  background: rgba(74, 124, 116, 0.1);
  border-radius: 10px;
  padding: 10px 14px;
  font-size: 13px;
  color: $gk-text-main;
  b { color: $gk-accent-blue; }
  .hint { color: $gk-text-soft; font-size: 12.5px; }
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
  font-size: 12.5px;
  color: $gk-text-soft;
  margin-bottom: 8px;
  .tl-idx { font-weight: 700; color: $gk-accent-blue; }
  .tl-mastery { margin-left: auto; }
}
.tl-body { font-size: 13.5px; line-height: 1.8; color: $gk-text-main; }
.tl-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
  span {
    padding: 2px 8px;
    border-radius: 10px;
    background: rgba(200, 121, 75, 0.16);
    color: $gk-accent-coral;
    font-size: 12px;
    font-weight: 600;
  }
}
.tl-stuck {
  margin-top: 8px;
  font-size: 13px;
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
  .right {
    margin-left: auto;
    display: flex;
    align-items: center;
    gap: 12px;
    font-size: 13px;
    color: $gk-text-soft;
  }
  .draft-hint {
    padding-left: 12px;
    border-left: 1px solid $gk-glass-border;
    font-size: 12.5px;
    color: $gk-text-soft;
  }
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

@media (max-width: 900px) {
  .feynman-page {
    flex-direction: column;
    overflow-y: auto;
  }
  .fp-side {
    width: 100%;
    max-height: 240px;
    border-right: none;
    border-bottom: 1px solid $gk-glass-border;
  }
  .fp-main {
    min-height: 620px;
  }
  .fp-idle { padding: 18px; }
  .idle-stage { padding: 22px 18px 18px; }
  .idle-head { flex-direction: column; }
  .idle-today {
    width: 100%;
    min-width: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 10px;
    b { font-size: 24px; }
    span { margin-top: 0; }
  }
  .idle-actions { align-items: stretch; flex-direction: column; }
  .idle-primary { min-width: 0; }
  .idle-metrics { grid-template-columns: 1fr; }
  .idle-recent {
    align-items: flex-start;
    flex-direction: column;
    .btn { margin-left: 0; }
  }
  .completion-overlay { padding: 14px; }
  .completion-card { padding: 22px 18px; }
  .completion-grid { grid-template-columns: 1fr; }
  .completion-actions { align-items: stretch; flex-direction: column; }
  .kp-desc { flex-direction: column; gap: 3px; }
  .rel-q-empty { align-items: flex-start; flex-direction: column; }
  .rel-q-empty .btn { margin-left: 0; }
  .self-assess-hint { margin-left: 0; flex-direction: column; gap: 4px; }
  .fp-foot {
    align-items: stretch;
    flex-wrap: wrap;
    .right {
      width: 100%;
      margin-left: 0;
      align-items: flex-start;
      flex-direction: column;
      gap: 5px;
    }
    .draft-hint { padding-left: 0; border-left: none; }
  }
}
</style>
