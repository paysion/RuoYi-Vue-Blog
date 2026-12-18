<template>
  <div class="workbench-home">
    <aside class="wb-sidebar">
      <button
        type="button"
        class="wb-brand"
        aria-label="返回博客首页"
        @click="goBlogHome"
      >
        <span class="wb-brand-mark"><svg-icon icon-class="ph-cloud" /></span>
        <span class="wb-brand-copy">
          <b>阿胜の博客</b>
          <small>我的工作台</small>
        </span>
      </button>

      <nav class="wb-nav" aria-label="我的工作台导航">
        <div class="wb-nav-item is-active" aria-current="page">
          <svg-icon icon-class="ph-squares-four" class="nav-icon" />
          <span>工作空间</span>
        </div>
      </nav>

      <div class="wb-sidebar-footer">
        <button type="button" class="wb-home-link" aria-label="返回博客首页" @click="goBlogHome">
          <i class="el-icon-back" aria-hidden="true"></i>
          <span class="back-label">返回博客首页</span>
        </button>
      </div>
    </aside>

    <main class="wb-main">
      <div class="wb-stage">
        <header class="wb-heading">
          <h1>我的工作台</h1>
          <p>按内容与学习分区，进入后继续各自的工作流程。</p>
        </header>

        <section class="wb-module-grid" aria-label="工作空间入口">
          <button
            type="button"
            class="wb-module-card wb-tone-teal"
            aria-label="进入博客文章工作台"
            @click="goBlog"
          >
            <div class="wb-module-card-top">
              <span class="wb-card-icon"><svg-icon icon-class="ph-note-pencil" /></span>
              <span class="wb-pill wb-pill-teal">已开放</span>
            </div>
            <h2>博客文章</h2>
            <p>写作、整理和发布内容，管理文章库、草稿与内容结构。</p>
            <span class="wb-module-card-foot">
              <span>进入博客工作台</span>
              <i class="el-icon-right" aria-hidden="true"></i>
            </span>
          </button>

          <button
            type="button"
            class="wb-module-card wb-tone-coral"
            aria-label="进入行测申论工作台"
            @click="goGongkao"
          >
            <div class="wb-module-card-top">
              <span class="wb-card-icon"><svg-icon icon-class="ph-exam" /></span>
              <span class="wb-pill wb-pill-coral">进行中</span>
            </div>
            <h2>行测申论</h2>
            <p>刷题、套卷、错题本，以及申论精读、写作与素材积累。</p>
            <span class="wb-module-card-foot">
              <span>进入公考工作台</span>
              <i class="el-icon-right" aria-hidden="true"></i>
            </span>
          </button>

          <div class="wb-locked-strip" aria-label="小说创作，敬请期待">
            <span class="wb-card-icon wb-card-icon-muted"><svg-icon icon-class="ph-book-open-text" /></span>
            <div class="wb-locked-copy">
              <h2>小说创作</h2>
              <p>世界观、人物设定、章节大纲与正文的创作空间。</p>
            </div>
            <span class="wb-lock-note">
              <i class="el-icon-lock" aria-hidden="true"></i>
              <span>敬请期待</span>
            </span>
          </div>
        </section>
      </div>
    </main>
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
.workbench-home {
  display: flex;
  height: 100vh;
  overflow: hidden;
  color: $gk-text-main;
  font-family: $blog-font-body;
  background-color: #e8eee8;
  background-image:
    radial-gradient(1000px 540px at 5% -10%, rgba(200, 216, 208, 0.58), transparent 62%),
    radial-gradient(900px 520px at 100% 0%, rgba(200, 121, 75, 0.12), transparent 58%),
    linear-gradient(160deg, #e8eee8, #dce4de);

  :deep(aside) {
    margin: 0;
    padding: 0;
    border-radius: 0;
    background: transparent;
    font-family: inherit;
  }
}

// ==================== 左侧工作台壳层 ====================
.wb-sidebar {
  width: 218px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  height: 100%;
  border-right: 1px solid $gk-glass-border;
  background: rgba(246, 244, 236, 0.94);
  box-shadow: 2px 0 24px rgba(60, 80, 72, 0.1);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  z-index: 2;
}

.wb-brand {
  display: flex;
  align-items: center;
  gap: 11px;
  width: 100%;
  padding: 20px 18px;
  border: 0;
  border-bottom: 1px solid $gk-glass-border;
  background: transparent;
  color: $gk-text-main;
  font-family: inherit;
  text-align: left;
  cursor: pointer;
}

.wb-brand-mark {
  display: grid;
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  place-items: center;
  border: 1px solid rgba(74, 124, 116, 0.2);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.48);
  color: $gk-accent-blue;
  font-size: 19px;
}

.wb-brand-copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 4px;

  b {
    overflow: hidden;
    font-family: $blog-font-kaiti;
    font-size: 16px;
    letter-spacing: 1px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  small {
    color: $gk-text-soft;
    font-size: 10px;
    letter-spacing: 2px;
    white-space: nowrap;
  }
}

.wb-nav {
  flex: 1;
  overflow-y: auto;
  padding: 10px;
}

.wb-nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-height: 42px;
  margin-bottom: 3px;
  padding: 0 13px;
  border: 1px solid transparent;
  border-left: 3px solid transparent;
  border-radius: 8px;
  color: $gk-text-main;
  font-size: 14px;

  .nav-icon {
    width: 16px;
    height: 16px;
  }

  &.is-active {
    border-left-color: $gk-accent-blue;
    background: rgba(74, 124, 116, 0.13);
    color: $gk-accent-blue;
    font-weight: 600;
  }
}

.wb-sidebar-footer {
  padding: 12px;
  border-top: 1px solid $gk-glass-border;
}

.wb-home-link {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  width: 100%;
  min-height: 36px;
  border: 1px solid rgba(74, 124, 116, 0.18);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.36);
  color: $gk-text-soft;
  font-family: inherit;
  font-size: 13px;
  cursor: pointer;
  transition: color 0.16s ease, background 0.16s ease, border-color 0.16s ease;

  &:hover {
    border-color: rgba(74, 124, 116, 0.3);
    background: rgba(255, 255, 255, 0.66);
    color: $gk-accent-blue;
  }
}

// ==================== 右侧工作空间入口 ====================
.wb-main {
  flex: 1;
  min-width: 0;
  display: flex;
  overflow-y: auto;
  padding: 38px 46px;
}

.wb-stage {
  width: 100%;
  max-width: 940px;
  margin: auto;
}

.wb-heading {
  max-width: 710px;
  margin-bottom: 28px;

  h1 {
    margin: 0;
    color: $gk-text-main;
    font-family: $blog-font-kaiti;
    font-size: 34px;
    font-weight: 700;
    line-height: 1.15;
    letter-spacing: 2px;
  }

  p {
    margin: 10px 0 0;
    color: $gk-text-soft;
    font-size: 14px;
    line-height: 1.7;
  }
}

.wb-module-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  align-items: stretch;
  gap: 16px;
}

.wb-module-card {
  display: flex;
  min-width: 0;
  min-height: 220px;
  flex-direction: column;
  padding: 23px;
  text-align: left;
  color: $gk-text-main;
  border: 1px solid rgba(74, 124, 116, 0.14);
  border-radius: $blog-radius-lg;
  background: rgba(255, 253, 248, 0.83);
  box-shadow: 0 10px 30px rgba(56, 76, 68, 0.07);
  font-family: inherit;
  cursor: pointer;
  transition: transform 0.18s ease, border-color 0.18s ease, background 0.18s ease, box-shadow 0.18s ease;

  &:hover {
    transform: translateY(-3px);
    border-color: rgba(74, 124, 116, 0.3);
    background: rgba(255, 253, 248, 0.96);
    box-shadow: 0 15px 34px rgba(56, 76, 68, 0.11);
  }

  h2 {
    margin: 18px 0 0;
    font-family: $blog-font-kaiti;
    font-size: 24px;
    font-weight: 700;
    line-height: 1.2;
    letter-spacing: 1px;
  }

  p {
    margin: 8px 0 0;
    color: $gk-text-soft;
    font-size: 13px;
    line-height: 1.7;
  }
}

.wb-module-card-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.wb-card-icon {
  display: grid;
  width: 44px;
  height: 44px;
  flex-shrink: 0;
  place-items: center;
  border-radius: 13px;
  font-size: 21px;
}

.wb-tone-teal {
  .wb-card-icon {
    color: $gk-accent-blue;
    background: rgba(74, 124, 116, 0.12);
  }

  .wb-module-card-foot {
    color: $gk-accent-blue;
  }
}

.wb-tone-coral {
  .wb-card-icon {
    color: $gk-accent-coral;
    background: rgba(200, 121, 75, 0.12);
  }

  .wb-module-card-foot {
    color: #98562f;
  }
}

.wb-pill {
  display: inline-flex;
  align-items: center;
  min-height: 26px;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.02em;
  white-space: nowrap;
}

.wb-pill-teal {
  color: $gk-accent-blue;
  background: rgba(74, 124, 116, 0.12);
}

.wb-pill-coral {
  color: #98562f;
  background: rgba(200, 121, 75, 0.12);
}

.wb-module-card-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: auto;
  padding-top: 16px;
  font-size: 12px;
  font-weight: 700;

  i {
    font-size: 16px;
  }
}

.wb-locked-strip {
  grid-column: 1 / -1;
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: center;
  gap: 15px;
  min-height: 84px;
  padding: 16px 20px;
  color: #6f7a76;
  border: 1px dashed rgba(111, 122, 118, 0.24);
  border-radius: $blog-radius-lg;
  background: rgba(239, 239, 233, 0.58);
}

.wb-card-icon-muted {
  width: 39px;
  height: 39px;
  border-radius: 11px;
  color: #73817c;
  background: rgba(115, 129, 124, 0.1);
}

.wb-locked-copy {
  min-width: 0;

  h2 {
    margin: 0;
    font-family: $blog-font-kaiti;
    font-size: 19px;
    line-height: 1.2;
    letter-spacing: 1px;
  }

  p {
    margin: 4px 0 0;
    color: #7f8b87;
    font-size: 12px;
    line-height: 1.55;
  }
}

.wb-lock-note {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: #7f8b87;
  font-size: 12px;
  white-space: nowrap;
}

.wb-brand:focus-visible,
.wb-home-link:focus-visible,
.wb-module-card:focus-visible {
  outline: 3px solid rgba(74, 124, 116, 0.34);
  outline-offset: 3px;
}

// ==================== 响应式 ====================
@media (max-width: 900px) {
  .workbench-home {
    flex-direction: column;
  }

  .wb-sidebar {
    width: 100%;
    height: auto;
    flex-direction: row;
    align-items: center;
    overflow-x: auto;
    border-right: 0;
    border-bottom: 1px solid $gk-glass-border;
    box-shadow: 0 2px 14px rgba(60, 80, 72, 0.08);
  }

  .wb-brand {
    width: auto;
    flex-shrink: 0;
    padding: 10px 13px;
    border-right: 1px solid $gk-glass-border;
    border-bottom: 0;
  }

  .wb-brand-mark {
    width: 30px;
    height: 30px;
  }

  .wb-brand-copy small {
    display: none;
  }

  .wb-nav {
    display: flex;
    flex: 1;
    overflow-x: auto;
    overflow-y: hidden;
    padding: 6px;
  }

  .wb-nav-item {
    width: auto;
    min-height: 38px;
    flex-shrink: 0;
    margin: 0 2px;
    padding: 0 12px;
    border-left-width: 0;
    border-bottom: 2px solid transparent;

    &.is-active {
      border-bottom-color: $gk-accent-blue;
    }
  }

  .wb-sidebar-footer {
    flex-shrink: 0;
    padding: 0 8px;
    border-top: 0;
  }

  .wb-home-link {
    width: auto;
    min-height: 38px;
    padding: 0 10px;
    white-space: nowrap;
  }

  .wb-main {
    align-items: flex-start;
    padding: 26px 20px 40px;
  }

  .wb-stage {
    margin: 0 auto;
  }

  .wb-module-grid {
    grid-template-columns: 1fr;
  }

  .wb-locked-strip {
    grid-column: auto;
    grid-template-columns: auto minmax(0, 1fr);
  }

  .wb-lock-note {
    grid-column: 1 / -1;
    justify-self: start;
  }
}

@media (max-width: 560px) {
  .wb-brand-copy {
    display: none;
  }

  .wb-home-link {
    padding: 0 11px;

    .back-label {
      display: none;
    }
  }

  .wb-main {
    padding: 20px 14px 32px;
  }

  .wb-heading {
    margin-bottom: 20px;

    h1 {
      font-size: 28px;
    }
  }

  .wb-module-card {
    min-height: 200px;
    padding: 20px;
  }

  .wb-locked-strip {
    padding: 15px 16px;
  }
}
</style>
