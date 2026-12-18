(function () {
  'use strict';

  const DATA = window.XINGCE_DATA;
  const app = document.getElementById('app');
  const toastEl = document.getElementById('toast');
  const moduleMap = Object.fromEntries(DATA.modules.map(m => [m.id, m]));
  const topicMap = Object.fromEntries(DATA.topics.map(t => [t.id, t]));

  const state = {
    view: 'home',
    navOpen: 'xingce',
    mobileOpen: false,
    mobileXingceOpen: true,
    showTip: true,
    activeModule: 'all',
    search: '',
    sort: 'count-desc',
    selectedTopic: null,
    questions: [],
    index: 0,
    selectedOption: null,
    submitted: false,
    answers: [],
    elapsed: 0,
    timerId: null,
    finished: false,
    savedScrollY: 0
  };

  const icon = (name, cls) => `<svg class="icon${cls ? ' ' + cls : ''}" aria-hidden="true"><use href="#${name}"></use></svg>`;
  const escapeHtml = (value) => String(value == null ? '' : value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
  const formatTime = (seconds) => {
    const m = String(Math.floor(seconds / 60)).padStart(2, '0');
    const s = String(seconds % 60).padStart(2, '0');
    return `${m}:${s}`;
  };
  const formatNumber = (n) => Number(n).toLocaleString('zh-CN');

  let toastTimer = null;
  function showToast(message) {
    if (!toastEl) return;
    toastEl.textContent = message;
    toastEl.classList.add('is-show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toastEl.classList.remove('is-show'), 2600);
  }

  function updateHash(hash) {
    try { history.replaceState(null, '', hash); } catch (e) { /* file:// 兼容 */ }
  }

  function stopTimer() {
    if (state.timerId) {
      clearInterval(state.timerId);
      state.timerId = null;
    }
  }

  function startTimer(reset) {
    stopTimer();
    if (reset) state.elapsed = 0;
    const paint = () => {
      const el = document.getElementById('practiceTimer');
      if (el) el.textContent = formatTime(state.elapsed);
    };
    paint();
    state.timerId = setInterval(() => {
      state.elapsed += 1;
      paint();
    }, 1000);
  }

  function navItem(label, iconName, action, active) {
    return `<button type="button" class="nav-link${active ? ' is-active' : ''}" data-action="${action}">
      ${icon(iconName)}<span>${label}</span>
    </button>`;
  }

  function renderNavbar() {
    const active = state.view === 'home' ? '' : 'xingce';
    return `
    <header class="navbar">
      <div class="navbar-inner">
        <button type="button" class="nav-left" data-action="go-home" aria-label="返回博客首页">
          <span class="logo-icon">${icon('i-cloud')}</span>
          <span class="logo-text">阿胜の博客</span>
        </button>

        <nav class="nav-center" aria-label="主导航">
          <div class="nav-dropdown${state.navOpen === 'tech' ? ' is-open' : ''}" data-menu="tech">
            <button type="button" class="nav-link nav-trigger${state.navOpen === 'tech' ? ' is-active' : ''}" data-action="toggle-menu" data-menu="tech" aria-haspopup="true">
              ${icon('i-code')}<span>技术</span>${icon('i-chevron-down', 'caret')}
            </button>
            <div class="dropdown-panel">
              <button type="button" class="dropdown-item" data-action="placeholder-nav">${icon('i-files', 'item-icon')}<span>全部技术文章</span>${icon('i-arrow-up-right', 'row-arrow')}</button>
              <button type="button" class="dropdown-item" data-action="placeholder-nav">${icon('i-code', 'item-icon')}<span>前端笔记</span>${icon('i-arrow-up-right', 'row-arrow')}</button>
              <button type="button" class="dropdown-item" data-action="placeholder-nav">${icon('i-code', 'item-icon')}<span>后端实践</span>${icon('i-arrow-up-right', 'row-arrow')}</button>
            </div>
          </div>

          <div class="nav-dropdown${state.navOpen === 'xingce' ? ' is-open' : ''}" data-menu="xingce">
            <button type="button" class="nav-link nav-trigger${active === 'xingce' ? ' is-active' : ''}" data-action="toggle-menu" data-menu="xingce" aria-haspopup="true">
              ${icon('i-exam')}<span>行测</span>${icon('i-chevron-down', 'caret')}
            </button>
            <div class="dropdown-panel dropdown-panel-xingce">
              <button type="button" class="dropdown-item" data-action="placeholder-xingce">${icon('i-book', 'item-icon')}<span>模块知识</span>${icon('i-arrow-up-right', 'row-arrow')}</button>
              <button type="button" class="dropdown-item" data-action="placeholder-xingce">${icon('i-files', 'item-icon')}<span>往年真题</span>${icon('i-arrow-up-right', 'row-arrow')}</button>
              <div class="dropdown-divider"></div>
              <button type="button" class="dropdown-item dropdown-item-featured" data-action="open-topics">
                <span class="item-icon-wrap">${icon('i-sparkles', 'item-icon')}</span>
                <span class="item-copy"><strong>专项专题</strong><small>按考点集中练透</small></span>
                <span class="new-badge">NEW</span>
              </button>
              <div class="dropdown-foot">已收录 72 套真题 · 8,418 题</div>
            </div>
          </div>

          ${navItem('生活', 'i-coffee', 'placeholder-nav', false)}

          <div class="nav-dropdown${state.navOpen === 'shenlun' ? ' is-open' : ''}" data-menu="shenlun">
            <button type="button" class="nav-link nav-trigger${state.navOpen === 'shenlun' ? ' is-active' : ''}" data-action="toggle-menu" data-menu="shenlun" aria-haspopup="true">
              ${icon('i-pen')}<span>申论</span>${icon('i-chevron-down', 'caret')}
            </button>
            <div class="dropdown-panel">
              <button type="button" class="dropdown-item" data-action="placeholder-nav">${icon('i-book', 'item-icon')}<span>模块知识</span>${icon('i-arrow-up-right', 'row-arrow')}</button>
              <button type="button" class="dropdown-item" data-action="placeholder-nav">${icon('i-pen', 'item-icon')}<span>人民时评</span>${icon('i-arrow-up-right', 'row-arrow')}</button>
              <button type="button" class="dropdown-item" data-action="placeholder-nav">${icon('i-files', 'item-icon')}<span>时评笔记</span>${icon('i-arrow-up-right', 'row-arrow')}</button>
              <button type="button" class="dropdown-item" data-action="placeholder-nav">${icon('i-files', 'item-icon')}<span>往年真题</span>${icon('i-arrow-up-right', 'row-arrow')}</button>
            </div>
          </div>

          ${navItem('工作台', 'i-briefcase', 'placeholder-nav', false)}
        </nav>

        <div class="nav-right">
          <button type="button" class="utility-button desktop-utility" data-action="placeholder-ui" aria-label="通知">${icon('i-bell')}</button>
          <button type="button" class="utility-button desktop-utility" data-action="placeholder-ui" aria-label="切换主题">${icon('i-sun')}</button>
          <button type="button" class="account-button" data-action="placeholder-ui"><span class="account-avatar">胜</span><span>登录</span></button>
          <button type="button" class="utility-button mobile-menu-trigger" data-action="open-mobile" aria-label="打开菜单">${icon('i-menu')}</button>
        </div>
      </div>
    </header>
    ${renderMobileNav()}`;
  }

  function renderMobileNav() {
    if (!state.mobileOpen) return '';
    return `
    <div class="mobile-nav-layer" data-action="close-mobile">
      <aside class="mobile-nav-sheet" data-stop="true" aria-label="移动端导航">
        <div class="mobile-nav-heading">导航菜单</div>
        <button type="button" class="mobile-nav-row" data-action="placeholder-nav">${icon('i-code')}<span>技术</span></button>
        <button type="button" class="mobile-nav-row is-active${state.mobileXingceOpen ? ' is-open' : ''}" data-action="toggle-mobile-xingce">${icon('i-exam')}<span>行测</span>${icon('i-chevron-down', 'mobile-caret')}</button>
        ${state.mobileXingceOpen ? `<div class="mobile-sub">
          <button type="button" data-action="placeholder-xingce">模块知识</button>
          <button type="button" data-action="placeholder-xingce">往年真题</button>
          <button type="button" class="is-featured" data-action="open-topics">专项专题<span class="new-badge">NEW</span></button>
        </div>` : ''}
        <button type="button" class="mobile-nav-row" data-action="placeholder-nav">${icon('i-coffee')}<span>生活</span></button>
        <button type="button" class="mobile-nav-row" data-action="placeholder-nav">${icon('i-pen')}<span>申论</span></button>
        <button type="button" class="mobile-nav-row" data-action="placeholder-nav">${icon('i-briefcase')}<span>工作台</span></button>
        <div class="mobile-nav-footer">
          <button type="button" class="mobile-nav-row" data-action="placeholder-ui">${icon('i-user')}<span>登录</span></button>
        </div>
      </aside>
    </div>`;
  }

  function renderHomeView() {
    return `
    <main class="home-view page-enter">
      <section class="home-hero">
        <div class="home-hero-copy">
          <span class="eyebrow">阿胜の学习与生活</span>
          <h1>把每一次学习，<br><em>沉淀成自己的知识地图。</em></h1>
          <p>这里记录技术、公考与日常思考。现在，行测真题多了一种更聚焦的打开方式：按考点拆成专项专题，把零散刷题变成有目标的突破。</p>
          <div class="home-hero-actions">
            <button type="button" class="btn btn-primary" data-action="open-topics">${icon('i-sparkles')}直接体验「专项专题」</button>
            <button type="button" class="btn btn-ghost" data-action="toggle-menu" data-menu="xingce">展开行测导航入口</button>
          </div>
        </div>
        <div class="home-hero-art" aria-hidden="true">
          <div class="art-card art-card-small">
            <div class="art-kicker">今日进度</div>
            <div class="art-stat"><strong>28</strong><span>%</span></div>
            <div class="art-progress"><span></span></div>
            <div class="art-small-meta">判断推理 · 逻辑判断</div>
          </div>
          <div class="art-card art-card-main">
            <div class="art-kicker">专项专题 · 2025–2026</div>
            <div class="art-title">行测考点地图</div>
            <div class="art-module-list">
              <div class="art-module"><span class="dot" style="background:#d78570"></span><span>政治理论</span><b>1,011</b></div>
              <div class="art-module"><span class="dot" style="background:#78a68a"></span><span>常识判断</span><b>882</b></div>
              <div class="art-module"><span class="dot" style="background:#698fbf"></span><span>言语理解</span><b>2,032</b></div>
              <div class="art-module"><span class="dot" style="background:#9b82c4"></span><span>判断推理</span><b>2,311</b></div>
              <div class="art-module"><span class="dot" style="background:#5e999f"></span><span>资料分析</span><b>1,231</b></div>
            </div>
          </div>
          <div class="art-card art-card-note">
            <div class="art-small-title">按考点，练透一类题</div>
            <div class="art-small-meta">6 大模块 · 22 个细分专题 · 8,418 道真题</div>
          </div>
        </div>
      </section>

      <section class="home-belt">
        <div class="prototype-banner">
          <span class="prototype-label">交互原型 · 新入口</span>
          <div>
            <h2>导航栏新增：行测 → 专项专题</h2>
            <p>从顶部行测下拉框进入专题页，再依次体验模块筛选、搜索、开始练习、提交答案、查看解析与练习报告。</p>
          </div>
          <div class="proto-steps">
            <span class="proto-step"><b>1</b>导航入口</span>
            <span class="proto-step"><b>2</b>查找专题</span>
            <span class="proto-step"><b>3</b>真题练习</span>
          </div>
        </div>
      </section>
      ${state.showTip ? `<div class="prototype-tip">${icon('i-sparkles')}点击顶部「行测 → 专项专题」进入体验</div>` : ''}
    </main>`;
  }
  function getFilteredTopics() {
    const keyword = state.search.trim().toLowerCase();
    let list = DATA.topics.filter(topic => {
      const module = moduleMap[topic.module];
      const moduleOk = state.activeModule === 'all' || topic.module === state.activeModule;
      const haystack = [topic.name, module.name, topic.desc, topic.tags.join(' ')].join(' ').toLowerCase();
      return moduleOk && (!keyword || haystack.includes(keyword));
    });
    if (state.sort === 'count-desc') {
      list = list.slice().sort((a, b) => b.count - a.count);
    } else if (state.sort === 'count-asc') {
      list = list.slice().sort((a, b) => a.count - b.count);
    } else {
      const order = Object.fromEntries(DATA.modules.map((m, i) => [m.id, i]));
      list = list.slice().sort((a, b) => order[a.module] - order[b.module] || b.count - a.count);
    }
    return list;
  }

  function renderTopicGrid() {
    const list = getFilteredTopics();
    if (!list.length) {
      return `<div class="empty-topics">没有找到匹配的专题，试试“资料分析”“增长”或清空搜索关键词。</div>`;
    }
    return list.map((topic, index) => {
      const module = moduleMap[topic.module];
      const percent = topic.count ? Math.min(100, Math.round((topic.done / topic.count) * 100)) : 0;
      const progressText = topic.done ? `已练 ${formatNumber(topic.done)} / ${formatNumber(topic.count)}` : '尚未开始';
      return `
        <article class="topic-card" data-action="open-practice" data-topic-id="${topic.id}"
          style="--accent:${module.accent};--tint:${module.tint};animation-delay:${Math.min(index * 28, 240)}ms">
          <div class="topic-card-top">
            <span class="module-badge">${icon(module.icon)}${module.name}</span>
            <span class="topic-count">${formatNumber(topic.count)}<small>题</small></span>
          </div>
          <div class="topic-card-body">
            <h3>${escapeHtml(topic.name)}</h3>
            <p>${escapeHtml(topic.desc)}</p>
            <div class="topic-tags">${topic.tags.map(tag => `<span class="topic-tag">${escapeHtml(tag)}</span>`).join('')}</div>
          </div>
          <div class="topic-progress">
            <div class="topic-progress-label"><span>学习进度</span><span>${progressText}</span></div>
            <div class="progress-track"><span style="width:${percent}%"></span></div>
          </div>
          <div class="topic-card-foot">
            <span class="topic-paper-meta">2025–2026 真题</span>
            <span class="topic-start">开始练习${icon('i-arrow-up-right')}</span>
          </div>
        </article>`;
    }).join('');
  }

  function renderTopicsView() {
    const total = DATA.topics.length;
    const moduleTabs = [
      `<button type="button" class="module-tab${state.activeModule === 'all' ? ' is-active' : ''}" data-action="filter-module" data-module-id="all">全部<b>${total}</b></button>`,
      ...DATA.modules.map(module => {
        const count = DATA.topics.filter(t => t.module === module.id).length;
        return `<button type="button" class="module-tab${state.activeModule === module.id ? ' is-active' : ''}" data-action="filter-module" data-module-id="${module.id}">${module.name}<b>${count}</b></button>`;
      })
    ].join('');
    const currentCount = getFilteredTopics().length;

    return `
    <main class="topics-view page-enter">
      <section class="topics-hero">
        <div class="topics-hero-copy">
          <span class="eyebrow">行测 · 专项突破</span>
          <h1>行测专项专题<br><em>把薄弱考点练成得分强项</em></h1>
          <p>基于 2025–2026 年 72 套行测真题，按 6 大模块、22 个细分考点归类。选择一个专题，集中看清命题方式、补齐知识盲区。</p>
          <ul class="hero-meta">
            <li><b>72</b> 套真题</li>
            <li><b>8,418</b> 道题</li>
            <li><b>6</b> 大模块</li>
            <li><b>22</b> 个专题</li>
          </ul>
          <div class="hero-actions">
            <button type="button" class="btn btn-primary" data-action="open-practice" data-topic-id="logic-judge">
              ${icon('i-play')}继续练习<span class="btn-sub">逻辑判断</span>
            </button>
            <button type="button" class="btn btn-ghost" data-action="scroll-topics">浏览全部专题</button>
          </div>
        </div>

        <aside class="study-card" aria-label="今日训练">
          <div class="study-card-head">
            <span>今日训练</span>
            <span class="study-live">保持节奏</span>
          </div>
          <div class="study-main">
            <div class="score-ring">
              <svg viewBox="0 0 116 116" aria-hidden="true">
                <defs>
                  <linearGradient id="ringGradient" x1="0" y1="0" x2="1" y2="1">
                    <stop offset="0%" stop-color="#6f99ca"/>
                    <stop offset="55%" stop-color="#a390d0"/>
                    <stop offset="100%" stop-color="#df9c96"/>
                  </linearGradient>
                </defs>
                <circle class="ring-track" cx="58" cy="58" r="46"></circle>
                <circle class="ring-value" cx="58" cy="58" r="46"></circle>
              </svg>
              <div class="ring-label"><strong>28%</strong><span>专题进度</span></div>
            </div>
            <div class="study-continue">
              <span class="study-tag">判断推理 · 逻辑判断</span>
              <h2>继续上次的专题</h2>
              <p>已练 186 题，最近正确率 83%。<br>保持每天一组，把论证题做稳。</p>
            </div>
          </div>
          <div class="study-card-foot">
            <div class="study-mini-stats">
              <span>今日目标<b>3 题</b></span>
              <span>预计用时<b>4 分钟</b></span>
            </div>
            <button type="button" class="study-link" data-action="open-practice" data-topic-id="logic-judge">继续${icon('i-arrow-right')}</button>
          </div>
        </aside>
      </section>

      <section class="topic-browser" id="topicBrowser">
        <div class="section-head">
          <div>
            <h2>选择你的下一个专题</h2>
            <p>按模块筛选，或直接搜索考点名称。每个专题都来自真实真题的考点归并。</p>
          </div>
          <span class="topic-count-label">当前显示 <b id="topicResultCount">${currentCount}</b> 个专题</span>
        </div>

        <div class="topic-toolbar">
          <div class="module-tabs" role="tablist" aria-label="行测模块">${moduleTabs}</div>
          <div class="topic-tools">
            <label class="search-box" aria-label="搜索专题">
              ${icon('i-search')}
              <input id="topicSearch" type="search" value="${escapeHtml(state.search)}" placeholder="搜索专题，如“增长”">
            </label>
            <select id="topicSort" class="sort-select" aria-label="排序方式">
              <option value="count-desc"${state.sort === 'count-desc' ? ' selected' : ''}>题量从高到低</option>
              <option value="count-asc"${state.sort === 'count-asc' ? ' selected' : ''}>题量从低到高</option>
              <option value="module"${state.sort === 'module' ? ' selected' : ''}>按模块顺序</option>
            </select>
          </div>
        </div>

        <div class="topic-grid" id="topicGrid">${renderTopicGrid()}</div>
      </section>
    </main>`;
  }

  function updateTopicList() {
    const grid = document.getElementById('topicGrid');
    const count = document.getElementById('topicResultCount');
    if (grid) grid.innerHTML = renderTopicGrid();
    if (count) count.textContent = String(getFilteredTopics().length);
  }
  function renderPracticeView() {
    const topic = state.selectedTopic;
    if (!topic) return '';
    const module = moduleMap[topic.module];
    const q = state.questions[state.index];
    if (!q) return '';
    const total = state.questions.length;
    const answered = state.answers.filter(Boolean);
    const correctCount = answered.filter(a => a.correct).length;
    const progress = Math.round(((state.index + 1) / total) * 100);
    const accuracy = answered.length ? Math.round((correctCount / answered.length) * 100) + '%' : '—';

    const optionKeys = ['A', 'B', 'C', 'D'];
    const optionsHtml = optionKeys.map(key => {
      let cls = '';
      let mark = '';
      if (state.submitted) {
        const isAnswer = key === q.answer;
        const isPicked = key === state.selectedOption;
        if (isAnswer) {
          cls = ' is-correct';
          mark = '正确答案';
        } else if (isPicked) {
          cls = ' is-wrong';
          mark = '你的选择';
        }
      } else if (key === state.selectedOption) {
        cls = ' is-selected';
      }
      return `<button type="button" class="option${cls}" data-action="select-option" data-option="${key}" ${state.submitted ? 'disabled' : ''}>
        <span class="option-key">${key}</span>
        <span class="option-text">${escapeHtml(q.options[key])}</span>
        ${mark ? `<span class="option-mark">${mark}</span>` : ''}
      </button>`;
    }).join('');

    const isCorrect = state.submitted && state.selectedOption === q.answer;
    const feedbackHtml = state.submitted ? `
      <div class="feedback-panel ${isCorrect ? 'is-correct' : 'is-wrong'}">
        <div class="feedback-head">
          <span class="feedback-icon">${icon(isCorrect ? 'i-check' : 'i-x')}</span>
          <div>
            <strong>${isCorrect ? '回答正确' : '回答错误'}</strong>
            <span>${isCorrect ? '判断准确，继续保持这个节奏。' : `正确答案是 ${q.answer}，对照解析再理一遍思路。`}</span>
          </div>
        </div>
        <div class="explanation">
          <span class="explanation-label">${icon('i-book')}官方解析</span>
          <p>${escapeHtml(q.explanation)}</p>
        </div>
      </div>` : '';

    const dotsHtml = state.questions.map((_, i) => {
      const answer = state.answers[i];
      const cls = [
        'answer-dot',
        i === state.index ? 'is-current' : '',
        answer ? (answer.correct ? 'is-correct' : 'is-wrong') : ''
      ].filter(Boolean).join(' ');
      return `<span class="${cls}" title="第 ${i + 1} 题">${i + 1}</span>`;
    }).join('');

    return `
    <main class="practice-view page-enter" style="--accent:${module.accent}">
      <div class="practice-shell">
        <div class="practice-topbar">
          <button type="button" class="back-link" data-action="back-topics">${icon('i-arrow-left')}返回专项专题</button>
          <div class="practice-crumb"><span>行测</span><i></i><span>专项专题</span><i></i><b>${escapeHtml(module.name)} · ${escapeHtml(topic.name)}</b></div>
        </div>

        <div class="practice-layout">
          <section class="question-card" aria-label="练习题目">
            <div class="question-head">
              <div>
                <span class="question-kicker">${state.questions.length} 题专项体验 · 真题节选</span>
                <h1>${escapeHtml(topic.name)}</h1>
              </div>
              <div class="question-timer">${icon('i-clock')}<span id="practiceTimer">${formatTime(state.elapsed)}</span></div>
            </div>

            <div class="practice-progress-row">
              <span>第 <b>${state.index + 1}</b> / ${total} 题</span>
              <div class="progress-track"><span style="width:${progress}%"></span></div>
              <span class="practice-score">已答对 ${correctCount} 题</span>
            </div>

            ${q.material ? `<div class="question-material"><span class="question-material-title">资料材料</span>${escapeHtml(q.material)}</div>` : ''}

            <div class="question-source">
              <span class="source-chip">${escapeHtml(q.type)}</span>
              <span>${escapeHtml(q.paper)} · 第 ${q.number} 题</span>
            </div>
            <div class="question-stem">${escapeHtml(q.stem)}</div>
            <div class="option-list">${optionsHtml}</div>
            ${feedbackHtml}

            <div class="question-actions">
              <button type="button" class="btn btn-ghost" data-action="prev-question" ${state.index === 0 ? 'disabled' : ''}>${icon('i-arrow-left')}上一题</button>
              ${state.submitted
                ? `<button type="button" class="btn btn-primary btn-next" data-action="next-question">${state.index === total - 1 ? '查看结果' : '下一题'}${icon(state.index === total - 1 ? 'i-chart' : 'i-arrow-right')}</button>`
                : `<button type="button" class="btn btn-primary btn-next" data-action="submit-answer" ${state.selectedOption ? '' : 'disabled'}>提交答案</button>`
              }
            </div>
          </section>

          <aside class="practice-aside">
            <div class="aside-card">
              <div class="aside-head">
                <strong>本组练习</strong>
                <button type="button" class="aside-quit" data-action="back-topics">退出</button>
              </div>
              <div class="answer-dots">${dotsHtml}</div>
              <div class="aside-stats">
                <div class="aside-stat"><span>题数</span><b>${total}</b></div>
                <div class="aside-stat"><span>已答</span><b>${answered.length}</b></div>
                <div class="aside-stat"><span>正确率</span><b>${accuracy}</b></div>
              </div>
              <div class="aside-goal">
                <b>本组目标</b>
                先准确判断题型，再回到原文或定义中核对关键词。做完后统一看解析与正确率。
              </div>
            </div>
            <div class="tip-card">
              <strong>${icon('i-sparkles')}原型说明</strong>
              <p>${escapeHtml(DATA.paperNote)}</p>
            </div>
          </aside>
        </div>
      </div>
    </main>`;
  }

  function renderResultView() {
    const topic = state.selectedTopic;
    if (!topic) return '';
    const total = state.questions.length;
    const correctCount = state.answers.filter(a => a && a.correct).length;
    const wrongCount = total - correctCount;
    const accuracy = total ? Math.round((correctCount / total) * 100) : 0;
    const title = accuracy === 100 ? '漂亮，这一组全部拿下。' : accuracy >= 60 ? '节奏不错，再补上最后几个盲点。' : '先从解析里把这一组吃透。';
    const desc = accuracy === 100 ? '判断和解析都跟上了，可以换一个专题继续练。' : '错题并不可怕，关键是看清每个选项为什么对、为什么错。';
    const rows = state.questions.map((q, i) => {
      const answer = state.answers[i];
      const ok = answer && answer.correct;
      const firstLine = String(q.stem).split('\n')[0].slice(0, 76);
      return `<div class="review-row ${ok ? 'is-correct' : 'is-wrong'}">
        <span class="review-index">${i + 1}</span>
        <div class="review-copy">
          <strong>${escapeHtml(firstLine)}</strong>
          <span>${escapeHtml(q.type)} · 你的答案 ${answer ? answer.selected : '未作答'}${ok ? '' : ` · 正确答案 ${q.answer}`}</span>
        </div>
        <span class="review-status">${ok ? '正确' : '需复盘'}</span>
      </div>`;
    }).join('');

    return `
    <main class="result-view page-enter">
      <div class="result-shell">
        <div class="result-card">
          <div class="result-top">
            <div class="result-emblem">${icon('i-chart')}</div>
            <h1>${title}</h1>
            <p>${desc}</p>
            <div class="result-stats">
              <div class="result-stat"><span>正确率</span><b>${accuracy}%</b></div>
              <div class="result-stat"><span>答对题数</span><b>${correctCount} / ${total}</b></div>
              <div class="result-stat"><span>练习用时</span><b>${formatTime(state.elapsed)}</b></div>
            </div>
          </div>
          <div class="result-body">
            <div class="result-body-head">
              <strong>本次练习回顾</strong>
              <span>${escapeHtml(topic.name)} · 共 ${total} 题</span>
            </div>
            <div class="result-review">${rows}</div>
            <div class="result-actions">
              ${wrongCount > 0 ? `<button type="button" class="btn btn-soft" data-action="review-wrong">${icon('i-refresh')}回看错题</button>` : ''}
              <button type="button" class="btn btn-ghost" data-action="retry-practice">${icon('i-refresh')}再练一组</button>
              <button type="button" class="btn btn-primary" data-action="back-topics">返回专项专题${icon('i-arrow-right')}</button>
            </div>
          </div>
        </div>
      </div>
    </main>`;
  }
  function syncDesktopMenus() {
    document.querySelectorAll('.nav-dropdown').forEach(el => {
      el.classList.toggle('is-open', el.dataset.menu === state.navOpen);
    });
  }

  function hideTip() {
    state.showTip = false;
    const tip = document.querySelector('.prototype-tip');
    if (tip) tip.remove();
  }

  function renderApp(preserveScroll) {
    const y = window.scrollY;
    let viewHtml = '';
    if (state.view === 'home') viewHtml = renderHomeView();
    else if (state.view === 'topics') viewHtml = renderTopicsView();
    else if (state.view === 'practice') viewHtml = renderPracticeView();
    else if (state.view === 'result') viewHtml = renderResultView();
    app.innerHTML = renderNavbar() + viewHtml;
    bindDropdownHover();
    if (preserveScroll) {
      window.scrollTo(0, y);
    }
  }

  function bindDropdownHover() {
    document.querySelectorAll('.nav-dropdown').forEach(el => {
      el.addEventListener('mouseenter', () => {
        if (state.mobileOpen) return;
        state.navOpen = el.dataset.menu;
        syncDesktopMenus();
      });
      el.addEventListener('mouseleave', () => {
        if (state.navOpen === el.dataset.menu) {
          state.navOpen = '';
          syncDesktopMenus();
        }
      });
    });
  }

  function openTopics(options) {
    const opts = options || {};
    stopTimer();
    state.view = 'topics';
    state.navOpen = '';
    state.mobileOpen = false;
    state.showTip = false;
    updateHash('#topics');
    renderApp();
    window.scrollTo(0, 0);
    if (opts.scrollToBrowser) {
      setTimeout(() => {
        const browser = document.getElementById('topicBrowser');
        if (browser) browser.scrollIntoView({ behavior: 'smooth', block: 'start' });
      }, 120);
    }
  }

  function goHome() {
    stopTimer();
    state.view = 'home';
    state.navOpen = '';
    state.mobileOpen = false;
    state.showTip = false;
    updateHash('#home');
    renderApp();
    window.scrollTo(0, 0);
  }

  function preparePractice(topicId) {
    const topic = topicMap[topicId] || topicMap['logic-judge'];
    if (!topic) return null;
    const bank = DATA.questionBank[topic.module] || [];
    const questions = bank.slice().sort((a, b) => {
      const aExact = a.type === topic.name ? 0 : 1;
      const bExact = b.type === topic.name ? 0 : 1;
      return aExact - bExact;
    });
    state.selectedTopic = topic;
    state.questions = questions;
    state.index = 0;
    state.selectedOption = null;
    state.submitted = false;
    state.answers = new Array(questions.length).fill(null);
    state.elapsed = 0;
    state.finished = false;
    state.view = 'practice';
    state.navOpen = '';
    state.mobileOpen = false;
    state.showTip = false;
    return topic;
  }

  function openPractice(topicId) {
    stopTimer();
    const topic = preparePractice(topicId);
    if (!topic) return;
    updateHash('#practice');
    renderApp();
    window.scrollTo(0, 0);
    startTimer(true);
  }

  function restoreCurrentAnswer() {
    const existing = state.answers[state.index];
    state.selectedOption = existing ? existing.selected : null;
    state.submitted = !!existing;
  }

  function selectOption(option) {
    if (state.submitted) return;
    state.selectedOption = option;
    renderApp(true);
  }

  function submitAnswer() {
    if (state.submitted) return;
    if (!state.selectedOption) {
      showToast('请先选择一个选项');
      return;
    }
    const q = state.questions[state.index];
    const correct = state.selectedOption === q.answer;
    state.answers[state.index] = { selected: state.selectedOption, correct: correct };
    state.submitted = true;
    renderApp(true);
  }

  function goNextQuestion() {
    if (!state.submitted) return;
    if (state.index < state.questions.length - 1) {
      state.index += 1;
      restoreCurrentAnswer();
      renderApp(true);
      return;
    }
    finishPractice();
  }

  function goPrevQuestion() {
    if (state.index <= 0) return;
    state.index -= 1;
    restoreCurrentAnswer();
    renderApp(true);
  }

  function finishPractice() {
    stopTimer();
    const topic = state.selectedTopic;
    if (topic && !state.finished) {
      topic.done = Math.min(topic.count, topic.done + state.questions.length);
    }
    state.finished = true;
    state.view = 'result';
    updateHash('#result');
    renderApp();
    window.scrollTo(0, 0);
  }

  function reviewWrong() {
    const firstWrong = state.answers.findIndex(a => a && !a.correct);
    if (firstWrong < 0) return;
    state.index = firstWrong;
    state.view = 'practice';
    restoreCurrentAnswer();
    updateHash('#practice');
    renderApp();
    window.scrollTo(0, 0);
    startTimer(false);
  }

  function handleAction(action, el, event) {
    if (!action) return;
    switch (action) {
      case 'go-home':
        goHome();
        break;
      case 'open-topics':
        openTopics();
        break;
      case 'toggle-menu': {
        const name = el.dataset.menu;
        const insideDropdown = !!el.closest('.nav-dropdown');
        if (insideDropdown && state.navOpen === name) {
          state.navOpen = '';
        } else {
          state.navOpen = name;
        }
        hideTip();
        syncDesktopMenus();
        event.stopPropagation();
        break;
      }
      case 'placeholder-nav':
        state.navOpen = '';
        syncDesktopMenus();
        showToast('原型聚焦「行测 → 专项专题」流程，其余入口仅保留原站位置。');
        break;
      case 'placeholder-xingce':
        state.navOpen = '';
        state.mobileOpen = false;
        renderApp(true);
        showToast('「模块知识」和「往年真题」为原有入口，本原型新增的是「专项专题」。');
        break;
      case 'placeholder-ui':
        showToast('该功能不在本次原型范围内。');
        break;
      case 'open-mobile':
        state.mobileOpen = true;
        renderApp(true);
        break;
      case 'close-mobile':
        if (event.target.closest('.mobile-nav-sheet')) break;
        state.mobileOpen = false;
        renderApp(true);
        break;
      case 'toggle-mobile-xingce':
        state.mobileXingceOpen = !state.mobileXingceOpen;
        renderApp(true);
        break;
      case 'filter-module': {
        state.activeModule = el.dataset.moduleId || 'all';
        document.querySelectorAll('.module-tab').forEach(btn => {
          btn.classList.toggle('is-active', btn.dataset.moduleId === state.activeModule);
        });
        updateTopicList();
        break;
      }
      case 'scroll-topics': {
        const browser = document.getElementById('topicBrowser');
        if (browser) browser.scrollIntoView({ behavior: 'smooth', block: 'start' });
        break;
      }
      case 'open-practice':
        openPractice(el.dataset.topicId);
        break;
      case 'select-option':
        selectOption(el.dataset.option);
        break;
      case 'submit-answer':
        submitAnswer();
        break;
      case 'next-question':
        goNextQuestion();
        break;
      case 'prev-question':
        goPrevQuestion();
        break;
      case 'back-topics':
        openTopics();
        break;
      case 'retry-practice':
        if (state.selectedTopic) openPractice(state.selectedTopic.id);
        break;
      case 'review-wrong':
        reviewWrong();
        break;
      default:
        break;
    }
  }

  function handleAppClick(event) {
    const actionEl = event.target.closest('[data-action]');
    if (actionEl) {
      handleAction(actionEl.dataset.action, actionEl, event);
    }
    if (!event.target.closest('.nav-dropdown') && !(actionEl && actionEl.dataset.action === 'toggle-menu')) {
      if (state.navOpen && !state.mobileOpen) {
        state.navOpen = '';
        syncDesktopMenus();
      }
    }
  }

  function handleAppInput(event) {
    if (event.target && event.target.id === 'topicSearch') {
      state.search = event.target.value;
      updateTopicList();
    }
  }

  function handleAppChange(event) {
    if (event.target && event.target.id === 'topicSort') {
      state.sort = event.target.value;
      updateTopicList();
    }
  }

  function init() {
    app.addEventListener('click', handleAppClick);
    app.addEventListener('input', handleAppInput);
    app.addEventListener('change', handleAppChange);
    document.addEventListener('keydown', event => {
      if (event.key !== 'Escape') return;
      if (state.mobileOpen) {
        state.mobileOpen = false;
        renderApp(true);
      } else if (state.navOpen) {
        state.navOpen = '';
        syncDesktopMenus();
      }
    });

    const hash = window.location.hash;
    if (hash === '#topics') {
      state.view = 'topics';
      state.navOpen = '';
      state.showTip = false;
      renderApp();
    } else if (hash === '#practice') {
      preparePractice('logic-judge');
      renderApp();
      startTimer(true);
    } else if (hash === '#home') {
      state.view = 'home';
      state.navOpen = '';
      state.showTip = false;
      renderApp();
    } else {
      state.view = 'home';
      state.navOpen = 'xingce';
      state.showTip = true;
      renderApp();
    }
  }

  init();
})();


