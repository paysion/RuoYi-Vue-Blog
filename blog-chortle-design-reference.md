# 参考博客首页设计备忘录 —— chortle.asia「池泛の小窝」

> **备忘日期**：2026-09-04（下周回来再继续）
> **目的**：借鉴该博客首页设计，移植亮点到本项目 `blog_new` 前台首页（`CloudSmokeHome.vue`）。

---

## 0. 站点基本信息

| 项 | 值 |
|----|----|
| 地址 | `https://chortle.asia/` |
| 站名 | 池泛の小窝 |
| 作者 | wubolang |
| 技术栈 | **Vue 3 + Element Plus + Vite**（SPA，首页纯 JS 渲染，空壳 `<div id="app">`） |
| 主题色 | `#49b1f5`（主蓝，蝴蝶 Butterfly 经典蓝） |
| 特色组件 | github-calendar（GitHub 贡献图） |
| 抓取方式 | 需走代理 `127.0.0.1:7897`（WebFetch / WebSearch 被网络策略拦截） |

组件产物（已抓取到本地 `/tmp/chortle.js` 1.19MB、`/tmp/chortle.css` 437KB）：
- `/assets/index-OgWT8Vp5.js`
- `/assets/index-LW4DOAct.css`

> ⚠️ 本项目是 **Vue 2.6 + Element UI**（不是 Vue3/Element Plus）。借鉴时要翻译成 Vue2 写法。

---

## 1. 页面级组件结构

自定义组件（其余为 Element Plus 内置/图标）：
- `App`、`Layout`（整体框架）
- `Home`（`data-v-37f9cd77` 首页，含 Hero + 文章流）
- `Post`、`Postcard`、`Archives`、`Categories`、`Tags`、`About`、`Search`
- `AppHeader`（`data-v-3a3982e6` 导航）
- `AppFooter`、`FloatingControls`（浮动控制/回到顶部）

---

## 2. 整体布局（`Layout` 组件，data-v-3df07650）

```
┌──────────────────────────────────────┐
│  Header   悬停透明 + 毛玻璃 + 吸顶    │
├──────────────────────────────────────┤
│  Hero     全屏 100vh 大图首屏         │
│   背景图/视频 + 暗色渐变遮罩          │
│   昵称胶囊 / 打字机大标题 / 名言卡    │
│   天气粒子 + 底部 SVG 波浪动效        │
├──────────────────────────────────────┤
│  文章流  主列 + 右侧吸顶边栏          │
│          max-width:1300px 居中        │
├──────────────────────────────────────┤
│  Footer  居中落款 + 格言              │
└──────────────────────────────────────┘
```

### 主栅格关键样式
```css
.main-container{ display:flex; max-width:1300px; margin:60px auto 0; padding:0 20px; gap:24px; align-items:stretch }
.main-content{ flex:1; min-width:0; border-radius:8px }
/* 移动端 */ .main-container{ flex-direction:column; padding:0 12px }
```

### 亮/暗主题变量体系（核心设计，值得学）
`:root` 亮色（写在 `.layout` 上）：
```css
--bg:#f5f6f8; --card-bg:#ffffff; --text:#3c3c3c; --text-light:#7a7a7a;
--border:#eaeaea; --accent:#49b1f5; --accent-hover:#3a9bd9;
--shadow:0 2px 12px rgba(0,0,0,.06); --shadow-heavy:0 4px 20px rgba(0,0,0,.15);
--header-bg:rgba(255,255,255,.85); --card-bg-rgb:255,255,255;
```
`.dark` 暗色：
```css
--bg:#1a1a1f; --card-bg:#26262e; --text:#e0e0e0; --text-light:#a0a0a0;
--border:#3a3a44; --accent:#6fb6e8; --accent-hover:#5aa0d4;
--header-bg:rgba(26,26,31,.9); --card-bg-rgb:38,38,46
```

配色数值汇总（CSS 高频色）：
- 主蓝 `#49b1f5`(×30)、浅蓝 `#6fb6e8`
- 文字 slate 系：`#334155`、`#1e293b`、`#64748b`、`#94a3b8`、`#cbd5e1`、`#e2e8f0`、`#f1f5f9`
- 渐变紫 `#667eea→#764ba2`（Hero 与头像）
- 翠绿 `#047857`（统计/成功数据）

---

## 3. Hero 首屏设计（`Home`，data-v-37f9cd77）—— 最出彩

### 层级结构（z-index 从低到高）
```
hero-bg / hero-video-bg (z:0)  背景图或视频，cover 铺满
hero-overlay        (z:1)  黑色渐变遮罩，自上而下
weather-canvas      (z:2)  天气粒子画布（指针穿透）
hero(伪元素 :after) (z:3)  底部 140px 渐变到页面底色
hero-content        (z:4)  前景文字
waves-container     (z:2)  底部 SVG 波浪
```

### 关键点
```css
.hero{ position:relative; width:100%; height:100vh; display:flex;
       align-items:center; justify-content:center; text-align:center; overflow:hidden }
/* 暗色遮罩：从上到下渐深 */
.hero-overlay{ background:linear-gradient(180deg,#0003,#00000026 40%,#00000059) }
/* 底部融合：140px 渐变到 #f5f7fa，让首屏与内容区平滑过渡（高级细节） */
.hero:after{ content:""; position:absolute; bottom:0; left:0; right:0; height:140px;
             background:linear-gradient(to bottom,transparent,#f5f7fa); z-index:3 }
```
- **昵称胶囊**：白字 + `letter-spacing:8px` + 透明边框圆角 50px + 背景 `rgba(255,255,255,.12)`（`.nickname-text`）
- **打字机大标题**：`.hero-title` `font-size:52px;font-weight:700;letter-spacing:4px;text-shadow:0 2px 20px rgba(0,0,0,.2)`，配闪烁光标 `.type-caret`（宽 3px 白色竖条，`steps(1)` blink 动画）
- **名言卡（毛玻璃）** `.hero-quote`：
  ```css
  background:#ffffff2e; backdrop-filter:blur(12px);
  border:1px solid rgba(255,255,255,.3); border-radius:16px; padding:16px 48px 16px 20px;
  ```
  含「quote-label（引言图标+来源）/ quote-text（名言） / quote-author（作者，右对齐）」，右上角刷新按钮，hover 时**旋转 180°** 换一句话
- **滚动提示** `.scroll-hint`：小字 + 下箭头，`bounce` 2s 无限
- **SVG 波浪** `.waves-container`：底部 `height:14vh; min-height:70px; max-height:120px`，三层 `.parallax>use` 错峰 `move-forever` 动画（7s/10s/13s 时长）

---

## 4. 文章流卡片（`Postcard` / article）

```css
.post-list{ display:flex; flex-direction:column; gap:20px }
.post-item{ display:flex; flex-direction:row; align-items:stretch; height:200px;
            background:rgba(var(--card-bg-rgb),.85); border-radius:18px;
            box-shadow:var(--shadow); overflow:hidden; cursor:pointer }
.post-cover{ flex:0 0 360px; height:100%; padding:7px }
.post-header{ width:100%; transition:transform .3s }
.post-title{ font-size:20px }
.post-meta{ font-size:13px; color:var(--text-light); display:flex; flex-wrap:wrap; gap:16px }
```
> ⚠️ 源码里 `.post-item` 有条 `border:2px solid rgba(0,255,255,.6)` 青色 debug 边框，应该是作者残留的调试线，别照抄。

### 摘要 hover 展开交互（亮点）
```css
.post-excerpt-wrapper{ max-height:0; opacity:0; transform:translateY(10px);
  transition:max-height .4s, opacity .3s, transform .3s, margin .3s; overflow:hidden }
/* hover 后展开 */
.post-excerpt-wrapper{ max-height:80px; opacity:1; transform:translateY(0); margin-top:8px }
```
- 摘要默认收起，**鼠标悬停时平滑展开**（高度过渡 + 淡入上移）
- 移动端：卡片变纵向，封面 `flex:0 0 160px;height:160px`，摘要限高 60px

---

## 5. 导航（`AppHeader`，data-v-3a3982e6）

- `.user-info` hover 半透明白色背景，头像用紫色渐变
  ```css
  .user-avatar{ background:linear-gradient(135deg,#667eea,#764ba2); color:#fff }
  ```
- 用户名白字 `text-shadow:0 1px 4px rgba(0,0,0,.3)`（保证在透明导航上可读）
- 导航滚出首屏后变毛玻璃吸顶（`--header-bg:rgba(255,255,255,.85)` / 暗色 `rgba(26,26,31,.9)`）

---

## 6. 侧边栏（`Sidebar`，data-v-cf28c9be）

- 三组卡片结构：
  ```css
  .sidebar-top-group    { flex-col; gem:20px }
  .sidebar-sticky-group { position:sticky; top:60px }   /* ← 吸顶精髓 */
  .sidebar-bottom-group { flex-col; gap:20px }
  ```
- 卡片统一风格 `.sidebar-card`：
  ```css
  background:rgba(var(--card-bg-rgb),.85); border:1px solid rgba(0,0,0,.08);
  border-radius:10px; box-shadow:0 2px 12px rgba(0,0,0,.04);
  :hover{ border-color:#49b1f5; box-shadow:0 4px 16px rgba(0,0,0,.08) }
  .el-card__header i{ color:var(--accent,#49b1f5) }   /* 图标用主题蓝 */
  ```
- 个人资料卡 `.profile-card`：居中头像 + `profile-name`(18px) + `profile-desc`(签名,16px) + `profile-stats`(flex gap，`stat-item` 竖排：`stat-num` 20px 数字 + `stat-label` 14px 标签)

---

## 7. Footer（`AppFooter`）

```css
.footer{ margin-top:40px; padding:24px 20px; text-align:center; color:var(--text-light);
         font-size:14px; background:rgba(var(--card-bg-rgb),.85); border-top:1px solid var(--border) }
```
含 `footer-motto`（格言）、`footer-line`（版权/链接）。

---

## 8. SEO 细节（顺带偷师）

- 完整 Open Graph + Twitter Card + `theme-color`(#49b1f5)
- JSON-LD `WebSite` 结构化数据，`SearchAction` 搜索模板 `?keyword={search_term_string}`
- favicon / apple-touch-icon / 社交分享图全部指向同一头像，搜索引擎用 PNG

---

## 9. 移植建议（下周继续）

> ⚠️ 本项目前台是 **Vue 2.6 + Element UI + 云烟首页**，底子不同，建议挑亮点移植而非整体照搬。

可按优先级挑选：
1. **Hero 首屏**：毛玻璃名言卡 + 打字机标题 + 底部渐隐过渡（视觉效果最加分）
2. **卡片摘要 hover 展开**：CSS 过渡成本低、交互体验好
3. **CSS 变量主题体系**：为云烟首页引入 `--bg/--card/--text/--accent` 变量，方便日后做暗色模式
4. **侧边栏 sticky 吸顶** + 卡片统一圆角/hover 蓝色描边

---

*原文站点：https://chortle.asia/（需走代理 127.0.0.1:7897 抓取）*