<template>
  <div class="workbench-page">
    <!-- ==================== 左侧菜单栏 ==================== -->
    <aside class="wb-sidebar">
      <div class="sb-logo" @click="backToBlog">☁️ 阿胜の博客</div>
      <div class="sb-scroll">
        <div class="sb-item" :class="{ active: pane === 'dashboard' }" @click="switchPane('dashboard')">
          <span class="i">📊</span>仪表盘
        </div>

        <div class="sb-group">行测区</div>
        <div
          v-for="item in xingcePanes"
          :key="item.key"
          class="sb-item"
          :class="{ active: pane === item.key }"
          @click="switchPane(item.key)">
          <span class="i">{{ item.icon }}</span>{{ item.name }}
        </div>

        <div class="sb-group">申论区</div>
        <div
          v-for="item in shenlunPanes"
          :key="item.key"
          class="sb-item"
          :class="{ active: pane === item.key }"
          @click="switchPane(item.key)">
          <span class="i">{{ item.icon }}</span>{{ item.name }}
        </div>
      </div>
    </aside>

    <!-- ==================== 内容区 ==================== -->
    <!--
      面板挂载策略：v-if 控制「首次访问才挂载」（避免一进页面就并发发多个请求），
      v-show 控制显示（切回来时表单/滚动/当前题都还在）。二者叠加即为惰性挂载 + 状态保留。
      默认 pane 是 dashboard（静态占位），初始不挂载任何面板。
    -->
    <main class="wb-content">
      <!-- 仪表盘（占位） -->
      <div v-show="pane === 'dashboard'" class="pane dashboard-pane">
        <div class="pane-title">📊 仪表盘</div>
        <div class="pane-sub">学习数据总览 · 统计指标规划中</div>
        <el-empty description="看板数据敬请期待" :image-size="120" />
      </div>

      <div v-show="pane === 'x-bank'" class="pane">
        <QuestionBankPanel v-if="isMounted('x-bank')" :modules="modules" :modules-loading="modulesLoading" />
      </div>

      <div v-show="pane === 'x-practice'" class="pane">
        <PracticePanel v-if="isMounted('x-practice')" :modules="modules" :modules-loading="modulesLoading" />
      </div>

      <!-- 真题爬取：行测区/申论区共用 SpiderPanel，仅默认类型不同 -->
      <div v-show="pane === 'x-spider'" class="pane">
        <SpiderPanel v-if="isMounted('x-spider')" default-cls="行测" />
      </div>

      <div v-show="pane === 's-spider'" class="pane">
        <SpiderPanel v-if="isMounted('s-spider')" default-cls="申论" />
      </div>

      <!-- 占位面板：套卷模拟 / 错题本 / 学习统计 / 申论区 4 项 -->
      <div v-if="activePlaceholder" :key="activePlaceholder.key" class="pane placeholder-pane">
        <div class="pane-title">{{ activePlaceholder.name }}</div>
        <div class="pane-sub">{{ activePlaceholder.desc }}</div>
        <el-empty :description="'「' + activePlaceholder.name + '」敬请期待'" :image-size="110" />
      </div>
    </main>
  </div>
</template>

<script>
import QuestionBankPanel from '../components/QuestionBankPanel'
import PracticePanel from '../components/PracticePanel'
import SpiderPanel from '../components/SpiderPanel'
import { listModules } from '@/api/blog_workbench/xingce'

export default {
  name: 'BlogWorkbench',
  components: { QuestionBankPanel, PracticePanel, SpiderPanel },
  data() {
    return {
      // 默认落在仪表盘（占位）
      pane: 'dashboard',
      // 已访问过的面板 key：v-if 惰性挂载用，访问过就不再卸载
      mountedPanes: [],
      modules: [],
      modulesLoading: false
    }
  },
  computed: {
    loggedIn() {
      return !!this.$store.state.user.token
    },
    xingcePanes() {
      return [
        { key: 'x-bank', icon: '🗂', name: '题库管理' },
        { key: 'x-practice', icon: '✏️', name: '按模块刷题' },
        { key: 'x-spider', icon: '🕸️', name: '真题爬取' },
        { key: 'x-paper', icon: '📄', name: '套卷模拟', placeholder: true, desc: '导入的历年真题整卷作答 · 计时 · 交卷判分' },
        { key: 'x-wrong', icon: '❌', name: '错题本', placeholder: true, desc: '答错自动收录 · 重做答对可标记「已掌握」移出' },
        { key: 'x-stat', icon: '📈', name: '学习统计', placeholder: true, desc: '总量 / 正确率 · 各模块分布 · 错题趋势 · 时间趋势' }
      ]
    },
    shenlunPanes() {
      return [
        { key: 's-material', icon: '📚', name: '素材库', placeholder: true, desc: '时评 · 热点 · 金句 · 案例的收藏、归类与检索' },
        { key: 's-writing', icon: '🖊️', name: '写作练习', placeholder: true, desc: '写申论大作文 / 提纲 · 存草稿 · 字数统计 · 回顾再编辑' },
        { key: 's-article', icon: '📰', name: '文章管理', placeholder: true, desc: '范文 + 练习稿统一管理，用类型字段区分' },
        { key: 's-reading', icon: '📰', name: '时评阅读', placeholder: true, desc: '复用已实现的「人民时评」能力 —— 点击跳转到已有页面' },
        { key: 's-spider', icon: '🕸️', name: '真题爬取' }
      ]
    },
    // 当前 pane 若落在占位项上，返回该项用于渲染占位面板；否则 null
    activePlaceholder() {
      const all = this.xingcePanes.concat(this.shenlunPanes)
      const found = all.find(item => item.key === this.pane)
      return found && found.placeholder ? found : null
    }
  },
  watch: {
    // 弹窗里登录成功后就地加载模块列表；退出登录后本页已无内容可看，回博客首页
    loggedIn(val) {
      if (val) {
        this.loadModules()
      } else {
        this.$router.replace('/blog/home').catch(() => {})
      }
    }
  },
  created() {
    // 登录门禁：/blog/** 可匿名进入本页，而题库/判分接口都带 @PreAuthorize，
    // 未登录放进去只会得到一串错误提示。未登录时原地弹登录框（关掉不登就回首页），
    // 登录成功后由 watch: loggedIn 就地加载。
    if (!this.$store.state.user.token) {
      this.$store.dispatch('blogLogin/open', { fallbackOnClose: '/blog/home' })
      return
    }
    this.loadModules()
  },
  methods: {
    // 面板是否已挂载过（惰性挂载用）
    isMounted(key) {
      return this.mountedPanes.indexOf(key) >= 0
    },

    // 加载模块字典列表（[{id, name, sort}]）：页面加载一次，props 透传给两个面板，避免各自重复请求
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

    // 切面板；首次访问的面板记录进 mountedPanes 触发挂载
    switchPane(key) {
      if (this.mountedPanes.indexOf(key) < 0) {
        this.mountedPanes.push(key)
      }
      this.pane = key
    },

    // 返回博客首页
    backToBlog() {
      this.$router.push('/blog/home')
    }
  }
}
</script>

<style lang="scss" scoped>
// 青瓷墨色主题 token（$gk-*）由 vue.config.js additionalData 全局注入；中性 token（圆角/字体）复用 $blog-*
// 布局为整屏后台式：左侧固定菜单 + 右侧滚动内容区（navbar 由 index.vue 的 hideNavbar 隐藏）

// ==================== RuoYi 全局样式隔离 ====================
// RuoYi index.scss 的全局 aside { background/padding/margin/font... } 会污染侧栏，
// 这里在页面根元素下统一清零，避免逐个子组件重复覆盖
.workbench-page {
  ::v-deep aside {
    background: transparent;
    padding: 0;
    margin: 0;
    border-radius: 0;
    line-height: normal;
    font-size: inherit;
    font-family: inherit;
    color: inherit;
    -webkit-font-smoothing: auto;
    -moz-osx-font-smoothing: auto;
  }
}

// ==================== 页面根容器 ====================
// navbar 隐藏后本页占满整屏；flex 左菜单 + 右内容，内容区内部滚动
.workbench-page {
  font-family: $blog-font-body;
  position: relative;
  display: flex;
  height: 100vh;
  overflow: hidden;
  background-image: $gk-bg-image;
  background-size: cover;
  background-position: center;
  background-attachment: fixed;

  &::before {
    content: '';
    position: fixed;
    top: 0; left: 0; right: 0; bottom: 0;
    background: $gk-bg-overlay;
    z-index: 0;
    pointer-events: none;
  }
}

// ==================== 左侧菜单栏 ====================
.wb-sidebar {
  position: relative;
  z-index: 1;
  width: 220px;
  flex-shrink: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
  // 提升到近实色，让背景大图不再透出干扰文字对比度（仍保留玻璃模糊质感）
  background: rgba(246, 244, 236, 0.94);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  border-right: 1px solid $gk-glass-border;
  box-shadow: 2px 0 24px rgba(60, 80, 72, 0.12);
}

.sb-logo {
  display: flex; align-items: center; gap: 8px;
  padding: 22px 20px;
  font-family: $blog-font-kaiti; font-size: 18px; font-weight: 700;
  color: $gk-text-main; letter-spacing: 2px;
  cursor: pointer; white-space: nowrap;
  border-bottom: 1px solid $gk-glass-border;
}

.sb-scroll { flex: 1; overflow-y: auto; padding: 14px 10px; }

.sb-group {
  padding: 16px 16px 6px;
  font-size: 12px; color: #5A6560; letter-spacing: 2px;
}

.sb-item {
  display: flex; align-items: center; gap: 10px;
  padding: 12px 14px; border-radius: 10px; margin-bottom: 2px;
  cursor: pointer; font-size: 14px; color: $gk-text-main;
  transition: all 0.2s;
  .i { font-size: 17px; }
  &:hover { background: $gk-accent-soft; }
  &.active {
    background: linear-gradient(135deg, rgba(74, 124, 116, 0.22), rgba(200, 121, 75, 0.14));
    border-left: 3px solid $gk-accent-blue;
    color: $gk-accent-blue;
    font-weight: 600;
  }
}

// ==================== 内容区 ====================
.wb-content {
  position: relative;
  z-index: 1;
  flex: 1;
  min-width: 0;
  // 经典后台做法：内容区作为纵向 flex 容器，当前 pane 用 flex-grow 撑满剩余高度，
  // 短内容时铺满不留白，长内容时超出随内容区滚动。
  display: flex;
  flex-direction: column;
  overflow-y: auto;
  padding: 28px;
}

.pane {
  flex: 1 0 auto;
  padding: 26px 28px;
  animation: fadeIn 0.3s ease;
  background: $gk-glass-bg;
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  border-radius: $blog-radius-lg;
  box-shadow: $gk-soft-shadow;
  border: 1px solid $gk-glass-border;
}
@keyframes fadeIn {
  from { opacity: 0; transform: translateY(8px); }
  to { opacity: 1; transform: none; }
}

.pane-title { font-size: 19px; font-weight: 700; color: $gk-text-main; margin-bottom: 6px; }
.pane-sub { font-size: 13px; color: $gk-text-soft; margin-bottom: 20px; line-height: 1.7; }

// 仪表盘占位：填满后居中显示
.dashboard-pane {
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  text-align: center;
  .pane-title { font-size: 24px; }
}

// ==================== 响应式 ====================
@media (max-width: 900px) {
  .workbench-page { flex-direction: column; }
  .wb-sidebar {
    width: 100%; height: auto; flex-direction: row; align-items: center;
    border-right: none; border-bottom: 1px solid $gk-glass-border; overflow-x: auto;
  }
  .sb-logo { border-bottom: none; padding: 12px 16px; }
  .sb-scroll { display: flex; flex: 1; overflow-x: auto; padding: 8px; }
  .sb-group { display: none; }
  .sb-item { flex-shrink: 0; margin-bottom: 0; }
  .wb-content { padding: 16px; }
  .dashboard-pane { min-height: auto; }
  .pane { padding: 20px 18px; }
}
</style>