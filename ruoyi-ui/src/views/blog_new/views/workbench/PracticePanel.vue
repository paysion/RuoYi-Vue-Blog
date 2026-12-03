<template>
  <div class="pp-panel">
    <div class="pane-title">按模块刷题</div>
    <div class="pane-sub">选模块逐题作答 · 提交后服务端判分 · 资料分析先读材料 · 全库按模块混刷（跨卷连续）</div>

    <!-- 模块 chips：数据来自模块字典表（/question/modules），不硬编码模块名单 -->
    <div v-loading="modulesLoading" class="chips">
      <div
        v-for="m in modules"
        :key="m.id"
        class="chip-btn"
        :class="{ active: activeModuleId === m.id }"
        @click="selectModule(m)">{{ m.name }}</div>
    </div>

    <!-- 未选模块 -->
    <el-empty v-if="!activeModuleId" description="请选择上方模块开始刷题" :image-size="110" />

    <!-- 本模块刷完 -->
    <div v-else-if="finished" class="finish-box">
      <el-empty description="本模块题目已刷完" :image-size="110" />
      <div class="finish-actions">
        <button class="btn" @click="restart">重新刷一遍</button>
      </div>
    </div>

    <!-- 刷题卡片 -->
    <div v-else v-loading="loading" class="q-card">
      <template v-if="currentQuestion">
        <!-- 资料分析材料：一拖五，连续 5 题共用同一份材料 -->
        <!-- 题面与材料均为自家爬虫入库的题库内容（非用户输入，数据源单一），不做 XSS 过滤 -->
        <div v-if="isMaterialQuestion" class="q-material">
          <div v-if="material" class="q-material-body" v-html="material.content"></div>
          <div v-else-if="materialFailed[currentQuestion.materialId]" class="q-material-tip">材料加载失败，暂不影响作答</div>
          <div v-else class="q-material-tip">材料加载中…</div>
        </div>

        <div class="q-stem" v-html="currentQuestion.stem"></div>

        <!-- 提交后 selected 不再改变，选项即锁定 -->
        <div
          v-for="opt in optionList"
          :key="opt.letter"
          class="option"
          :class="{ sel: selected === opt.letter }"
          @click="onSelectOption(opt.letter)">
          <span class="k">{{ opt.letter }}</span>
          <span class="opt-text">{{ opt.text }}</span>
        </div>

        <!-- 解析块：渲染来源只有 submit 响应，不读列表里的 answer，将来摘掉列表 answer 也不用改 -->
        <div v-if="submitted && result" class="analysis">
          <div class="analysis-line">
            你的答案：<b :class="result.isCorrect === '1' ? 'correct' : 'wrong'">{{ result.userAnswer || '—' }}</b>
            <span class="analysis-sep">·</span>
            正确答案：<b class="correct">{{ result.answer || '—' }}</b>
          </div>
          <div v-if="result.analysis" class="analysis-text" v-html="result.analysis"></div>
          <div v-else class="analysis-empty">本题暂无解析</div>

          <!-- 答错后去讲台。错题的价值不在「再做一遍」，而在于你能不能说清为什么错 ——
               这是费曼闭环的入口，也是刷题页唯一的出口 -->
          <div v-if="result.isCorrect !== '1'" class="analysis-cta">
            <button class="btn coral" @click="gotoFeynman">去讲台讲清这题 →</button>
            <span>先说说这题考的是什么、你为什么会选错</span>
          </div>
        </div>

        <div class="q-footer">
          <div class="q-progress">{{ progressText }}</div>
          <button v-if="!submitted" class="btn" :disabled="submitting" @click="onSubmit">
            {{ submitting ? '提交中…' : '提交答案' }}
          </button>
          <!-- 提交后原位切换为「下一题」，避免出现第二个可再提交的按钮 -->
          <button v-else class="btn" @click="nextQuestion">下一题 ›</button>
        </div>
      </template>
    </div>
  </div>
</template>

<script>
import { listModules, listQuestion, getMaterial, submitAnswer } from '@/api/blog_workbench/xingce'
import { parseOptions } from '../../utils/xingce'

export default {
  name: 'PracticePanel',
  data() {
    return {
      // 模块字典（[{id, name, sort}]）。原先由 GongkaoWorkbench.vue 加载后用 props 透传，
      // 工作台改成子路由后本组件自己取 —— keep-alive 下同时只挂载一个页面，不存在重复请求
      modules: [],
      modulesLoading: false,
      activeModuleId: null,
      activeModuleName: '',
      // 滑动窗口：内存里最多保留「已翻过的页」，单模块最大 165 题 → 最多 9 次请求
      pageNum: 0,
      pageSize: 20,
      total: 0,
      list: [],
      index: 0,
      selected: '',
      submitted: false,
      submitting: false,
      loading: false,
      finished: false,
      // 本次提交的判分结果，解析块的唯一渲染来源
      result: null,
      // 会话内作答记录 questionId -> { userAnswer, isCorrect }
      answers: {},
      // 材料缓存 materialId -> 材料对象（null 表示加载中或加载失败）
      materialCache: {},
      // 材料加载失败的 materialId 集合，避免同一坏材料反复重试刷屏
      materialFailed: {}
    }
  },
  computed: {
    currentQuestion() {
      return this.list[this.index] || null
    },
    optionList() {
      return parseOptions(this.currentQuestion && this.currentQuestion.options)
    },
    // 资料分析题判定：库里用 materialId 是否为空区分，不依赖 questionType
    isMaterialQuestion() {
      const q = this.currentQuestion
      return !!q && q.materialId !== null && q.materialId !== undefined
    },
    material() {
      const q = this.currentQuestion
      if (!q || q.materialId === null || q.materialId === undefined) {
        return null
      }
      return this.materialCache[q.materialId] || null
    },
    progressText() {
      return `${this.activeModuleName} · 第 ${this.index + 1} / ${this.total} 题`
    }
  },
  watch: {
    // 换题即确保材料就位；immediate 让首题也走同一条路径
    currentQuestion: {
      handler() {
        this.ensureMaterial()
      },
      immediate: true
    }
  },
  created() {
    this.loadModules()
  },
  methods: {
    // 模块字典：模块 chips 的数据源，不硬编码模块名单（新增模块只改库）
    loadModules() {
      this.modulesLoading = true
      listModules()
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            this.modules = res.data || []
          }
        })
        .catch(() => {})
        .finally(() => {
          this.modulesLoading = false
        })
    },

    // 选模块开刷；重复点当前模块不重置（避免误触丢进度）
    selectModule(m) {
      if (this.activeModuleId === m.id) {
        return
      }
      this.activeModuleId = m.id
      this.activeModuleName = m.name
      this.reset()
      this.fetchPage(1)
    },

    // 重新刷一遍：保持当前模块，回到第 1 题
    restart() {
      this.reset()
      this.fetchPage(1)
    },

    // 切模块 / 重刷时的会话重置
    reset() {
      this.pageNum = 0
      this.total = 0
      this.list = []
      this.index = 0
      this.selected = ''
      this.submitted = false
      this.submitting = false
      this.loading = false
      this.finished = false
      this.result = null
      this.answers = {}
      // materialCache / materialFailed 刻意保留：材料有界（全库 12 份），切回来无需重新拉图
    },

    /**
     * 取第 p 页题目。p===1 覆盖列表，p>1 追加 —— 追加式翻页要求服务端顺序稳定，
     * 由 XingceQuestionMapper.xml 的 order by id asc 保证。
     *
     * @returns {Promise<Boolean>} 是否成功拿到本题页
     */
    fetchPage(p) {
      this.loading = true
      return listQuestion({
        pageNum: p,
        pageSize: this.pageSize,
        moduleId: this.activeModuleId
      })
        .then(res => {
          if (res.code !== 0 && res.code !== 200) {
            return false
          }
          const rows = res.rows || []
          this.total = res.total || 0
          this.pageNum = p
          this.list = p === 1 ? rows : this.list.concat(rows)
          // 服务端已无更多题（并发删改导致 total 失真）→ 判定刷完，避免死循环
          if (rows.length === 0) {
            this.finished = true
            return false
          }
          return true
        })
        .catch(() => false)
        .finally(() => {
          this.loading = false
        })
    },

    // 下一题：窗口内瞬时切换，窗口用尽才发请求翻页
    nextQuestion() {
      if (this.index + 1 < this.list.length) {
        this.index += 1
        this.clearOneQuestionState()
        return
      }
      if (this.pageNum * this.pageSize < this.total) {
        this.fetchPage(this.pageNum + 1).then(ok => {
          if (ok) {
            this.index += 1
            this.clearOneQuestionState()
          }
        })
        return
      }
      this.finished = true
    },

    // 逐题状态清零（不动 list / answers / 材料缓存）
    clearOneQuestionState() {
      this.selected = ''
      this.submitted = false
      this.result = null
    },

    // 选选项；提交后只读
    onSelectOption(letter) {
      if (this.submitted) {
        return
      }
      this.selected = letter
    },

    // 提交答案：服务端判分 + 落做题记录 + 答错收录错题本
    onSubmit() {
      if (!this.selected) {
        this.$message.warning('请先选择答案')
        return
      }
      if (this.submitting) {
        return
      }
      this.submitting = true
      const q = this.currentQuestion
      submitAnswer({ questionId: q.id, userAnswer: this.selected, mode: 'practice' })
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            this.result = res.data
            this.submitted = true
            this.$set(this.answers, q.id, {
              userAnswer: res.data.userAnswer,
              isCorrect: res.data.isCorrect
            })
            const ok = res.data.isCorrect === '1'
            this.$message[ok ? 'success' : 'error'](ok ? '回答正确' : '回答错误，已收录错题本')
          }
        })
        .catch(() => {
          // request.js 已统一弹提示；这里吞掉异常，保持本题可重试、selected 不丢
        })
        .finally(() => {
          this.submitting = false
        })
    },

    // 答错后带着题号跳到讲台。用路由 query 而不是父级 emit：
    // 子路由下刷题页没有「父组件」，而且 query 可刷新保持、可分享
    gotoFeynman() {
      const q = this.currentQuestion
      if (!q) {
        return
      }
      this.$router.push({
        name: 'GongkaoWorkbenchFeynman',
        // 带上我做错的选项，讲台可以直接显示「我的答案 A ✗」
        query: { questionId: String(q.id), ua: (this.result && this.result.userAnswer) || '' }
      }).catch(() => {})
    },

    // 资料分析题：按 materialId 缓存，一拖五的连续 5 题只发 1 次请求
    ensureMaterial() {      const q = this.currentQuestion
      if (!q || q.materialId === null || q.materialId === undefined) {
        return
      }
      const id = q.materialId
      if (Object.prototype.hasOwnProperty.call(this.materialCache, id)) {
        return
      }
      // 先占位再请求，避免同一材料的 5 道题并发重复拉取
      this.$set(this.materialCache, id, null)
      getMaterial(id)
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            this.$set(this.materialCache, id, res.data || null)
          } else {
            this.$set(this.materialFailed, id, true)
          }
        })
        .catch(() => {
          // 失败也留在缓存里（值为 null），并标记失败，避免同一坏材料反复重试刷屏
          this.$set(this.materialFailed, id, true)
        })
    }
  }
}
</script>

<style lang="scss" scoped>
// 青瓷墨色 token（$gk-*）由 vue.config.js additionalData 全局注入
// 工作台改成子路由后，本组件自己拥有外壳（@mixin wb-pane，见 blog-theme.scss）
.pp-panel { @include wb-pane; }

.pane-title { font-size: 19px; font-weight: 700; color: $gk-text-main; margin-bottom: 6px; }
.pane-sub { font-size: 13px; color: $gk-text-soft; margin-bottom: 20px; line-height: 1.7; }

// ==================== 模块 chips ====================
.chips { display: flex; gap: 8px; margin-bottom: 18px; flex-wrap: wrap; min-height: 34px; }
.chip-btn {
  padding: 7px 16px; border-radius: 20px; font-size: 13px; cursor: pointer;
  background: rgba(255, 255, 255, 0.5);
  border: 1px solid $gk-glass-border;
  color: $gk-text-main;
  transition: all 0.2s;
  &:hover { background: $gk-accent-soft; }
  &.active { background: $gk-accent-blue; color: #fff; border-color: transparent; }
}

// ==================== 刷题卡片 ====================
.q-card { min-height: 260px; }

.q-material {
  background: rgba(74, 124, 116, 0.14);
  border-left: 4px solid $gk-accent-blue;
  border-radius: 12px;
  padding: 16px 20px;
  font-size: 14px; line-height: 1.8;
  color: $gk-text-main;
  margin-bottom: 20px;
  ::v-deep p { margin: 0 0 10px; }
  ::v-deep img { max-width: 100%; height: auto; border-radius: 8px; }
  ::v-deep table { border-collapse: collapse; max-width: 100%; }
  ::v-deep td, ::v-deep th { border: 1px solid rgba(74, 124, 116, 0.25); padding: 5px 9px; font-size: 13px; }
}
.q-material-tip { font-size: 13px; color: $gk-text-soft; }

.q-stem {
  font-size: 15.5px; line-height: 1.7; font-weight: 500; color: $gk-text-main; margin-bottom: 18px;
  ::v-deep p { margin: 0 0 10px; }
  ::v-deep img { max-width: 100%; border-radius: 8px; }
}

.option {
  display: flex; align-items: flex-start; gap: 12px;
  padding: 13px 16px; border-radius: 11px; margin-bottom: 9px;
  background: rgba(255, 255, 255, 0.45);
  border: 1px solid transparent;
  cursor: pointer; font-size: 14.5px; line-height: 1.6; color: $gk-text-main;
  transition: all 0.2s;
  &:hover { background: $gk-accent-soft; }
  &.sel { border-color: $gk-accent-blue; background: rgba(74, 124, 116, 0.22); }
  // 选项徽章用青灰（不是强调色），与原型一致
  .k {
    width: 26px; height: 26px; flex-shrink: 0; border-radius: 50%;
    background: rgba(122, 140, 160, 0.3); color: #5E7186;
    display: flex; align-items: center; justify-content: center;
    font-weight: 700; font-size: 13px;
  }
  .opt-text { padding-top: 2px; }
}

.q-footer { display: flex; justify-content: space-between; align-items: center; margin-top: 20px; }
.q-progress { font-size: 13px; color: $gk-text-soft; }

.btn {
  padding: 9px 18px; border-radius: 10px; border: none; cursor: pointer;
  font-size: 14px; font-weight: 600;
  background: $gk-accent-blue; color: #fff;
  transition: all 0.2s;
  &:hover:not(:disabled) { filter: brightness(1.05); }
  &:disabled { opacity: 0.55; cursor: default; }
}

// ==================== 解析块 ====================
.analysis {
  margin-top: 18px; background: rgba(122, 140, 160, 0.12);
  border-radius: 12px; padding: 16px 20px;
  font-size: 14px; line-height: 1.8; color: $gk-text-main;
  .analysis-line { margin-bottom: 6px; }
  .analysis-sep { margin: 0 6px; color: $gk-text-soft; }
  b.correct { color: #5B9B6B; }
  b.wrong { color: #C46B60; }
  .analysis-empty { font-size: 13px; color: $gk-text-soft; }
  .analysis-text ::v-deep p { margin: 0 0 8px; }
  .analysis-text ::v-deep img { max-width: 100%; border-radius: 8px; }

  // 答错后的去讲台入口，与解析内容之间加一道分隔
  .analysis-cta {
    margin-top: 14px;
    padding-top: 14px;
    border-top: 1px dashed rgba(74, 124, 116, 0.22);
    display: flex;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
    span { font-size: 12.5px; color: $gk-text-soft; }
  }
}

// ==================== 刷完 ====================
.finish-box { padding: 20px 0 8px; }
.finish-actions { text-align: center; margin-top: 8px; }

@media (max-width: 900px) {
  .q-footer { flex-direction: column; gap: 12px; align-items: stretch; }
  .q-footer .btn { width: 100%; }
  .q-progress { text-align: center; }
}
</style>
