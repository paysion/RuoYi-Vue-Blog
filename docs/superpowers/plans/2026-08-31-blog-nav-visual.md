# 云烟博客导航栏视觉改版 实现计划

> **面向 AI 代理的工作者：** 必需子技能：使用 superpowers:subagent-driven-development（推荐）或 superpowers:executing-plans 逐任务实现此计划。步骤使用复选框（`- [ ]`）语法来跟踪进度。

**目标：** 将云烟博客前台导航栏从「深色实底」改版为「常驻浅色柔光毛玻璃」材质，并加入「菜单流动渐变下划线」特效（hover + 当前激活项常驻），消解与浅色页面的割裂感。

**架构：** 单文件改动 `ruoyi-ui/src/views/blog_new/index.vue`。模板仅新增两个下拉触发项的 `:class="{ on: ... }"` 绑定与一个 `menuActive` computed；其余全部是 `<style lang="scss" scoped>` 内的样式重写（导航栏材质/文字色、下拉面板翻浅、下划线特效与 keyframes）。

**技术栈：** Vue 2.6 · SCSS（scoped）· Element UI。无前端组件测试脚手架，故验证采用「运行 dev server + 浏览器目测」。

**说明：** 本项目前端无单元测试框架；本改动为纯视觉/单计算属性，不引入失效测试。每个任务的验证均为重启 dev server 后浏览器目测。规格见 `docs/superpowers/specs/2026-08-31-blog-nav-visual-design.md`。

---

## 文件结构

- 修改：`ruoyi-ui/src/views/blog_new/index.vue`
  - `<template>`：仅两处下拉触发项加 `:class`（公考/申论）
  - `<script>`：新增 `computed.menuActive`
  - `<style scoped>`：新增/改写下列规则
    - `.navbar`、`.navbar-scrolled`、`.logo-text`、`.nav-center .nav-item`、`.nav-right .nav-icon` —— 材质与文字色（Task 1）
    - `.dropdown-panel`、`.dropdown-item`、`.nav-dropdown:hover .nav-trigger` —— 下拉翻浅（Task 2）
    - `.nav-item::after` 下划线 + `@keyframes navUnderlineFlow` + `.on` 态（Task 3）

**现有关键样式基线（改前）：**

```scss
$text-white: #FFFFFF; $text-gray: #9CA3AF; $accent-blue: #3B82F6;

.navbar { background: rgba(20,25,35,0.75); border-bottom: 1px solid rgba(255,255,255,0.08); }
.navbar.navbar-scrolled { background: rgba(20,25,35,0.95); box-shadow: 0 2px 20px rgba(0,0,0,0.3); }
.logo-text { color: $text-white; }
.nav-item { color: $text-gray; &:hover { color: $text-white; background: rgba(255,255,255,0.1); } }
.dropdown-panel { background: rgba(26,32,44,0.96); border: 1px solid rgba(255,255,255,0.1); box-shadow: 0 8px 24px rgba(0,0,0,0.4); }
.dropdown-item { color: $text-gray; &:hover { color: $text-white; background: rgba(255,255,255,0.08); } }
.nav-icon { color: $text-gray; &:hover { color: $text-white; } }
```

---

## 任务 1：导航栏基础材质 → 浅色柔光毛玻璃 + 深灰文字

**文件：** 修改 `ruoyi-ui/src/views/blog_new/index.vue:101-155`（scoped 样式区）

- [ ] **步骤 1：改写样式变量与基础规则**

将 scoped 样式区内顶部三行变量与 `.navbar` 区块内相关规则替换为目标实现（保留结构，只换视觉）：

```scss
$text-main: #55565F;        // 深灰主文字
$text-strong: #2F2F38;      // hover 更深
$accent-blue: #3B82F6;      // 【必须保留】下方 .back-to-top 仍在使用，删了会 SCSS 编译失败
$glass-bg: rgba(250,251,252,0.66);       // 浅色玻璃
$glass-bg-scrolled: rgba(250,251,252,0.90);
$glass-border: rgba(255,255,255,0.62);

.navbar {
  position: fixed; top: 0; left: 0; right: 0; z-index: 1000; height: 64px;
  background: $glass-bg; backdrop-filter: blur(22px); -webkit-backdrop-filter: blur(22px);
  border-bottom: 1px solid $glass-border;
  box-shadow: 0 8px 30px rgba(120,110,130,0.08), inset 0 1px 0 rgba(255,255,255,0.7);
  transition: all 0.3s ease;

  &.navbar-scrolled { background: $glass-bg-scrolled; box-shadow: 0 8px 30px rgba(120,110,130,0.14); }

  .logo-text { color: #3A3A4A; }
  .nav-item { color: $text-main; &:hover { color: $text-strong; background: rgba(134,169,232,0.10); } }
  .nav-icon { color: $text-main; &:hover { color: $text-strong; } }
}
```

保留其余未提及的规则（`.navbar-inner`、`.nav-left`、`.logo-icon`、`.nav-center`、`.dropdown-*` 结构定位等）原样。

- [ ] **步骤 2：验证基础材质**

运行 `cd ruoyi-ui && npm run dev`，浏览器打开 `/cloud-smoke` 与一篇浅色文章页：
预期：导航栏为浅色玻璃质感、深灰文字、悬浮投影，与浅色内容融为一体，**不再有深色实底**。此时尚无下划线特效。

- [ ] **步骤 3：Commit**

```bash
git add ruoyi-ui/src/views/blog_new/index.vue
git commit -m "style: 导航栏改版为浅色柔光毛玻璃材质与深灰文字"
```

---

## 任务 2：下拉面板 / 菜单翻浅

**文件：** 修改 `ruoyi-ui/src/views/blog_new/index.vue`（scoped 样式区 `.nav-dropdown`、`.dropdown-panel`、`.dropdown-item`）

- [ ] **步骤 1：改写下拉样式**

```scss
.nav-dropdown {
  &:hover .dropdown-panel { opacity: 1; visibility: visible; transform: translateY(0); }
  &:hover .nav-trigger { color: $text-strong; background: rgba(134,169,232,0.10); }
}

.dropdown-panel {
  position: absolute; top: 100%; left: 0; margin-top: 6px;
  min-width: 130px; background: rgba(252,252,253,0.88);
  backdrop-filter: blur(22px); -webkit-backdrop-filter: blur(22px);
  border: 1px solid rgba(255,255,255,0.7); border-radius: 10px; padding: 6px;
  opacity: 0; visibility: hidden; transform: translateY(-6px);
  transition: all 0.2s cubic-bezier(0.4,0,0.2,1); z-index: 100;
  box-shadow: 0 12px 30px rgba(120,110,130,0.18);
}

.dropdown-item {
  display: flex; align-items: center; gap: 8px;
  padding: 9px 14px; border-radius: 6px; color: $text-main; font-size: 14px;
  cursor: pointer; transition: all 0.2s;
  i { font-size: 14px; color: #FBBF24; }
  &:hover { color: $text-strong; background: rgba(134,169,232,0.16); }
}
```

- [ ] **步骤 2：验证下拉翻浅**

浏览器刷新：悬停「公考」「申论」，下拉面板应为浅色玻璃、深灰文字，hover 项为云青淡底。原深色面板消失。

- [ ] **步骤 3：Commit**

```bash
git add ruoyi-ui/src/views/blog_new/index.vue
git commit -m "style: 导航下拉面板同步翻浅为浅色玻璃"
```

---

## 任务 3：流动渐变下划线特效 + 当前激活态

**文件：** 修改 `ruoyi-ui/src/views/blog_new/index.vue`（模板两处 `:class`、`<script>` 新增 computed、scoped 样式新增 `.nav-item::after` 与 keyframes）

- [ ] **步骤 1：模板为两个下拉触发项加 `on` 状态绑定**

「公考」触发项：

```html
<div class="nav-item nav-trigger" :class="{ on: menuActive === 'gongkao' }">
```

「申论」触发项：

```html
<div class="nav-item nav-trigger" :class="{ on: menuActive === 'shenlun' }">
```

- [ ] **步骤 2：在 `<script>` computed 中新增 `menuActive`**

在既有 `computed`（含 `isArticlePage`、`hideNavbar`）中追加：

```js
// 当前激活的导航菜单：公考 / 申论；技术·生活·归档暂无路由，为 ''
menuActive() {
  const p = this.$route.path
  if (p.startsWith('/cloud-smoke/gongkao')) return 'gongkao'
  if (p.startsWith('/cloud-smoke/renmin')) return 'shenlun'
  return ''
}
```

- [ ] **步骤 3：新增下划线特效样式与 keyframes**

`scoped` 样式区 `.nav-center` 的 `.nav-item` 规则中补充 `position: relative;`，并追加下述规则（放在 `.nav-item` 规则之后、`.nav-dropdown` 之前）：

```scss
.nav-item::after {
  content: ''; position: absolute; left: 14px; right: 14px; bottom: 4px;
  height: 2px; border-radius: 3px;
  background: linear-gradient(90deg, #86A9E8, #E8A89C, #B7A0E2, #86A9E8);
  background-size: 220% 220%;
  transform: scaleX(0); transform-origin: left;
  transition: transform 0.3s ease;
}
.nav-item:hover::after,
.nav-item.on::after { transform: scaleX(1); }
.nav-item.on::after { animation: navUnderlineFlow 3.2s linear infinite; }
@keyframes navUnderlineFlow {
  0% { background-position: 0% 50%; }
  100% { background-position: 100% 50%; }
}
```

> 说明：`.nav-item.on` 的 `::after` 使用 `@keyframes navUnderlineFlow` 让渐变色 `background-position` 缓慢流动；`background-size: 220%` 制造「彩线流动」效果。`transform: scaleX(0→1)` 提供滑出动画。

- [ ] **步骤 4：验证特效与激活态**

浏览器：
- 悬停任一路由菜单项 → 下方滑出渐彩下划线；移开收起。
- 访问 `/cloud-smoke/gongkao/xingce` → 「公考」项下划线常驻且流动。
- 访问 `/cloud-smoke/renmin` → 「申论」项下划线常驻且流动。
- 首页 `/cloud-smoke/home` → 无任何常驻下划线，仅悬停时出现。

- [ ] **步骤 5：Commit**

```bash
git add ruoyi-ui/src/views/blog_new/index.vue
git commit -m "feat: 导航菜单新增流动渐变下划线及当前激活态"
```

---

## 全量验收（完成所有任务后）

1. 浅色文章页 / 首页深色轮播：导航栏均为浅色玻璃、深灰文字、可读清晰，**无深色割裂感**。
2. 悬停任意菜单出流动彩线；当前路由对应项常驻流动彩线；首页无常驻。
3. 下拉「行测/申论」「人民时评/时评笔记」均为浅色玻璃、深灰文字、hover 云青淡底。
4. 滚动后玻璃遮光加强（`.66 → .9`），文字始终清晰。
5. 结构 / 路由 / 交互 / 图标（黑白）保持不变。