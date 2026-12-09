const articles = [
  {
    id: 20,
    title: "增长量",
    abstract: "从识别题型、计算公式到常见陷阱，整理增长量的完整解题路径。",
    category: "资料分析",
    tags: ["基期", "增长"],
    status: "published",
    reads: 19,
    updatedAt: "12-08 18:20",
    updatedDate: "2026-12-08",
    thumb: "增长",
    tone: "sage",
    words: 1860
  },
  {
    id: 16,
    title: "卡片语法使用指南",
    abstract: "博客 Markdown 卡片组件的写法、参数和排版建议。",
    category: "技术",
    tags: ["Markdown"],
    status: "published",
    reads: 29,
    updatedAt: "12-04 10:46",
    updatedDate: "2026-12-04",
    thumb: "卡",
    tone: "amber",
    words: 1240
  },
  {
    id: 19,
    title: "202612月学习记录",
    abstract: "记录十二月的复习节奏、错题变化和下阶段计划。",
    category: "随笔",
    tags: ["复盘"],
    status: "draft",
    reads: 0,
    updatedAt: "12-07 23:12",
    updatedDate: "2026-12-07",
    thumb: "记",
    tone: "blue",
    words: 760
  },
  {
    id: 18,
    title: "基期与现期：资料分析的第一组概念",
    abstract: "用时间轴理解基期、现期、增长量与增长率之间的关系。",
    category: "资料分析",
    tags: ["基期", "资料分析"],
    status: "published",
    reads: 37,
    updatedAt: "11-29 16:08",
    updatedDate: "2026-11-29",
    thumb: "基",
    tone: "sage",
    words: 2130
  },
  {
    id: 17,
    title: "增长率比较的三种方法",
    abstract: "根据数据形态，在直除、差分和倍数关系之间快速选择。",
    category: "资料分析",
    tags: ["资料分析"],
    status: "published",
    reads: 24,
    updatedAt: "12-01 09:32",
    updatedDate: "2026-12-01",
    thumb: "率",
    tone: "sage",
    words: 1780
  },
  {
    id: 15,
    title: "资料分析速算：截位直除",
    abstract: "不同选项差距下如何判断截位精度，避免算得过多。",
    category: "资料分析",
    tags: ["速算"],
    status: "published",
    reads: 52,
    updatedAt: "11-25 20:14",
    updatedDate: "2026-11-25",
    thumb: "算",
    tone: "sage",
    words: 1680
  },
  {
    id: 14,
    title: "增长量计算常见陷阱",
    abstract: "区分同比与环比，并处理单位换算、正负号等高频错误。",
    category: "资料分析",
    tags: ["增长"],
    status: "published",
    reads: 31,
    updatedAt: "11-22 17:40",
    updatedDate: "2026-11-22",
    thumb: "陷",
    tone: "amber",
    words: 1450
  },
  {
    id: 13,
    title: "比重变化判断技巧",
    abstract: "用增长率大小关系快速判断比重升降，减少无谓计算。",
    category: "资料分析",
    tags: ["资料分析"],
    status: "published",
    reads: 28,
    updatedAt: "11-20 14:16",
    updatedDate: "2026-11-20",
    thumb: "比",
    tone: "blue",
    words: 1320
  },
  {
    id: 12,
    title: "平均数增长率怎么推",
    abstract: "从平均数定义出发，推导平均数增长率并识别适用条件。",
    category: "资料分析",
    tags: ["资料分析"],
    status: "published",
    reads: 17,
    updatedAt: "11-18 11:03",
    updatedDate: "2026-11-18",
    thumb: "均",
    tone: "sage",
    words: 1190
  },
  {
    id: 11,
    title: "混合增长率：十字交叉法",
    abstract: "整理十字交叉法的使用边界和常见变形。",
    category: "资料分析",
    tags: ["资料分析"],
    status: "published",
    reads: 42,
    updatedAt: "11-15 19:25",
    updatedDate: "2026-11-15",
    thumb: "混",
    tone: "sage",
    words: 1530
  },
  {
    id: 10,
    title: "朴素逻辑：真假话问题分类",
    abstract: "按矛盾关系和假设条件整理真假话题目的解题路径。",
    category: "逻辑推理",
    tags: ["判断推理"],
    status: "published",
    reads: 21,
    updatedAt: "11-12 21:08",
    updatedDate: "2026-11-12",
    thumb: "真",
    tone: "blue",
    words: 1760
  },
  {
    id: 9,
    title: "图形推理位置规律整理",
    abstract: "平移、旋转、翻转三类位置规律的组合考法。",
    category: "逻辑推理",
    tags: ["判断推理"],
    status: "published",
    reads: 26,
    updatedAt: "11-10 10:22",
    updatedDate: "2026-11-10",
    thumb: "图",
    tone: "amber",
    words: 1640
  },
  {
    id: 8,
    title: "如何建立申论素材库",
    abstract: "从来源筛选到主题归档，搭建可持续积累的素材系统。",
    category: "写作技巧",
    tags: ["写作技巧", "申论"],
    status: "published",
    reads: 64,
    updatedAt: "11-09 15:35",
    updatedDate: "2026-11-09",
    thumb: "素",
    tone: "amber",
    words: 2080
  },
  {
    id: 7,
    title: "申论大作文结构模板",
    abstract: "一套可调整的五段式结构，以及各段落的论证目标。",
    category: "写作技巧",
    tags: ["写作技巧"],
    status: "published",
    reads: 48,
    updatedAt: "11-08 09:18",
    updatedDate: "2026-11-08",
    thumb: "论",
    tone: "amber",
    words: 1920
  },
  {
    id: 6,
    title: "2025 国考行测真题复盘",
    abstract: "按模块记录失分原因、时间分配和二次练习情况。",
    category: "往年真题",
    tags: ["国考"],
    status: "published",
    reads: 39,
    updatedAt: "11-06 18:42",
    updatedDate: "2026-11-06",
    thumb: "国",
    tone: "blue",
    words: 2370
  },
  {
    id: 5,
    title: "2025 省考申论主题整理",
    abstract: "汇总省考申论主题，提炼高频命题方向。",
    category: "往年真题",
    tags: ["申论"],
    status: "published",
    reads: 22,
    updatedAt: "11-04 13:20",
    updatedDate: "2026-11-04",
    thumb: "省",
    tone: "blue",
    words: 1670
  },
  {
    id: 4,
    title: "Markdown 写作工作流",
    abstract: "从草稿、图片管理到发布的完整写作流程。",
    category: "技术",
    tags: ["Markdown", "写作技巧"],
    status: "published",
    reads: 35,
    updatedAt: "10-29 08:57",
    updatedDate: "2026-10-29",
    thumb: "M",
    tone: "amber",
    words: 1390
  },
  {
    id: 3,
    title: "月度复盘：把学习变成系统",
    abstract: "记录月度输入、练习、输出和下一阶段的调整方向。",
    category: "生活",
    tags: ["复盘"],
    status: "published",
    reads: 16,
    updatedAt: "10-21 22:30",
    updatedDate: "2026-10-21",
    thumb: "月",
    tone: "blue",
    words: 1140
  }
];

const comments = [
  {
    id: "c1",
    author: "小林",
    initial: "林",
    time: "2 分钟前",
    content: "这题的截位直除讲得很清楚。想请教一下，如果选项首位相同但第二位很接近，是不是要保留三位再计算？",
    articleId: 20,
    article: "增长量",
    excerpt: "增长量计算要先识别题型，再根据选项差距决定截位精度。选项差距较小时，保留更多有效数字能减少判断误差。",
    status: "pending",
    overdue: true
  },
  {
    id: "c2",
    author: "阿哲",
    initial: "哲",
    time: "3 小时前",
    content: "卡片语法的示例很实用，我已经把文章里的参数表用到了自己的笔记上。希望后面能补充一下移动端的显示效果。",
    articleId: 16,
    article: "卡片语法使用指南",
    excerpt: "卡片组件适合承载并列信息、提示和引用。使用时应控制数量，避免连续多个卡片打断正文阅读节奏。",
    status: "pending",
    overdue: false
  },
  {
    id: "c3",
    author: "北北",
    initial: "北",
    time: "昨天 21:40",
    content: "申论素材库的分类方式很有启发。我现在素材都堆在一起，准备按主题和论证功能重新整理一遍。",
    articleId: 8,
    article: "如何建立申论素材库",
    excerpt: "素材库不是收藏夹。真正可用的素材需要记录来源、主题、适用观点，并在后续写作中反复调用。",
    status: "pending",
    overdue: true
  },
  {
    id: "c4",
    author: "陈默",
    initial: "陈",
    time: "今天 08:16",
    content: "基期与现期这组概念终于理顺了，时间轴这个讲法比公式更容易记。",
    articleId: 18,
    article: "基期与现期：资料分析的第一组概念",
    excerpt: "把基期、现期放在同一条时间轴上，可以先判断研究对象，再选择合适的公式。",
    status: "visible",
    overdue: false
  },
  {
    id: "c5",
    author: "白露",
    initial: "白",
    time: "昨天 16:22",
    content: "增长率比较的三种方法总结得很好，尤其是什么时候用差分法这段。",
    articleId: 17,
    article: "增长率比较的三种方法",
    excerpt: "比较增长率时，先观察数据特征和选项差距，再决定直除、差分或倍数比较。",
    status: "visible",
    overdue: false
  },
  {
    id: "c6",
    author: "远山",
    initial: "远",
    time: "昨天 10:08",
    content: "希望真题复盘里再补充一下每个模块建议使用的分钟数。",
    articleId: 6,
    article: "2025 国考行测真题复盘",
    excerpt: "真题复盘不只记录对错，还要记录时间分配、犹豫原因和二次作答是否稳定。",
    status: "visible",
    overdue: false
  },
  {
    id: "c7",
    author: "知夏",
    initial: "知",
    time: "12-05 18:40",
    content: "位置规律的组合考法整理得很系统，已经加入复习清单。",
    articleId: 9,
    article: "图形推理位置规律整理",
    excerpt: "位置规律常与样式规律叠加出现，先找稳定位置，再排除干扰元素。",
    status: "visible",
    overdue: false
  },
  {
    id: "c8",
    author: "木川",
    initial: "木",
    time: "12-03 11:25",
    content: "大作文模板能提供结构，但例子还需要结合题目调整，不能完全照搬。",
    articleId: 7,
    article: "申论大作文结构模板",
    excerpt: "模板解决的是文章骨架问题，观点和材料仍需围绕题干重新组织。",
    status: "visible",
    overdue: false
  },
  {
    id: "c9",
    author: "匿名用户",
    initial: "匿",
    time: "12-02 23:08",
    content: "加群领取全部课程资料，点击主页链接即可获取。",
    articleId: 15,
    article: "资料分析速算：截位直除",
    excerpt: "截位直除的核心是根据选项差距控制精度，而不是固定保留几位。",
    status: "hidden",
    overdue: false
  }
];

const screenTitles = {
  dashboard: "内容总览",
  articles: "文章管理",
  comments: "评论审核",
  learning: "学习内容",
  assets: "分类与标签"
};

const assetTitles = {
  taxonomy: "分类与标签",
  sources: "订阅源",
  ai: "AI 助手",
  migration: "导入与迁移"
};

const articleState = {
  status: "all",
  query: "",
  selected: new Set()
};

const commentState = {
  status: "pending",
  selectedId: comments.find((comment) => comment.status === "pending").id
};

const icon = (name, className = "icon") =>
  `<svg class="${className}" aria-hidden="true"><use href="#i-${name}"></use></svg>`;

const escapeHTML = (value) =>
  String(value)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");

const statusLabel = {
  published: "已发布",
  draft: "草稿",
  pending: "待审核",
  visible: "已通过",
  hidden: "已隐藏"
};

const statusClass = {
  published: "status-published",
  draft: "status-draft",
  pending: "status-draft",
  visible: "status-published",
  hidden: "status-failed"
};

const toneClass = (tone) => `thumb-${tone || "sage"}`;

function tagMarkup(tags, limit = tags.length) {
  const tones = ["tag-sage", "tag-amber", "tag-blue", "tag-coral"];
  return tags
    .slice(0, limit)
    .map((tag, index) => `<span class="tag-pill ${tones[index % tones.length]}">${escapeHTML(tag)}</span>`)
    .join("");
}

function filteredArticles() {
  const query = articleState.query.trim().toLowerCase();
  return articles.filter((article) => {
    const matchesStatus = articleState.status === "all" || article.status === articleState.status;
    const haystack = `${article.title} ${article.abstract} ${article.category} ${article.tags.join(" ")}`.toLowerCase();
    return matchesStatus && (!query || haystack.includes(query));
  });
}

function renderArticles() {
  const list = filteredArticles();
  const tableBody = document.querySelector("#articleTableBody");
  const mobileList = document.querySelector("#articleMobileList");

  tableBody.innerHTML = list.length
    ? list
        .map(
          (article) => `
            <tr data-article-id="${article.id}">
              <td class="select-col">
                <input class="article-check" type="checkbox" data-article-select="${article.id}" aria-label="选择 ${escapeHTML(article.title)}" ${articleState.selected.has(article.id) ? "checked" : ""}>
              </td>
              <td>
                <div class="article-title-row">
                  <span class="article-thumb ${toneClass(article.tone)}"><span>${escapeHTML(article.thumb)}</span></span>
                  <span class="article-title-cell">
                    <strong class="article-title-main">${escapeHTML(article.title)}</strong>
                    <small class="article-title-sub">${escapeHTML(article.abstract)}</small>
                  </span>
                </div>
              </td>
              <td>
                <div class="category-tags">
                  <span class="tag-pill">${escapeHTML(article.category)}</span>
                  ${tagMarkup(article.tags, 2)}
                </div>
              </td>
              <td><span class="status-chip ${statusClass[article.status]}">${statusLabel[article.status]}</span></td>
              <td>
                <span class="metric-inline">${icon("eye", "icon icon-xs")} ${article.reads}</span>
              </td>
              <td><span class="date-cell">${escapeHTML(article.updatedAt)}</span></td>
              <td class="action-col">
                <div class="row-actions">
                  <button class="row-action" data-article-action="edit" data-id="${article.id}" aria-label="编辑文章" title="编辑">${icon("pencil", "icon icon-sm")}</button>
                  <button class="row-action" data-article-action="view" data-id="${article.id}" aria-label="查看文章" title="预览">${icon("eye", "icon icon-sm")}</button>
                  <button class="row-action" data-article-action="delete" data-id="${article.id}" aria-label="删除文章" title="删除">${icon("trash", "icon icon-sm")}</button>
                </div>
              </td>
            </tr>`
        )
        .join("")
    : `<tr><td colspan="7"><div class="mobile-empty">没有符合条件的文章</div></td></tr>`;

  mobileList.innerHTML = list.length
    ? list
        .map(
          (article) => `
            <article class="mobile-article-card" data-article-id="${article.id}">
              <div class="mobile-card-top">
                <div class="mobile-title-wrap">
                  <span class="article-thumb ${toneClass(article.tone)}"><span>${escapeHTML(article.thumb)}</span></span>
                  <span class="mobile-title-copy">
                    <strong>${escapeHTML(article.title)}</strong>
                    <small>${escapeHTML(article.abstract)}</small>
                  </span>
                </div>
                <span class="status-chip ${statusClass[article.status]}">${statusLabel[article.status]}</span>
              </div>
              <div class="mobile-card-tags">
                <span class="tag-pill">${escapeHTML(article.category)}</span>
                ${tagMarkup(article.tags, 2)}
              </div>
              <div class="mobile-card-meta">
                <span>${icon("eye", "icon icon-xs")} ${article.reads} 次阅读</span>
                <span>${escapeHTML(article.updatedAt)} 更新 ${icon("chevron-right", "icon icon-xs")}</span>
              </div>
            </article>`
        )
        .join("")
    : `<div class="mobile-empty">没有符合条件的文章</div>`;

  document.querySelector("#articleResultCount").textContent = `${list.length} 篇文章`;
  document.querySelector("#articleFooterCount").textContent = `共 ${list.length} 篇`;

  const tabCounts = {
    all: articles.length,
    published: articles.filter((article) => article.status === "published").length,
    draft: articles.filter((article) => article.status === "draft").length
  };
  document.querySelectorAll("[data-status]").forEach((button) => {
    const count = button.querySelector("span");
    if (count) count.textContent = tabCounts[button.dataset.status];
    button.classList.toggle("is-active", button.dataset.status === articleState.status);
  });

  syncArticleSelection();
}

function syncArticleSelection() {
  const visible = filteredArticles();
  const selectedVisible = visible.filter((article) => articleState.selected.has(article.id)).length;
  const selectAll = document.querySelector("#selectAllArticles");
  selectAll.checked = visible.length > 0 && selectedVisible === visible.length;
  selectAll.indeterminate = selectedVisible > 0 && selectedVisible < visible.length;
}

function openArticleDrawer(articleId) {
  const article = articles.find((item) => item.id === Number(articleId));
  if (!article) return;

  const drawerContent = document.querySelector("#articleDrawerContent");
  drawerContent.innerHTML = `
    <h2 class="drawer-title">${escapeHTML(article.title)}</h2>
    <p class="drawer-subtitle">${escapeHTML(article.category)} · 更新于 ${escapeHTML(article.updatedDate)} · ${article.words.toLocaleString("zh-CN")} 字</p>
    <div class="drawer-tags">
      <span class="status-chip ${statusClass[article.status]}">${statusLabel[article.status]}</span>
      ${tagMarkup(article.tags)}
    </div>
    <div class="drawer-stats">
      <div><strong>${article.reads}</strong><span>阅读</span></div>
      <div><strong>${Math.max(1, Math.round(article.reads * 0.22))}</strong><span>收藏</span></div>
      <div><strong>${Math.max(0, Math.round(article.reads * 0.08))}</strong><span>评论</span></div>
    </div>
    <section class="drawer-section">
      <h3>文章摘要</h3>
      <p>${escapeHTML(article.abstract)}</p>
    </section>
    <section class="drawer-section">
      <h3>内容结构</h3>
      <ol class="drawer-outline">
        <li>概念拆解与适用场景</li>
        <li>核心公式和判断方法</li>
        <li>典型例题与常见陷阱</li>
        <li>练习清单与复盘记录</li>
      </ol>
    </section>
    <div class="drawer-actions">
      <button class="button button-primary" data-toast="已进入文章编辑器">${icon("pencil", "icon icon-sm")}编辑文章</button>
      <button class="button button-secondary" data-toast="已打开博客前台预览">${icon("external", "icon icon-sm")}前台预览</button>
      <button class="button button-secondary" data-toast="文章链接已复制" aria-label="复制链接">${icon("more", "icon icon-sm")}</button>
    </div>`;

  const drawer = document.querySelector("#articleDrawer");
  drawer.classList.add("is-open");
  drawer.setAttribute("aria-hidden", "false");
  document.body.style.overflow = "hidden";
}

function closeArticleDrawer() {
  const drawer = document.querySelector("#articleDrawer");
  drawer.classList.remove("is-open");
  drawer.setAttribute("aria-hidden", "true");
  document.body.style.overflow = "";
}

function renderComments() {
  const filtered = comments.filter((comment) => comment.status === commentState.status);
  if (!filtered.some((comment) => comment.id === commentState.selectedId)) {
    commentState.selectedId = filtered[0]?.id || null;
  }

  const counts = {
    pending: comments.filter((comment) => comment.status === "pending").length,
    visible: comments.filter((comment) => comment.status === "visible").length,
    hidden: comments.filter((comment) => comment.status === "hidden").length
  };

  document.querySelectorAll("[data-comment-status]").forEach((tab) => {
    const count = tab.querySelector("span");
    if (count) count.textContent = counts[tab.dataset.commentStatus];
    tab.classList.toggle("is-active", tab.dataset.commentStatus === commentState.status);
  });

  const list = document.querySelector("#commentList");
  list.innerHTML = filtered.length
    ? filtered
        .map(
          (comment) => `
            <button class="comment-row ${comment.id === commentState.selectedId ? "is-selected" : ""}" data-comment-id="${comment.id}">
              <span class="comment-avatar">${escapeHTML(comment.initial)}</span>
              <span class="comment-copy">
                <span class="comment-topline"><strong>${escapeHTML(comment.author)}</strong><time>${escapeHTML(comment.time)}</time></span>
                <p>${escapeHTML(comment.content)}</p>
                <span class="comment-source">评论文章：<b>${escapeHTML(comment.article)}</b></span>
              </span>
              ${comment.status === "pending" && comment.overdue ? `<span class="comment-overdue">超时</span>` : ""}
            </button>`
        )
        .join("")
    : `<div class="mobile-empty">当前没有${statusLabel[commentState.status]}评论</div>`;

  renderCommentDetail();
  const pendingCount = counts.pending;
  document.querySelector(".nav-count-warn").textContent = pendingCount;
  document.querySelector(".comment-metrics > div:first-child strong").textContent = pendingCount;
}

function renderCommentDetail() {
  const detail = document.querySelector("#commentDetail");
  const comment = comments.find((item) => item.id === commentState.selectedId);
  if (!comment) {
    detail.innerHTML = `<div class="comment-detail-empty">选择一条评论查看详情</div>`;
    return;
  }

  const primaryAction =
    comment.status === "pending"
      ? `<button class="button button-primary" data-comment-action="approve">${icon("check", "icon icon-sm")}通过审核</button>`
      : comment.status === "visible"
        ? `<button class="button button-secondary" data-comment-action="pending">${icon("refresh", "icon icon-sm")}移回待审核</button>`
        : `<button class="button button-primary" data-comment-action="pending">${icon("refresh", "icon icon-sm")}恢复审核</button>`;

  detail.innerHTML = `
    <div class="comment-detail-head">
      <div class="comment-author">
        <span class="comment-avatar">${escapeHTML(comment.initial)}</span>
        <span><strong>${escapeHTML(comment.author)}</strong><small>${escapeHTML(comment.time)} · 来自博客文章</small></span>
      </div>
      <span class="detail-status">${statusLabel[comment.status]}</span>
    </div>
    <div class="comment-bubble">${escapeHTML(comment.content)}</div>
    <div class="context-card">
      <span>评论所在文章</span>
      <h3>${escapeHTML(comment.article)}</h3>
      <p>${escapeHTML(comment.excerpt)}</p>
    </div>
    ${comment.overdue ? `<div class="moderation-note">${icon("alert", "icon icon-sm")} 这条评论已等待超过 24 小时，建议优先处理。</div>` : ""}
    <div class="comment-detail-actions">
      ${primaryAction}
      ${comment.status !== "hidden" ? `<button class="button button-secondary" data-comment-action="hide">${icon("x", "icon icon-sm")}隐藏</button>` : ""}
      <button class="button button-secondary" data-comment-action="reply">${icon("message", "icon icon-sm")}回复</button>
      <button class="button button-secondary" data-comment-action="article">${icon("arrow-up-right", "icon icon-sm")}查看文章</button>
    </div>`;
}

function changeCommentStatus(id, status) {
  const comment = comments.find((item) => item.id === id);
  if (!comment) return;
  comment.status = status;
  comment.overdue = false;
  renderComments();
}

function setArticleFilter(status) {
  articleState.status = ["all", "published", "draft"].includes(status) ? status : "all";
  renderArticles();
}

function activateAssetTab(tabName, updateHash = true) {
  if (!assetTitles[tabName]) return;
  document.querySelectorAll(".asset-tab, .side-nav [data-asset-tab]").forEach((button) => {
    if (button.dataset.assetTab === tabName) button.classList.add("is-active");
    if (button.dataset.assetTab && button.dataset.assetTab !== tabName) button.classList.remove("is-active");
  });
  document.querySelectorAll(".asset-content").forEach((content) => {
    content.classList.toggle("is-active", content.id === `asset-${tabName}`);
  });
  document.querySelector("#breadcrumbCurrent").textContent = assetTitles[tabName];
  if (updateHash) history.replaceState(null, "", `#assets/${tabName}`);
}

function activateLearningTab(tabName) {
  document.querySelectorAll("[data-learning-tab]").forEach((button) => {
    button.classList.toggle("is-active", button.dataset.learningTab === tabName);
  });
  document.querySelectorAll(".learning-content").forEach((content) => {
    content.classList.toggle("is-active", content.id === `learning-${tabName}`);
  });
}

function syncSideNav(screenName, assetTab = "taxonomy") {
  document.querySelectorAll(".side-nav .nav-item").forEach((item) => item.classList.remove("is-active"));
  let active;
  if (screenName === "assets") {
    active =
      document.querySelector(`.side-nav [data-screen="assets"][data-asset-tab="${assetTab}"]`) ||
      document.querySelector('.side-nav [data-screen="assets"]:not([data-asset-tab])');
  } else {
    active = document.querySelector(`.side-nav [data-screen="${screenName}"]`);
  }
  active?.classList.add("is-active");
}

function showScreen(screenName, options = {}) {
  if (!screenTitles[screenName]) return;
  document.querySelectorAll(".screen").forEach((screen) => {
    screen.classList.toggle("is-active", screen.id === `screen-${screenName}`);
  });

  const assetTab = screenName === "assets" ? options.assetTab || "taxonomy" : null;
  if (assetTab) activateAssetTab(assetTab, false);
  document.querySelector("#breadcrumbCurrent").textContent = assetTab ? assetTitles[assetTab] : screenTitles[screenName];
  syncSideNav(screenName, assetTab);
  closeNotifications();
  closeSidebar();

  if (options.articleFilter) setArticleFilter(options.articleFilter);
  if (options.articleId) {
    window.setTimeout(() => openArticleDrawer(options.articleId), 80);
  }
  if (!options.keepScroll) window.scrollTo({ top: 0, behavior: "smooth" });

  const hash = assetTab ? `#assets/${assetTab}` : `#${screenName}`;
  history.replaceState(null, "", hash);
}

function openSidebar() {
  document.querySelector("#sidebar").classList.add("is-open");
  document.querySelector("#sidebarScrim").classList.add("is-open");
}

function closeSidebar() {
  document.querySelector("#sidebar").classList.remove("is-open");
  document.querySelector("#sidebarScrim").classList.remove("is-open");
}

function closeNotifications() {
  document.querySelector("#notificationPopover").classList.remove("is-open");
}

let toastTimer;
function showToast(message) {
  const toast = document.querySelector("#toast");
  document.querySelector("#toastMessage").textContent = message;
  toast.classList.add("is-visible");
  window.clearTimeout(toastTimer);
  toastTimer = window.setTimeout(() => toast.classList.remove("is-visible"), 2200);
}

function handleGlobalSearch(query) {
  const normalized = query.trim();
  if (!normalized) {
    showScreen("articles");
    document.querySelector("#articleSearch").focus();
    return;
  }
  showScreen("articles");
  articleState.query = normalized;
  document.querySelector("#articleSearch").value = normalized;
  renderArticles();
  const total = filteredArticles().length;
  showToast(total ? `找到 ${total} 篇相关文章` : "没有找到相关文章");
}

document.addEventListener("click", (event) => {
  const screenTrigger = event.target.closest("[data-screen]");
  if (screenTrigger) {
    const screenName = screenTrigger.dataset.screen;
    showScreen(screenName, {
      assetTab: screenTrigger.dataset.assetTab,
      articleFilter: screenTrigger.dataset.articleFilter,
      articleId: screenTrigger.dataset.articleId
    });
    if (screenTrigger.dataset.action === "new-article") {
      window.setTimeout(() => showToast("已打开新文章编辑器"), 120);
    }
    return;
  }

  const assetTab = event.target.closest(".asset-tabs [data-asset-tab]");
  if (assetTab) {
    showScreen("assets", { assetTab: assetTab.dataset.assetTab });
    return;
  }

  const toastTrigger = event.target.closest("[data-toast]");
  if (toastTrigger) {
    showToast(toastTrigger.dataset.toast);
    return;
  }

  if (event.target.closest("[data-close-drawer]")) {
    closeArticleDrawer();
    return;
  }

  if (!event.target.closest("#notificationPopover") && !event.target.closest("#notificationButton")) {
    closeNotifications();
  }
});

document.querySelector("#mobileMenu").addEventListener("click", openSidebar);
document.querySelector("#sidebarScrim").addEventListener("click", closeSidebar);

document.querySelector("#notificationButton").addEventListener("click", (event) => {
  event.stopPropagation();
  document.querySelector("#notificationPopover").classList.toggle("is-open");
});

document.querySelector(".popover-footer").addEventListener("click", () => {
  const badge = document.querySelector("#notificationButton .badge");
  if (badge) badge.style.display = "none";
});

document.querySelector("#articleStatusTabs").addEventListener("click", (event) => {
  const button = event.target.closest("[data-status]");
  if (!button) return;
  setArticleFilter(button.dataset.status);
});

document.querySelector("#articleSearch").addEventListener("input", (event) => {
  articleState.query = event.target.value;
  renderArticles();
});

document.querySelector("#selectAllArticles").addEventListener("change", (event) => {
  filteredArticles().forEach((article) => {
    if (event.target.checked) articleState.selected.add(article.id);
    else articleState.selected.delete(article.id);
  });
  renderArticles();
});

document.querySelector("#articleTableBody").addEventListener("click", (event) => {
  const checkbox = event.target.closest("[data-article-select]");
  if (checkbox) {
    event.stopPropagation();
    const id = Number(checkbox.dataset.articleSelect);
    if (checkbox.checked) articleState.selected.add(id);
    else articleState.selected.delete(id);
    syncArticleSelection();
    return;
  }

  const actionButton = event.target.closest("[data-article-action]");
  if (actionButton) {
    event.stopPropagation();
    const article = articles.find((item) => item.id === Number(actionButton.dataset.id));
    const action = actionButton.dataset.articleAction;
    if (action === "edit") showToast(`已进入《${article.title}》编辑器`);
    if (action === "view") showToast(`已打开《${article.title}》前台预览`);
    if (action === "delete") showToast(`已打开《${article.title}》删除确认`);
    return;
  }

  const row = event.target.closest("tr[data-article-id]");
  if (row) openArticleDrawer(row.dataset.articleId);
});

document.querySelector("#articleMobileList").addEventListener("click", (event) => {
  const card = event.target.closest("[data-article-id]");
  if (card) openArticleDrawer(card.dataset.articleId);
});

document.querySelectorAll(".pagination button:not(:disabled)").forEach((button) => {
  button.addEventListener("click", () => {
    if (!button.classList.contains("is-current")) showToast("原型已展示分页交互效果");
  });
});

document.querySelector("#commentStatusTabs").addEventListener("click", (event) => {
  const tab = event.target.closest("[data-comment-status]");
  if (!tab) return;
  commentState.status = tab.dataset.commentStatus;
  renderComments();
});

document.querySelector("#commentList").addEventListener("click", (event) => {
  const row = event.target.closest("[data-comment-id]");
  if (!row) return;
  commentState.selectedId = row.dataset.commentId;
  renderComments();
});

document.querySelector("#commentDetail").addEventListener("click", (event) => {
  const action = event.target.closest("[data-comment-action]");
  if (!action) return;
  const comment = comments.find((item) => item.id === commentState.selectedId);
  if (!comment) return;

  if (action.dataset.commentAction === "approve") {
    changeCommentStatus(comment.id, "visible");
    showToast("评论已通过审核");
  }
  if (action.dataset.commentAction === "hide") {
    changeCommentStatus(comment.id, "hidden");
    showToast("评论已隐藏，不再展示在前台");
  }
  if (action.dataset.commentAction === "pending") {
    changeCommentStatus(comment.id, "pending");
    showToast("评论已移回待审核");
  }
  if (action.dataset.commentAction === "reply") {
    showToast(`正在回复 ${comment.author}`);
  }
  if (action.dataset.commentAction === "article") {
    showScreen("articles", { articleId: comment.articleId });
  }
});

document.querySelector("#learningTabs").addEventListener("click", (event) => {
  const tab = event.target.closest("[data-learning-tab]");
  if (tab) activateLearningTab(tab.dataset.learningTab);
});

document.querySelector("#globalSearch").addEventListener("keydown", (event) => {
  if (event.key === "Enter") {
    handleGlobalSearch(event.currentTarget.value);
    event.currentTarget.blur();
  }
});

document.addEventListener("keydown", (event) => {
  if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "k") {
    event.preventDefault();
    document.querySelector("#globalSearch").focus();
  }
  if (event.key === "Escape") {
    closeArticleDrawer();
    closeNotifications();
    closeSidebar();
  }
});

renderArticles();
renderComments();
activateLearningTab("questions");

const initialHash = window.location.hash.replace("#", "");
if (initialHash.startsWith("assets/")) {
  showScreen("assets", { assetTab: initialHash.split("/")[1] || "taxonomy" });
} else if (screenTitles[initialHash]) {
  showScreen(initialHash);
}
