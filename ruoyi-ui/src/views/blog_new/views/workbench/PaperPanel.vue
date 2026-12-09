<template>
  <div class="paper-page" :class="{ 'is-card': view !== 'exam' }">
    <!-- ==================== ① 卷列表 ==================== -->
    <template v-if="view === 'list'">
      <div class="view-title">套卷模拟</div>
      <div class="view-sub">
        整卷限时作答 · 交卷后统一判分。作答时接口不返回答案，交卷才判分。
      </div>

      <div v-if="papersError" class="side-err">
        没取到卷列表 —— 请求失败了。<span class="retry" @click="loadPapers()">重试</span>
      </div>
      <div v-else v-loading="papersLoading">
        <div v-if="!papers.length && !papersLoading" class="empty-line">
          题库里还没有真题卷 · 去「数据 → 真题爬取」同步
        </div>
        <template v-else>
          <div class="paper-filters">
            <label class="filter-field">
              <span class="filter-label">地区</span>
              <el-select
                v-model="filterProvince"
                size="small"
                class="filter-select"
                @change="handleProvinceFilterChange">
                <el-option label="全部地区" value="" />
                <el-option
                  v-for="province in provinceOptions"
                  :key="province"
                  :label="province"
                  :value="province"
                />
              </el-select>
            </label>
            <label class="filter-field">
              <span class="filter-label">年份</span>
              <el-select
                v-model="filterYear"
                size="small"
                class="filter-select"
                @change="handleFilterChange">
                <el-option label="全部年份" value="" />
                <el-option
                  v-for="year in yearOptions"
                  :key="year"
                  :label="year + ' 年'"
                  :value="year"
                />
              </el-select>
            </label>
            <div class="filter-summary">
              当前显示 <b>{{ filteredPapers.length }}</b> 套
            </div>
          </div>

          <div v-if="!filteredPapers.length" class="empty-line filter-empty">
            当前筛选条件下暂无试卷，请调整地区或年份。
          </div>
          <template v-else>
            <ul class="paper-list">
              <li v-for="p in pagedPapers" :key="p.id" class="paper-row">
                <div class="paper-main">
                  <div class="paper-title-line">
                    <button
                      type="button"
                      class="paper-title"
                      :disabled="!(p.questionCount > 0)"
                      @click="startExam(p)">
                      {{ p.title }}
                    </button>
                    <span class="status-pill" :class="p.questionCount > 0 ? 'ready' : 'draft'">
                      {{ p.questionCount > 0 ? '可作答' : '待补题' }}
                    </span>
                  </div>
                  <div class="paper-meta">
                    <span>
                      <i class="el-icon-document"></i>
                      {{ p.questionCount || 0 }} 题
                    </span>
                    <span>
                      <i class="el-icon-time"></i>
                      {{ effectiveDuration(p) }} 分钟
                    </span>
                    <span v-if="!p.duration" class="meta-note">未配置时限，按默认模拟</span>
                  </div>
                </div>
                <div class="paper-actions">
                  <button
                    type="button"
                    class="paper-action"
                    :disabled="!(p.questionCount > 0)"
                    @click="startExam(p)">
                    <i class="el-icon-video-play"></i>
                    开始作答
                  </button>
                </div>
              </li>
            </ul>
            <div class="paper-pagination">
              <el-pagination
                background
                layout="total, prev, pager, next"
                :current-page="listPageNum"
                :page-size="listPageSize"
                :total="filteredPapers.length"
                @current-change="handleListPageChange"
              />
            </div>
          </template>
          <div class="notice">
            <b>关于时限：</b>真题卷配置了建议时限时按配置执行；尚未配置的卷统一使用 120 分钟模拟时限。
            倒计时结束会自动交卷，未作答题目按空题处理。
          </div>
        </template>
      </div>
    </template>

    <!-- ==================== ② 作答 ==================== -->
    <template v-else-if="view === 'exam'">
      <div class="exam-bar">
        <span class="ttl">{{ paper && paper.title }}</span>
        <span class="tag">共 {{ questions.length }} 题</span>
        <span class="tag lav">已答 {{ answeredCount }}</span>
        <span class="timer" :class="{ urgent: remaining <= 300 }">⏱ 剩余 {{ formatTime(remaining) }}</span>
        <span class="used-time">已用 {{ formatTime(elapsed) }}</span>
        <button class="btn mini ghost sheet-toggle" @click="sheetOpen = true">答题卡</button>
        <button class="btn mini ghost exit-btn" @click="confirmLeave">退出</button>
        <button class="btn mini submit-btn" :disabled="submitting" @click="confirmSubmit">
          {{ submitting ? '交卷中…' : '交卷判分' }}
        </button>
      </div>

      <div class="exam-cols">
        <div v-if="sheetOpen" class="sheet-mask" @click="sheetOpen = false"></div>
        <!-- 左：答题卡 -->
        <aside class="exam-side" :class="{ 'mobile-open': sheetOpen }">
          <div class="col-body sheet">
            <div class="mobile-sheet-head">
              <span>答题卡</span>
              <button type="button" aria-label="关闭答题卡" @click="sheetOpen = false">×</button>
            </div>
            <template v-for="g in grouped">
              <div class="as-group">{{ g.moduleName }} · {{ g.items.length }}</div>
              <div class="as-grid">
                <b
                  v-for="q in g.items"
                  :key="q.id"
                  :class="{
                    done: !!answers[q.id],
                    cur: q.id === currentQ.id,
                    flag: !!flags[q.id]
                  }"
                  @click="goTo(q.id)">{{ indexOf(q.id) + 1 }}</b>
              </div>
            </template>
            <div class="legend">
              <span><i class="sw done"></i>已答</span>
              <span><i class="sw"></i>未答</span>
              <span><i class="sw cur"></i>当前</span>
              <span><i class="sw flag"></i>标记</span>
            </div>
          </div>
        </aside>

        <!-- 中：一次一题 -->
        <main class="exam-main">
          <div class="col-body pad">
            <div class="q-head">
              <span class="q-no">第 {{ index + 1 }} / {{ questions.length }} 题</span>
              <span class="tag lav">{{ currentQ.moduleName }}</span>
              <span v-if="answers[currentQ.id]" class="tag ok">已答 {{ answers[currentQ.id] }}</span>
            </div>

            <!-- 资料分析：一拖五，连续 5 题共用同一份材料 -->
            <div v-if="currentQ.materialContent" class="material">
              <div class="material-h">{{ currentQ.materialTitle || '材料' }}</div>
              <div class="material-body" v-html="currentQ.materialContent"></div>
            </div>

            <div class="stem" v-html="currentQ.stem"></div>

            <div
              v-for="opt in optionList"
              :key="opt.letter"
              class="opt"
              :class="{ sel: answers[currentQ.id] === opt.letter }"
              @click="pick(opt.letter)">
              <span class="k">{{ opt.letter }}</span>
              <span class="opt-text" v-html="opt.text"></span>
            </div>

            <div class="q-foot">
              <button class="btn ghost mini" :disabled="index === 0" @click="goRel(-1)">‹ 上一题</button>
              <button class="btn ghost mini" @click="toggleFlag">
                {{ flags[currentQ.id] ? '🚩 取消标记' : '🚩 标记' }}
              </button>
              <span class="right"></span>
              <button class="btn mini" :disabled="index >= questions.length - 1" @click="goRel(1)">下一题 ›</button>
            </div>
          </div>
        </main>

        <!-- 右：进度 -->
        <aside class="exam-side right">
          <div class="col-body pad">
            <div class="side-label">作答进度</div>
            <div class="prog-row">
              <span>已答</span><b>{{ answeredCount }}</b>
            </div>
            <div class="prog-track">
              <span class="prog-fill" :style="{ width: progressPct + '%' }"></span>
            </div>
            <div class="stat-row"><span>未答</span><b>{{ questions.length - answeredCount }}</b></div>
            <div class="stat-row"><span>已标记</span><b>{{ flagCount }}</b></div>
            <div class="stat-row"><span>已用时间</span><b>{{ formatTime(elapsed) }}</b></div>
            <div class="stat-row"><span>剩余时间</span><b :class="{ 'time-warning': remaining <= 300 }">{{ formatTime(remaining) }}</b></div>
            <div class="save-hint">
              作答状态实时保存在本地；交卷前可随时退出，下次进来自动恢复。
            </div>
          </div>
        </aside>
      </div>
    </template>

    <!-- ==================== ③ 判分结果 ==================== -->
    <template v-else>
      <div class="view-title">交卷结果</div>
      <div class="view-sub">{{ paper && paper.title }}</div>

      <div class="score-card">
        <div class="score-num">{{ result.score }}</div>
        <div class="score-label">模块权重参考分</div>
        <div class="score-note">
          {{ result.scoreBasis || '按已作答题目的模块正确率与相对权重计算' }}，不冒充官方分数
        </div>
      </div>

      <div class="result-grid">
        <div class="rbox"><div class="rn">{{ result.total }}</div><div class="rl">总题量</div></div>
        <div class="rbox"><div class="rn ok">{{ result.rightCount }}</div><div class="rl">答对</div></div>
        <div class="rbox"><div class="rn bad">{{ result.wrongCount }}</div><div class="rl">答错（已进错题本）</div></div>
        <div class="rbox"><div class="rn soft">{{ result.blankCount }}</div><div class="rl">未作答</div></div>
      </div>

      <div v-if="result.moduleDetails && result.moduleDetails.length" class="module-score-card">
        <div class="module-score-title">
          <span>模块表现</span>
          <span>等权正确率 {{ result.rawScore }} · 已作答 {{ result.answered }} 题</span>
        </div>
        <div class="module-score-head">
          <span>模块</span><span>权重</span><span>答对 / 已答</span><span>正确率</span>
        </div>
        <div v-for="item in result.moduleDetails" :key="item.moduleId" class="module-score-row">
          <span class="module-name">{{ item.moduleName }}</span>
          <span>{{ item.weight }}</span>
          <span>{{ item.rightCount }} / {{ item.answered }}</span>
          <span :class="{ muted: !item.answered }">{{ item.answered ? item.accuracy + '%' : '未作答' }}</span>
        </div>
      </div>

      <div class="notice">
        <b>空题已按「没做」处理：</b>不写做题记录、不计入正确率、不进错题本。
        这次 {{ result.blankCount }} 道没作答，所以只落了 {{ result.answered }} 条记录。
        本次用时 {{ formatTime(elapsed) }}。
      </div>

      <div class="actions">
        <button class="btn" @click="backToList">返回卷列表</button>
        <button class="btn ghost" @click="gotoFeynman">去讲台讲清错题 →</button>
      </div>
    </template>
  </div>
</template>

<script>
import { listPaper, getPaperQuestions } from '@/api/blog_xingce/paper'
import { submitPaper, listPaperRecords, listModules } from '@/api/blog_workbench/xingce'
import { parseOptions } from '../../utils/xingce'

/** 本地保存草稿的 key 前缀（仅用于恢复答题卡，最终判分以服务端记录为准） */
const DRAFT_KEY = 'wb-paper-draft-'
const DEFAULT_EXAM_DURATION_MINUTES = 120

/**
 * 工作台 · 套卷模拟
 *
 * 三个视图：卷列表 / 作答（三栏：答题卡 · 一次一题 · 进度）/ 判分结果。
 * 与「往年真题」阅卷页的根本区别是**一次一题 + 作答交互**，所以它的中栏不能复用。
 *
 * 两个刻意的取舍：
 *   1. 取题时传 withAnswer=false —— 这个接口免登录，带答案等于答案就在浏览器里
 *   2. 空题不落记录 —— 没做不等于做错，否则跳过 60 题会把正确率压到失真
 */
export default {
  name: 'PaperPanel',
  data() {
    return {
      view: 'list',
      // 列表
      papers: [],
      papersLoading: false,
      papersError: false,
      listPageNum: 1,
      listPageSize: 10,
      filterProvince: '',
      filterYear: '',
      // 作答
      paper: null,
      questions: [],
      index: 0,
      answers: {},
      flags: {},
      elapsed: 0,
      remaining: 0,
      timerId: null,
      submitting: false,
      sheetOpen: false,
      // 结果
      result: null
    }
  },
  computed: {
    currentQ() {
      return this.questions[this.index] || {}
    },
    provinceOptions() {
      const provinces = Array.from(new Set(this.papers.map(p => p.province).filter(Boolean)))
      const preferredOrder = { '国考': 0, '江西': 1 }
      return provinces.sort((a, b) => {
        const orderDiff = (preferredOrder[a] ?? 99) - (preferredOrder[b] ?? 99)
        return orderDiff || a.localeCompare(b, 'zh-CN')
      })
    },
    provincePapers() {
      if (!this.filterProvince) {
        return this.papers
      }
      return this.papers.filter(p => p.province === this.filterProvince)
    },
    yearOptions() {
      const years = this.provincePapers.map(p => p.year).filter(Boolean).map(String)
      return Array.from(new Set(years)).sort((a, b) => b.localeCompare(a))
    },
    filteredPapers() {
      if (!this.filterYear) {
        return this.provincePapers
      }
      return this.provincePapers.filter(p => String(p.year) === this.filterYear)
    },
    pagedPapers() {
      const start = (this.listPageNum - 1) * this.listPageSize
      return this.filteredPapers.slice(start, start + this.listPageSize)
    },
    optionList() {
      return parseOptions(this.currentQ.options)
    },
    answeredCount() {
      return Object.keys(this.answers).filter(k => this.answers[k]).length
    },
    flagCount() {
      return Object.keys(this.flags).filter(k => this.flags[k]).length
    },
    progressPct() {
      return this.questions.length
        ? Math.round(this.answeredCount * 100 / this.questions.length)
        : 0
    },
    examDurationMinutes() {
      const configured = this.paper && Number(this.paper.duration)
      return configured > 0 ? configured : DEFAULT_EXAM_DURATION_MINUTES
    },
    examDurationSeconds() {
      return this.examDurationMinutes * 60
    },
    // 按模块分组做答题卡。整卷题序本来就是按模块连续排的，这里只是切段
    grouped() {
      const groups = []
      let cur = null
      this.questions.forEach(q => {
        const key = q.moduleId || 0
        if (!cur || cur.moduleId !== key) {
          cur = { moduleId: key, moduleName: q.moduleName || '未分类', items: [] }
          groups.push(cur)
        }
        cur.items.push(q)
      })
      return groups
    }
  },
  created() {
    this.loadPapers()
  },
  beforeDestroy() {
    this.stopTimer()
  },
  methods: {
    // ---------- 卷列表 ----------
    loadPapers() {
      this.papersLoading = true
      this.papersError = false
      listPaper({})
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            // 题量由列表接口的相关子查询一并带出（questionCount），不再逐卷请求整卷题目
            this.papers = res.data || []
            this.listPageNum = 1
          } else {
            this.papersError = true
          }
        })
        .catch(() => {
          this.papersError = true
        })
        .finally(() => {
          this.papersLoading = false
        })
    },

    handleListPageChange(page) {
      this.listPageNum = page
    },

    handleProvinceFilterChange() {
      this.listPageNum = 1
      if (this.filterYear && !this.yearOptions.includes(this.filterYear)) {
        this.filterYear = ''
      }
    },

    handleFilterChange() {
      this.listPageNum = 1
    },

    // ---------- 开始作答 ----------
    startExam(paper) {
      this.paper = paper
      this.papersLoading = true
      getPaperQuestions(paper.id, false)
        .then(res => {
          if (res.code !== 0 && res.code !== 200) {
            this.$message.error('取卷失败')
            return
          }
          this.questions = res.questions || []
          this.index = 0
          this.answers = {}
          this.flags = {}
          this.elapsed = 0
          this.remaining = this.examDurationSeconds
          this.result = null
          this.sheetOpen = false
          this.view = 'exam'
          this.restoreDraft(paper.id)
          this.startTimer()
        })
        .catch(() => {})
        .finally(() => {
          this.papersLoading = false
        })
    },

    // 恢复：优先本地草稿（含标记），否则用服务端已完成记录回显（断点续考）
    restoreDraft(paperId) {
      const raw = window.localStorage.getItem(DRAFT_KEY + paperId)
      if (raw) {
        try {
          const draft = JSON.parse(raw)
          const answered = Object.keys(draft.answers || {}).filter(k => draft.answers[k]).length
          if (answered > 0) {
            this.$confirm(`发现上次未交卷的作答（已答 ${answered} 题），继续作答吗？`, '继续作答', {
              confirmButtonText: '继续',
              cancelButtonText: '重新开始',
              type: 'info'
            })
              .then(() => {
                this.answers = draft.answers || {}
                this.flags = draft.flags || {}
                const restoredRemaining = Number.isFinite(Number(draft.remaining))
                  ? Number(draft.remaining)
                  : this.examDurationSeconds - (draft.elapsed || 0)
                this.remaining = Math.max(0, Math.min(this.examDurationSeconds, restoredRemaining))
                this.elapsed = this.examDurationSeconds - this.remaining
                if (this.remaining <= 0) {
                  this.$nextTick(() => this.doSubmit(true))
                }
              })
              .catch(() => {
                this.clearDraft(paperId)
              })
          }
          return
        } catch (e) {
          this.clearDraft(paperId)
        }
      }
      // 没有本地草稿时，用服务端已交卷的记录回显（只回显，不当作草稿）
      listPaperRecords({ mode: 'paper', paperId: paperId })
        .then(res => {
          const rows = (res.code === 0 || res.code === 200) ? (res.data || []) : []
          if (rows.length) {
            const restored = {}
            rows.forEach(r => {
              restored[r.questionId] = r.userAnswer
            })
            this.answers = restored
            this.$message.info(`已回显上次交卷的 ${rows.length} 道作答（本次判分以新交卷为准）`)
          }
        })
        .catch(() => {})
    },

    saveDraft() {
      if (!this.paper) {
        return
      }
      try {
        window.localStorage.setItem(
          DRAFT_KEY + this.paper.id,
          JSON.stringify({ answers: this.answers, flags: this.flags, elapsed: this.elapsed, remaining: this.remaining })
        )
      } catch (e) {
        // 隐私模式或配额满：草稿存不上不影响作答
      }
    },

    clearDraft(paperId) {
      window.localStorage.removeItem(DRAFT_KEY + (paperId || (this.paper && this.paper.id)))
    },

    // ---------- 计时 ----------
    startTimer() {
      this.stopTimer()
      this.timerId = setInterval(() => {
        if (this.remaining <= 0) {
          this.stopTimer()
          this.doSubmit(true)
          return
        }
        this.remaining = Math.max(0, this.remaining - 1)
        this.elapsed++
        if (this.remaining === 0) {
          this.stopTimer()
          this.doSubmit(true)
          return
        }
        if (this.elapsed % 10 === 0) {
          this.saveDraft()
        }
      }, 1000)
    },

    stopTimer() {
      if (this.timerId) {
        clearInterval(this.timerId)
        this.timerId = null
      }
    },

    formatTime(sec) {
      const s = sec || 0
      const m = Math.floor(s / 60)
      const r = s % 60
      return (m < 10 ? '0' + m : m) + ':' + (r < 10 ? '0' + r : r)
    },

    // ---------- 作答 ----------
    indexOf(qid) {
      return this.questions.findIndex(q => q.id === qid)
    },

    goTo(qid) {
      const i = this.indexOf(qid)
      if (i >= 0) {
        this.index = i
        this.sheetOpen = false
      }
    },

    goRel(delta) {
      const next = this.index + delta
      if (next >= 0 && next < this.questions.length) {
        this.index = next
      }
    },

    pick(letter) {
      this.$set(this.answers, this.currentQ.id, letter)
      this.saveDraft()
    },

    toggleFlag() {
      this.$set(this.flags, this.currentQ.id, !this.flags[this.currentQ.id])
      this.saveDraft()
    },

    // ---------- 交卷 ----------
    confirmSubmit() {
      const blank = this.questions.length - this.answeredCount
      const msg = blank > 0
        ? `还有 ${blank} 道题没作答。未作答按「没做」处理（不记录、不计入正确率、不进错题本）。确定交卷？`
        : '确定交卷判分？'
      this.$confirm(msg, '交卷', { confirmButtonText: '交卷', cancelButtonText: '再检查一下', type: 'warning' })
        .then(() => this.doSubmit())
        .catch(() => {})
    },

    doSubmit(autoSubmit = false) {
      if (this.submitting) return
      this.submitting = true
      if (autoSubmit) {
        this.$message.warning('作答时间已到，系统正在自动交卷')
      }
      const answers = this.questions.map(q => ({
        questionId: q.id,
        userAnswer: this.answers[q.id] || ''
      }))
      submitPaper({ paperId: this.paper.id, answers: answers })
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            this.result = res.data || {}
            this.view = 'result'
            this.stopTimer()
            this.clearDraft()
          }
        })
        .catch(() => {})
        .finally(() => {
          this.submitting = false
        })
    },

    confirmLeave() {
      const blank = this.questions.length - this.answeredCount
      this.$confirm(
        `退出后作答会保留在本地，下次进来可继续（已答 ${this.answeredCount} 题，未答 ${blank} 题）。`,
        '退出作答',
        { confirmButtonText: '退出', cancelButtonText: '继续作答', type: 'info' }
      )
        .then(() => {
          this.saveDraft()
          this.stopTimer()
          this.sheetOpen = false
          this.view = 'list'
        })
        .catch(() => {})
    },

    backToList() {
      this.view = 'list'
      this.questions = []
      this.paper = null
      this.result = null
      this.remaining = 0
      this.sheetOpen = false
    },

    gotoFeynman() {
      this.$router.push({ name: 'GongkaoWorkbenchFeynman' }).catch(() => {})
    },
    effectiveDuration(paper) {
      const configured = paper && Number(paper.duration)
      return configured > 0 ? configured : DEFAULT_EXAM_DURATION_MINUTES
    }
  }
}
</script>

<style lang="scss" scoped>
.paper-page {
  flex: 1 1 0;
  min-height: 0;
  display: flex;
  flex-direction: column;

  // 列表 / 结果态：一张铺满的宣纸玻璃卡
  &.is-card {
    flex: 1 0 auto;
    padding: 26px 28px;
    background: $gk-glass-bg;
    backdrop-filter: blur(18px);
    -webkit-backdrop-filter: blur(18px);
    border-radius: $blog-radius-lg;
    box-shadow: $gk-soft-shadow;
    border: 1px solid $gk-glass-border;
    overflow-y: auto;
  }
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
  margin: 6px 0 22px;
  letter-spacing: 1px;
}

// ---------- 列表 ----------
.paper-filters {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  padding: 12px 14px;
  margin-bottom: 12px;
  border: 1px solid rgba(74, 124, 116, 0.14);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.28);
}

.filter-field {
  display: flex;
  align-items: center;
  gap: 8px;
}

.filter-label {
  flex-shrink: 0;
  color: $gk-text-soft;
  font-size: 12.5px;
}

.filter-select {
  width: 132px;

  ::v-deep .el-input__inner {
    height: 32px;
    line-height: 32px;
    border-color: rgba(74, 124, 116, 0.17);
    border-radius: 7px;
    background: rgba(255, 255, 255, 0.58);
    color: $gk-text-main;
    font-size: 13px;
  }
}

.filter-summary {
  margin-left: auto;
  color: $gk-text-soft;
  font-size: 12.5px;

  b {
    color: $gk-accent-blue;
    font-size: 14px;
  }
}

.filter-empty {
  padding: 28px 4px 18px;
  text-align: center;
}

.paper-list {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 10px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.paper-row {
  display: flex;
  align-items: center;
  gap: 18px;
  min-width: 0;
  padding: 16px 18px;
  border: 1px solid rgba(74, 124, 116, 0.16);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.34);
  transition: border-color 0.16s ease, background 0.16s ease, box-shadow 0.16s ease;

  &:hover {
    border-color: rgba(74, 124, 116, 0.3);
    background: rgba(255, 255, 255, 0.58);
    box-shadow: 0 5px 16px rgba(60, 80, 72, 0.07);
  }
}

.paper-main {
  flex: 1;
  min-width: 0;
}

.paper-title-line {
  display: flex;
  align-items: center;
  gap: 9px;
  min-width: 0;
}

.paper-title {
  min-width: 0;
  max-width: 100%;
  overflow: hidden;
  padding: 0;
  border: 0;
  background: transparent;
  color: $gk-text-main;
  font-family: $blog-font-wenkai;
  font-size: 16px;
  font-weight: 700;
  line-height: 1.5;
  text-align: left;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: pointer;
  transition: color 0.16s ease;

  &:hover:not(:disabled) {
    color: $gk-accent-blue;
  }

  &:disabled {
    cursor: default;
  }
}

.status-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  min-width: 52px;
  padding: 3px 8px;
  border-radius: 999px;
  font-size: 12px;

  &.ready {
    color: #3E7169;
    background: rgba(74, 124, 116, 0.12);
  }

  &.draft {
    color: #9A6039;
    background: rgba(200, 121, 75, 0.13);
  }
}

.paper-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
  margin-top: 6px;
  color: $gk-text-soft;
  font-size: 12.5px;
  line-height: 1.6;

  span {
    display: inline-flex;
    align-items: center;
    gap: 5px;
  }

  i {
    font-size: 13px;
  }

  .meta-note {
    color: #9A6039;
    font-size: 12px;
  }
}

.paper-actions {
  display: flex;
  flex-shrink: 0;
}

.paper-pagination {
  display: flex;
  justify-content: flex-end;
  padding-top: 14px;
  font-size: 13px;

  ::v-deep .el-pagination.is-background .btn-next,
  ::v-deep .el-pagination.is-background .btn-prev,
  ::v-deep .el-pagination.is-background .el-pager li {
    border-radius: 7px;
    background: rgba(255, 255, 255, 0.46);
    color: $gk-text-soft;
  }

  ::v-deep .el-pagination.is-background .el-pager li:not(.disabled).active {
    background: $gk-accent-blue;
    color: #fff;
  }

  ::v-deep .el-pagination__total {
    color: $gk-text-soft;
  }
}

.paper-action {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  min-height: 34px;
  padding: 0 12px;
  border: 1px solid rgba(74, 124, 116, 0.17);
  border-radius: 7px;
  background: rgba(255, 255, 255, 0.38);
  color: $gk-accent-blue;
  font-family: inherit;
  font-size: 13px;
  cursor: pointer;
  transition: background 0.16s ease, border-color 0.16s ease;

  &:hover:not(:disabled) {
    border-color: rgba(74, 124, 116, 0.32);
    background: rgba(255, 255, 255, 0.72);
  }

  &:disabled {
    opacity: 0.45;
    cursor: default;
  }
}

// ---------- 作答顶栏 ----------
.exam-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 13px 22px;
  flex-shrink: 0;
  border-bottom: 1px solid $gk-glass-border;
  background: rgba(246, 244, 236, 0.72);
  backdrop-filter: blur(18px);
  .ttl {
    font-size: 15px;
    font-weight: 700;
    color: $gk-text-main;
    font-family: $blog-font-kaiti;
    max-width: 42%;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .timer {
    margin-left: auto;
    font-size: 17px;
    font-weight: 700;
    color: $gk-accent-blue;
    font-family: $blog-font-mono;

    &.urgent {
      color: $gk-accent-coral;
      animation: timer-pulse 1.2s ease-in-out infinite;
    }
  }
  .used-time {
    color: $gk-text-soft;
    font-family: $blog-font-mono;
    font-size: 12px;
  }
}
.sheet-toggle,
.sheet-mask,
.mobile-sheet-head {
  display: none;
}

// ---------- 三栏 ----------
.exam-cols {
  flex: 1;
  min-height: 0;
  display: flex;
}
.exam-side {
  width: 250px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  min-height: 0;
  background: rgba(246, 244, 236, 0.5);
  backdrop-filter: blur(18px);
  border-right: 1px solid $gk-glass-border;
  &.right {
    width: 240px;
    border-right: none;
    border-left: 1px solid $gk-glass-border;
  }
}
.exam-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  min-height: 0;
}
.col-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  &.pad { padding: 20px 22px 26px; }
  &.sheet { padding: 14px; }
}

// ---------- 答题卡 ----------
.as-group {
  font-size: 11.5px;
  color: #5A6560;
  letter-spacing: 1.5px;
  margin: 12px 0 7px;
}
.as-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 6px;
  b {
    height: 30px;
    border-radius: 7px;
    font-size: 12.5px;
    font-weight: 600;
    display: flex;
    align-items: center;
    justify-content: center;
    background: rgba(255, 255, 255, 0.55);
    border: 1px solid $gk-glass-border;
    cursor: pointer;
    transition: all 0.18s;
    &:hover { border-color: $gk-accent-blue; }
    &.done { background: rgba(74, 124, 116, 0.85); color: #fff; border-color: transparent; }
    &.cur { background: $gk-accent-coral; color: #fff; border-color: transparent; }
    &.flag { box-shadow: inset 0 -3px 0 #B8860B; }
  }
}
.legend {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  font-size: 11.5px;
  color: $gk-text-soft;
  padding: 16px 0 4px;
  .sw {
    display: inline-block;
    width: 10px;
    height: 10px;
    border-radius: 3px;
    margin-right: 4px;
    vertical-align: -1px;
    background: rgba(255, 255, 255, 0.55);
    border: 1px solid $gk-glass-border;
    &.done { background: rgba(74, 124, 116, 0.85); border-color: transparent; }
    &.cur { background: $gk-accent-coral; border-color: transparent; }
    &.flag { background: #B8860B; border-color: transparent; }
  }
}

// ---------- 题目 ----------
.q-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
  .q-no { font-size: 14px; font-weight: 700; color: $gk-text-main; }
}
.material {
  background: rgba(74, 124, 116, 0.12);
  border-left: 4px solid $gk-accent-blue;
  border-radius: $blog-radius;
  padding: 14px 18px;
  margin-bottom: 16px;
  .material-h { font-size: 12.5px; font-weight: 700; color: $gk-accent-blue; margin-bottom: 8px; }
  .material-body {
    font-size: 13.5px;
    line-height: 1.9;
    color: $gk-text-main;
    ::v-deep img { max-width: 100%; border-radius: 8px; }
    ::v-deep table { border-collapse: collapse; max-width: 100%; }
    ::v-deep td, ::v-deep th { border: 1px solid rgba(74, 124, 116, 0.25); padding: 4px 8px; font-size: 13px; }
  }
}
.stem {
  font-size: 15px;
  line-height: 1.8;
  color: $gk-text-main;
  margin-bottom: 16px;
  ::v-deep p { margin: 0 0 8px; }
  ::v-deep img { max-width: 100%; border-radius: 8px; }
}
.opt {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px 15px;
  border-radius: 11px;
  margin-bottom: 9px;
  background: rgba(255, 255, 255, 0.5);
  border: 1px solid transparent;
  cursor: pointer;
  font-size: 14px;
  line-height: 1.65;
  color: $gk-text-main;
  transition: all 0.18s;
  &:hover { background: $gk-accent-soft; }
  &.sel { border-color: $gk-accent-blue; background: rgba(74, 124, 116, 0.2); }
  .k {
    width: 26px;
    height: 26px;
    flex-shrink: 0;
    border-radius: 50%;
    background: rgba(122, 140, 160, 0.3);
    color: #5E7186;
    display: flex;
    align-items: center;
    justify-content: center;
    font-weight: 700;
    font-size: 13px;
  }
  .opt-text { padding-top: 1px; ::v-deep img { max-width: 100%; } }
}
.q-foot {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 18px;
  .right { margin-left: auto; }
}

// ---------- 右侧进度 ----------
.side-label { font-size: 12.5px; color: $gk-text-soft; letter-spacing: 1px; margin-bottom: 12px; }
.prog-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  color: $gk-text-main;
  margin-bottom: 6px;
  b { font-size: 17px; color: $gk-accent-blue; }
}
.prog-track {
  height: 9px;
  border-radius: 5px;
  background: rgba(74, 124, 116, 0.14);
  overflow: hidden;
  margin-bottom: 16px;
}
.prog-fill {
  display: block;
  height: 100%;
  background: $gk-accent-blue;
  transition: width 0.3s;
}
.stat-row {
  display: flex;
  justify-content: space-between;
  font-size: 13.5px;
  color: $gk-text-main;
  padding: 9px 0;
  border-bottom: 1px dashed rgba(74, 124, 116, 0.16);
  b {
    font-size: 16px;

    &.time-warning { color: $gk-accent-coral; }
  }
}
.save-hint {
  margin-top: 18px;
  font-size: 12px;
  color: $gk-text-soft;
  line-height: 1.8;
  background: rgba(122, 140, 160, 0.12);
  border-radius: 8px;
  padding: 10px 12px;
}

// ---------- 结果 ----------
.score-card {
  text-align: center;
  padding: 26px;
  background: rgba(255, 255, 255, 0.5);
  border: 1px solid $gk-glass-border;
  border-radius: $blog-radius-lg;
  margin-bottom: 18px;
}
.score-num {
  font-size: 54px;
  font-weight: 700;
  color: $gk-accent-blue;
  line-height: 1.1;
}
.score-label { font-size: 13px; color: $gk-text-soft; margin-top: 6px; }
.score-note { font-size: 12px; color: $gk-text-soft; margin-top: 10px; }
.result-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
  margin-bottom: 18px;
}

.module-score-card {
  margin-bottom: 18px;
  padding: 16px 18px;
  border: 1px solid $gk-glass-border;
  border-radius: $blog-radius;
  background: rgba(255, 255, 255, 0.45);
}
.module-score-title {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
  color: $gk-text-main;
  font-size: 13px;
  font-weight: 700;

  span:last-child {
    color: $gk-text-soft;
    font-size: 11.5px;
    font-weight: 400;
  }
}
.module-score-head,
.module-score-row {
  display: grid;
  grid-template-columns: minmax(90px, 1.4fr) 64px minmax(90px, 1fr) 76px;
  gap: 10px;
  align-items: center;
  padding: 8px 0;
  font-size: 12.5px;
  text-align: right;

  span:first-child {
    text-align: left;
  }
}
.module-score-head {
  color: $gk-text-soft;
  font-size: 11.5px;
  border-bottom: 1px solid rgba(74, 124, 116, 0.14);
}
.module-score-row {
  color: $gk-text-main;
  border-bottom: 1px dashed rgba(74, 124, 116, 0.12);

  &:last-child { border-bottom: 0; }
  .module-name { font-weight: 600; }
  .muted { color: $gk-text-soft; }
}
.rbox {
  text-align: center;
  padding: 16px 8px;
  background: rgba(255, 255, 255, 0.45);
  border: 1px solid $gk-glass-border;
  border-radius: $blog-radius;
}
.rn {
  font-size: 24px;
  font-weight: 700;
  color: $gk-text-main;
  &.ok { color: #5B9B6B; }
  &.bad { color: $gk-accent-coral; }
  &.soft { color: $gk-text-soft; }
}
.rl { font-size: 12px; color: $gk-text-soft; margin-top: 5px; }
.actions { display: flex; gap: 12px; }

// ---------- 通用 ----------
.tag {
  display: inline-block;
  font-size: 11.5px;
  padding: 2px 9px;
  border-radius: 20px;
  background: $gk-accent-soft;
  color: $gk-accent-blue;
  white-space: nowrap;
  &.lav { background: rgba(122, 140, 160, 0.18); color: #5E7186; }
  &.ok { background: rgba(91, 155, 107, 0.16); color: #5B9B6B; }
}
.notice {
  margin-top: 16px;
  font-size: 12.5px;
  line-height: 1.9;
  color: $gk-text-soft;
  background: rgba(255, 255, 255, 0.5);
  border-left: 3px solid $gk-accent-lavender;
  border-radius: 8px;
  padding: 11px 14px;
  b { color: $gk-text-main; }
}
.empty-line { font-size: 13px; color: $gk-text-soft; padding: 10px 4px; line-height: 1.8; }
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

@keyframes timer-pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.58; }
}

@media (max-width: 900px) {
  .paper-page.is-card {
    padding: 18px 14px;
  }

  .view-title {
    font-size: 22px;
  }

  .paper-filters {
    gap: 10px;
    padding: 10px 12px;
  }

  .filter-field {
    flex: 1 1 140px;
  }

  .filter-select {
    flex: 1;
    width: auto;
  }

  .filter-summary {
    width: 100%;
    margin-left: 0;
  }

  .paper-row {
    align-items: stretch;
    flex-direction: column;
    gap: 12px;
  }

  .paper-title {
    display: -webkit-box;
    white-space: normal;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
  }

  .paper-title-line {
    align-items: flex-start;
    flex-wrap: wrap;
  }

  .paper-actions {
    width: 100%;
    justify-content: flex-end;
  }

  .paper-action {
    width: 100%;
  }

  .paper-pagination {
    justify-content: center;
  }

  .exam-bar {
    flex-wrap: wrap;
    gap: 8px;
    padding: 10px 12px;

    .ttl {
      flex: 1 0 100%;
      max-width: none;
      white-space: normal;
      line-height: 1.4;
    }

    .tag,
    .used-time {
      display: none;
    }

    .timer {
      margin-left: 0;
      font-size: 15px;
    }
  }

  .sheet-toggle {
    display: inline-flex;
    align-items: center;
    margin-left: auto;
  }

  .exam-cols {
    position: relative;
    display: block;
    overflow: hidden;
  }

  .sheet-mask {
    display: block;
    position: absolute;
    inset: 0;
    z-index: 15;
    background: rgba(31, 43, 40, 0.28);
    backdrop-filter: blur(2px);
  }

  .exam-side:not(.right) {
    position: absolute;
    top: 0;
    bottom: 0;
    left: 0;
    z-index: 20;
    width: min(82vw, 300px);
    height: 100%;
    border-right: 1px solid $gk-glass-border;
    box-shadow: 12px 0 28px rgba(31, 43, 40, 0.16);
    transform: translateX(-105%);
    transition: transform 0.22s ease;

    &.mobile-open {
      transform: translateX(0);
    }
  }

  .exam-side.right {
    display: none;
  }

  .mobile-sheet-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 4px;
    padding-bottom: 10px;
    border-bottom: 1px solid $gk-glass-border;
    color: $gk-text-main;
    font-size: 14px;
    font-weight: 700;

    button {
      width: 30px;
      height: 30px;
      padding: 0;
      border: 1px solid $gk-glass-border;
      border-radius: 8px;
      background: rgba(255, 255, 255, 0.58);
      color: $gk-text-soft;
      font-size: 20px;
      line-height: 1;
    }
  }

  .as-grid {
    grid-template-columns: repeat(6, 1fr);
  }

  .exam-main {
    height: 100%;
  }

  .exam-main .col-body.pad {
    padding: 14px 14px 24px;
    overflow-y: auto;
  }

  .q-head {
    flex-wrap: wrap;
    gap: 7px;
  }

  .material {
    padding: 12px 13px;
  }

  .stem {
    font-size: 14.5px;
  }

  .opt {
    gap: 9px;
    padding: 11px 12px;
  }

  .q-foot {
    position: sticky;
    bottom: -24px;
    z-index: 5;
    flex-wrap: wrap;
    margin-right: -14px;
    margin-left: -14px;
    padding: 11px 14px 14px;
    background: rgba(246, 244, 236, 0.94);
    backdrop-filter: blur(12px);
    border-top: 1px solid $gk-glass-border;
  }

  .result-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .module-score-title {
    align-items: flex-start;
    flex-direction: column;
  }

  .module-score-head,
  .module-score-row {
    grid-template-columns: minmax(68px, 1.2fr) 42px 74px 60px;
    gap: 6px;
    font-size: 11.5px;
  }

  .actions {
    flex-direction: column;
  }
}
</style>
