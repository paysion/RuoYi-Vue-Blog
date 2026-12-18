<template>
  <div class="xingce-special-shell">
    <main class="lib-topic-page page-enter">
      <div v-if="loading" class="lib-topic-hero">
        <div class="lib-topic-hero-inner">
          <div class="lib-loading">
            <div class="lib-loading-inner">
              <span class="lib-spinner"></span>
              <strong>正在打开专题资料</strong>
              <span>题目、材料与筛选项加载中</span>
            </div>
          </div>
        </div>
      </div>

      <div v-else-if="initialError" class="lib-topic-hero">
        <div class="lib-topic-hero-inner">
          <nav class="lib-breadcrumb" aria-label="面包屑">
            <button type="button" @click="goLibrary">专项专题</button>
            <span>/</span>
            <strong>加载失败</strong>
          </nav>
          <div class="lib-error" style="margin-top: 22px;">
            <div class="lib-error-inner">
              <strong>专题暂时没有加载出来</strong>
              <span>{{ initialError }}</span>
              <button type="button" class="lib-btn" @click="loadInitial">重新加载</button>
            </div>
          </div>
        </div>
      </div>

      <template v-else-if="topic">
        <section class="lib-topic-hero" :style="{ '--accent': moduleMeta.accent, '--tint': moduleMeta.tint }">
          <div class="lib-topic-hero-inner">
            <nav class="lib-breadcrumb" aria-label="面包屑">
              <button type="button" @click="goLibrary">专项专题</button>
              <span>/</span>
              <span>{{ moduleMeta.name }}</span>
              <span>/</span>
              <strong>{{ topic.name }}</strong>
            </nav>

            <div class="lib-topic-heading">
              <div class="lib-topic-copy">
                <span class="lib-topic-module-chip">
                  <svg class="icon" aria-hidden="true"><use :href="'#icon-' + moduleMeta.icon" /></svg>
                  {{ moduleMeta.name }}
                </span>
                <h1>{{ topic.name }}</h1>
                <p>{{ topic.description }}</p>
                <div class="lib-tags lib-tags-topic">
                  <span v-for="tag in splitTags(topic.tags)" :key="tag">{{ tag }}</span>
                </div>
              </div>

              <div class="lib-topic-metrics">
                <div class="lib-metric">
                  <span>收录题量</span>
                  <strong>{{ formatNumber(topic.questionCount) }}</strong>
                  <small>道真题</small>
                </div>
                <div class="lib-metric">
                  <span>真题年份</span>
                  <strong>{{ yearRange }}</strong>
                  <small>{{ formatNumber(stats.papers) }} 套原卷</small>
                </div>
                <div class="lib-metric">
                  <span>资料内容</span>
                  <strong>原题 + 解析</strong>
                  <small>保留 qid 与出处</small>
                </div>
              </div>
            </div>
          </div>
        </section>

        <section class="lib-topic-layout">
          <div ref="questionPanel" class="lib-question-panel">
            <div class="lib-topic-toolbar">
              <div class="lib-toolbar-search">
                <svg class="icon" aria-hidden="true"><use href="#icon-ph-magnifying-glass" /></svg>
                <input
                  ref="keywordInput"
                  :value="keyword"
                  type="search"
                  autocomplete="off"
                  placeholder="在本专题题目中搜索"
                  aria-label="搜索本专题题目"
                  @input="handleKeywordInput($event.target.value)"
                >
                <button
                  type="button"
                  class="lib-topic-search-clear"
                  :class="{ 'is-visible': Boolean(keyword) }"
                  aria-label="清空题目搜索"
                  @click="clearKeyword"
                >
                  <svg class="icon" aria-hidden="true"><use href="#icon-ph-x" /></svg>
                </button>
              </div>

              <label class="lib-year-filter lib-filter-select" :class="{ 'is-active': Boolean(year) }">
                <span>年份</span>
                <select :value="year" @change="changeYear($event.target.value)">
                  <option value="">全部年份</option>
                  <option v-for="item in filters.years" :key="item" :value="item">{{ item }} 年</option>
                </select>
              </label>

              <label class="lib-year-filter lib-filter-select" :class="{ 'is-active': Boolean(region) }">
                <span>地区</span>
                <select :value="region" @change="changeRegion($event.target.value)">
                  <option value="">全部地区</option>
                  <option v-for="item in filters.regions" :key="item" :value="item">{{ item }}</option>
                </select>
              </label>

              <label class="lib-year-filter lib-filter-select lib-filter-type" :class="{ 'is-active': Boolean(typeFilterChanged) }">
                <span>题型</span>
                <select :value="selectedType" @change="changeType($event.target.value)">
                  <option value="">全部题型</option>
                  <optgroup v-for="module in modules" :key="module.id" :label="module.name">
                    <option v-for="item in module.topics" :key="item.id" :value="item.id">{{ item.name }}</option>
                  </optgroup>
                </select>
              </label>

              <button
                type="button"
                class="lib-btn lib-btn-soft"
                :class="{ 'is-active': allAnswersOpen }"
                :aria-expanded="allAnswersOpen ? 'true' : 'false'"
                @click="toggleAllAnswers"
              >
                <svg class="icon" aria-hidden="true">
                  <use :href="allAnswersOpen ? '#icon-ph-caret-down' : '#icon-ph-eye'" />
                </svg>
                <span>{{ allAnswersOpen ? '收起全部解析' : '展开全部解析' }}</span>
              </button>
            </div>

            <div class="lib-proto-note">
              <svg class="icon" aria-hidden="true"><use href="#icon-ph-info" /></svg>
              <span>查阅说明：本专题共收录 {{ formatNumber(topic.questionCount) }} 道真题，可按关键词、年份、地区与题型筛选；答案和官方解析默认折叠，点击单题即可展开。</span>
            </div>

            <div class="lib-result-summary" aria-live="polite">
              <span>当前显示 <b>{{ rows.length }}</b> 道</span>
              <i></i>
              <span>{{ hasActiveFilters ? '筛选结果' : '本专题共' }} {{ formatNumber(hasActiveFilters ? total : topic.questionCount) }} 道 · 第 {{ pageNum }} / {{ pages || 1 }} 页</span>
              <i v-if="hasActiveFilters"></i>
              <button v-if="hasActiveFilters" type="button" class="lib-inline-reset" @click="resetFilters">重置筛选</button>
            </div>

            <div v-if="loadingQuestions && rows.length === 0" class="lib-loading">
              <div class="lib-loading-inner">
                <span class="lib-spinner"></span>
                <strong>正在筛选题目</strong>
                <span>按当前条件翻找资料中</span>
              </div>
            </div>

            <div v-else-if="questionError" class="lib-error">
              <div class="lib-error-inner">
                <strong>题目加载失败</strong>
                <span>{{ questionError }}</span>
                <button type="button" class="lib-btn" @click="fetchQuestions({ resetPage: false })">重试</button>
              </div>
            </div>

            <div v-else-if="rows.length === 0" class="lib-empty">
              <span class="lib-empty-icon">
                <svg class="icon" aria-hidden="true"><use href="#icon-ph-magnifying-glass" /></svg>
              </span>
              <h3>没有找到符合条件的题目</h3>
              <p>试试清空关键词，或者切换年份、地区与题型。</p>
              <button type="button" class="btn btn-ghost" @click="resetFilters">重置筛选</button>
            </div>

            <div v-else class="lib-question-list" :class="{ 'is-loading': loadingQuestions }">
              <article v-for="(question, index) in rows" :key="question.id" class="lib-question-card">
                <header class="lib-question-top">
                  <div class="lib-question-number">
                    <small>题卡</small>
                    <strong>{{ questionSequence(index) }}</strong>
                  </div>
                  <div class="lib-question-heading">
                    <div class="lib-question-meta">
                      <span class="lib-q-chip">{{ question.year || '年份未标' }}</span>
                      <span class="lib-q-chip lib-q-chip-region">{{ question.region || '地区未标' }}</span>
                      <span class="lib-q-chip lib-q-chip-type">{{ question.topicName }}</span>
                      <span v-if="question.kindLabel" class="lib-q-chip lib-q-chip-kind">{{ question.kindLabel }}</span>
                    </div>
                    <div class="lib-source-paper" :title="question.paperTitle">{{ question.paperTitle }}</div>
                  </div>
                  <span class="lib-qid">qid {{ question.qid }}</span>
                </header>

                <details v-if="question.materialHtml" class="lib-material" open>
                  <summary>
                    <svg class="icon" aria-hidden="true"><use href="#icon-ph-files" /></svg>
                    <span>配套材料</span>
                    <small>{{ question.materialMeta }}</small>
                    <svg class="icon lib-summary-caret" aria-hidden="true"><use href="#icon-ph-caret-down" /></svg>
                  </summary>
                  <div class="lib-material-body lib-rich" v-html="question.materialHtml"></div>
                </details>

                <div class="lib-question-stem lib-rich" v-html="question.stemHtml"></div>

                <div v-if="question.optionList.length" class="lib-options">
                  <div v-for="option in question.optionList" :key="option.letter" class="lib-option">
                    <span class="lib-option-letter">{{ option.letter }}</span>
                    <div class="lib-option-text lib-rich" v-html="option.html"></div>
                  </div>
                </div>
                <div v-else-if="question.questionKind === 'judge'" class="lib-judge-note">
                  判断题（原题无选项）：答案 A 表示“正确”，B 表示“错误”，下面保留原始字母与官方解析。
                </div>

                <details
                  class="lib-answer"
                  :open="openAnswerIds.includes(question.id)"
                  @toggle="handleAnswerToggle(question.id, $event)"
                >
                  <summary>
                    <span class="lib-answer-summary-main">
                      <svg class="icon" aria-hidden="true"><use href="#icon-ph-eye" /></svg>
                      <span>查看答案与解析</span>
                    </span>
                    <span class="lib-answer-summary-tip">点击展开 / 收起</span>
                    <svg class="icon lib-summary-caret" aria-hidden="true"><use href="#icon-ph-caret-down" /></svg>
                  </summary>
                  <div class="lib-answer-body">
                    <div class="lib-answer-row">
                      <span>正确答案</span>
                      <b>{{ question.answer || '—' }}</b>
                      <span v-if="question.answerMeaning" class="lib-answer-result">{{ question.answerMeaning }}</span>
                    </div>
                    <div class="lib-analysis">
                      <span class="lib-analysis-label">官方解析</span>
                      <div class="lib-rich" v-html="question.explanationHtml"></div>
                    </div>
                  </div>
                </details>

                <footer class="lib-question-source">
                  <span>
                    <svg class="icon" aria-hidden="true"><use href="#icon-ph-files" /></svg>
                    原题号：第 {{ question.questionNo }} 题
                  </span>
                  <span>来源：{{ question.paperTitle }}</span>
                </footer>
              </article>
            </div>

            <div v-if="!loadingQuestions && !questionError && total > 0" class="lib-pagination">
              <button type="button" class="lib-page-nav" :disabled="pageNum <= 1" @click="goToPage(pageNum - 1)">上一页</button>
              <template v-for="(item, index) in pageItems" :key="item === 'ellipsis' ? 'ellipsis-' + index : item">
                <span v-if="item === 'ellipsis'" class="lib-page-ellipsis">…</span>
                <button
                  v-else
                  type="button"
                  class="lib-page-btn"
                  :class="{ 'is-active': item === pageNum }"
                  :aria-current="item === pageNum ? 'page' : undefined"
                  @click="goToPage(item)"
                >{{ item }}</button>
              </template>
              <button type="button" class="lib-page-nav" :disabled="pageNum >= pages" @click="goToPage(pageNum + 1)">下一页</button>
              <span class="lib-page-info">共 {{ formatNumber(total) }} 道</span>
            </div>
          </div>

          <aside class="lib-topic-aside">
            <div class="lib-aside-card">
              <div class="lib-aside-title">
                <svg class="icon" aria-hidden="true"><use href="#icon-ph-files" /></svg>
                {{ moduleMeta.name }}专题
              </div>
              <div class="lib-aside-topic-list">
                <button
                  v-for="item in siblings"
                  :key="item.id"
                  type="button"
                  class="lib-aside-topic"
                  :class="{ 'is-active': item.id === topic.id }"
                  @click="openSibling(item.id)"
                >
                  <span>{{ item.name }}</span>
                  <b>{{ formatNumber(item.questionCount) }}</b>
                </button>
              </div>
            </div>

            <div class="lib-aside-card">
              <div class="lib-aside-title">
                <svg class="icon" aria-hidden="true"><use href="#icon-ph-info" /></svg>
                资料说明
              </div>
              <ul class="lib-aside-note-list">
                <li>按考点专题聚合，不改变原题内容。</li>
                <li>保留年份、地区、试卷、题号与 qid。</li>
                <li>答案和官方解析默认折叠，按需展开。</li>
                <li>本题库仅用于查阅复习，不提供计时与判分。</li>
              </ul>
            </div>
          </aside>
        </section>
      </template>
    </main>
  </div>
</template>

<script>
import DOMPurify from 'dompurify'
import { resolveResourceUrl } from '@shared/utils/blogResource'
import { getSpecialOverview, getSpecialQuestions } from '@shared/api/blog_xingce/special'

const PAGE_SIZE = 10

function parseOptions(raw) {
  if (!raw) return {}
  if (typeof raw === 'object') return normalizeOptionObject(raw)
  try {
    const parsed = JSON.parse(raw)
    if (Array.isArray(parsed)) {
      return parsed.reduce((result, value, index) => {
        const letter = String.fromCharCode(65 + index)
        const text = String(value || '').replace(new RegExp('^' + letter + '[、.．]\\s*'), '')
        result[letter] = text
        return result
      }, {})
    }
    if (parsed && typeof parsed === 'object') return normalizeOptionObject(parsed)
  } catch (error) {
    console.warn('解析题目选项失败:', error)
  }
  return {}
}

function normalizeOptionObject(value) {
  const result = {}
  for (const key of ['A', 'B', 'C', 'D']) {
    if (value[key] !== undefined && value[key] !== null) result[key] = String(value[key])
  }
  return result
}

function buildRichHtml(value) {
  const raw = String(value || '').trim()
  if (!raw) return ''
  const looksLikeHtml = /<(?:p|div|span|img|table|thead|tbody|tr|td|th|sub|sup|u|br|strong|em|b|i)\b/i.test(raw)
  const prepared = looksLikeHtml ? raw : raw.replace(/\r?\n/g, '<br>')
  let clean = DOMPurify.sanitize(prepared, { USE_PROFILES: { html: true } })
  clean = clean.replace(/(<img\b[^>]*\bsrc=["'])([^"']+)(["'])/gi, (match, prefix, url, suffix) => {
    if (url.startsWith('/media/')) return prefix + resolveResourceUrl(url) + suffix
    return match
  })
  return clean
}

function normalizeQuestion(question) {
  const optionMap = parseOptions(question.options)
  const optionList = ['A', 'B', 'C', 'D']
    .filter(letter => optionMap[letter] !== undefined)
    .map(letter => ({ letter, html: buildRichHtml(optionMap[letter]) }))
  const kindLabel = question.questionKind === 'multi'
    ? '多选题'
    : question.questionKind === 'judge' ? '判断题' : ''
  const answerMeaning = question.questionKind === 'judge'
    ? (String(question.answer || '').trim().toUpperCase() === 'A' ? '正确' : String(question.answer || '').trim().toUpperCase() === 'B' ? '错误' : '')
    : ''
  const materialImageCount = (String(question.materialContent || '').match(/<img\b/gi) || []).length
  return {
    ...question,
    optionList,
    kindLabel,
    answerMeaning,
    materialMeta: materialImageCount ? `${materialImageCount} 张图表` : '文字材料',
    materialHtml: buildRichHtml(question.materialContent),
    stemHtml: buildRichHtml(question.stem) || '<p>暂无题干</p>',
    explanationHtml: buildRichHtml(question.explanation) || '<p>暂无解析</p>'
  }
}

export default {
  name: 'XingceSpecialTopic',
  data() {
    return {
      loading: true,
      loadingQuestions: false,
      initialError: '',
      questionError: '',
      overview: {
        stats: {},
        modules: [],
        topics: []
      },
      topic: null,
      siblings: [],
      filters: {
        years: [],
        regions: []
      },
      rows: [],
      total: 0,
      pageNum: 1,
      pageSize: PAGE_SIZE,
      pages: 0,
      keyword: '',
      year: '',
      region: '',
      selectedType: '',
      openAnswerIds: [],
      keywordTimer: null,
      requestSeq: 0,
      suppressQueryWatch: false
    }
  },
  computed: {
    stats() {
      return this.overview.stats || {}
    },
    modules() {
      return this.overview.modules || []
    },
    moduleMeta() {
      const key = this.topic?.moduleKey
      const found = this.modules.find(module => module.id === key)
      if (found) return found
      return {
        id: key || '',
        name: this.topic?.moduleName || '行测',
        shortName: this.topic?.moduleShort || '行测',
        accent: this.topic?.accent || '#698fbf',
        tint: this.topic?.tint || '#edf3fb',
        icon: this.topic?.icon || 'ph-files'
      }
    },
    yearRange() {
      if (this.stats.years) return this.stats.years
      if (this.filters.years.length) {
        return this.filters.years[this.filters.years.length - 1] + '–' + this.filters.years[0]
      }
      return '2025–2026'
    },
    allAnswersOpen() {
      return this.rows.length > 0 && this.rows.every(question => this.openAnswerIds.includes(question.id))
    },
    hasActiveFilters() {
      return Boolean(this.keyword.trim() || this.year || this.region || this.typeFilterChanged)
    },
    typeFilterChanged() {
      return Boolean(this.selectedType && this.topic && this.selectedType !== this.topic.id)
    },
    pageItems() {
      const pages = Number(this.pages || 0)
      if (pages <= 0) return []
      if (pages <= 7) return Array.from({ length: pages }, (_, index) => index + 1)
      const current = this.pageNum
      const values = new Set([1, pages, current - 1, current, current + 1])
      if (current <= 4) [2, 3, 4, 5].forEach(item => values.add(item))
      if (current >= pages - 3) [pages - 4, pages - 3, pages - 2, pages - 1].forEach(item => values.add(item))
      const sorted = [...values].filter(item => item >= 1 && item <= pages).sort((a, b) => a - b)
      const items = []
      sorted.forEach((item, index) => {
        if (index > 0 && item - sorted[index - 1] > 1) items.push('ellipsis')
        items.push(item)
      })
      return items
    }
  },
  watch: {
    '$route.params.topicId'(topicId, oldTopicId) {
      if (!topicId || topicId === oldTopicId) return
      this.suppressQueryWatch = true
      this.syncQueryToState(topicId)
      this.loadInitial().finally(() => {
        this.suppressQueryWatch = false
        window.scrollTo({ top: 0, behavior: 'smooth' })
      })
    },
    '$route.query'(query) {
      if (this.suppressQueryWatch) return
      const nextKeyword = String(query.keyword || '')
      const nextYear = String(query.year || '')
      const nextRegion = String(query.region || '')
      const nextPage = Math.max(1, parseInt(query.page, 10) || 1)
      if (
        nextKeyword === this.keyword &&
        nextYear === this.year &&
        nextRegion === this.region &&
        nextPage === this.pageNum
      ) return
      this.keyword = nextKeyword
      this.year = nextYear
      this.region = nextRegion
      this.pageNum = nextPage
      this.fetchQuestions({ scroll: false })
    }
  },
  created() {
    this.syncQueryToState()
    this.loadInitial()
  },
  beforeUnmount() {
    clearTimeout(this.keywordTimer)
  },
  methods: {
    syncQueryToState(topicId) {
      const query = this.$route.query || {}
      this.keyword = String(query.keyword || '')
      this.year = String(query.year || '')
      this.region = String(query.region || '')
      this.pageNum = Math.max(1, parseInt(query.page, 10) || 1)
      this.selectedType = String(topicId || this.$route.params.topicId || '')
    },
    async loadInitial() {
      this.loading = true
      this.initialError = ''
      this.questionError = ''
      try {
        const topicId = String(this.$route.params.topicId || '')
        const [overviewRes, questionRes] = await Promise.all([
          getSpecialOverview(),
          getSpecialQuestions(topicId, this.requestParams())
        ])
        this.overview = overviewRes.data || { stats: {}, modules: [], topics: [] }
        this.applyQuestionPayload(questionRes.data || {})
      } catch (error) {
        console.error('加载专题题目失败:', error)
        this.initialError = '请检查网络后重试，或返回专项专题目录选择其它专题。'
      } finally {
        this.loading = false
      }
    },
    requestParams() {
      const params = {
        pageNum: this.pageNum,
        pageSize: this.pageSize
      }
      if (this.keyword.trim()) params.keyword = this.keyword.trim()
      if (this.year) params.year = this.year
      if (this.region) params.region = this.region
      return params
    },
    applyQuestionPayload(payload) {
      this.topic = payload.topic || null
      this.siblings = payload.siblings || []
      this.filters = {
        years: payload.filters?.years || [],
        regions: payload.filters?.regions || []
      }
      this.rows = (payload.rows || []).map(normalizeQuestion)
      this.total = Number(payload.total || 0)
      this.pageNum = Number(payload.pageNum || this.pageNum || 1)
      this.pageSize = Number(payload.pageSize || this.pageSize || PAGE_SIZE)
      this.pages = Number(payload.pages || 0)
      this.selectedType = this.topic?.id || String(this.$route.params.topicId || '')
      this.openAnswerIds = []
    },
    async fetchQuestions({ resetPage = false, scroll = false } = {}) {
      const seq = ++this.requestSeq
      if (resetPage) {
        this.pageNum = 1
        this.openAnswerIds = []
      }
      this.loadingQuestions = true
      this.questionError = ''
      try {
        const response = await getSpecialQuestions(String(this.$route.params.topicId || ''), this.requestParams())
        if (seq !== this.requestSeq) return
        this.applyQuestionPayload(response.data || {})
        if (scroll) {
          this.$nextTick(() => {
            this.$refs.questionPanel?.scrollIntoView({ behavior: 'smooth', block: 'start' })
          })
        }
      } catch (error) {
        if (seq !== this.requestSeq) return
        console.error('筛选专题题目失败:', error)
        this.questionError = '请稍后重试，当前筛选条件已保留。'
      } finally {
        if (seq === this.requestSeq) this.loadingQuestions = false
      }
    },
    formatNumber(value) {
      return Number(value || 0).toLocaleString('zh-CN')
    },
    splitTags(value) {
      return String(value || '').split('|').map(item => item.trim()).filter(Boolean)
    },
    questionSequence(index) {
      const sequence = (this.pageNum - 1) * this.pageSize + index + 1
      return String(sequence).padStart(2, '0')
    },
    handleAnswerToggle(questionId, event) {
      const isOpen = Boolean(event?.target?.open)
      if (isOpen) {
        if (!this.openAnswerIds.includes(questionId)) this.openAnswerIds = [...this.openAnswerIds, questionId]
      } else {
        this.openAnswerIds = this.openAnswerIds.filter(id => id !== questionId)
      }
    },
    toggleAllAnswers() {
      this.openAnswerIds = this.allAnswersOpen ? [] : this.rows.map(question => question.id)
    },
    persistQuery() {
      const query = {}
      if (this.keyword.trim()) query.keyword = this.keyword.trim()
      if (this.year) query.year = this.year
      if (this.region) query.region = this.region
      if (this.pageNum > 1) query.page = String(this.pageNum)
      this.$router.replace({ name: 'XingceSpecialTopic', params: { topicId: this.topic?.id || this.selectedType }, query }).catch(() => {})
    },
    handleKeywordInput(value) {
      this.keyword = value
      clearTimeout(this.keywordTimer)
      this.keywordTimer = setTimeout(() => {
        this.pageNum = 1
        this.persistQuery()
        this.fetchQuestions({ resetPage: false })
      }, 280)
    },
    clearKeyword() {
      clearTimeout(this.keywordTimer)
      this.keyword = ''
      this.pageNum = 1
      this.persistQuery()
      this.fetchQuestions({ resetPage: false })
      this.$nextTick(() => this.$refs.keywordInput?.focus())
    },
    changeYear(value) {
      this.year = value
      this.pageNum = 1
      this.persistQuery()
      this.fetchQuestions({ resetPage: false })
    },
    changeRegion(value) {
      this.region = value
      this.pageNum = 1
      this.persistQuery()
      this.fetchQuestions({ resetPage: false })
    },
    changeType(topicId) {
      if (!topicId) {
        this.selectedType = ''
        this.goLibrary()
        return
      }
      this.navigateToTopic(topicId)
    },
    openSibling(topicId) {
      this.navigateToTopic(topicId)
    },
    navigateToTopic(topicId) {
      if (!topicId || topicId === this.topic?.id) return
      this.selectedType = topicId
      this.pageNum = 1
      const query = {}
      if (this.keyword.trim()) query.keyword = this.keyword.trim()
      if (this.year) query.year = this.year
      if (this.region) query.region = this.region
      this.$router.push({ name: 'XingceSpecialTopic', params: { topicId }, query }).catch(() => {})
    },
    goToPage(page) {
      const target = Math.max(1, Math.min(Number(page) || 1, this.pages || 1))
      if (target === this.pageNum) return
      this.pageNum = target
      this.persistQuery()
      this.fetchQuestions({ scroll: true })
    },
    resetFilters() {
      clearTimeout(this.keywordTimer)
      this.keyword = ''
      this.year = ''
      this.region = ''
      this.pageNum = 1
      this.persistQuery()
      this.fetchQuestions({ resetPage: false })
    },
    goLibrary() {
      this.$router.push({ name: 'XingceSpecialList' })
    }
  }
}
</script>

<style lang="scss" src="./xingce-special.scss"></style>
