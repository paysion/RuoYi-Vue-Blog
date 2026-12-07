<template>
  <div class="workbench-page">
    <button type="button" class="wb-home-back" aria-label="返回博客首页" @click="goBlogHome">
      <i class="el-icon-back" aria-hidden="true"></i>
      <span>返回首页</span>
    </button>

    <div class="wb-wrap">
      <!-- ==================== 标题 ==================== -->
      <div class="home-head">
        <div class="wb-title">⌂ 我的工作台</div>
        <div class="wb-sub">个人内容管理中枢 · 博客文章 / 行测申论 / 小说创作</div>
      </div>

      <!-- ==================== 三方向卡片 ==================== -->
      <div class="cards">
        <!-- 博客文章：内容工作台 -->
        <div
          class="dir-card glass"
          role="button"
          tabindex="0"
          @click="goBlog"
          @keydown.enter="goBlog"
        >
          <span class="dir-tag">已开放</span>
          <div>
            <div class="dir-icon"><svg-icon icon-class="ph-note-pencil" /></div>
            <div class="dir-title">博客文章</div>
            <div class="dir-desc">内容总览 · 文章库 · 草稿箱 · 分类与标签结构</div>
          </div>
          <div class="dir-cta">进入工作台 →</div>
        </div>

        <!-- 行测申论：可点，进入公考工作台 -->
        <div class="dir-card glass coral" @click="goGongkao">
          <span class="dir-tag">进行中</span>
          <div>
            <div class="dir-icon">🎯</div>
            <div class="dir-title">行测申论</div>
            <div class="dir-desc">行测刷题 · 真题套卷 · 错题本 · 学习统计<br>申论素材 · 写作练习 · 文章管理 · 时评阅读</div>
          </div>
          <div class="dir-cta">进入工作台 →</div>
        </div>

        <!-- 小说创作：占位，不可点 -->
        <div class="dir-card glass lav locked">
          <span class="dir-tag">敬请期待</span>
          <div>
            <div class="dir-icon">🖋️</div>
            <div class="dir-title">小说创作</div>
            <div class="dir-desc">世界观、人物、章节大纲与正文的创作管理。</div>
          </div>
          <div class="dir-cta">暂未开放 ↗</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: 'WorkbenchHome',
  computed: {
    loggedIn() {
      return !!this.$store.state.user.token
    }
  },
  watch: {
    // 退出登录后本页已无内容可看，回博客首页
    loggedIn(val) {
      if (!val) this.$router.replace('/blog/home').catch(() => {})
    }
  },
  created() {
    // 登录门禁：工作台属于个人内容管理中枢。
    // 未登录时原地弹登录框（关掉不登就回首页），不再整页跳转。
    if (!this.$store.state.user.token) {
      this.$store.dispatch('blogLogin/open', { fallbackOnClose: '/blog/home' })
      return
    }
  },
  methods: {
    goBlogHome() {
      this.$router.push('/blog/home').catch(() => {})
    },
    // 进入博客文章工作台
    goBlog() {
      this.$router.push('/blog/workbench/blog')
    },
    // 进入公考工作台（双区）
    goGongkao() {
      this.$router.push('/blog/workbench/gongkao')
    }
  }
}
</script>

<style lang="scss" scoped>
// 青瓷墨色主题 token（$gk-*）由 vue.config.js additionalData 全局注入；中性 token（圆角/字体）复用 $blog-*
// 布局对齐原型 gongkao-workbench-prototype.html 的 .home-head/.cards/.dir-card，颜色换青瓷墨色 B 套

// ==================== RuoYi 全局样式隔离 ====================
// RuoYi index.scss 的全局 aside 等样式本页未用到，但统一隔离以防污染
.workbench-page {
  font-family: $blog-font-body;
  position: relative;
  min-height: 100vh;
  background-image: $gk-bg-image;
  background-size: cover;
  background-position: center;
  background-attachment: fixed;
  // padding-top 给固定导航栏（64px）让位
  padding: 104px 28px 80px;

  &::before {
    content: '';
    position: fixed;
    top: 0; left: 0; right: 0; bottom: 0;
    background: $gk-bg-overlay;
    z-index: 0;
    pointer-events: none;
  }
}

// 内容提到遮罩层之上
.wb-wrap { position: relative; max-width: 1160px; margin: 0 auto; }

.wb-home-back {
  position: fixed;
  top: 24px;
  left: 28px;
  z-index: 3;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 38px;
  padding: 0 14px;
  border: 1px solid rgba(74, 124, 116, 0.22);
  border-radius: 8px;
  background: rgba(246, 244, 236, 0.82);
  box-shadow: 0 4px 18px rgba(60, 80, 72, 0.10);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  color: $gk-accent-blue;
  font-family: $blog-font-body;
  font-size: 13px;
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease, transform 0.18s ease, box-shadow 0.18s ease;

  i { font-size: 15px; }

  &:hover,
  &:focus-visible {
    color: #fff;
    background: $gk-accent-blue;
    transform: translateY(-1px);
    box-shadow: 0 7px 22px rgba(74, 124, 116, 0.22);
  }
}

// ==================== 标题 ====================
.home-head { text-align: center; margin-bottom: 42px; }
.wb-title { font-size: 32px; font-weight: 700; color: $gk-text-main; letter-spacing: 4px; font-family: $blog-font-kaiti; }
.wb-sub { font-size: 14px; color: $gk-text-soft; margin-top: 8px; letter-spacing: 2px; }

// ==================== 三卡片 ====================
.cards { display: grid; grid-template-columns: repeat(3, 1fr); gap: 24px; }

.dir-card {
  position: relative; overflow: hidden; padding: 30px 26px; cursor: pointer; min-height: 230px;
  display: flex; flex-direction: column; justify-content: space-between;
  border-radius: $blog-radius-lg; box-shadow: $gk-soft-shadow; border: 1px solid $gk-glass-border;
  backdrop-filter: blur(18px); -webkit-backdrop-filter: blur(18px);
  transition: transform 0.28s, box-shadow 0.28s;

  // 默认（青瓷绿）渐变
  background: linear-gradient(135deg, rgba(246, 244, 236, 0.70), rgba(74, 124, 116, 0.22));
  &.coral { background: linear-gradient(135deg, rgba(246, 244, 236, 0.70), rgba(200, 121, 75, 0.20)); }
  &.lav { background: linear-gradient(135deg, rgba(246, 244, 236, 0.70), rgba(122, 140, 160, 0.20)); }

  &:hover:not(.locked) { transform: translateY(-6px); box-shadow: 0 16px 44px rgba(74, 124, 116, 0.30); }

  &.locked { cursor: default; opacity: 0.62; filter: saturate(0.6); }
}

.dir-icon {
  display: grid;
  width: 46px;
  height: 46px;
  place-items: center;
  border: 1px solid rgba(74, 124, 116, 0.2);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.34);
  color: $gk-accent-blue;
  font-size: 25px;
}
.dir-title { font-size: 21px; font-weight: 700; color: $gk-text-main; margin: 12px 0 8px; font-family: $blog-font-kaiti; letter-spacing: 2px; }
.dir-desc { font-size: 13px; color: $gk-text-soft; line-height: 1.7; }
.dir-cta {
  margin-top: 18px; display: inline-flex; align-items: center; gap: 6px;
  color: $gk-accent-blue; font-size: 14px; font-weight: 600;
}
.dir-card.locked .dir-cta { color: $gk-text-soft; }

.dir-tag {
  position: absolute; top: 18px; right: 18px; font-size: 11px; padding: 3px 10px; border-radius: 20px;
  background: rgba(74, 124, 116, 0.20); color: $gk-accent-blue;
  &.locked { background: rgba(107, 120, 114, 0.15); color: $gk-text-soft; }
}

// ==================== 响应式 ====================
@media (max-width: 900px) {
  .workbench-page { padding: 96px 16px 60px; }
  .wb-home-back { top: 18px; left: 16px; }
  .cards { grid-template-columns: 1fr; }
  .wb-title { font-size: 24px; letter-spacing: 2px; }
}
</style>
