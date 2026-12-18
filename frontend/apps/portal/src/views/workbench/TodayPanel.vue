<template>
  <div class="today-page">
    <div class="view-title">今日</div>
    <div class="view-sub">先讲清该讲的，再往下练。</div>

    <div v-loading="loading" class="body">
      <!-- 接口失败必须与「真没数据」可区分。
           否则登录态失效时，界面会显示「今天没有到期的卡」—— 一个让人以为自己很闲的谎话 -->
      <div v-if="!loading && loadError" class="card err-card">
        <div class="err-title">⚠ 没取到数据</div>
        <div class="err-desc">
          这不是「今天没事做」，而是请求失败了。常见原因：<b>登录态失效</b>、后端没起来、或接口报错。<br>
          具体错误看右上角的提示。
        </div>
        <button class="btn ghost mini" @click="load()">重试</button>
      </div>

      <!-- 零数据态。线上 answer_record / wrong_book / feynman_card 都是 0 行，
           所以这才是实现后的**默认形态**，不是边界情况 —— 首屏要给一条明路而不是三个空框 -->
      <div v-else-if="!loading && isEmpty" class="card start-card">
        <div class="start-title">还没有开始 · 你的费曼卡从第一道错题开始</div>
        <div class="flow">
          <span>刷题</span><span class="arw">→</span><b>答错</b><span class="arw">→</span>
          <span>点「讲清它」</span><span class="arw">→</span><b>生成第一张费曼卡</b><span class="arw">→</span>
          <span>到日子回来复习</span>
        </div>
        <div class="start-desc">
          刷题答错后点「讲清它」，系统会让你先说出<b>这题考的是什么</b>，<br>
          再用自己的话讲一遍 —— 讲不顺的地方就是你要补的。
        </div>
        <button class="btn" @click="goName('GongkaoWorkbenchPractice')">开始第一次刷题 →</button>
      </div>

      <template v-else-if="!loading">
        <!-- ① 复习：优先级最高。到期/逾期的卡随时间衰减最快，逾期 5 天和今天到期的差别很大 -->
        <div class="card">
          <div class="card-h">
            ① 今天先把这些讲清
            <span class="cnt">{{ queue.dueTotal }} 张到期</span>
          </div>
          <ul v-if="dueTop.length" class="act-list">
            <li v-for="c in dueTop" :key="c.id">
              <span class="kp">{{ c.kpName }}</span>
              <span class="stars">
                <i v-for="n in 5" :key="n" :class="{ on: n <= (c.masteryLevel || 0) }">●</i>
              </span>
              <span v-if="c.status === 'stuck'" class="tag coral">卡壳</span>
              <span v-if="c.overdueDays > 0" class="ov">逾期 {{ c.overdueDays }} 天</span>
              <span v-else class="ov today">今天到期</span>
              <button class="btn mini" @click="openKp(c)">开讲</button>
            </li>
          </ul>
          <div v-else class="empty-line">今天没有到期的卡 · 去「讲台」的知识树里挑一个</div>
          <div v-if="queue.dueTotal > dueTop.length" class="more" @click="goName('GongkaoWorkbenchFeynman')">
            还有 {{ queue.dueTotal - dueTop.length }} 张 →
          </div>
        </div>

        <!-- ② 纠错：错题未讲清是「认知债务」，会持续累积，所以排在推进前面 -->
        <div class="card">
          <div class="card-h">
            ② 昨天错在哪（还没讲清）
            <span class="cnt">{{ queue.pendingWrongTotal }} 道</span>
          </div>
          <ul v-if="wrongTop.length" class="act-list">
            <li v-for="w in wrongTop" :key="w.id">
              <span class="tag lav">{{ w.moduleName }}</span>
              <span class="stem">{{ stripHtml(w.stem) }}</span>
              <button class="btn mini coral" @click="openWrong(w)">讲清它</button>
            </li>
          </ul>
          <div v-else class="empty-line">没有未讲清的错题（还没刷过题的模块不会出现在这里）</div>
          <div v-if="queue.pendingWrongTotal > wrongTop.length" class="more" @click="goName('GongkaoWorkbenchFeynman')">
            还有 {{ queue.pendingWrongTotal - wrongTop.length }} 道 →
          </div>
        </div>

        <!-- ③ 接着上次。「上次刷的是哪个模块」是从最近一条作答记录派生的近似值 ——
             库里没有「答题位置」的概念（只有 question_id + create_time），
             所以不做「第 N 题」那种精确续刷，中途换过模块就会失真，不值得为它建表 -->
        <div class="card">
          <div class="card-h">③ 接着上次</div>
          <div v-if="resumeError" class="side-err">
            没取到续刷信息 —— 请求失败了。<span class="retry" @click="loadResume()">重试</span>
          </div>
          <ul v-else class="act-list">
            <li>
              <span class="tag">行测</span>
              <template v-if="resume.hasRecord">
                <span class="kp" style="min-width:auto">继续刷「{{ resume.moduleName }}」</span>
                <span class="ov soft">上次 {{ (resume.lastTime || '').slice(0, 16) }}</span>
                <button class="btn mini ghost" @click="goName('GongkaoWorkbenchPractice')">继续</button>
              </template>
              <template v-else>
                <span class="kp" style="min-width:auto">还没刷过题</span>
                <button class="btn mini ghost" @click="goName('GongkaoWorkbenchPractice')">去刷题</button>
              </template>
            </li>
            <li>
              <span class="tag coral">申论</span>
              <span class="kp" style="min-width:auto">申论工作台还没做</span>
              <span class="ov soft">写作练习与素材卡在下一批</span>
            </li>
          </ul>
        </div>

        <!-- ④ 进度与统计。默认折叠：行动优先，数字是被动消费的东西，
             而且「正确率 68%」不会改变你接下来的行为，「这 3 张卡今天到期」会 -->
        <details class="card">
          <summary class="card-h summary">④ 进度与统计<span class="cnt">点开 ▾</span></summary>
          <div v-if="statsError" class="side-err">
            没取到统计 —— 请求失败了。<span class="retry" @click="loadStats()">重试</span>
          </div>
          <template v-else>
            <div class="stat-grid">
              <div class="stat-box">
                <div class="stat-num">{{ stats.todayTotal || 0 }}</div>
                <div class="stat-label">今日题量</div>
              </div>
              <div class="stat-box">
                <div class="stat-num accent">{{ stats.todayRate || 0 }}%</div>
                <div class="stat-label">今日正确率</div>
              </div>
              <div class="stat-box">
                <div class="stat-num accent">{{ stats.todayReviews || 0 }}</div>
                <div class="stat-label">今日复述</div>
              </div>
              <div class="stat-box">
                <div class="stat-num">{{ stats.streakDays || 0 }}</div>
                <div class="stat-label">连续学习天数</div>
              </div>
              <div class="stat-box">
                <div class="stat-num ok">{{ stats.masteredKp || 0 }}</div>
                <div class="stat-label">已掌握知识点</div>
              </div>
            </div>
            <div class="stat-sub">
              本周 {{ stats.weekTotal || 0 }} 题 · 正确率 {{ stats.weekRate || 0 }}%　|
              复述 {{ stats.weekReviews || 0 }} 次 · 讲台共 {{ stats.totalCards || 0 }} 张卡
            </div>
            <template v-if="(stats.byModule || []).length">
              <div class="stat-sub">各模块正确率（本周）</div>
              <div v-for="m in stats.byModule" :key="m.moduleId" class="bar-row">
                <span class="bar-label">{{ m.moduleName }}</span>
                <span class="bar-track">
                  <span class="bar-fill" :class="{ warn: m.rate < 50 }" :style="{ width: m.rate + '%' }"></span>
                </span>
                <span class="bar-val">{{ m.rate }}%</span>
              </div>
            </template>
            <div v-else class="empty-line">本周还没有做题记录</div>
          </template>
        </details>
      </template>
    </div>
  </div>
</template>

<script>
import { getFeynmanQueue } from '@shared/api/blog_workbench/feynman'
import { getTodayResume, getTodayStats } from '@shared/api/blog_workbench/today'
import { stripHtml } from '../../utils/xingce'

/**
 * 工作台 · 今日
 *
 * 定位是「行动清单」而不是数据看板：单人自用工具里，
 * 「这 3 张卡今天到期」会改变你接下来的行为，「正确率 68%」不会。
 * 顺序 = 复习 > 纠错 > 推进，理由见各区块注释。
 */
export default {
  name: 'TodayPanel',
  data() {
    return {
      loading: false,
      loadError: false,
      queue: { due: [], undone: [], pendingWrong: [], dueTotal: 0, pendingWrongTotal: 0 },
      // ③ 接着上次 / ④ 进度统计，各自独立取，互不拖累
      resume: {},
      resumeError: false,
      stats: {},
      statsError: false
    }
  },
  computed: {
    // 零数据态只在「既没有待办、也没有任何历史」时出现。
    // 否则一个做了一整天题、恰好没有待复习项的用户会被当成新用户，看不到自己的统计
    isEmpty() {
      const q = this.queue
      const noQueue = !q.due.length && !q.undone.length && !q.pendingWrong.length
      if (!noQueue) {
        return false
      }
      const s = this.stats
      const noHistory =
        !s.todayTotal && !s.weekTotal && !s.totalCards && !this.resume.hasRecord
      return noHistory
    },
    // 列表最多显示 5 条：一个「你有 200 道错题待讲」的页面只会让人关掉它
    dueTop() {
      return (this.queue.due || []).slice(0, 5)
    },
    wrongTop() {
      return (this.queue.pendingWrong || []).slice(0, 5)
    }
  },
  created() {
    this.load()
    this.loadResume()
    this.loadStats()
  },
  methods: {
    stripHtml,

    load() {
      this.loading = true
      this.loadError = false
      getFeynmanQueue()
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            this.queue = Object.assign(
              { due: [], undone: [], pendingWrong: [], dueTotal: 0, pendingWrongTotal: 0 },
              res.data || {}
            )
          } else {
            // RuoYi 把鉴权/业务错误也返回 HTTP 200，code 放在 body 里 —— 必须看 code，不能只看 status
            this.loadError = true
          }
        })
        .catch(() => {
          this.loadError = true
        })
        .finally(() => {
          this.loading = false
        })
    },

    // ③ 接着上次。失败要显式标记，不能吞成空对象 —— 否则「没做过题」和「接口挂了」长得一样
    loadResume() {
      this.resumeError = false
      getTodayResume()
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            this.resume = res.data || {}
          } else {
            this.resumeError = true
          }
        })
        .catch(() => {
          this.resumeError = true
        })
    },

    // ④ 进度统计
    loadStats() {
      this.statsError = false
      getTodayStats()
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            this.stats = res.data || {}
          } else {
            this.statsError = true
          }
        })
        .catch(() => {
          this.statsError = true
        })
    },

    // 跳到讲台并带上知识点。用路由 query 而不是父子传参：
    // 这样链接可分享、刷新不丢，讲台组件只需 watch $route.query
    openKp(card) {
      this.$router.push({
        name: 'GongkaoWorkbenchFeynman',
        query: { kpId: card.knowledgePointId }
      }).catch(() => {})
    },

    openWrong(wrong) {
      this.$router.push({
        name: 'GongkaoWorkbenchFeynman',
        query: { questionId: wrong.questionId }
      }).catch(() => {})
    },

    goName(name) {
      this.$router.push({ name: name }).catch(() => {})
    }
  }
}
</script>

<style lang="scss" scoped>
.today-page {
  @include wb-pane;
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
.body { min-height: 200px; }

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
  margin-bottom: 10px;
  .cnt { margin-left: auto; font-size: 12px; font-weight: 400; color: $gk-text-soft; }
}

// ---------- 行动清单 ----------
.act-list {
  list-style: none;
  li {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 11px 4px;
    border-bottom: 1px dashed rgba(74, 124, 116, 0.16);
    font-size: 14px;
    &:last-child { border-bottom: none; }
  }
  .kp { font-weight: 600; min-width: 150px; color: $gk-text-main; }
  .stem {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    color: $gk-text-main;
  }
  .ov {
    font-size: 12px;
    color: $gk-accent-coral;
    flex-shrink: 0;
    &.today { color: #B8860B; }
    &.soft { color: $gk-text-soft; }
  }
  .btn { margin-left: auto; flex-shrink: 0; }
}

.stars {
  font-size: 12px;
  letter-spacing: 2px;
  color: #B8860B;
  flex-shrink: 0;
  i { font-style: normal; opacity: 0.25; &.on { opacity: 1; } }
}

.tag {
  display: inline-block;
  font-size: 11.5px;
  padding: 2px 9px;
  border-radius: 20px;
  background: $gk-accent-soft;
  color: $gk-accent-blue;
  flex-shrink: 0;
  &.coral { background: rgba(200, 121, 75, 0.16); color: $gk-accent-coral; }
  &.lav { background: rgba(122, 140, 160, 0.18); color: #5E7186; }
}

.more {
  text-align: center;
  font-size: 13px;
  color: $gk-accent-blue;
  padding-top: 10px;
  cursor: pointer;
}

.empty-line {
  font-size: 13px;
  color: $gk-text-soft;
  padding: 8px 4px;
  line-height: 1.8;
}

// ---------- ④ 进度与统计 ----------
.stat-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 14px;
  margin: 6px 0 14px;
}
.stat-box { text-align: center; }
.stat-num {
  font-size: 26px;
  font-weight: 700;
  color: $gk-text-main;
  &.accent { color: $gk-accent-blue; }
  &.ok { color: #5B9B6B; }
}
.stat-label { font-size: 12.5px; color: $gk-text-soft; margin-top: 4px; }

.stat-sub {
  font-size: 12.5px;
  color: $gk-text-soft;
  margin: 10px 0 8px;
}

.bar-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 9px;
}
.bar-label { width: 64px; font-size: 13px; text-align: right; color: $gk-text-main; flex-shrink: 0; }
.bar-track {
  flex: 1;
  height: 13px;
  border-radius: 7px;
  background: rgba(74, 124, 116, 0.12);
  overflow: hidden;
}
.bar-fill {
  display: block;
  height: 100%;
  border-radius: 7px;
  background: linear-gradient(90deg, #7BA7D9, #4A7C74);
  transition: width 0.3s;
  &.warn { background: linear-gradient(90deg, #F0A8A0, #C46B60); }
}
.bar-val { width: 40px; font-size: 12.5px; color: $gk-text-soft; }

// 折叠态的 summary 去掉浏览器默认的小三角，用文案提示代替
.card-h.summary { cursor: pointer; list-style: none; margin-bottom: 0; }
.card-h.summary::-webkit-details-marker { display: none; }

// ---------- 接口失败（刻意与「没数据」长得不一样） ----------
.err-card {
  background: rgba(200, 121, 75, 0.1);
  border-color: rgba(200, 121, 75, 0.35);
  text-align: center;
  padding: 28px 24px;
}
.err-title { font-size: 16px; font-weight: 700; color: $gk-accent-coral; margin-bottom: 10px; }
.err-desc {
  font-size: 13px;
  color: $gk-text-soft;
  line-height: 1.9;
  margin-bottom: 16px;
  b { color: $gk-text-main; }
}

// 区块级的失败提示（比 err-card 轻，用于 ③④ 这种局部失败：其余区块照常显示）
.side-err {
  margin: 4px 0;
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

@media (max-width: 720px) {
  .stat-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .stat-box:last-child {
    grid-column: span 2;
  }
  .act-list li {
    align-items: flex-start;
    flex-wrap: wrap;
  }
  .act-list .kp {
    width: 100%;
    min-width: 0;
  }
  .act-list .btn {
    margin-left: 0;
  }
}

// ---------- 零数据引导 ----------
.start-card {
  text-align: center;
  padding: 34px 24px;
}
.start-title {
  font-size: 16px;
  font-weight: 700;
  color: $gk-text-main;
  margin-bottom: 18px;
}
.flow {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  flex-wrap: wrap;
  font-size: 12.5px;
  color: $gk-text-soft;
  margin-bottom: 18px;
  b { color: $gk-accent-blue; font-weight: 600; }
  .arw { opacity: 0.5; }
}
.start-desc {
  font-size: 13px;
  color: $gk-text-soft;
  line-height: 1.9;
  margin-bottom: 20px;
  b { color: $gk-text-main; }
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
  &:hover { filter: brightness(1.06); }
  &.ghost {
    background: transparent;
    color: $gk-accent-blue;
    border: 1px solid $gk-accent-blue;
  }
  &.mini { padding: 6px 13px; font-size: 13px; border-radius: 8px; }
  &.coral { background: $gk-accent-coral; }
}
</style>
