(function () {
  'use strict';

  const DATA = window.XINGCE_LIBRARY;
  const app = document.getElementById('app');
  const toastEl = document.getElementById('toast');
  const moduleMap = Object.fromEntries(DATA.modules.map(m => [m.id, m]));
  const topicMap = Object.fromEntries(DATA.topics.map(t => [t.id, t]));
  const totalSampleQuestions = Object.values(DATA.questionBank).reduce((sum, list) => sum + list.length, 0);

  const state = {
    view: 'library',
    navOpen: 'xingce',
    mobileOpen: false,
    mobileXingceOpen: true,
    search: '',
    selectedTopicId: null,
    topicSearch: '',
    topicYear: 'all',
    answersExpanded: false
  };

  const icon = (name, cls) => `<svg class="icon${cls ? ' ' + cls : ''}" aria-hidden="true"><use href="#${name}"></use></svg>`;
  const escapeHtml = value => String(value == null ? '' : value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
  const stripHtml = value => String(value || '')
    .replace(/<img\b[^>]*>/gi, ' ')
    .replace(/<[^>]+>/g, ' ')
    .replace(/&nbsp;/g, ' ')
    .replace(/&[a-z#0-9]+;/gi, ' ')
    .replace(/\s+/g, ' ')
    .trim();
  const truncate = (value, length) => {
    const text = String(value || '');
    return text.length > length ? text.slice(0, length) + '…' : text;
  };
  const formatNumber = n => Number(n).toLocaleString('zh-CN');

  let toastTimer = null;
  function showToast(message) {
    if (!toastEl) return;
    toastEl.textContent = message;
    toastEl.classList.add('is-show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toastEl.classList.remove('is-show'), 2600);
  }

  function navItem(label, iconName, action, active) {
    return `<button type="button" class="nav-link${active ? ' is-active' : ''}" data-action="${action}">
      ${icon(iconName)}<span>${label}</span>
    </button>`;
  }

  function renderNavbar() {
    return `
    <header class="navbar">
      <div class="navbar-inner">
        <button type="button" class="nav-left" data-action="go-home" aria-label="返回专项专题题库">
          <span class="logo-icon">${icon('i-cloud')}</span>
          <span class="logo-text">阿胜の博客</span>
        </button>

        <nav class="nav-center" aria-label="主导航">
          <div class="nav-dropdown" data-menu="tech">
            <button type="button" class="nav-link nav-trigger" data-action="toggle-menu" data-menu="tech" aria-haspopup="true" aria-expanded="false">
              ${icon('i-code')}<span>技术</span>${icon('i-chevron-down', 'caret')}
            </button>
            <div class="dropdown-panel">
              <button type="button" class="dropdown-item" data-action="placeholder-nav">${icon('i-files', 'item-icon')}<span>全部技术文章</span>${icon('i-arrow-up-right', 'row-arrow')}</button>
              <button type="button" class="dropdown-item" data-action="placeholder-nav">${icon('i-code', 'item-icon')}<span>前端笔记</span>${icon('i-arrow-up-right', 'row-arrow')}</button>
              <button type="button" class="dropdown-item" data-action="placeholder-nav">${icon('i-code', 'item-icon')}<span>后端实践</span>${icon('i-arrow-up-right', 'row-arrow')}</button>
            </div>
          </div>

          <div class="nav-dropdown${state.navOpen === 'xingce' ? ' is-open' : ''}" data-menu="xingce">
            <button type="button" class="nav-link nav-trigger is-active" data-action="toggle-menu" data-menu="xingce" aria-haspopup="true" aria-expanded="${state.navOpen === 'xingce' ? 'true' : 'false'}">
              ${icon('i-exam')}<span>行测</span>${icon('i-chevron-down', 'caret')}
            </button>
            <div class="dropdown-panel dropdown-panel-xingce">
              <button type="button" class="dropdown-item" data-action="placeholder-xingce">${icon('i-book', 'item-icon')}<span>模块知识</span>${icon('i-arrow-up-right', 'row-arrow')}</button>
              <button type="button" class="dropdown-item" data-action="placeholder-xingce">${icon('i-files', 'item-icon')}<span>往年真题</span>${icon('i-arrow-up-right', 'row-arrow')}</button>
              <div class="dropdown-divider"></div>
              <button type="button" class="dropdown-item dropdown-item-featured" data-action="open-library">
                <span class="item-icon-wrap">${icon('i-archive', 'item-icon')}</span>
                <span class="item-copy"><strong>专项专题</strong><small>按考点查阅真题资料</small></span>
                <span class="new-badge">NEW</span>
              </button>
              <div class="dropdown-foot">已收录 72 套真题 · 8,418 题</div>
            </div>
          </div>

          ${navItem('生活', 'i-coffee', 'placeholder-nav', false)}

          <div class="nav-dropdown" data-menu="shenlun">
            <button type="button" class="nav-link nav-trigger" data-action="toggle-menu" data-menu="shenlun" aria-haspopup="true" aria-expanded="false">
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
          <button type="button" class="is-featured" data-action="open-library">专项专题<span class="new-badge">NEW</span></button>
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

  function renderHeroArt() {
    return `
    <div class="lib-hero-art" aria-hidden="true">
      <div class="lib-index-card">
        <div class="lib-index-kicker">专题资料索引 · 2025–2026</div>
        <div class="lib-index-title">行测知识地图</div>
        <div class="lib-index-list">
          ${DATA.modules.map(m => `<div class="lib-index-row"><span class="lib-index-dot" style="background:${m.accent}"></span><span>${m.name}</span><b>${formatNumber(m.total)}</b></div>`).join('')}
        </div>
        <div class="lib-index-foot">6 大模块 · 22 个专题 · 8,418 道真题</div>
      </div>
      <div class="lib-float-card lib-float-top">
        <span>专题归档</span>
        <strong>22</strong>
        <small>按考点持续整理</small>
      </div>
      <div class="lib-float-card lib-float-bottom">
        <span>资料字段</span>
        <strong>原卷 · 解析</strong>
        <small>保留年份 / 地区 / qid</small>
      </div>
    </div>`;
  }

  function renderLibraryLanding() {
    return `
    <main class="lib-landing page-enter">
      <section class="lib-hero">
        <div class="lib-hero-copy">
          <span class="eyebrow">行测 · 专项资料库</span>
          <h1>行测<span class="lib-title-gradient">专项题库</span></h1>
          <p class="lib-hero-lead">把 72 套行测真题按考点重新归档。选择一个专题，就可以像翻资料一样查看原题、选项、答案与官方解析。</p>

          <div class="lib-hero-search">
            ${icon('i-search')}
            <input id="librarySearch" data-input="library-search" type="search" autocomplete="off" placeholder="搜索专题、考点或题目关键词，如：增长、图形推理" value="${escapeHtml(state.search)}" aria-label="搜索专项专题">
            <button type="button" class="lib-search-clear${state.search ? ' is-visible' : ''}" data-action="clear-library-search" aria-label="清空搜索">${icon('i-x')}</button>
          </div>

          <div class="lib-hero-stats">
            <div class="lib-stat"><strong>72</strong><span>套真题</span></div>
            <div class="lib-stat"><strong>8,418</strong><span>道题目</span></div>
            <div class="lib-stat"><strong>6</strong><span>大模块</span></div>
            <div class="lib-stat"><strong>22</strong><span>个专题</span></div>
          </div>

          <div class="lib-hero-actions">
            <button type="button" class="btn btn-primary" data-action="jump-module" data-module="verbal">从高频专题开始${icon('i-arrow-right')}</button>
            <button type="button" class="btn btn-ghost" data-action="scroll-guide">${icon('i-info')}资料库说明</button>
          </div>
        </div>
        ${renderHeroArt()}
      </section>

      <section class="lib-feature-strip" id="libraryGuide">
        <div class="lib-feature">
          <span class="lib-feature-icon">${icon('i-archive')}</span>
          <div><h2>按考点归档</h2><p>6 大模块、22 个专项专题，一眼找到想查的题型。</p></div>
        </div>
        <div class="lib-feature">
          <span class="lib-feature-icon">${icon('i-files')}</span>
          <div><h2>保留原卷出处</h2><p>每道题保留年份、地区、试卷、题号与原始 qid。</p></div>
        </div>
        <div class="lib-feature">
          <span class="lib-feature-icon">${icon('i-eye')}</span>
          <div><h2>答案与解析折叠</h2><p>先看题目和材料，需要时再展开答案与官方解析。</p></div>
        </div>
      </section>

      <section class="lib-library-shell">
        <div class="lib-layout">
          ${renderLibraryAside()}
          <section class="lib-content">
            <div class="lib-main-head">
              <div>
                <span class="lib-section-kicker">专题目录</span>
                <h2>按模块浏览</h2>
                <p>选择任意专题进入题目列表，支持关键词与年份筛选。</p>
              </div>
              <div class="lib-result-count" id="libraryCount">${getLibraryCountHtml()}</div>
            </div>
            <div id="libraryResults">${renderLibrarySections()}</div>
          </section>
        </div>
      </section>
    </main>`;
  }

  function renderLibraryAside() {
    return `
    <aside class="lib-aside">
      <div class="lib-aside-card">
        <div class="lib-aside-title">${icon('i-list')}知识目录</div>
        <button type="button" class="lib-module-link" data-action="jump-module" data-module="all">
          <span class="lib-module-dot lib-module-dot-all"></span>
          <span>全部专题</span>
          <b>22</b>
        </button>
        ${DATA.modules.map(m => `<button type="button" class="lib-module-link" data-action="jump-module" data-module="${m.id}">
          <span class="lib-module-dot" style="background:${m.accent}"></span>
          <span>${m.name}</span>
          <b>${formatNumber(m.total)}</b>
        </button>`).join('')}
        <div class="lib-aside-divider"></div>
        <div class="lib-aside-note">
          <strong>资料说明</strong>
          <p>同题保留原卷、年份、地区与 qid。当前原型每个专题节选 2 道真题，正式版将接入全部 8,418 道题。</p>
        </div>
      </div>
    </aside>`;
  }

  function getFilteredTopics() {
    const keyword = state.search.trim().toLowerCase();
    if (!keyword) return DATA.topics.slice();
    return DATA.topics.filter(topic => {
      const module = moduleMap[topic.module];
      const qs = DATA.questionBank[topic.id] || [];
      const questionText = qs.map(q => [q.region, q.paper, q.type, q.plain].join(' ')).join(' ');
      return [topic.name, topic.desc, topic.tags.join(' '), module.name, questionText].join(' ').toLowerCase().includes(keyword);
    });
  }

  function getLibraryCountHtml() {
    const keyword = state.search.trim();
    if (!keyword) return `共 <b>${DATA.topics.length}</b> 个专题`;
    return `找到 <b>${getFilteredTopics().length}</b> 个专题`;
  }

  function findMatchedQuestion(topicId, keyword) {
    if (!keyword) return null;
    const k = keyword.toLowerCase();
    return (DATA.questionBank[topicId] || []).find(q => [q.region, q.paper, q.type, q.plain].join(' ').toLowerCase().includes(k)) || null;
  }

  function renderLibrarySections() {
    const keyword = state.search.trim();
    const filtered = getFilteredTopics();
    if (keyword && !filtered.length) {
      return `<div class="lib-empty">
        <span class="lib-empty-icon">${icon('i-search')}</span>
        <h3>没有找到匹配的专题或题目</h3>
        <p>试试“片段阅读”“增长”“图形推理”等关键词，或者清空搜索重新浏览。</p>
        <button type="button" class="btn btn-ghost" data-action="clear-library-search">清空搜索</button>
      </div>`;
    }

    let order = 0;
    return DATA.modules.map(module => {
      const list = filtered.filter(t => t.module === module.id);
      if (!list.length) return '';
      return `<section class="lib-module-section" id="module-${module.id}" data-module="${module.id}" style="--accent:${module.accent};--tint:${module.tint}">
        <header class="lib-module-head">
          <span class="lib-module-icon">${icon(module.icon)}</span>
          <div class="lib-module-heading">
            <div class="lib-module-title-line"><h2>${module.name}</h2><span>${list.length} 个专题</span></div>
            <p>${module.desc}</p>
          </div>
          <div class="lib-module-total"><span>收录题量</span><strong>${formatNumber(module.total)}</strong></div>
        </header>
        <div class="lib-topic-grid">
          ${list.map(topic => renderTopicCard(topic, module, order++, keyword)).join('')}
        </div>
      </section>`;
    }).join('');
  }

  function renderTopicCard(topic, module, index, keyword) {
    const matchedQuestion = findMatchedQuestion(topic.id, keyword);
    const hitHtml = matchedQuestion
      ? `<div class="lib-search-hit"><span>命中题目</span>${escapeHtml(truncate(stripHtml(matchedQuestion.stem), 58))}</div>`
      : '';
    return `<article class="lib-topic-card" role="button" tabindex="0" data-action="open-topic" data-topic-id="${topic.id}" style="--accent:${module.accent};--tint:${module.tint};animation-delay:${Math.min(index * 26, 220)}ms" aria-label="查阅${topic.name}专题">
      <div class="lib-topic-top">
        <span class="lib-topic-category">${icon(module.icon)}${module.name}</span>
        <span class="lib-topic-count">${formatNumber(topic.count)} 题</span>
      </div>
      <div class="lib-topic-body">
        <h3>${topic.name}</h3>
        <p>${topic.desc}</p>
        ${hitHtml}
        <div class="lib-tags">${topic.tags.map(tag => `<span>${tag}</span>`).join('')}</div>
      </div>
      <div class="lib-topic-foot">
        <span>2025–2026 真题</span>
        <span class="lib-read-link">查阅题目${icon('i-arrow-right')}</span>
      </div>
    </article>`;
  }

  function renderTopicPage(topicId) {
    const topic = topicMap[topicId];
    if (!topic) return renderLibraryLanding();
    const module = moduleMap[topic.module];
    const qs = DATA.questionBank[topic.id] || [];
    const years = [...new Set(qs.map(q => q.year).filter(Boolean))].sort((a, b) => String(b).localeCompare(String(a)));
    const siblings = DATA.topics.filter(t => t.module === topic.module);

    return `
    <main class="lib-topic-page page-enter">
      <section class="lib-topic-hero" style="--accent:${module.accent};--tint:${module.tint}">
        <div class="lib-topic-hero-inner">
          <nav class="lib-breadcrumb" aria-label="面包屑">
            <button type="button" data-action="go-library">专项专题</button>
            <span>/</span>
            <span>${module.name}</span>
            <span>/</span>
            <strong>${topic.name}</strong>
          </nav>
          <div class="lib-topic-heading">
            <div class="lib-topic-copy">
              <span class="lib-topic-module-chip">${icon(module.icon)}${module.name}</span>
              <h1>${topic.name}</h1>
              <p>${topic.desc}</p>
              <div class="lib-tags lib-tags-topic">${topic.tags.map(tag => `<span>${tag}</span>`).join('')}</div>
            </div>
            <div class="lib-topic-metrics">
              <div class="lib-metric"><span>收录题量</span><strong>${formatNumber(topic.count)}</strong><small>道真题</small></div>
              <div class="lib-metric"><span>真题年份</span><strong>2025–2026</strong><small>72 套原卷</small></div>
              <div class="lib-metric"><span>资料内容</span><strong>原题 + 解析</strong><small>保留 qid 与出处</small></div>
            </div>
          </div>
        </div>
      </section>

      <section class="lib-topic-layout">
        <div class="lib-question-panel">
          <div class="lib-topic-toolbar">
            <div class="lib-toolbar-search">
              ${icon('i-search')}
              <input id="topicSearchInput" data-input="topic-search" type="search" autocomplete="off" placeholder="在本专题题目中搜索" value="${escapeHtml(state.topicSearch)}" aria-label="搜索本专题题目">
              <button type="button" class="lib-topic-search-clear${state.topicSearch ? ' is-visible' : ''}" data-action="clear-topic-search" aria-label="清空题目搜索">${icon('i-x')}</button>
            </div>
            <label class="lib-year-filter"><span>年份</span>
              <select data-change="topic-year">
                <option value="all"${state.topicYear === 'all' ? ' selected' : ''}>全部年份</option>
                ${years.map(y => `<option value="${y}"${state.topicYear === y ? ' selected' : ''}>${y} 年</option>`).join('')}
              </select>
            </label>
            <button type="button" class="lib-btn lib-btn-soft" data-action="toggle-answers">${icon('i-eye')}<span>展开全部解析</span></button>
          </div>

          <div class="lib-proto-note">${icon('i-info')}<span>原型展示：本专题节选了 ${qs.length} 道真题，正式版会按当前筛选加载该专题全部 ${formatNumber(topic.count)} 道题目。</span></div>
          <div class="lib-result-summary" id="topicResultSummary">${renderTopicSummary(topic.id)}</div>
          <div id="topicQuestions" class="lib-question-list">${renderTopicQuestionList(topic.id)}</div>
        </div>

        <aside class="lib-topic-aside">
          <div class="lib-aside-card">
            <div class="lib-aside-title">${icon('i-files')}${module.name}专题</div>
            <div class="lib-aside-topic-list">
              ${siblings.map(t => `<button type="button" class="lib-aside-topic${t.id === topic.id ? ' is-active' : ''}" data-action="open-topic" data-topic-id="${t.id}">
                <span>${t.name}</span><b>${formatNumber(t.count)}</b>
              </button>`).join('')}
            </div>
          </div>
          <div class="lib-aside-card">
            <div class="lib-aside-title">${icon('i-info')}资料说明</div>
            <ul class="lib-aside-note-list">
              <li>按考点专题聚合，不改变原题内容。</li>
              <li>保留年份、地区、试卷、题号与 qid。</li>
              <li>答案和官方解析默认折叠，按需展开。</li>
            </ul>
          </div>
        </aside>
      </section>
    </main>`;
  }

  function getFilteredTopicQuestions(topicId) {
    const keyword = state.topicSearch.trim().toLowerCase();
    const questions = DATA.questionBank[topicId] || [];
    return questions.filter(q => {
      const yearOk = state.topicYear === 'all' || q.year === state.topicYear;
      const haystack = [q.region, q.paper, q.type, q.plain, q.qid].join(' ').toLowerCase();
      return yearOk && (!keyword || haystack.includes(keyword));
    });
  }

  function renderTopicSummary(topicId) {
    const topic = topicMap[topicId];
    const all = DATA.questionBank[topicId] || [];
    const list = getFilteredTopicQuestions(topicId);
    return `<span>当前显示 <b>${list.length}</b> 道</span><i></i><span>原型节选 ${all.length} 道 · 正式版收录 ${formatNumber(topic.count)} 道</span>`;
  }

  function renderTopicQuestionList(topicId) {
    const all = DATA.questionBank[topicId] || [];
    const list = getFilteredTopicQuestions(topicId);
    if (!list.length) {
      return `<div class="lib-empty">
        <span class="lib-empty-icon">${icon('i-search')}</span>
        <h3>没有找到符合条件的题目</h3>
        <p>试试清空关键词，或者切换为全部年份。</p>
        <button type="button" class="btn btn-ghost" data-action="reset-topic-filter">重置筛选</button>
      </div>`;
    }
    return list.map(q => renderQuestionCard(q, all.findIndex(item => item.id === q.id))).join('');
  }

  function renderQuestionCard(q, index) {
    const materialImages = (q.material.match(/<img\b/gi) || []).length;
    const materialMeta = materialImages ? `${materialImages} 张图表` : '文字材料';
    const materialHtml = q.material ? `<details class="lib-material" open>
      <summary>${icon('i-files')}<span>配套材料</span><small>${materialMeta}</small>${icon('i-chevron-down', 'lib-summary-caret')}</summary>
      <div class="lib-material-body lib-rich">${q.material}</div>
    </details>` : '';
    const answerOpen = state.answersExpanded ? ' open' : '';
    const optionsHtml = ['A', 'B', 'C', 'D'].map(key => `<div class="lib-option">
      <span class="lib-option-letter">${key}</span>
      <div class="lib-option-text lib-rich">${q.options[key] || ''}</div>
    </div>`).join('');

    return `<article class="lib-question-card" id="sample-${q.id}" data-question-id="${q.id}">
      <header class="lib-question-top">
        <div class="lib-question-number"><small>节选</small><strong>${String((index < 0 ? 0 : index) + 1).padStart(2, '0')}</strong></div>
        <div class="lib-question-heading">
          <div class="lib-question-meta">
            <span class="lib-q-chip">${escapeHtml(q.year)}</span>
            <span class="lib-q-chip lib-q-chip-region">${escapeHtml(q.region)}</span>
            <span class="lib-q-chip lib-q-chip-type">${escapeHtml(q.type)}</span>
          </div>
          <div class="lib-source-paper">${escapeHtml(q.paper)}</div>
        </div>
        <span class="lib-qid">qid ${escapeHtml(q.qid)}</span>
      </header>

      ${materialHtml}

      <div class="lib-question-stem lib-rich">${q.stem}</div>
      <div class="lib-options">${optionsHtml}</div>

      <details class="lib-answer"${answerOpen}>
        <summary>
          <span class="lib-answer-summary-main">${icon('i-eye')}<span>查看答案与解析</span></span>
          <span class="lib-answer-summary-tip">点击展开</span>
          ${icon('i-chevron-down', 'lib-summary-caret')}
        </summary>
        <div class="lib-answer-body">
          <div class="lib-answer-row"><span>正确答案</span><b>${escapeHtml(q.answer)}</b></div>
          <div class="lib-analysis">
            <span class="lib-analysis-label">官方解析</span>
            <div class="lib-rich">${q.explanation || '<p>暂无解析</p>'}</div>
          </div>
        </div>
      </details>

      <footer class="lib-question-source">
        <span>${icon('i-files')}原题号：第 ${q.number} 题</span>
        <span>来源：${escapeHtml(q.paper)}</span>
      </footer>
    </article>`;
  }

  function syncAnswerToggleButton() {
    const button = document.querySelector('[data-action="toggle-answers"]');
    if (!button) return;
    const answers = [...document.querySelectorAll('.lib-answer')];
    const allOpen = answers.length > 0 && answers.every(detail => detail.open);
    state.answersExpanded = allOpen;
    button.classList.toggle('is-active', allOpen);
    button.innerHTML = `${icon(allOpen ? 'i-chevron-down' : 'i-eye')}<span>${allOpen ? '收起全部解析' : '展开全部解析'}</span>`;
    button.setAttribute('aria-expanded', allOpen ? 'true' : 'false');
  }

  function updateLibraryResults() {
    const results = document.getElementById('libraryResults');
    const count = document.getElementById('libraryCount');
    if (!results || !count) return;
    results.innerHTML = renderLibrarySections();
    count.innerHTML = getLibraryCountHtml();
    const clearButton = document.querySelector('.lib-hero-search [data-action="clear-library-search"]');
    if (clearButton) clearButton.classList.toggle('is-visible', Boolean(state.search));
    updateSidebarSpy();
  }

  function updateTopicResults() {
    const results = document.getElementById('topicQuestions');
    const summary = document.getElementById('topicResultSummary');
    if (!results || !summary || !state.selectedTopicId) return;
    results.innerHTML = renderTopicQuestionList(state.selectedTopicId);
    summary.innerHTML = renderTopicSummary(state.selectedTopicId);
    const clearButton = document.querySelector('[data-action="clear-topic-search"]');
    if (clearButton) clearButton.classList.toggle('is-visible', Boolean(state.topicSearch));
    syncAnswerToggleButton();
  }

  function updateSidebarSpy() {
    const links = [...document.querySelectorAll('.lib-module-link')];
    if (!links.length) return;
    const sections = [...document.querySelectorAll('.lib-module-section')];
    if (!sections.length) {
      links.forEach(link => link.classList.toggle('is-active', link.dataset.module === 'all'));
      return;
    }
    let active = '';
    for (const section of sections) {
      if (section.getBoundingClientRect().top <= 128) active = section.dataset.module;
    }
    links.forEach(link => link.classList.toggle('is-active', link.dataset.module === (active || 'all')));
  }

  function closeDropdownMenus() {
    state.navOpen = null;
    document.querySelectorAll('.nav-dropdown').forEach(dropdown => {
      dropdown.classList.remove('is-open');
      const trigger = dropdown.querySelector('.nav-trigger');
      if (trigger) {
        trigger.classList.remove('is-active');
        trigger.setAttribute('aria-expanded', 'false');
      }
    });
  }

  function setHash(hash) {
    try {
      history.replaceState(null, '', hash);
    } catch (error) {
      // file:// 环境下部分浏览器不允许修改历史记录，忽略即可。
    }
  }

  function resetTopicState() {
    state.topicSearch = '';
    state.topicYear = 'all';
    state.answersExpanded = false;
  }

  function renderPreserveScroll() {
    const scrollY = window.scrollY;
    render();
    window.scrollTo(0, scrollY);
  }

  function openTopic(topicId) {
    if (!topicMap[topicId]) return;
    state.view = 'topic';
    state.selectedTopicId = topicId;
    state.mobileOpen = false;
    resetTopicState();
    closeDropdownMenus();
    setHash('#topic=' + encodeURIComponent(topicId));
    render();
    window.scrollTo(0, 0);
  }

  function goLibrary() {
    state.view = 'library';
    state.selectedTopicId = null;
    state.mobileOpen = false;
    closeDropdownMenus();
    setHash('#library');
    render();
    window.scrollTo(0, 0);
  }

  function jumpToModule(moduleId) {
    const hadSearch = Boolean(state.search);
    if (hadSearch) {
      state.search = '';
      const input = document.getElementById('librarySearch');
      if (input) input.value = '';
      updateLibraryResults();
    }
    const run = () => {
      if (moduleId === 'all') {
        const shell = document.querySelector('.lib-library-shell');
        if (shell) window.scrollTo({ top: shell.offsetTop - 82, behavior: 'smooth' });
        return;
      }
      const section = document.getElementById('module-' + moduleId);
      if (section) section.scrollIntoView({ behavior: 'smooth', block: 'start' });
    };
    if (hadSearch) requestAnimationFrame(() => requestAnimationFrame(run));
    else run();
  }

  function handlePlaceholder(message) {
    const wasMobile = state.mobileOpen;
    closeDropdownMenus();
    if (wasMobile) {
      state.mobileOpen = false;
      renderPreserveScroll();
    }
    showToast(message);
  }

  document.addEventListener('click', event => {
    const target = event.target.closest('[data-action]');
    if (!target) {
      if (!event.target.closest('.nav-dropdown')) closeDropdownMenus();
      return;
    }
    const action = target.dataset.action;

    if (action === 'close-mobile') {
      if (event.target.closest('.mobile-nav-sheet')) return;
      state.mobileOpen = false;
      renderPreserveScroll();
      return;
    }

    if (action !== 'toggle-menu' && action !== 'close-mobile') closeDropdownMenus();

    switch (action) {
      case 'toggle-menu': {
        const dropdown = target.closest('.nav-dropdown');
        if (!dropdown) return;
        const opening = !dropdown.classList.contains('is-open');
        closeDropdownMenus();
        if (opening) {
          dropdown.classList.add('is-open');
          target.classList.add('is-active');
          target.setAttribute('aria-expanded', 'true');
          state.navOpen = target.dataset.menu || null;
        }
        break;
      }
      case 'open-mobile':
        state.mobileOpen = true;
        renderPreserveScroll();
        break;
      case 'toggle-mobile-xingce':
        state.mobileXingceOpen = !state.mobileXingceOpen;
        renderPreserveScroll();
        break;
      case 'open-library':
      case 'go-home':
      case 'go-library':
        goLibrary();
        break;
      case 'open-topic':
        openTopic(target.dataset.topicId);
        break;
      case 'jump-module':
        jumpToModule(target.dataset.module || 'all');
        break;
      case 'scroll-guide':
        document.getElementById('libraryGuide')?.scrollIntoView({ behavior: 'smooth', block: 'center' });
        break;
      case 'clear-library-search': {
        state.search = '';
        const input = document.getElementById('librarySearch');
        if (input) {
          input.value = '';
          input.focus();
        }
        updateLibraryResults();
        break;
      }
      case 'clear-topic-search': {
        state.topicSearch = '';
        const input = document.getElementById('topicSearchInput');
        if (input) {
          input.value = '';
          input.focus();
        }
        updateTopicResults();
        break;
      }
      case 'reset-topic-filter': {
        state.topicSearch = '';
        state.topicYear = 'all';
        const input = document.getElementById('topicSearchInput');
        if (input) input.value = '';
        const select = document.querySelector('[data-change="topic-year"]');
        if (select) select.value = 'all';
        updateTopicResults();
        break;
      }
      case 'toggle-answers': {
        const answers = [...document.querySelectorAll('.lib-answer')];
        if (!answers.length) return;
        const shouldOpen = !answers.every(detail => detail.open);
        answers.forEach(detail => { detail.open = shouldOpen; });
        state.answersExpanded = shouldOpen;
        syncAnswerToggleButton();
        break;
      }
      case 'placeholder-xingce':
        handlePlaceholder('这是行测门户的原有入口，本原型聚焦「专项专题」资料库。');
        break;
      case 'placeholder-nav':
        handlePlaceholder('当前原型只演示「专项专题」，其它栏目保持原门户效果。');
        break;
      case 'placeholder-ui':
        handlePlaceholder('这是门户通用功能的占位交互。');
        break;
      default:
        break;
    }
  });

  document.addEventListener('input', event => {
    const input = event.target.closest('[data-input]');
    if (!input) return;
    if (input.dataset.input === 'library-search') {
      state.search = input.value;
      updateLibraryResults();
    } else if (input.dataset.input === 'topic-search') {
      state.topicSearch = input.value;
      updateTopicResults();
    }
  });

  document.addEventListener('change', event => {
    const control = event.target.closest('[data-change]');
    if (!control) return;
    if (control.dataset.change === 'topic-year') {
      state.topicYear = control.value;
      updateTopicResults();
    }
  });

  document.addEventListener('toggle', event => {
    if (event.target instanceof Element && event.target.classList.contains('lib-answer')) {
      syncAnswerToggleButton();
    }
  }, true);

  document.addEventListener('keydown', event => {
    if (event.key !== 'Enter' && event.key !== ' ') return;
    const target = event.target.closest('[data-action="open-topic"][role="button"]');
    if (!target) return;
    event.preventDefault();
    target.click();
  });

  let spyFrame = null;
  window.addEventListener('scroll', () => {
    if (spyFrame) return;
    spyFrame = requestAnimationFrame(() => {
      spyFrame = null;
      updateSidebarSpy();
    });
  }, { passive: true });

  window.addEventListener('hashchange', () => {
    const match = location.hash.match(/^#topic=(.+)$/);
    if (match) {
      const topicId = decodeURIComponent(match[1]);
      if (topicMap[topicId]) {
        state.view = 'topic';
        state.selectedTopicId = topicId;
        resetTopicState();
      } else {
        state.view = 'library';
        state.selectedTopicId = null;
      }
    } else {
      state.view = 'library';
      state.selectedTopicId = null;
    }
    closeDropdownMenus();
    state.mobileOpen = false;
    render();
    window.scrollTo(0, 0);
  });

  function applyInitialHash() {
    const match = location.hash.match(/^#topic=(.+)$/);
    if (match) {
      const topicId = decodeURIComponent(match[1]);
      if (topicMap[topicId]) {
        state.view = 'topic';
        state.selectedTopicId = topicId;
        return;
      }
    }
    state.view = 'library';
    state.selectedTopicId = null;
  }

  function render() {
    app.innerHTML = `${renderNavbar()}${state.view === 'topic' ? renderTopicPage(state.selectedTopicId) : renderLibraryLanding()}`;
    syncAnswerToggleButton();
    requestAnimationFrame(updateSidebarSpy);
  }

  applyInitialHash();
  render();
  window.scrollTo(0, 0);
})();

