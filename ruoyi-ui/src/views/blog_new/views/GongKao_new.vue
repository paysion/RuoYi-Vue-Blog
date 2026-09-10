<template>
  <div class="gongkao-page">
    <!-- ==================== Hero 标题区 ==================== -->
    <section class="hero-section">
      <div class="hero-content">
        <h1 class="hero-title">{{ pageTitle }}</h1>
        <p class="hero-subtitle">{{ pageDesc }}</p>
      </div>
    </section>

    <!-- ==================== 主体：三栏 ==================== -->
    <main class="main-content-area">
      <div class="content-wrapper">

        <!-- 左侧：模块目录 -->
        <aside class="category-sidebar">
          <div class="sidebar-inner">
            <div class="sidebar-title"><i class="ico">📓</i> 模块目录</div>
            <ul class="module-nav">
              <li
                v-for="m in treeData"
                :key="m.id"
                class="module-item"
                :class="{ active: activeId === m.id }"
                @click="selectModule(m.id)"
              >
                <span class="module-icon">{{ m.icon }}</span>
                <div class="module-info">
                  <span class="module-name">{{ m.name }}</span>
                  <span class="module-count">{{ m.count }}</span>
                </div>
              </li>
            </ul>
          </div>
        </aside>

        <!-- 中间：内容区 -->
        <div class="content-area">

          <!-- ===== 列表态 ===== -->
          <div v-if="!selectedArticle">
            <div class="module-header">
              <h2 class="module-title">{{ currentModule.name }}</h2>
              <p class="module-desc">{{ currentModule.desc }}</p>
            </div>

            <div class="article-list">
              <a
                v-for="a in pagedArticles"
                :key="a.id"
                class="article-card"
                @click="selectArticle(a)"
              >
                <div class="card-head">
                  <h3 class="card-title">{{ a.title }}</h3>
                  <div class="card-tags">
                    <span v-for="(t, i) in a.tags" :key="i" class="tag" :class="t.color">{{ t.name }}</span>
                  </div>
                </div>
                <p class="card-excerpt">{{ a.summary }}</p>
                <div class="card-foot">
                  <div class="card-meta">
                    <span class="meta-author"><i class="ico">👤</i>{{ a.author }}</span>
                    <span><i class="ico">🕐</i>{{ a.date }}</span>
                    <span><i class="ico">👁</i>{{ a.views }}</span>
                    <span><i class="ico">💬</i>{{ a.comments }}</span>
                  </div>
                  <span class="card-read">阅读 →</span>
                </div>
              </a>
            </div>

            <!-- 分页（原生 .pager .pg） -->
            <div v-if="pageCount > 1" class="article-pager">
              <div class="pager">
                <button class="pg" :disabled="pageNum <= 1" @click="onPrevPage">‹</button>
                <button
                  v-for="p in pagerPages"
                  :key="p"
                  class="pg"
                  :class="{ active: p === pageNum }"
                  @click="goPage(p)"
                >{{ p }}</button>
                <button class="pg" :disabled="pageNum >= pageCount" @click="onNextPage">›</button>
              </div>
            </div>
          </div>

          <!-- ===== 详情态 ===== -->
          <div v-else class="article-detail">
            <div class="detail-body">
              <a class="detail-back" @click="backToList">‹ 返回列表</a>
              <h1 class="detail-title">{{ selectedArticle.title }}</h1>
              <div class="detail-meta">
                <span><i class="ico">👤</i> {{ selectedArticle.author }}</span>
                <span><i class="ico">🕐</i> {{ selectedArticle.date }}</span>
                <span><i class="ico">👁</i> {{ selectedArticle.views }}</span>
                <span><i class="ico">★</i> {{ selectedArticle.likes }}</span>
              </div>
              <div class="detail-content markdown-body" v-html="selectedArticle.contentHtml"></div>
            </div>

            <!-- 上一篇 / 下一篇：钉底 -->
            <div class="detail-nav">
              <a v-if="prevArticle" class="nav-card nav-prev" @click="selectArticle(prevArticle)">
                <span class="nav-label">‹ 上一篇</span>
                <span class="nav-title">{{ prevArticle.title }}</span>
              </a>
              <div v-else class="nav-card nav-placeholder">已是第一篇</div>

              <a v-if="nextArticle" class="nav-card nav-next" @click="selectArticle(nextArticle)">
                <span class="nav-label">下一篇 ›</span>
                <span class="nav-title">{{ nextArticle.title }}</span>
              </a>
              <div v-else class="nav-card nav-placeholder">已是最后一篇</div>
            </div>
          </div>
        </div>

        <!-- 右侧：评论侧栏 -->
        <aside class="comment-aside" :class="{ 'is-latest': !selectedArticle }">
          <!-- 列表态：最新评论 -->
          <div v-if="!selectedArticle" class="comment-card">
            <h3 class="comment-title"><i class="ico">💬</i> 最新评论</h3>
            <div class="comment-list">
              <a
                v-for="c in latestComments"
                :key="c.id"
                class="comment-item"
                @click="selectArticleById(c.articleId)"
              >
                <div class="comment-avatar">{{ c.name.charAt(0) }}</div>
                <div class="comment-body">
                  <div class="comment-header">
                    <span class="comment-nick">{{ c.name }}</span>
                    <span class="comment-time">{{ c.time }}</span>
                  </div>
                  <p class="comment-text">{{ c.text }}</p>
                  <p class="comment-article"><i class="ico">📄</i> {{ c.article }}</p>
                </div>
              </a>
              <div v-if="latestComments.length === 0" class="comment-empty">暂无评论，来抢沙发吧</div>
            </div>
          </div>

          <!-- 详情态：当前文章评论 + 输入框 -->
          <div v-else class="comment-card">
            <h3 class="comment-title"><i class="ico">💬</i> 评论 ({{ comments.length }})</h3>

            <div class="comment-form">
              <input v-model="commentForm.name" class="fk-input" placeholder="昵称" />
              <textarea v-model="commentForm.content" class="fk-textarea" placeholder="说点什么吧..."></textarea>
              <div class="comment-form-footer">
                <button class="fk-btn" @click="submitComment">发表</button>
              </div>
            </div>

            <div class="comment-list">
              <div v-for="c in comments" :key="c.id" class="comment-item">
                <div class="comment-avatar">{{ c.name.charAt(0) }}</div>
                <div class="comment-body">
                  <div class="comment-header">
                    <span class="comment-nick">{{ c.name }}</span>
                    <span class="comment-time">{{ c.time }}</span>
                  </div>
                  <p class="comment-text">{{ c.text }}</p>
                </div>
              </div>
              <div v-if="comments.length === 0" class="comment-empty">暂无评论，来说两句吧</div>
            </div>
          </div>
        </aside>

      </div>
    </main>
  </div>
</template>

<script>
export default {
  name: 'GongKaoNew',
  data() {
    return {
      pageTitle: '模块学习',
      pageDesc: '分模块精讲 · 体系化构建知识树',
      activeId: 1,
      selectedArticle: null,
      pageNum: 1,
      pageSize: 5,
      commentForm: { name: '', content: '' },

      // ============ 数据口子：以下均为原型演示 mock，请替换为真实接口 ============
      // TODO: 侧边栏模块列表 —— 来自「分类树」接口
      treeData: [
        { id: 1, icon: '📊', name: '资料分析', count: '12篇', desc: '增长率、比重、平均数等核心考点逐个击破，配真题演练与速算技巧。' },
        { id: 2, icon: '🧩', name: '判断推理', count: '9篇', desc: '' },
        { id: 3, icon: '🔢', name: '数量关系', count: '7篇', desc: '' },
        { id: 4, icon: '📖', name: '言语理解', count: '11篇', desc: '' },
        { id: 5, icon: '💡', name: '常识判断', count: '15篇', desc: '' }
      ],

      // TODO: 文章列表 —— 来自「文章列表」接口（含分类、分页）
      articles: [
        {
          id: 1, title: '增长率与增长量：一字之差的陷阱',
          tags: [{ name: '增长率', color: 'blue' }, { name: '易错', color: 'lav' }],
          summary: '很多同学在资料分析里反复丢分，根源往往不是算错，而是把增长率和增长量这两个概念搞混了。它们名字只差一个字，含义却完全不同，做题时一字之差就是一题的分。',
          author: '阿胜', date: '2026-09-05', views: 328, comments: 12, likes: 42,
          contentHtml: '<p>很多同学在资料分析里反复丢分，根源往往不是算错，而是把<mark>增长率</mark>和<mark>增长量</mark>这两个概念搞混了。它们名字只差一个字，含义却完全不同。</p>' +
            '<h2>一、概念区分</h2>' +
            '<p><strong>增长量</strong>是绝对量，单位是“个/元/吨”；<strong>增长率</strong>是相对量，单位是“%”，描述增长量相对于基期的比例。</p>' +
            '<blockquote>记忆口诀：量是“多多少”，率是“快多少倍”。</blockquote>' +
            '<h2>二、典型真题</h2>' +
            '<p>2023 年上半年，全国规模以上工业增加值同比增长 3.8%。其中高技术制造业增加值同比增长 8.0%。</p>' +
            '<p>问：高技术制造业增加值增速高出规模以上工业多少个百分点？</p>' +
            '<pre><code>8.0% - 3.8% = 4.2 个百分点</code></pre>' +
            '<p>注意这里问的是“百分点”（率的差），不是“%”（量的比），直接相减即可。</p>' +
            '<h3>易错点</h3>' +
            '<ul><li>看到“增长 X%”先确认是增长率还是增长量</li><li>“提高了”和“提高到”差一个字，前者是变化量后者是结果</li><li>百分点用于两个率的差，百分号用于一个率本身</li></ul>' +
            '<h2>三、练习</h2>' +
            '<p>更多真题演练见下方评论区的讨论，做完可以对照解析查漏补缺。</p>'
        },
        {
          id: 2, title: '比重比较的速算三步法',
          tags: [{ name: '比重', color: 'blue' }, { name: '速算', color: 'coral' }, { name: '草稿', color: 'gray' }],
          summary: '不用算出精确结果也能选对答案，关键在于判断变化方向。本文总结的三步法在考场上能帮你省下大量计算时间，资料分析提速的核心技巧之一。',
          author: '阿胜', date: '2026-09-02', views: 215, comments: 8, likes: 30,
          contentHtml: '<p>不用算出精确结果也能选对答案，关键在于判断变化方向。（正文内容待接入）</p>'
        },
        {
          id: 3, title: '平均数与中位数：别被选项带偏',
          tags: [{ name: '平均数', color: 'blue' }, { name: '易错', color: 'lav' }],
          summary: '资料分析里考平均数，常常在“基数”上做文章，先确认分母是谁再动笔。很多同学看到平均数就直接除，结果掉进出题人设的基数陷阱里。',
          author: '阿胜', date: '2026-08-28', views: 472, comments: 21, likes: 55,
          contentHtml: '<p>先确认分母是谁再动笔。（正文内容待接入）</p>'
        },
        {
          id: 4, title: '基期与现期：时间词是解题钥匙',
          tags: [{ name: '基期', color: 'blue' }],
          summary: '题目一长就容易看错年份，养成圈时间词的习惯能少丢很多分。基期值和现期值一旦搞反，整道题的计算方向就全错了，这是资料分析最常见也最可惜的失误。',
          author: '阿胜', date: '2026-08-20', views: 189, comments: 5, likes: 18,
          contentHtml: '<p>养成圈时间词的习惯。（正文内容待接入）</p>'
        },
        {
          id: 5, title: '综合判断题：先排后算，省时一半',
          tags: [{ name: '技巧', color: 'coral' }, { name: '综合判断', color: 'lav' }],
          summary: '四个选项不必都精算，用排除法往往两步就能锁定答案。综合判断题是资料分析的压轴，掌握先排后算的策略，能在有限时间里把正确率拉满。',
          author: '阿胜', date: '2026-08-15', views: 256, comments: 9, likes: 26,
          contentHtml: '<p>四个选项不必都精算，用排除法。（正文内容待接入）</p>'
        }
      ],

      // TODO: 列表态右侧「最新评论」—— 来自「最新评论」接口
      latestComments: [
        { id: 1, articleId: 1, name: '小陈同学', time: '09-06 14:22', text: '“提高到”和“提高了”那个点真的太容易错了，谢谢总结！', article: '增长率与增长量：一字之差的陷阱' },
        { id: 2, articleId: 5, name: 'Alex', time: '09-05 21:10', text: '求更一篇综合判断题的排除法实战，这篇看完还想看。', article: '综合判断题：先排后算，省时一半' },
        { id: 3, articleId: 2, name: '林同学', time: '09-04 09:47', text: '比重那篇的速算三步法救了我一命，考场上直接用。', article: '比重比较的速算三步法' },
        { id: 4, articleId: 3, name: 'Mia', time: '09-03 18:30', text: '平均数那篇的分母确认法很实用，已收藏。', article: '平均数与中位数：别被选项带偏' }
      ],

      // TODO: 详情态当前文章评论 —— 来自「评论列表」接口
      comments: [
        { id: 1, name: '小陈同学', time: '09-06 14:22', text: '“提高到”和“提高了”那个点真的太容易错了，谢谢总结！' },
        { id: 2, name: '老张', time: '09-06 10:05', text: '能不能补一道“增长量 vs 增长率”的对比题？光看概念还是有点虚。' },
        { id: 3, name: '考公人', time: '09-05 23:18', text: '口诀“量是多多少，率是快多少倍”已记笔记，受用。' },
        { id: 4, name: 'Alex', time: '09-05 21:10', text: '那个百分点的相减例子一下就通了，感谢。' }
      ]
    }
  },

  computed: {
    // 当前选中的模块（activeId 对应的 treeData 项）
    currentModule() {
      return this.treeData.find(m => m.id === this.activeId) || this.treeData[0] || {}
    },
    // 分页：总页数 / 页码数组 / 当前页切片
    pageCount() {
      return Math.ceil(this.articles.length / this.pageSize)
    },
    pagerPages() {
      return Array.from({ length: this.pageCount }, (_, i) => i + 1)
    },
    pagedArticles() {
      const start = (this.pageNum - 1) * this.pageSize
      return this.articles.slice(start, start + this.pageSize)
    },
    currentIndex() {
      if (!this.selectedArticle) return -1
      return this.articles.findIndex(a => a.id === this.selectedArticle.id)
    },
    prevArticle() {
      const i = this.currentIndex
      return i > 0 ? this.articles[i - 1] : null
    },
    nextArticle() {
      const i = this.currentIndex
      return i >= 0 && i < this.articles.length - 1 ? this.articles[i + 1] : null
    }
  },

  methods: {
    // 切换模块
    selectModule(id) {
      this.activeId = id
      this.pageNum = 1
      // TODO: 拉取该分类下的文章列表
    },
    // 点击卡片 → 详情
    selectArticle(article) {
      this.selectedArticle = article
      // TODO: 拉取文章详情（含正文 markdown）+ 该文章评论
    },
    // 从「最新评论」跳转到对应文章
    selectArticleById(articleId) {
      const a = this.articles.find(x => x.id === articleId)
      if (a) this.selectArticle(a)
    },
    // 返回列表
    backToList() {
      this.selectedArticle = null
    },
    // 分页跳转
    goPage(p) {
      this.pageNum = p
      // TODO: 拉取第 p 页文章列表
    },
    onPrevPage() {
      if (this.pageNum > 1) this.goPage(this.pageNum - 1)
    },
    onNextPage() {
      if (this.pageNum < this.pageCount) this.goPage(this.pageNum + 1)
    },
    // 发表评论（空壳，未接接口）
    submitComment() {
      // TODO: 接入评论提交接口（articleId + 昵称 + 内容 + parentId）
      console.log('提交评论（demo）:', this.commentForm)
      this.commentForm.content = ''
    }
  }
}
</script>

<style scoped>
/* ============================================================
   公考栏（B 套 青瓷墨色）—— 原样照抄 prototype/gongkao-proto.css +
   列表页 <style> + 详情页 <style>；把 [data-theme="b"] 的变量值
   固化到 .gongkao-page 作用域内（不再有 data-theme 切换 / proto-bar）。
   ============================================================ */

/* ---- 变量（B 套青瓷色，集中在根容器，后代 var(--*) 自动继承） ---- */
.gongkao-page {
  --accent-blue:    #4A7C74;
  --accent-coral:   #C8794B;
  --accent-lavender:#7A8CA0;
  --text-main:      #2F3A36;
  --text-soft:      #6B7872;
  --text-white:     #FFFFFF;

  --bg-image: url('https://picsum.photos/seed/celadon-ink/1920/1080');
  --bg-overlay: linear-gradient(135deg, rgba(232,238,232,0.30) 0%, rgba(180,196,188,0.22) 50%, rgba(120,140,130,0.18) 100%);

  --glass-bg:     rgba(246,244,236,0.70);
  --glass-border: rgba(74,124,116,0.22);
  --soft-shadow:  0 8px 32px rgba(60,80,72,0.20);
  --blur:         18px;
  --sidebar-glass-bg: linear-gradient(135deg, rgba(246,244,236,0.30) 0%, rgba(200,216,208,0.28) 50%, rgba(180,196,188,0.24) 100%);
  --accent-soft:  rgba(74,124,116,0.12);

  --sidebar-w:  210px;
  --aside-w:    230px;
  --gap:        22px;
  --radius:     16px;
  --hero-pad-top: 44px;
  --content-max: 1560px;

  --font-base: 'Microsoft YaHei','PingFang SC',sans-serif;
  --font-kai:  'STKaiti','KaiTi',serif;

  /* 布局落地：原型靠 body{overflow:hidden} + html,body{height:100%} 钉住视口；
     此处改为只对本组件生效，top:64px 为全局导航高度（导航高度不同时改这里） */
  position: fixed; top: 64px; left: 0; right: 0; bottom: 0;
  overflow: hidden;
  display: flex; flex-direction: column;
  background-image: var(--bg-image);
  background-size: cover; background-position: center;
}

/* 遮罩：原型用 position:fixed;inset:0（铺满视口），此处改 absolute 只盖本容器 */
.gongkao-page::before {
  content: '';
  position: absolute; top: 0; left: 0; right: 0; bottom: 0;
  background: var(--bg-overlay);
  z-index: 0; pointer-events: none;
}

/* ---- 基础 ---- */
.gongkao-page, .gongkao-page * { box-sizing: border-box; }
.gongkao-page a { text-decoration: none; color: inherit; }
i.ico { font-style: normal; }

/* ---- Hero ---- */
.hero-section { position: relative; z-index: 1; flex-shrink: 0; padding: var(--hero-pad-top) 24px 20px; max-width: 1360px; margin: 0 auto; }
.hero-content { text-align: center; }
.hero-title { font-size: 36px; font-weight: 700; color: var(--text-white); margin: 0 0 8px; letter-spacing: 6px; font-family: var(--font-kai); text-shadow: 0 2px 8px rgba(60,50,60,0.6), 0 4px 24px rgba(200,182,168,0.5); }
.hero-subtitle { font-size: 15px; color: var(--text-white); letter-spacing: 3px; font-family: var(--font-kai); margin: 0; text-shadow: 0 1px 6px rgba(60,50,60,0.55), 0 2px 12px rgba(200,182,168,0.4); }

/* ---- 主体 三栏 ---- */
.main-content-area { position: relative; z-index: 1; flex: 1 1 0; min-height: 0; overflow: hidden; padding: 0 24px 20px; }
.content-wrapper { height: 100%; max-width: var(--content-max); margin: 0 auto; display: flex; gap: var(--gap); align-items: stretch; }

/* ---- 左栏 ---- */
.category-sidebar { width: var(--sidebar-w); flex-shrink: 0; align-self: flex-start; height: 80%; overflow: hidden; }
.sidebar-inner { height: 100%; overflow: hidden; display: flex; flex-direction: column; background: var(--sidebar-glass-bg); backdrop-filter: blur(var(--blur)); -webkit-backdrop-filter: blur(var(--blur)); border-radius: var(--radius); box-shadow: var(--soft-shadow); border: 1px solid var(--glass-border); }
.sidebar-title { flex-shrink: 0; padding: 16px 18px; font-size: 14px; font-weight: 600; color: var(--text-main); border-bottom: 1px solid rgba(200,182,168,0.18); display: flex; align-items: center; gap: 8px; }
.sidebar-title i.ico { color: var(--accent-blue); font-size: 16px; }
.module-nav { flex: 1 1 auto; min-height: 0; list-style: none; padding: 8px; margin: 0; overflow-y: auto; overflow-x: hidden; }
.module-item { display: flex; align-items: center; gap: 12px; padding: 12px 14px; border-radius: 10px; cursor: pointer; transition: background 0.25s ease; margin-bottom: 2px; }
.module-item:hover { background: var(--accent-soft); }
.module-item.active { background: linear-gradient(135deg, rgba(168,200,232,0.35), rgba(245,197,200,0.25)); border-left: 3px solid var(--accent-blue); }
.module-item.active .module-name { color: var(--accent-blue); font-weight: 600; }
.module-item.active .module-icon { transform: scale(1.15); }
.module-icon { font-size: 22px; transition: transform 0.2s; flex-shrink: 0; }
.module-info { flex: 1; min-width: 0; }
.module-name { display: block; font-size: 14px; color: var(--text-main); transition: color 0.2s; }
.module-count { font-size: 11px; color: var(--text-soft); }

/* ---- 中间内容区 ---- */
.content-area { flex: 1; min-width: 0; height: 100%; overflow-y: auto; overflow-x: hidden; }
.module-header { background: var(--glass-bg); backdrop-filter: blur(var(--blur)); -webkit-backdrop-filter: blur(var(--blur)); border-radius: var(--radius); box-shadow: var(--soft-shadow); border: 1px solid var(--glass-border); padding: 22px 26px; margin-bottom: 20px; }
.module-title { font-size: 22px; font-weight: 700; color: var(--text-main); margin: 0 0 8px; letter-spacing: 1px; }
.module-desc { font-size: 14px; color: var(--text-soft); margin: 0; line-height: 1.7; }

/* ---- 文章卡片列表 ---- */
.article-list { display: flex; flex-direction: column; gap: 14px; }
.article-card { background: var(--glass-bg); backdrop-filter: blur(var(--blur)); -webkit-backdrop-filter: blur(var(--blur)); border-radius: var(--radius); box-shadow: var(--soft-shadow); border: 1px solid var(--glass-border); padding: 20px 24px; cursor: pointer; transition: transform 0.25s, box-shadow 0.25s, border-color 0.25s; display: block; }
.article-card:hover { transform: translateY(-3px); box-shadow: 0 14px 40px rgba(200,182,168,0.28); border-color: var(--accent-blue); }
.card-head { display: flex; align-items: flex-start; gap: 12px; margin-bottom: 10px; }
.card-title { flex: 1; min-width: 0; margin: 0; font-size: 18px; font-weight: 700; color: var(--text-main); line-height: 1.45; letter-spacing: 0.5px; transition: color 0.2s; }
.article-card:hover .card-title { color: var(--accent-blue); }
.card-tags { display: flex; gap: 6px; flex-shrink: 0; padding-top: 3px; }
.tag { display: inline-block; font-size: 11px; padding: 2px 10px; border-radius: 20px; font-weight: 600; letter-spacing: 0.5px; white-space: nowrap; }
.tag.blue { background: rgba(168,200,232,0.22); color: #4A7BB5; }
.tag.coral { background: rgba(240,168,160,0.22); color: #C46B60; }
.tag.lav { background: rgba(200,182,232,0.24); color: #8A6FB8; }
.tag.gray { background: rgba(155,143,160,0.16); color: var(--text-soft); }
.card-excerpt { font-size: 13.5px; color: var(--text-soft); line-height: 1.7; margin: 0 0 14px; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.card-foot { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.card-meta { display: flex; align-items: center; gap: 16px; font-size: 12px; color: var(--text-soft); }
.card-meta i.ico { margin-right: 3px; font-size: 12px; color: var(--accent-lavender); }
.card-meta .meta-author { color: var(--text-main); font-weight: 600; }
.card-read { font-size: 13px; color: var(--accent-blue); font-weight: 600; white-space: nowrap; display: inline-flex; align-items: center; gap: 3px; transition: gap 0.2s; }
.article-card:hover .card-read { gap: 7px; }

/* ---- 分页（原生 .pager .pg） ---- */
.article-pager { display: flex; justify-content: center; margin-top: 28px; }
.pager { display: inline-flex; gap: 6px; }
.pager .pg { min-width: 32px; height: 32px; padding: 0 8px; border-radius: 6px; border: 1px solid var(--glass-border); cursor: pointer; font-size: 13px; background: rgba(255,255,255,0.5); color: var(--text-main); font-family: inherit; }
.pager .pg.active { background: var(--accent-blue); color: #fff; border-color: transparent; }
.pager .pg:disabled { opacity: 0.4; cursor: default; }
.empty-tip { text-align: center; color: var(--text-soft); padding: 40px 0; font-size: 14px; }

/* ---- 详情 ---- */
.article-detail { height: 100%; display: flex; flex-direction: column; overflow: hidden; background: var(--glass-bg); backdrop-filter: blur(var(--blur)); -webkit-backdrop-filter: blur(var(--blur)); border-radius: var(--radius); box-shadow: var(--soft-shadow); border: 1px solid var(--glass-border); }
.detail-body { flex: 1 1 0; min-height: 0; overflow-y: auto; overflow-x: hidden; padding: 32px 40px 24px; }
.detail-back { display: inline-flex; align-items: center; gap: 4px; color: var(--accent-blue); font-size: 13px; cursor: pointer; margin-bottom: 20px; padding: 6px 14px; border-radius: 12px; transition: background 0.2s; background: var(--accent-soft); }
.detail-back:hover { background: rgba(168,200,232,0.24); }
.detail-title { font-size: 26px; font-weight: 700; color: var(--text-main); margin: 0 0 16px; line-height: 1.4; letter-spacing: 1px; }
.detail-meta { display: flex; align-items: center; gap: 20px; font-size: 13px; color: var(--text-soft); padding-bottom: 20px; margin-bottom: 24px; border-bottom: 1px solid rgba(200,182,168,0.2); flex-wrap: wrap; }
.detail-meta i.ico { margin-right: 4px; color: var(--accent-lavender); }

.detail-content { font-size: 15px; line-height: 1.85; color: var(--text-main); background: transparent; }
.detail-content ::v-deep h1 { font-size: 1.6em; font-weight: 700; color: var(--text-main); border-bottom: 2px solid rgba(168,200,232,0.4); padding-bottom: .3em; margin: 28px 0 16px; }
.detail-content ::v-deep h2 { font-size: 1.35em; font-weight: 700; color: var(--text-main); border-left: 4px solid var(--accent-blue); padding: 4px 0 4px 14px; margin: 28px 0 14px; }
.detail-content ::v-deep h3 { font-size: 1.15em; font-weight: 600; color: var(--text-main); margin: 20px 0 10px; }
.detail-content ::v-deep p { margin: 0 0 14px; }
.detail-content ::v-deep ul, .detail-content ::v-deep ol { padding-left: 20px; margin: 0 0 14px; }
.detail-content ::v-deep li { margin-bottom: 6px; }
.detail-content ::v-deep code { color: var(--accent-coral); background: rgba(240,168,160,.12); padding: 2px 6px; border-radius: 4px; font-family: 'JetBrains Mono','Consolas',monospace; }
.detail-content ::v-deep mark { color: var(--text-main); background: rgba(168,200,232,0.3); padding: 2px 4px; border-radius: 3px; }
.detail-content ::v-deep pre { background: rgba(91,80,91,0.85); border-radius: 10px; padding: 20px 24px; margin: 0 0 14px; }
.detail-content ::v-deep pre code { color: #FFF6EE; background: none; }
.detail-content ::v-deep blockquote { border-left: 4px solid var(--accent-lavender); background: rgba(200,182,232,.08); color: var(--text-soft); padding: 12px 20px; border-radius: 0 10px 10px 0; margin: 0 0 14px; }
.detail-content ::v-deep img { max-width: 100%; border-radius: 10px; box-shadow: 0 4px 16px rgba(200,182,168,0.2); }
.detail-content ::v-deep a { color: var(--accent-blue); }
.detail-content ::v-deep strong { color: var(--text-main); }

.detail-nav { flex-shrink: 0; display: flex; gap: 16px; padding: 18px 40px; border-top: 1px solid rgba(200,182,168,0.2); background: rgba(255,253,250,0.4); }
.nav-card { flex: 1; padding: 16px 20px; border-radius: 12px; background: var(--accent-soft); cursor: pointer; transition: all 0.25s; border: 1px solid var(--glass-border); text-decoration: none; color: inherit; }
.nav-card.nav-placeholder { cursor: default; text-align: center; color: rgba(155,143,160,0.5); font-size: 13px; background: rgba(255,255,255,0.25); }
.nav-card.nav-prev { text-align: left; }
.nav-card.nav-next { text-align: right; }
.nav-card:not(.nav-placeholder):hover { background: rgba(168,200,232,0.25); border-color: var(--accent-blue); transform: translateY(-2px); box-shadow: 0 4px 16px rgba(168,200,232,0.2); }
.nav-label { display: block; font-size: 12px; color: var(--accent-blue); margin-bottom: 6px; }
.nav-title { display: block; font-size: 14px; font-weight: 600; color: var(--text-main); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

/* ---- 右栏评论 ---- */
.comment-aside { width: var(--aside-w); flex-shrink: 0; align-self: flex-start; height: 80%; overflow: hidden; }
.comment-card { height: 100%; max-height: none; display: flex; flex-direction: column; background: var(--glass-bg); backdrop-filter: blur(var(--blur)); -webkit-backdrop-filter: blur(var(--blur)); border-radius: var(--radius); box-shadow: var(--soft-shadow); border: 1px solid var(--glass-border); padding: 20px; }
.comment-aside.is-latest .comment-card { background: var(--sidebar-glass-bg); }
.comment-title { flex-shrink: 0; font-size: 16px; font-weight: 600; color: var(--text-main); margin: 0 0 16px; display: flex; align-items: center; gap: 6px; }
.comment-title i.ico { color: var(--accent-coral); font-size: 18px; }

.comment-form { flex-shrink: 0; margin-bottom: 20px; padding-bottom: 16px; border-bottom: 1px solid rgba(200,182,168,0.18); }
.fk-input, .fk-textarea { width: 100%; font-family: inherit; font-size: 13px; color: var(--text-main); background: rgba(255,255,255,0.5); border: 1px solid var(--glass-border); border-radius: 6px; padding: 7px 10px; outline: none; }
.fk-input { margin-bottom: 8px; height: 32px; }
.fk-textarea { resize: vertical; min-height: 64px; line-height: 1.5; }
.fk-input:focus, .fk-textarea:focus { border-color: var(--accent-blue); }
.comment-form-footer { display: flex; justify-content: flex-end; margin-top: 8px; }
.fk-btn { background: var(--accent-blue); color: #fff; border: none; padding: 6px 16px; border-radius: 6px; font-size: 12px; font-weight: 600; cursor: pointer; font-family: inherit; }
.fk-btn:hover { filter: brightness(1.05); }

.comment-list { flex: 1 1 auto; min-height: 0; display: flex; flex-direction: column; gap: 14px; overflow-y: auto; overflow-x: hidden; }
.comment-item { display: flex; gap: 10px; }
.comment-avatar { width: 32px; height: 32px; flex-shrink: 0; border-radius: 50%; background: var(--accent-blue); color: #fff; font-weight: 600; font-size: 14px; display: flex; align-items: center; justify-content: center; }
.comment-body { flex: 1; min-width: 0; }
.comment-header { display: flex; align-items: center; gap: 10px; margin-bottom: 4px; }
.comment-nick { font-size: 13px; font-weight: 600; color: var(--text-main); }
.comment-time { font-size: 11px; color: var(--text-soft); }
.comment-text { font-size: 13px; color: var(--text-main); margin: 0; line-height: 1.6; word-break: break-word; }
.comment-article { font-size: 12px; color: var(--accent-blue); margin: 6px 0 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.comment-article i.ico { margin-right: 3px; }
.comment-empty { text-align: center; color: var(--text-soft); font-size: 13px; padding: 20px 0; }
.comment-aside.is-latest .comment-item { cursor: pointer; padding: 6px 8px; margin: 0 -8px; border-radius: 8px; transition: background 0.2s; }
.comment-aside.is-latest .comment-item:hover { background: var(--accent-soft); }

/* ---- 响应式 ---- */
@media (max-width: 900px) {
  .gongkao-page { position: static; height: auto; overflow: visible; --sidebar-w: 100%; --aside-w: 100%; }
  .main-content-area { flex: none; overflow: visible; min-height: 0; padding: 0 16px 40px; }
  .content-wrapper { height: auto; flex-direction: column; }
  .category-sidebar, .comment-aside { height: auto; overflow: visible; }
  .sidebar-inner, .comment-card { height: auto; }
  .module-nav, .comment-list { overflow: visible; }
  .content-area { height: auto; overflow: visible; }
}
@media (max-width: 768px) {
  .gongkao-page { --hero-pad-top: 32px; }
  .hero-title { font-size: 28px; letter-spacing: 3px; }
}
</style>