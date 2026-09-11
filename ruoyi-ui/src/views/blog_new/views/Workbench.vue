<template>
  <div class="workbench-page">
    <div class="wb-wrap">
      <!-- ==================== 标题 ==================== -->
      <div class="gk-head">
        <div>
          <div class="wb-title">行测申论 · 公考工作台</div>
          <div class="wb-sub">在这里完成刷题、查漏补缺与素材写作</div>
        </div>
      </div>

      <!-- ==================== 行测区 / 申论区 ==================== -->
      <div class="tab-row">
        <div class="tab" :class="{ active: area === 'xingce' }" @click="switchArea('xingce')">🧩 行测区</div>
        <div class="tab" :class="{ active: area === 'shenlun' }" @click="switchArea('shenlun')">✍️ 申论区</div>
      </div>

      <div class="gk-body">
        <!-- 行测区侧栏（5 项，后 3 项为占位） -->
        <aside v-show="area === 'xingce'" class="subnav">
          <div
            v-for="item in xingcePanes"
            :key="item.key"
            class="subnav-item"
            :class="{ active: pane === item.key }"
            @click="switchPane(item.key)">
            <span class="i">{{ item.icon }}</span>{{ item.name }}
          </div>
        </aside>

        <!-- 申论区侧栏（本次全部为占位） -->
        <aside v-show="area === 'shenlun'" class="subnav">
          <div
            v-for="item in shenlunPanes"
            :key="item.key"
            class="subnav-item"
            :class="{ active: pane === item.key }"
            @click="switchPane(item.key)">
            <span class="i">{{ item.icon }}</span>{{ item.name }}
          </div>
        </aside>

        <!-- ==================== 内容区 ==================== -->
        <!--
          面板挂载策略：v-if 控制「首次访问才挂载」（避免一进页面就并发发 3 个请求），
          v-show 控制显示（切回来时表单/滚动/当前题都还在）。二者叠加即为惰性挂载 + 状态保留。
        -->
        <div class="content">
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
          <div v-if="activePlaceholder" :key="activePlaceholder.key" class="pane glass placeholder-pane">
            <div class="pane-title">{{ activePlaceholder.name }}</div>
            <div class="pane-sub">{{ activePlaceholder.desc }}</div>
            <el-empty :description="'「' + activePlaceholder.name + '」敬请期待'" :image-size="110" />
          </div>
        </div>
      </div>
    </div>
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
      area: 'xingce',
      pane: 'x-bank',
      // 已访问过的面板 key：v-if 惰性挂载用，访问过就不再卸载
      mountedPanes: ['x-bank'],
      modules: [],
      modulesLoading: false
    }
  },
  computed: {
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
      const all = this.area === 'xingce' ? this.xingcePanes : this.shenlunPanes
      const found = all.find(item => item.key === this.pane)
      return found && found.placeholder ? found : null
    }
  },
  created() {
    // 登录门禁：/blog/** 在 permission.js 白名单内，未登录也能进本页；
    // 而题库/判分接口都带 @PreAuthorize，放进去只会得到一串 401 弹窗，故在入口整体拦截。
    // 登录页会读 route.query.redirect，登录后自动回到本页。
    if (!this.$store.state.user.token) {
      this.$router.replace('/login?redirect=' + encodeURIComponent('/blog/workbench'))
      return
    }
    this.loadModules()
  },
  methods: {
    // 面板是否已挂载过（惰性挂载用）
    isMounted(key) {
      return this.mountedPanes.indexOf(key) >= 0
    },

    // 加载模块列表：页面加载一次，props 透传给两个面板，避免各自重复请求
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

    // 切区并跳到该区第一个面板
    switchArea(area) {
      if (this.area === area) {
        return
      }
      this.area = area
      this.switchPane(area === 'xingce' ? 'x-bank' : 's-material')
    },

    // 切面板；首次访问的面板记录进 mountedPanes 触发挂载
    switchPane(key) {
      if (this.mountedPanes.indexOf(key) < 0) {
        this.mountedPanes.push(key)
      }
      this.pane = key
    }
  }
}
</script>

<style lang="scss" scoped>
// 青瓷墨色主题 token（$gk-*）由 vue.config.js additionalData 全局注入；中性 token（圆角/字体）复用 $blog-*
// 布局对齐原型 gongkao-workbench-prototype.html 的 .gk-head/.tab-row/.gk-body/.subnav/.pane，颜色全换 B 套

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
// position:relative（非 fixed）不创建层叠上下文，::before 的 position:fixed 能脱离本元素，
// 侧栏 backdrop-filter 才能模糊到背景图而非遮罩层 —— 这是毛玻璃效果成立的关键。
// 与 GongKao.vue 的区别：本页是文档流滚动（侧栏靠 sticky 吸顶），不做 100vh 内滚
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

// 内容提到遮罩层之上（::before 是首个子节点，同层按 DOM 顺序绘制）
.wb-wrap { position: relative; max-width: 1160px; margin: 0 auto; }

// ==================== 标题 ====================
.gk-head {
  display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 22px;
  .wb-title { font-size: 32px; font-weight: 700; color: $gk-text-main; letter-spacing: 4px; font-family: $blog-font-kaiti; }
  .wb-sub { font-size: 14px; color: $gk-text-soft; margin-top: 8px; letter-spacing: 2px; }
}

// ==================== 双区 Tab ====================
.tab-row { display: flex; gap: 10px; margin-bottom: 22px; }
.tab {
  padding: 11px 30px; border-radius: 12px; cursor: pointer;
  font-size: 15px; font-weight: 600; color: $gk-text-main;
  background: rgba(255, 255, 255, 0.4);
  border: 1px solid $gk-glass-border;
  transition: all 0.25s;
  &:hover { background: rgba(255, 255, 255, 0.6); }
  &.active {
    color: #fff; background: $gk-accent-blue; border-color: transparent;
    box-shadow: 0 8px 22px rgba(74, 124, 116, 0.35);
  }
}

// ==================== 主体：侧栏 + 内容，Grid 两列 ====================
.gk-body { display: grid; grid-template-columns: 200px 1fr; gap: 22px; }

.subnav {
  padding: 12px 8px;
  align-self: start;
  // 吸顶位置 = 导航栏 64px + 20px 间距
  position: sticky;
  top: 84px;
  background: $gk-glass-bg;
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  border-radius: $blog-radius;
  box-shadow: $gk-soft-shadow;
  border: 1px solid $gk-glass-border;
}

.subnav-item {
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

// ==================== 内容面板 ====================
.content { min-width: 0; }

.pane {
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

// ==================== 响应式 ====================
@media (max-width: 900px) {
  .workbench-page { padding: 96px 16px 60px; }
  .gk-body { grid-template-columns: 1fr; }
  .subnav { position: static; display: flex; flex-wrap: wrap; gap: 4px; }
  .subnav-item { margin-bottom: 0; }
  .gk-head .wb-title { font-size: 24px; letter-spacing: 2px; }
  .tab { padding: 9px 20px; font-size: 14px; }
  .pane { padding: 20px 18px; }
}
</style>
