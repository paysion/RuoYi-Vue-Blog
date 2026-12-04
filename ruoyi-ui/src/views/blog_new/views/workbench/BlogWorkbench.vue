<template>
  <div class="blog-workbench">
    <aside class="bw-sidebar">
      <button type="button" class="bw-brand" @click="goWorkbenchHome">
        <span class="brand-mark"><svg-icon icon-class="ph-cloud" /></span>
        <span class="brand-copy">
          <b>阿胜の博客</b>
          <small>博客文章工作台</small>
        </span>
      </button>

      <nav class="bw-nav" aria-label="博客文章工作台">
        <template v-for="item in menu">
          <div v-if="item.group" :key="item.key" class="bw-group">{{ item.name }}</div>
          <button
            v-else
            :key="item.key"
            type="button"
            class="bw-nav-item"
            :class="{ active: $route.name === item.route }"
            @click="go(item)"
          >
            <svg-icon :icon-class="item.icon" class="nav-icon" />
            <span>{{ item.name }}</span>
          </button>
        </template>
      </nav>

      <div class="bw-sidebar-footer">
        <button type="button" class="bw-home-link" @click="goBlogHome">
          <i class="el-icon-back"></i>
          返回博客首页
        </button>
      </div>
    </aside>

    <main class="bw-content">
      <router-view />
    </main>
  </div>
</template>

<script>
export default {
  name: 'BlogWorkbench',
  data() {
    return {
      menu: [
        { key: 'overview', route: 'BlogWorkbenchOverview', name: '总览', icon: 'ph-squares-four' },
        { key: 'g-content', group: true, name: '内容' },
        { key: 'articles', route: 'BlogWorkbenchArticles', name: '文章库', icon: 'ph-files' },
        { key: 'drafts', route: 'BlogWorkbenchDrafts', name: '草稿箱', icon: 'ph-note-pencil' },
        { key: 'g-structure', group: true, name: '结构' },
        { key: 'taxonomy', route: 'BlogWorkbenchTaxonomy', name: '内容结构', icon: 'ph-article' }
      ]
    }
  },
  computed: {
    loggedIn() {
      return !!this.$store.state.user.token
    }
  },
  watch: {
    loggedIn(val) {
      if (!val) {
        this.$router.replace('/blog/home').catch(() => {})
      }
    }
  },
  created() {
    if (!this.$store.state.user.token) {
      this.$store.dispatch('blogLogin/open', { fallbackOnClose: '/blog/home' })
    }
  },
  methods: {
    go(item) {
      if (this.$route.name === item.route) return
      this.$router.push({ name: item.route }).catch(() => {})
    },
    goWorkbenchHome() {
      this.$router.push({ name: 'WorkbenchHome' })
    },
    goBlogHome() {
      this.$router.push('/blog/home')
    }
  }
}
</script>

<style lang="scss" scoped>
.blog-workbench {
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

  ::v-deep aside {
    margin: 0;
    padding: 0;
    border-radius: 0;
    background: transparent;
    font-family: inherit;
  }
}

.bw-sidebar {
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

.bw-brand {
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

.brand-mark {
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

.brand-copy {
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

.bw-nav {
  flex: 1;
  overflow-y: auto;
  padding: 10px;
}

.bw-group {
  padding: 15px 13px 6px;
  color: #5a6560;
  font-size: 11px;
  letter-spacing: 2px;
}

.bw-nav-item {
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
  background: transparent;
  color: $gk-text-main;
  font-family: inherit;
  font-size: 14px;
  text-align: left;
  cursor: pointer;
  transition: background 0.16s ease, color 0.16s ease, border-color 0.16s ease;

  .nav-icon {
    width: 16px;
    height: 16px;
  }

  &:hover {
    background: rgba(74, 124, 116, 0.09);
  }

  &.active {
    border-left-color: $gk-accent-blue;
    background: rgba(74, 124, 116, 0.13);
    color: $gk-accent-blue;
    font-weight: 600;
  }
}

.bw-sidebar-footer {
  padding: 12px;
  border-top: 1px solid $gk-glass-border;
}

.bw-home-link {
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

  &:hover {
    color: $gk-accent-blue;
    background: rgba(255, 255, 255, 0.66);
  }
}

.bw-content {
  flex: 1;
  min-width: 0;
  overflow-y: auto;
  padding: 28px;
}

@media (max-width: 900px) {
  .blog-workbench {
    flex-direction: column;
  }

  .bw-sidebar {
    width: 100%;
    height: auto;
    flex-direction: row;
    align-items: center;
    overflow-x: auto;
    border-right: 0;
    border-bottom: 1px solid $gk-glass-border;
  }

  .bw-brand {
    width: auto;
    flex-shrink: 0;
    padding: 10px 13px;
    border-right: 1px solid $gk-glass-border;
    border-bottom: 0;
  }

  .brand-mark {
    width: 30px;
    height: 30px;
  }

  .brand-copy small {
    display: none;
  }

  .bw-nav {
    display: flex;
    flex: 1;
    overflow-x: auto;
    overflow-y: hidden;
    padding: 6px;
  }

  .bw-group,
  .bw-sidebar-footer {
    display: none;
  }

  .bw-nav-item {
    width: auto;
    min-height: 38px;
    flex-shrink: 0;
    margin: 0 2px;
    padding: 0 12px;
    border-left-width: 0;
    border-bottom: 2px solid transparent;

    &.active {
      border-bottom-color: $gk-accent-blue;
    }
  }

  .bw-content {
    padding: 14px;
  }
}

@media (max-width: 560px) {
  .brand-copy {
    display: none;
  }

  .bw-content {
    padding: 10px;
  }
}
</style>
