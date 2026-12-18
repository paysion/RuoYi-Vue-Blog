<template>
  <div class="app-container learning-admin-page">
    <div class="admin-page">
      <header class="admin-page-heading">
        <div>
          <div class="page-kicker">LEARNING OPERATIONS</div>
          <h1>学习中心</h1>
          <p>把行测题库、套卷、知识点和申论资源收进一个清晰的工作入口。</p>
        </div>
        <div class="admin-heading-actions">
          <el-button icon="el-icon-refresh" size="small" :loading="loading" @click="loadLearning">刷新</el-button>
          <el-button type="primary" icon="el-icon-edit-outline" size="small" @click="go('/blog/workbench/gongkao/today')">
            开始学习
          </el-button>
        </div>
      </header>

      <section class="learning-metrics" v-loading="loading">
        <article v-for="metric in metrics" :key="metric.key" class="admin-surface">
          <span class="metric-icon" :class="metric.tone"><i :class="metric.icon"></i></span>
          <span class="metric-copy">
            <small>{{ metric.label }}</small>
            <strong>{{ metric.value }}</strong>
            <em>{{ metric.meta }}</em>
          </span>
        </article>
      </section>

      <section class="learning-entry-grid">
        <button
          v-for="entry in learningEntries"
          :key="entry.key"
          class="learning-entry admin-surface"
          @click="go(entry.path)"
        >
          <span class="entry-icon" :class="entry.tone"><i :class="entry.icon"></i></span>
          <span class="entry-main">
            <strong>{{ entry.title }}</strong>
            <small>{{ entry.meta }}</small>
          </span>
          <span class="entry-count">{{ entry.count }}</span>
          <i class="el-icon-arrow-right entry-arrow"></i>
        </button>
      </section>

      <div class="learning-main-grid">
        <section class="learning-progress admin-surface">
          <div class="panel-heading">
            <div>
              <h2>今日学习节奏</h2>
              <p>先知道该练什么，再进入对应工作台。</p>
            </div>
            <span class="panel-badge">{{ stats.streakDays || 0 }} 天连续学习</span>
          </div>

          <div v-if="hasLearningActivity" class="progress-body">
            <div class="progress-primary">
              <div class="progress-ring" :style="{ '--progress': `${todayRate}%` }">
                <span><b>{{ todayRate }}%</b><small>今日正确率</small></span>
              </div>
              <div class="progress-summary">
                <strong>{{ stats.todayTotal || 0 }} 道题</strong>
                <p>今天已经完成 {{ stats.todayReviews || 0 }} 次复述，掌握 {{ stats.masteredKp || 0 }} 个知识点。</p>
                <div class="week-row">
                  <span><b>{{ stats.weekTotal || 0 }}</b> 本周题量</span>
                  <span><b>{{ stats.weekRate || 0 }}%</b> 本周正确率</span>
                  <span><b>{{ stats.weekReviews || 0 }}</b> 本周复述</span>
                </div>
              </div>
            </div>

            <div class="module-progress">
              <div class="module-title">
                <strong>模块表现</strong>
                <small>本周正确率</small>
              </div>
              <div v-if="(stats.byModule || []).length" class="module-list">
                <div v-for="module in stats.byModule" :key="module.moduleId" class="module-row">
                  <span>{{ module.moduleName }}</span>
                  <span class="module-track">
                    <i :class="{ warning: module.rate < 50 }" :style="{ width: `${module.rate || 0}%` }"></i>
                  </span>
                  <b>{{ module.rate || 0 }}%</b>
                </div>
              </div>
              <div v-else class="module-empty">本周还没有模块练习记录。</div>
            </div>
          </div>

          <div v-else class="learning-empty">
            <span class="empty-mark"><i class="el-icon-reading"></i></span>
            <strong>还没有开始今天的学习</strong>
            <p>{{ resume.hasRecord ? `上次练到「${resume.moduleName}」，可以从最近的位置继续。` : '从一道行测题开始，答题记录会自动汇总到这里。' }}</p>
            <el-button type="primary" size="small" @click="go('/blog/workbench/gongkao/xingce/practice')">
              {{ resume.hasRecord ? '继续上次练习' : '开始第一次刷题' }}
            </el-button>
          </div>
        </section>

        <section class="learning-quick admin-surface">
          <div class="panel-heading">
            <div>
              <h2>快捷入口</h2>
              <p>按学习流程排列</p>
            </div>
          </div>
          <div class="quick-links">
            <button v-for="item in quickLinks" :key="item.path" @click="go(item.path)">
              <span class="quick-icon" :class="item.tone"><i :class="item.icon"></i></span>
              <span>
                <strong>{{ item.title }}</strong>
                <small>{{ item.meta }}</small>
              </span>
              <i class="el-icon-arrow-right"></i>
            </button>
          </div>
        </section>
      </div>

      <section class="content-overview admin-surface">
        <div class="panel-heading">
          <div>
            <h2>学习内容概览</h2>
            <p>当前可用内容与维护入口。</p>
          </div>
        </div>
        <div class="overview-table">
          <button v-for="row in overviewRows" :key="row.key" class="overview-row" @click="go(row.path)">
            <span class="overview-icon" :class="row.tone"><i :class="row.icon"></i></span>
            <span class="overview-copy">
              <strong>{{ row.title }}</strong>
              <small>{{ row.description }}</small>
            </span>
            <span class="overview-number">{{ row.value }}</span>
            <span class="overview-unit">{{ row.unit }}</span>
            <i class="el-icon-arrow-right"></i>
          </button>
        </div>
      </section>
    </div>
  </div>
</template>

<script>
import { getTodayResume, getTodayStats } from '@shared/api/blog_workbench/today'
import { listModules, listQuestion, listPaper } from '@shared/api/blog_workbench/xingce'
import { listArticle, listMaterial } from '@shared/api/blog_workbench/shenlun'
import { portalUrl } from '@/utils/appUrls'

export default {
  name: 'AdminLearning',
  data() {
    return {
      loading: false,
      stats: {},
      resume: {},
      resources: {
        questions: 0,
        papers: 0,
        articles: 0,
        materials: 0,
        modules: 0
      }
    }
  },
  computed: {
    todayRate() {
      return Math.max(0, Math.min(100, Number(this.stats.todayRate || 0)))
    },
    hasLearningActivity() {
      return Boolean(
        Number(this.stats.todayTotal || 0) ||
        Number(this.stats.weekTotal || 0) ||
        Number(this.stats.todayReviews || 0) ||
        Number(this.stats.totalCards || 0) ||
        this.resume.hasRecord
      )
    },
    metrics() {
      return [
        {
          key: 'today',
          label: '今日题量',
          value: this.formatNumber(this.stats.todayTotal),
          meta: `${this.stats.todayReviews || 0} 次复述`,
          icon: 'el-icon-edit-outline',
          tone: 'sage'
        },
        {
          key: 'rate',
          label: '本周正确率',
          value: `${this.stats.weekRate || 0}%`,
          meta: `${this.formatNumber(this.stats.weekTotal)} 道题`,
          icon: 'el-icon-data-line',
          tone: 'blue'
        },
        {
          key: 'streak',
          label: '连续学习',
          value: `${this.stats.streakDays || 0} 天`,
          meta: '保持当前节奏',
          icon: 'el-icon-date',
          tone: 'amber'
        },
        {
          key: 'mastered',
          label: '已掌握知识点',
          value: this.formatNumber(this.stats.masteredKp),
          meta: `${this.resources.modules} 个行测模块`,
          icon: 'el-icon-medal',
          tone: 'coral'
        }
      ]
    },
    learningEntries() {
      return [
        {
          key: 'questions',
          title: '行测题库',
          meta: '按模块练习与错题复盘',
          count: `${this.formatNumber(this.resources.questions)} 道`,
          icon: 'el-icon-document',
          tone: 'sage',
          path: '/blog/workbench/gongkao/data/bank'
        },
        {
          key: 'papers',
          title: '套卷模拟',
          meta: '整卷计时、交卷与阅卷',
          count: `${this.formatNumber(this.resources.papers)} 套`,
          icon: 'el-icon-notebook-2',
          tone: 'blue',
          path: '/blog/workbench/gongkao/xingce/paper'
        },
        {
          key: 'shenlun',
          title: '申论内容',
          meta: '真题精读、写作与素材卡',
          count: `${this.formatNumber(this.resources.articles + this.resources.materials)} 项`,
          icon: 'el-icon-tickets',
          tone: 'amber',
          path: '/blog/workbench/gongkao/shenlun/read'
        },
        {
          key: 'knowledge',
          title: '知识点大纲',
          meta: '模块知识与费曼复习',
          count: `${this.formatNumber(this.resources.modules)} 个`,
          icon: 'el-icon-share',
          tone: 'coral',
          path: '/blog/workbench/gongkao/data/kp'
        }
      ]
    },
    quickLinks() {
      return [
        { title: '今日行动', meta: '复习、纠错与续练', icon: 'el-icon-sunrise-1', tone: 'amber', path: '/blog/workbench/gongkao/today' },
        { title: '行测刷题', meta: '按模块进入练习', icon: 'el-icon-edit-outline', tone: 'sage', path: '/blog/workbench/gongkao/xingce/practice' },
        { title: '真题精读', meta: '阅读申论材料', icon: 'el-icon-reading', tone: 'blue', path: '/blog/workbench/gongkao/shenlun/read' },
        { title: '写作与复盘', meta: '练习稿和复盘笔记', icon: 'el-icon-document-edit', tone: 'coral', path: '/blog/workbench/gongkao/shenlun/write' },
        { title: '素材卡', meta: '积累申论表达素材', icon: 'el-icon-collection', tone: 'amber', path: '/blog/workbench/gongkao/shenlun/cards' },
        { title: '题库管理', meta: '检查题干与解析', icon: 'el-icon-folder-opened', tone: 'sage', path: '/blog/workbench/gongkao/data/bank' }
      ]
    },
    overviewRows() {
      return [
        {
          key: 'question',
          title: '行测题库',
          description: '题目、答案、解析与知识点归属',
          value: this.formatNumber(this.resources.questions),
          unit: '道题',
          icon: 'el-icon-document',
          tone: 'sage',
          path: '/blog/workbench/gongkao/data/bank'
        },
        {
          key: 'paper',
          title: '行测套卷',
          description: '历年真题与整卷模拟记录',
          value: this.formatNumber(this.resources.papers),
          unit: '套卷',
          icon: 'el-icon-notebook-2',
          tone: 'blue',
          path: '/blog/workbench/gongkao/xingce/paper'
        },
        {
          key: 'article',
          title: '申论写作',
          description: '练习稿、范文与复盘笔记',
          value: this.formatNumber(this.resources.articles),
          unit: '篇',
          icon: 'el-icon-edit-outline',
          tone: 'coral',
          path: '/blog/workbench/gongkao/shenlun/write'
        },
        {
          key: 'material',
          title: '申论素材',
          description: '可检索、可抽卡复习的表达素材',
          value: this.formatNumber(this.resources.materials),
          unit: '张',
          icon: 'el-icon-collection',
          tone: 'amber',
          path: '/blog/workbench/gongkao/shenlun/cards'
        }
      ]
    }
  },
  created() {
    this.loadLearning()
  },
  methods: {
    async loadLearning() {
      this.loading = true
      const safe = (request, fallback) => request.catch(() => fallback)
      try {
        const [statsRes, resumeRes, questionRes, paperRes, articleRes, materialRes, moduleRes] = await Promise.all([
          safe(getTodayStats(), { data: {} }),
          safe(getTodayResume(), { data: {} }),
          safe(listQuestion({ pageNum: 1, pageSize: 1 }), { total: 0 }),
          safe(listPaper({ pageNum: 1, pageSize: 1 }), { total: 0 }),
          safe(listArticle({ pageNum: 1, pageSize: 1 }), { total: 0 }),
          safe(listMaterial({ pageNum: 1, pageSize: 1 }), { total: 0 }),
          safe(listModules(), { data: [] })
        ])

        this.stats = statsRes.data || {}
        this.resume = resumeRes.data || {}
        this.resources = {
          questions: questionRes.total || 0,
          papers: paperRes.total || 0,
          articles: articleRes.total || 0,
          materials: materialRes.total || 0,
          modules: (moduleRes.data || []).length
        }
      } finally {
        this.loading = false
      }
    },
    go(path) {
      window.open(portalUrl(path), '_blank', 'noopener,noreferrer')
    },
    formatNumber(value) {
      return Number(value || 0).toLocaleString('zh-CN')
    }
  }
}
</script>

<style lang="scss" scoped>
.learning-admin-page {
  overflow-x: hidden;
}

.learning-metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 13px;
  margin-bottom: 14px;

  article {
    display: flex;
    min-height: 104px;
    align-items: center;
    gap: 13px;
    padding: 16px;
  }
}

.metric-icon {
  display: grid;
  width: 38px;
  height: 38px;
  flex-shrink: 0;
  place-items: center;
  border-radius: 8px;
  font-size: 18px;

  &.sage { background: #edf4f0; color: #397664; }
  &.blue { background: #eef3f7; color: #527b95; }
  &.amber { background: #faf3e7; color: #a8732d; }
  &.coral { background: #fbf0ea; color: #b86649; }
}

.metric-copy {
  display: flex;
  min-width: 0;
  flex-direction: column;

  small {
    color: #7d8d87;
    font-size: 10px;
  }

  strong {
    margin-top: 4px;
    color: #263d35;
    font-size: 22px;
    line-height: 1.1;
  }

  em {
    margin-top: 5px;
    overflow: hidden;
    color: #9aa8a3;
    font-size: 9px;
    font-style: normal;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.learning-entry-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 13px;
  margin-bottom: 14px;
}

.learning-entry {
  display: flex;
  min-width: 0;
  min-height: 76px;
  align-items: center;
  gap: 11px;
  padding: 14px;
  text-align: left;
  cursor: pointer;
  transition: transform .16s ease, border-color .16s ease, box-shadow .16s ease;

  &:hover {
    transform: translateY(-2px);
    border-color: #b9d0c6;
    box-shadow: 0 6px 18px rgba(33, 74, 61, .07);

    .entry-arrow {
      color: #2f6f5e;
      transform: translateX(2px);
    }
  }
}

.entry-icon {
  display: grid;
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  place-items: center;
  border-radius: 8px;
  font-size: 17px;

  &.sage { background: #edf4f0; color: #397664; }
  &.blue { background: #eef3f7; color: #527b95; }
  &.amber { background: #faf3e7; color: #a8732d; }
  &.coral { background: #fbf0ea; color: #b86649; }
}

.entry-main {
  min-width: 0;
  flex: 1;

  strong,
  small {
    display: block;
  }

  strong {
    overflow: hidden;
    color: #344a42;
    font-size: 12px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  small {
    margin-top: 5px;
    overflow: hidden;
    color: #8a9a94;
    font-size: 9px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.entry-count {
  flex-shrink: 0;
  color: #4b6d61;
  font-size: 10px;
  font-weight: 600;
}

.entry-arrow {
  color: #b0bcb7;
  font-size: 10px;
  transition: color .16s ease, transform .16s ease;
}

.learning-main-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.55fr) minmax(300px, .85fr);
  gap: 14px;
  margin-bottom: 14px;
}

.learning-progress,
.learning-quick,
.content-overview {
  padding: 20px;
}

.panel-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;

  h2 {
    margin: 0;
    color: #294139;
    font-size: 15px;
    font-weight: 700;
  }

  p {
    margin: 5px 0 0;
    color: #8a9a94;
    font-size: 10px;
  }
}

.panel-badge {
  display: inline-flex;
  height: 24px;
  align-items: center;
  padding: 0 9px;
  border-radius: 12px;
  background: #f0f5f2;
  color: #5b786d;
  font-size: 9px;
}

.progress-body {
  margin-top: 17px;
}

.progress-primary {
  display: flex;
  align-items: center;
  gap: 21px;
}

.progress-ring {
  --progress: 0%;
  display: grid;
  width: 112px;
  height: 112px;
  flex-shrink: 0;
  place-items: center;
  border-radius: 50%;
  background: conic-gradient(#3c806c var(--progress), #edf2ef 0);
  position: relative;

  &::before {
    position: absolute;
    width: 84px;
    height: 84px;
    border-radius: 50%;
    background: #fff;
    content: "";
  }

  > span {
    display: flex;
    z-index: 1;
    align-items: center;
    flex-direction: column;
  }

  b {
    color: #2c4a3f;
    font-size: 21px;
  }

  small {
    margin-top: 2px;
    color: #8a9a94;
    font-size: 9px;
  }
}

.progress-summary {
  min-width: 0;
  flex: 1;

  > strong {
    color: #2c443b;
    font-size: 16px;
  }

  > p {
    margin: 7px 0 13px;
    color: #7e8f88;
    font-size: 10px;
    line-height: 1.7;
  }
}

.week-row {
  display: flex;
  flex-wrap: wrap;
  gap: 18px;
  color: #8a9a94;
  font-size: 9px;

  b {
    margin-right: 3px;
    color: #40584e;
    font-size: 12px;
  }
}

.module-progress {
  margin-top: 18px;
  padding-top: 15px;
  border-top: 1px solid #edf1ef;
}

.module-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;

  strong {
    color: #42574f;
    font-size: 11px;
  }

  small {
    color: #9aa8a3;
    font-size: 9px;
  }
}

.module-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 9px 20px;
}

.module-row {
  display: grid;
  grid-template-columns: 62px minmax(0, 1fr) 34px;
  align-items: center;
  gap: 8px;
  color: #768881;
  font-size: 9px;

  > span:first-child {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  b {
    color: #60746c;
    font-size: 9px;
    text-align: right;
  }
}

.module-track {
  height: 7px;
  overflow: hidden;
  border-radius: 4px;
  background: #edf2ef;

  i {
    display: block;
    height: 100%;
    border-radius: 4px;
    background: #4f8a77;

    &.warning {
      background: #c78462;
    }
  }
}

.module-empty {
  padding: 12px 0 2px;
  color: #96a49f;
  font-size: 10px;
}

.learning-empty {
  display: flex;
  min-height: 244px;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  text-align: center;

  .empty-mark {
    display: grid;
    width: 48px;
    height: 48px;
    margin-bottom: 12px;
    place-items: center;
    border-radius: 12px;
    background: #edf4f0;
    color: #4a7c6b;
    font-size: 22px;
  }

  strong {
    color: #3f554c;
    font-size: 13px;
  }

  p {
    max-width: 420px;
    margin: 7px 0 15px;
    color: #879790;
    font-size: 10px;
    line-height: 1.7;
  }
}

.quick-links {
  margin-top: 13px;

  button {
    display: flex;
    width: 100%;
    align-items: center;
    gap: 10px;
    padding: 10px 0;
    border: 0;
    border-bottom: 1px solid #edf1ef;
    background: transparent;
    text-align: left;
    cursor: pointer;

    &:last-child {
      border-bottom: 0;
    }

    &:hover strong {
      color: #2f6f5e;
    }

    > span:nth-child(2) {
      min-width: 0;
      flex: 1;
    }

    strong,
    small {
      display: block;
    }

    strong {
      color: #40554d;
      font-size: 11px;
    }

    small {
      margin-top: 3px;
      color: #8a9a94;
      font-size: 9px;
    }

    > i {
      color: #abb8b3;
      font-size: 10px;
    }
  }
}

.quick-icon {
  display: grid;
  width: 30px;
  height: 30px;
  flex-shrink: 0;
  place-items: center;
  border-radius: 7px;

  &.sage { background: #edf4f0; color: #397664; }
  &.blue { background: #eef3f7; color: #527b95; }
  &.amber { background: #faf3e7; color: #a8732d; }
  &.coral { background: #fbf0ea; color: #b86649; }
}

.content-overview {
  padding-bottom: 8px;
}

.overview-table {
  margin-top: 12px;
}

.overview-row {
  display: grid;
  width: 100%;
  grid-template-columns: 34px minmax(0, 1fr) auto auto 14px;
  align-items: center;
  gap: 11px;
  padding: 12px 3px;
  border: 0;
  border-bottom: 1px solid #edf1ef;
  background: transparent;
  text-align: left;
  cursor: pointer;

  &:last-child {
    border-bottom: 0;
  }

  &:hover {
    .overview-copy strong {
      color: #2f6f5e;
    }

    > i {
      color: #2f6f5e;
      transform: translateX(2px);
    }
  }

  > i {
    color: #b0bcb7;
    font-size: 10px;
    transition: color .16s ease, transform .16s ease;
  }
}

.overview-icon {
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  border-radius: 7px;

  &.sage { background: #edf4f0; color: #397664; }
  &.blue { background: #eef3f7; color: #527b95; }
  &.amber { background: #faf3e7; color: #a8732d; }
  &.coral { background: #fbf0ea; color: #b86649; }
}

.overview-copy {
  min-width: 0;

  strong,
  small {
    display: block;
  }

  strong {
    color: #40554d;
    font-size: 11px;
  }

  small {
    margin-top: 3px;
    overflow: hidden;
    color: #8a9a94;
    font-size: 9px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.overview-number {
  color: #334a41;
  font-size: 14px;
  font-weight: 700;
}

.overview-unit {
  width: 30px;
  color: #9aa8a3;
  font-size: 9px;
}

@media (max-width: 1200px) {
  .learning-metrics,
  .learning-entry-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .learning-main-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .learning-metrics,
  .learning-entry-grid {
    grid-template-columns: 1fr;
  }

  .learning-entry {
    min-height: 70px;
  }

  .progress-primary {
    align-items: flex-start;
    flex-direction: column;
  }

  .progress-ring {
    width: 100px;
    height: 100px;

    &::before {
      width: 74px;
      height: 74px;
    }
  }

  .module-list {
    grid-template-columns: 1fr;
  }

  .overview-row {
    grid-template-columns: 32px minmax(0, 1fr) auto 12px;
  }

  .overview-unit {
    display: none;
  }
}
</style>
