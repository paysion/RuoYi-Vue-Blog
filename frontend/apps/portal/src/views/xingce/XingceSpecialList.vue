<template>
  <div class="xingce-special-shell">
    <main class="lib-landing page-enter">
      <section class="lib-hero">
        <div class="lib-hero-copy">
          <span class="eyebrow">行测 · 专项资料库</span>
          <h1>行测<span class="lib-title-gradient">专项题库</span></h1>
          <p class="lib-hero-lead">
            把 {{ formatNumber(stats.papers) }} 套行测真题按考点重新归档。选择一个专题，就可以像翻资料一样查看原题、选项、答案与官方解析。
          </p>

          <div class="lib-hero-search">
            <svg class="icon" aria-hidden="true"><use href="#icon-ph-magnifying-glass" /></svg>
            <input
              ref="searchInput"
              v-model="searchText"
              type="search"
              autocomplete="off"
              placeholder="搜索专题、考点或题目关键词，如：增长、图形推理"
              aria-label="搜索专项专题"
              @input="handleSearchInput"
            >
            <button
              type="button"
              class="lib-search-clear"
              :class="{ 'is-visible': Boolean(searchText) }"
              aria-label="清空搜索"
              @click="clearSearch"
            >
              <svg class="icon" aria-hidden="true"><use href="#icon-ph-x" /></svg>
            </button>
          </div>

          <div class="lib-hero-stats">
            <div class="lib-stat"><strong>{{ formatNumber(stats.papers) }}</strong><span>套真题</span></div>
            <div class="lib-stat"><strong>{{ formatNumber(stats.questions) }}</strong><span>道题目</span></div>
            <div class="lib-stat"><strong>{{ formatNumber(stats.modules) }}</strong><span>大模块</span></div>
            <div class="lib-stat"><strong>{{ formatNumber(stats.topics) }}</strong><span>个专题</span></div>
          </div>

          <div class="lib-hero-actions">
            <button type="button" class="btn btn-primary" @click="jumpToModule('verbal')">
              从高频专题开始
              <svg class="icon" aria-hidden="true"><use href="#icon-ph-arrow-right" /></svg>
            </button>
            <button type="button" class="btn btn-ghost" @click="scrollToGuide">
              <svg class="icon" aria-hidden="true"><use href="#icon-ph-info" /></svg>
              资料库说明
            </button>
          </div>
        </div>

        <div class="lib-hero-art" aria-hidden="true">
          <div class="lib-index-card">
            <div class="lib-index-kicker">专题资料索引 · {{ stats.years || '2025–2026' }}</div>
            <div class="lib-index-title">行测知识地图</div>
            <div class="lib-index-list">
              <div v-for="module in modules" :key="module.id" class="lib-index-row">
                <span class="lib-index-dot" :style="{ background: module.accent }"></span>
                <span>{{ module.name }}</span>
                <b>{{ formatNumber(module.total) }}</b>
              </div>
            </div>
            <div class="lib-index-foot">
              {{ stats.modules || 6 }} 大模块 · {{ stats.topics || 22 }} 个专题 · {{ formatNumber(stats.questions) }} 道真题
            </div>
          </div>
          <div class="lib-float-card lib-float-top">
            <span>专题归档</span>
            <strong>{{ stats.topics || 22 }}</strong>
            <small>按考点持续整理</small>
          </div>
          <div class="lib-float-card lib-float-bottom">
            <span>资料字段</span>
            <strong>原卷 · 解析</strong>
            <small>保留年份 / 地区 / qid</small>
          </div>
        </div>
      </section>

      <section id="libraryGuide" class="lib-feature-strip">
        <div class="lib-feature">
          <span class="lib-feature-icon">
            <svg class="icon" aria-hidden="true"><use href="#icon-ph-archive" /></svg>
          </span>
          <div>
            <h2>按考点归档</h2>
            <p>6 大模块、22 个专项专题，一眼找到想查的题型。</p>
          </div>
        </div>
        <div class="lib-feature">
          <span class="lib-feature-icon">
            <svg class="icon" aria-hidden="true"><use href="#icon-ph-files" /></svg>
          </span>
          <div>
            <h2>保留原卷出处</h2>
            <p>每道题保留年份、地区、试卷、题号与原始 qid。</p>
          </div>
        </div>
        <div class="lib-feature">
          <span class="lib-feature-icon">
            <svg class="icon" aria-hidden="true"><use href="#icon-ph-eye" /></svg>
          </span>
          <div>
            <h2>答案与解析折叠</h2>
            <p>先看题目和材料，需要时再展开答案与官方解析。</p>
          </div>
        </div>
      </section>

      <section class="lib-library-shell">
        <div class="lib-layout">
          <aside class="lib-aside">
            <div class="lib-aside-card">
              <div class="lib-aside-title">
                <svg class="icon" aria-hidden="true"><use href="#icon-ph-list" /></svg>
                知识目录
              </div>
              <button
                type="button"
                class="lib-module-link"
                :class="{ 'is-active': activeModule === 'all' }"
                @click="jumpToModule('all')"
              >
                <span class="lib-module-dot lib-module-dot-all"></span>
                <span>全部专题</span>
                <b>{{ topics.length }}</b>
              </button>
              <button
                v-for="module in modules"
                :key="module.id"
                type="button"
                class="lib-module-link"
                :class="{ 'is-active': activeModule === module.id }"
                @click="jumpToModule(module.id)"
              >
                <span class="lib-module-dot" :style="{ background: module.accent }"></span>
                <span>{{ module.name }}</span>
                <b>{{ formatNumber(module.total) }}</b>
              </button>
              <div class="lib-aside-divider"></div>
              <div class="lib-aside-note">
                <strong>资料说明</strong>
                <p>同题保留原卷、年份、地区与 qid；不同试卷中的重复题目按原卷分别收录。</p>
              </div>
            </div>
          </aside>

          <section class="lib-content">
            <div class="lib-main-head">
              <div>
                <span class="lib-section-kicker">专题目录</span>
                <h2>按模块浏览</h2>
                <p>选择任意专题进入题目列表，支持按关键词、年份、地区与题型筛选。</p>
              </div>
              <div class="lib-result-count">
                <template v-if="searchTerm">
                  找到 <b>{{ filteredTopicCount }}</b> 个专题
                  <span v-if="searching" class="lib-result-searching">检索题目中…</span>
                </template>
                <template v-else>
                  共 <b>{{ topics.length }}</b> 个专题
                </template>
              </div>
            </div>

            <div v-if="loading" class="lib-loading">
              <div class="lib-loading-inner">
                <span class="lib-spinner"></span>
                <strong>正在整理专题目录</strong>
                <span>题库数据加载中，请稍候</span>
              </div>
            </div>

            <div v-else-if="loadError" class="lib-error">
              <div class="lib-error-inner">
                <strong>专题库暂时没有加载出来</strong>
                <span>{{ loadError }}</span>
                <button type="button" class="lib-btn" @click="loadOverview">重新加载</button>
              </div>
            </div>

            <div v-else-if="filteredModules.length === 0 && searching" class="lib-loading">
              <div class="lib-loading-inner">
                <span class="lib-spinner"></span>
                <strong>正在检索专题题目</strong>
                <span>题干、解析与原卷信息匹配中</span>
              </div>
            </div>

            <div v-else-if="filteredModules.length === 0" class="lib-empty">
              <span class="lib-empty-icon">
                <svg class="icon" aria-hidden="true"><use href="#icon-ph-magnifying-glass" /></svg>
              </span>
              <h3>没有找到匹配的专题或题目</h3>
              <p>试试“片段阅读”“增长”“图形推理”等关键词，或者清空搜索重新浏览。</p>
              <button type="button" class="btn btn-ghost" @click="clearSearch">清空搜索</button>
            </div>

            <template v-else>
              <section
                v-for="module in filteredModules"
                :id="'module-' + module.id"
                :key="module.id"
                class="lib-module-section"
                :data-module="module.id"
                :style="{ '--accent': module.accent, '--tint': module.tint }"
              >
                <header class="lib-module-head">
                  <span class="lib-module-icon">
                    <svg class="icon" aria-hidden="true"><use :href="'#icon-' + module.icon" /></svg>
                  </span>
                  <div class="lib-module-heading">
                    <div class="lib-module-title-line">
                      <h2>{{ module.name }}</h2>
                      <span>{{ module.topics.length }} 个专题</span>
                    </div>
                    <p>{{ module.description }}</p>
                  </div>
                  <div class="lib-module-total">
                    <span>收录题量</span>
                    <strong>{{ formatNumber(module.total) }}</strong>
                  </div>
                </header>

                <div class="lib-topic-grid">
                  <article
                    v-for="(topic, index) in module.topics"
                    :key="topic.id"
                    class="lib-topic-card"
                    role="button"
                    tabindex="0"
                    :style="{ animationDelay: Math.min(index * 26, 220) + 'ms' }"
                    :aria-label="'查阅' + topic.name + '专题'"
                    @click="openTopic(topic.id)"
                    @keydown.enter="openTopic(topic.id)"
                    @keydown.space.prevent="openTopic(topic.id)"
                  >
                    <div class="lib-topic-top">
                      <span class="lib-topic-category">
                        <svg class="icon" aria-hidden="true"><use :href="'#icon-' + module.icon" /></svg>
                        {{ module.name }}
                      </span>
                      <span class="lib-topic-count">{{ formatNumber(topic.questionCount) }} 题</span>
                    </div>
                    <div class="lib-topic-body">
                      <h3>{{ topic.name }}</h3>
                      <p>{{ topic.description }}</p>
                      <div v-if="matchedHit(topic.id)" class="lib-search-hit">
                        <span>命中题目</span>
                        {{ hitSummary(matchedHit(topic.id)) }}
                      </div>
                      <div class="lib-tags">
                        <span v-for="tag in splitTags(topic.tags)" :key="tag">{{ tag }}</span>
                      </div>
                    </div>
                    <div class="lib-topic-foot">
                      <span>{{ stats.years || '2025–2026' }} 真题</span>
                      <span class="lib-read-link">
                        查阅题目
                        <svg class="icon" aria-hidden="true"><use href="#icon-ph-arrow-right" /></svg>
                      </span>
                    </div>
                  </article>
                </div>
              </section>
            </template>
          </section>
        </div>
      </section>
    </main>
  </div>
</template>

<script>
import { getSpecialOverview, searchSpecialQuestions } from '@shared/api/blog_xingce/special'

export default {
  name: 'XingceSpecialList',
  data() {
    return {
      loading: true,
      loadError: '',
      overview: {
        stats: {},
        modules: [],
        topics: []
      },
      searchText: '',
      searchTerm: '',
      searchHits: {},
      searching: false,
      searchTimer: null,
      searchSeq: 0,
      activeModule: 'all',
      scrollFrame: null
    }
  },
  computed: {
    stats() {
      return this.overview.stats || {}
    },
    modules() {
      return this.overview.modules || []
    },
    topics() {
      return this.overview.topics || []
    },
    moduleMap() {
      return Object.fromEntries(this.modules.map(module => [module.id, module]))
    },
    filteredModules() {
      const keyword = this.searchTerm.toLowerCase()
      if (!keyword) return this.modules
      return this.modules
        .map(module => {
          const matchedTopics = (module.topics || []).filter(topic => {
            const haystack = [
              topic.name,
              topic.description,
              String(topic.tags || '').replace(/\|/g, ' '),
              module.name,
              module.description
            ].join(' ').toLowerCase()
            return haystack.includes(keyword) || Boolean(this.searchHits[topic.id])
          })
          return matchedTopics.length ? { ...module, topics: matchedTopics } : null
        })
        .filter(Boolean)
    },
    filteredTopicCount() {
      return this.filteredModules.reduce((total, module) => total + module.topics.length, 0)
    }
  },
  created() {
    this.loadOverview()
  },
  mounted() {
    window.addEventListener('scroll', this.handleScroll, { passive: true })
  },
  beforeUnmount() {
    window.removeEventListener('scroll', this.handleScroll)
    clearTimeout(this.searchTimer)
    if (this.scrollFrame) cancelAnimationFrame(this.scrollFrame)
  },
  methods: {
    async loadOverview() {
      this.loading = true
      this.loadError = ''
      try {
        const res = await getSpecialOverview()
        this.overview = res.data || { stats: {}, modules: [], topics: [] }
        this.$nextTick(this.updateScrollSpy)
      } catch (error) {
        console.error('加载专项专题总览失败:', error)
        this.loadError = '请检查网络后重试，专题数据不会影响已有往年真题入口。'
      } finally {
        this.loading = false
      }
    },
    formatNumber(value) {
      return Number(value || 0).toLocaleString('zh-CN')
    },
    splitTags(value) {
      return String(value || '').split('|').map(item => item.trim()).filter(Boolean)
    },
    handleSearchInput() {
      clearTimeout(this.searchTimer)
      this.searchTerm = this.searchText.trim()
      const keyword = this.searchTerm
      if (!keyword) {
        this.searchSeq++
        this.searchHits = {}
        this.searching = false
        this.$nextTick(this.updateScrollSpy)
        return
      }
      this.searching = true
      const seq = ++this.searchSeq
      this.searchTimer = setTimeout(() => this.loadSearchHits(keyword, seq), 260)
    },
    async loadSearchHits(keyword, seq) {
      try {
        const res = await searchSpecialQuestions(keyword)
        if (seq !== this.searchSeq || keyword !== this.searchTerm) return
        const rows = res.data?.rows || []
        const hits = {}
        for (const row of rows) {
          if (!hits[row.topicId]) hits[row.topicId] = row
        }
        this.searchHits = hits
      } catch (error) {
        console.error('检索专题题目失败:', error)
        if (seq === this.searchSeq) this.searchHits = {}
      } finally {
        if (seq === this.searchSeq) this.searching = false
      }
      this.$nextTick(this.updateScrollSpy)
    },
    clearSearch() {
      this.searchText = ''
      this.handleSearchInput()
      this.$nextTick(() => this.$refs.searchInput?.focus())
    },
    matchedHit(topicId) {
      return this.searchTerm ? this.searchHits[topicId] : null
    },
    hitSummary(hit) {
      const plain = String(hit?.stem || '')
        .replace(/<[^>]+>/g, ' ')
        .replace(/&nbsp;/g, ' ')
        .replace(/\s+/g, ' ')
        .trim()
      return plain.length > 58 ? plain.slice(0, 58) + '…' : plain
    },
    openTopic(topicId) {
      const query = this.matchedHit(topicId) ? { keyword: this.searchTerm } : {}
      this.$router.push({ name: 'XingceSpecialTopic', params: { topicId }, query })
    },
    scrollToGuide() {
      this.$el.querySelector('#libraryGuide')?.scrollIntoView({ behavior: 'smooth', block: 'center' })
    },
    jumpToModule(moduleId) {
      if (moduleId === 'all') {
        window.scrollTo({ top: 0, behavior: 'smooth' })
        this.activeModule = 'all'
        return
      }
      const section = this.$el.querySelector('#module-' + moduleId)
      if (!section) return
      section.scrollIntoView({ behavior: 'smooth', block: 'start' })
      this.activeModule = moduleId
    },
    handleScroll() {
      if (this.scrollFrame) return
      this.scrollFrame = requestAnimationFrame(() => {
        this.scrollFrame = null
        this.updateScrollSpy()
      })
    },
    updateScrollSpy() {
      if (!this.$el) return
      const sections = Array.from(this.$el.querySelectorAll('.lib-module-section'))
      if (!sections.length) {
        this.activeModule = 'all'
        return
      }
      let active = ''
      for (const section of sections) {
        if (section.getBoundingClientRect().top <= 132) active = section.dataset.module || ''
      }
      this.activeModule = active || 'all'
    }
  }
}
</script>

<style lang="scss" src="./xingce-special.scss"></style>
