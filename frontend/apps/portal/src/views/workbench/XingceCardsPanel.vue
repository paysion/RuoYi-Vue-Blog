<template>
  <div class="xingce-cards-page">
    <div class="page-head">
      <div>
        <div class="eyebrow">行测 · 知识沉淀</div>
        <h1>行测素材卡</h1>
        <p>公式、口诀、易错点和速记表，集中整理，随时回看。</p>
      </div>
      <div class="head-actions">
        <button class="btn ghost" type="button" @click="importBaihuafen">
          <i class="el-icon-download"></i>
          导入百化分示例
        </button>
        <button class="btn primary" type="button" @click="openCreate">
          <i class="el-icon-plus"></i>
          新建素材卡
        </button>
      </div>
    </div>

    <div class="mode-row">
      <div class="segmented" role="group" aria-label="素材卡模式">
        <button
          type="button"
          :class="{ active: mode === 'browse' }"
          @click="mode = 'browse'">
          <i class="el-icon-notebook-2"></i>
          速记册
        </button>
        <button
          type="button"
          :class="{ active: mode === 'review' }"
          @click="openReviewMode">
          <i class="el-icon-refresh"></i>
          复习模式
          <span class="review-badge">{{ reviewBadge }}</span>
        </button>
      </div>
    </div>

    <template v-if="mode === 'browse'">
      <div class="toolbar">
        <div class="chips" aria-label="素材类别">
          <button
            type="button"
            :class="{ active: activeModuleId === null }"
            @click="activeModuleId = null">
            全部
            <span>{{ cards.length }}</span>
          </button>
          <button
            v-for="item in moduleChipOptions"
            :key="item.key"
            type="button"
            :class="{ active: activeModuleId === item.id }"
            @click="activeModuleId = item.id">
            {{ item.label }}
            <span>{{ item.count }}</span>
          </button>
        </div>
        <label class="search-box">
          <i class="el-icon-search" aria-hidden="true"></i>
          <input v-model="keyword" type="search" placeholder="搜索素材卡…" autocomplete="off">
        </label>
      </div>

      <div class="list-head">
        <h2>{{ listTitle }}</h2>
        <span>{{ filteredCards.length }} 张</span>
      </div>

      <div v-if="loadError" class="load-error">
        素材卡加载失败，<button type="button" @click="loadCards">重试</button>
      </div>

      <div v-else v-loading="loading" class="card-grid">
        <article
          v-for="card in filteredCards"
          :key="card.id"
          class="material-card"
          :class="{ wide: card.cardType === 'table' && tableColumnCount(card) > 4 }">
          <div class="card-topline">
            <span class="type-tag" :class="card.cardType">
              <i :class="card.cardType === 'table' ? 'el-icon-s-grid' : 'el-icon-document'"></i>
              {{ card.cardType === 'table' ? '表格卡' : '文字卡' }}
            </span>
            <span v-if="card.moduleName" class="module-tag">{{ moduleLabel(card.moduleName) }}</span>
            <span class="card-metric">{{ cardMetric(card) }}</span>
          </div>

          <h3>{{ card.title }}</h3>
          <p v-if="card.summary" class="card-summary">{{ card.summary }}</p>

          <div v-if="card.cardType === 'table'" class="table-preview">
            <div class="mini-table" :style="miniTableStyle(card)">
              <span
                v-for="(column, columnIndex) in previewColumns(card)"
                :key="'h-' + columnIndex"
                class="mini-cell head">{{ column }}</span>
              <span
                v-for="(cell, cellIndex) in previewCells(card)"
                :key="'c-' + cellIndex"
                class="mini-cell">{{ cell }}</span>
            </div>
            <div class="table-preview-meta">
              <span>{{ tableColumnCount(card) }} 列 × {{ tableRowCount(card) }} 行</span>
              <span v-if="hasHiddenTableContent(card)">展开查看完整表格</span>
              <span v-else>完整内容</span>
            </div>
          </div>
          <div v-else class="text-preview markdown-body" v-html="card._html"></div>

          <div class="card-footer">
            <span class="card-source">{{ card.source || card.tags || '个人整理' }}</span>
            <div class="card-actions">
              <button type="button" title="查看" @click="openDetail(card)">
                <i class="el-icon-view"></i>
              </button>
              <button type="button" title="编辑" @click="openEdit(card)">
                <i class="el-icon-edit"></i>
              </button>
              <button class="danger" type="button" title="删除" @click="removeCard(card)">
                <i class="el-icon-delete"></i>
              </button>
            </div>
          </div>
        </article>

        <div v-if="!loading && !filteredCards.length" class="empty-state">
          <i class="el-icon-collection"></i>
          <strong>{{ cards.length ? '当前筛选下没有素材卡' : '还没有行测素材卡' }}</strong>
          <span v-if="cards.length">换个关键词或类别试试。</span>
          <span v-else>先把资料分析里的换算表、公式和易错点沉淀下来。</span>
          <button v-if="!cards.length" class="btn primary" type="button" @click="openCreate">新建第一张</button>
        </div>
      </div>
    </template>

    <!-- 抽卡复习 -->
    <section v-else class="review-stage">
      <div class="review-heading">
        <div>
          <div class="eyebrow">复习模式 · 先回想，再翻面</div>
          <h2>把知识从“看过”变成“想得起来”</h2>
        </div>
        <button class="btn ghost" type="button" @click="exitReviewMode">
          <i class="el-icon-back"></i>
          返回速记册
        </button>
      </div>

      <div v-if="!reviewTotal" class="review-empty">
        <i class="el-icon-collection"></i>
        <strong>当前没有可复习的素材卡</strong>
        <span>先在速记册里新建素材卡，或切换类别后再开始复习。</span>
        <button class="btn primary" type="button" @click="exitReviewMode">返回速记册</button>
      </div>

      <div v-else-if="reviewFinished" class="review-complete">
        <div class="complete-mark"><i class="el-icon-check"></i></div>
        <div class="eyebrow">本轮完成</div>
        <h2>这一轮已经全部掌握</h2>
        <p>复习不是一次看完，而是下次还能想起来。</p>
        <div class="review-result-stats">
          <div><strong>{{ reviewTotal }}</strong><span>本轮卡片</span></div>
          <div><strong>{{ reviewAgainCount }}</strong><span>再次复习</span></div>
          <div><strong>{{ reviewMasteredCount }}</strong><span>最终掌握</span></div>
        </div>
        <div class="review-complete-actions">
          <button class="btn ghost" type="button" @click="exitReviewMode">返回速记册</button>
          <button class="btn primary" type="button" @click="restartReviewMode">
            <i class="el-icon-refresh"></i>
            再来一轮
          </button>
        </div>
      </div>

      <article v-else-if="currentReviewCard" class="review-card">
        <div class="review-card-top">
          <div class="review-tags">
            <span class="type-tag" :class="currentReviewCard.cardType">
              {{ currentReviewCard.cardType === 'table' ? '表格卡' : '文字卡' }}
            </span>
            <span v-if="currentReviewCard.moduleName" class="module-tag">
              {{ moduleLabel(currentReviewCard.moduleName) }}
            </span>
          </div>
          <span class="review-count">
            已复习 {{ currentReviewCard.reviewCount || 0 }} 次
          </span>
        </div>

        <div class="review-progress">
          <div class="progress-text">
            <span>已掌握 {{ reviewMasteredCount }} / {{ reviewTotal }}</span>
            <span>{{ reviewProgress }}%</span>
          </div>
          <div class="progress-track"><span :style="{ width: reviewProgress + '%' }"></span></div>
        </div>

        <div class="review-question">
          <span class="question-kicker">请先试着复述</span>
          <h3>{{ currentReviewCard.title }}</h3>
          <p v-if="currentReviewCard.summary">{{ currentReviewCard.summary }}</p>
          <p v-else class="question-hint">想一想它的核心公式、使用条件或易错点。</p>
        </div>

        <div v-if="!reviewRevealed" class="review-locked">
          <i class="el-icon-view"></i>
          <strong>答案已盖住</strong>
          <span>先说出来，再打开对照，比直接看一眼更容易记住。</span>
          <button class="btn primary" type="button" @click="reviewRevealed = true">
            显示答案
          </button>
        </div>

        <div v-else class="review-answer">
          <div class="answer-label">
            <span>答案</span>
            <span v-if="currentReviewCard.source">{{ currentReviewCard.source }}</span>
          </div>
          <div v-if="currentReviewCard.cardType === 'table'" class="review-table-wrap">
            <table class="detail-table review-table">
              <thead>
                <tr>
                  <th
                    v-for="(column, index) in currentReviewCard._table.columns"
                    :key="'rh-' + index">
                    {{ column }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="(row, rowIndex) in currentReviewCard._table.rows"
                  :key="'rr-' + rowIndex">
                  <td
                    v-for="(cell, cellIndex) in row"
                    :key="'rc-' + cellIndex">
                    {{ cell }}
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
          <div v-else class="review-markdown markdown-body" v-html="currentReviewCard._html"></div>
        </div>

        <div class="review-actions">
          <template v-if="!reviewRevealed">
            <span>不用急着评价自己，先看答案再判断。</span>
          </template>
          <template v-else>
            <button
              class="btn review-again"
              type="button"
              :disabled="reviewSaving"
              @click="recordReview('again')">
              <i class="el-icon-refresh-left"></i>
              还要再复习
            </button>
            <button
              class="btn primary"
              type="button"
              :disabled="reviewSaving"
              @click="recordReview('mastered')">
              <i v-if="!reviewSaving" class="el-icon-check"></i>
              {{ reviewSaving ? '记录中…' : '记住了' }}
            </button>
          </template>
        </div>
      </article>
    </section>

    <!-- 素材详情 -->
    <el-dialog
      :title="detailCard ? detailCard.title : '素材卡详情'"
      v-model="detailVisible"
      width="900px"
      top="5vh"
      append-to-body
      custom-class="xingce-card-dialog">
      <div v-if="detailCard" class="detail-body">
        <div class="detail-meta">
          <span class="type-tag" :class="detailCard.cardType">
            {{ detailCard.cardType === 'table' ? '表格卡' : '文字卡' }}
          </span>
          <span v-if="detailCard.moduleName" class="module-tag">{{ moduleLabel(detailCard.moduleName) }}</span>
          <span v-if="detailCard.source">{{ detailCard.source }}</span>
          <span v-if="detailCard.tags">{{ detailCard.tags }}</span>
        </div>
        <p v-if="detailCard.summary" class="detail-summary">{{ detailCard.summary }}</p>

        <div v-if="detailCard.cardType === 'table'" class="detail-table-wrap">
          <table class="detail-table">
            <thead>
              <tr>
                <th v-for="(column, index) in detailCard._table.columns" :key="'dh-' + index">{{ column }}</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(row, rowIndex) in detailCard._table.rows" :key="'dr-' + rowIndex">
                <td v-for="(cell, cellIndex) in row" :key="'dc-' + cellIndex">{{ cell }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div v-else class="detail-markdown markdown-body" v-html="detailCard._html"></div>
      </div>
      <template #footer><span class="dialog-footer">
        <button class="btn ghost" type="button" @click="detailVisible = false">关闭</button>
        <button class="btn primary" type="button" @click="editFromDetail">
          <i class="el-icon-edit"></i>
          编辑
        </button>
      </span></template>
    </el-dialog>

    <!-- 新建 / 编辑 -->
    <el-dialog
      :title="editor.id ? '编辑素材卡' : '新建素材卡'"
      v-model="editor.visible"
      width="980px"
      top="4vh"
      append-to-body
      :close-on-click-modal="false"
      custom-class="xingce-card-dialog">
      <div class="editor-intro">
        文字卡适合口诀、公式与易错点；表格卡支持任意行列，也支持粘贴 Markdown 表格自动解析。
      </div>

      <div class="field">
        <span class="field-label">卡片类型</span>
        <div class="type-switch">
          <button
            type="button"
            :class="{ active: editor.cardType === 'text' }"
            @click="editor.cardType = 'text'">
            <i class="el-icon-document"></i>
            文字卡
          </button>
          <button
            type="button"
            :class="{ active: editor.cardType === 'table' }"
            @click="editor.cardType = 'table'">
            <i class="el-icon-s-grid"></i>
            表格卡
          </button>
        </div>
      </div>

      <div class="form-row">
        <label class="field grow">
          <span class="field-label">标题</span>
          <input v-model.trim="editor.title" class="text-input" maxlength="255" placeholder="例如：百化分速记表">
        </label>
        <label class="field module-field">
          <span class="field-label">类别</span>
          <select v-model="editor.moduleId" class="text-input">
            <option :value="null">未分类</option>
            <option v-for="module in modules" :key="module.id" :value="module.id">
              {{ moduleLabel(module.name) }}
            </option>
          </select>
        </label>
      </div>

      <div class="form-row">
        <label class="field grow">
          <span class="field-label">一句话说明</span>
          <input v-model.trim="editor.summary" class="text-input" maxlength="500" placeholder="这张卡解决什么问题？">
        </label>
        <label class="field grow">
          <span class="field-label">来源</span>
          <input v-model.trim="editor.source" class="text-input" maxlength="255" placeholder="例如：资料分析 · 基期量">
        </label>
      </div>

      <label class="field">
        <span class="field-label">标签</span>
        <input v-model.trim="editor.tags" class="text-input" maxlength="255" placeholder="可选，用逗号分隔，例如：百化分,资料分析,速记">
      </label>

      <div v-if="editor.cardType === 'text'" class="field">
        <span class="field-label">正文</span>
        <textarea
          v-model="editor.content"
          class="content-editor"
          placeholder="支持 Markdown 与 LaTeX，例如：$\\frac{现期量}{1+r}$"></textarea>
        <div class="field-hint">行内公式用 $...$，独立公式用 $$...$$。</div>
      </div>

      <div v-else class="table-editor-section">
        <div class="table-tools">
          <span class="field-label">表格内容</span>
          <button class="mini-action" type="button" @click="toggleMarkdownPaste">
            <i class="el-icon-document-copy"></i>
            {{ markdownPasteOpen ? '收起 Markdown' : '粘贴 Markdown 表格' }}
          </button>
        </div>

        <div v-if="markdownPasteOpen" class="markdown-paste">
          <textarea
            v-model="markdownPaste"
            class="markdown-input"
            placeholder="| 考点 | 题目问法 | 核心公式 |&#10+| --- | --- | --- |&#10+| 基期量 | 已知现期量和增长率 | 现期量 ÷ (1+r) |"></textarea>
          <div class="markdown-actions">
            <span>自动识别表头和分隔行</span>
            <button class="mini-action solid" type="button" @click="parseMarkdownTable">
              <i class="el-icon-magic-stick"></i>
              解析表格
            </button>
          </div>
        </div>

        <div class="table-editor-scroll">
          <div class="table-editor" :style="editorGridStyle">
            <span></span>
            <div
              v-for="(column, columnIndex) in editor.table.columns"
              :key="'eh-' + columnIndex"
              class="header-editor-cell">
              <input
                class="cell-input"
                :value="column"
                :aria-label="'第 ' + (columnIndex + 1) + ' 列表头'"
                @input="setColumn(columnIndex, $event.target.value)">
              <button
                type="button"
                title="删除此列"
                :disabled="editor.table.columns.length <= 1"
                @click="removeColumn(columnIndex)">
                <i class="el-icon-close"></i>
              </button>
            </div>
            <span></span>

            <template v-for="(row, rowIndex) in editor.table.rows" :key="'row-' + rowIndex">
              <span class="row-number">{{ rowIndex + 1 }}</span>
              <input
                v-for="(cell, columnIndex) in row"
                :key="'ec-' + rowIndex + '-' + columnIndex"
                class="cell-input"
                :value="cell"
                :aria-label="'第 ' + (rowIndex + 1) + ' 行第 ' + (columnIndex + 1) + ' 列'"
                @input="setCell(rowIndex, columnIndex, $event.target.value)">
              <button
                class="row-remove"
                type="button"
                title="删除此行"
                :disabled="editor.table.rows.length <= 1"
                @click="removeRow(rowIndex)">
                <i class="el-icon-delete"></i>
              </button>
            </template>
          </div>
        </div>

        <div class="table-builder-actions">
          <button class="mini-action" type="button" @click="addColumn">
            <i class="el-icon-plus"></i>
            添加列
          </button>
          <button class="mini-action" type="button" @click="addRow">
            <i class="el-icon-plus"></i>
            添加行
          </button>
          <span>{{ editor.table.columns.length }} 列 × {{ editor.table.rows.length }} 行</span>
        </div>
      </div>

      <template #footer><span class="dialog-footer">
        <button class="btn ghost" type="button" :disabled="saving" @click="editor.visible = false">取消</button>
        <button class="btn primary" type="button" :disabled="saving" @click="saveCard">
          <i v-if="!saving" class="el-icon-check"></i>
          {{ saving ? '保存中…' : '保存素材卡' }}
        </button>
      </span></template>
    </el-dialog>
  </div>
</template>

<script>
import 'github-markdown-css/github-markdown.css'
import { renderMarkdown } from '@shared/utils/markdown'
import { listModules } from '@shared/api/blog_workbench/xingce'
import {
  listMaterialCard,
  addMaterialCard,
  updateMaterialCard,
  reviewMaterialCard,
  delMaterialCard
} from '@shared/api/blog_workbench/xingceCard'

const MODULE_LABELS = {
  常识: '常识判断',
  言语: '言语理解',
  数量: '数量关系',
  判断: '判断推理',
  资料: '资料分析',
  政治: '政治理论'
}

const BAIHUAFEN_PAIRS = [
  ['5.3%', '1/19'], ['7.7%', '1/13'], ['12%', '1/8.3'], ['16%', '1/6.25'], ['24%', '1/4.2'],
  ['5.6%', '1/18'], ['8.3%', '1/12'], ['12.5%', '1/8'], ['16.7%', '1/6'], ['27%', '1/3.7'],
  ['5.9%', '1/17'], ['9.1%', '1/11'], ['13%', '1/7.7'], ['17%', '1/5.9'], ['28.6%', '1/3.5'],
  ['6.25%', '1/16'], ['9.5%', '1/10.5'], ['14%', '1/7.1'], ['18%', '1/5.6'], ['37%', '1/2.7'],
  ['6.7%', '1/15'], ['10.5%', '1/9.5'], ['14.3%', '1/7'], ['19%', '1/5.3'], ['42%', '1/2.4'],
  ['7.1%', '1/14'], ['11.1%', '1/9'], ['15%', '1/6.7'], ['22.2%', '1/4.5'], ['67%', '1/1.5']
]

function fractionDenominator(value) {
  const match = String(value || '').trim().match(/^1\s*\/\s*(\d+(?:\.\d+)?)$/)
  return match ? Number(match[1]) : 0
}

function buildTwoPairTable(pairs) {
  const sortedPairs = pairs.slice().sort((left, right) => {
    return fractionDenominator(right[1]) - fractionDenominator(left[1])
  })
  const rows = []
  for (let index = 0; index < sortedPairs.length; index += 2) {
    const left = sortedPairs[index] || ['', '']
    const right = sortedPairs[index + 1] || ['', '']
    rows.push([left[0] || '', left[1] || '', right[0] || '', right[1] || ''])
  }
  return {
    columns: ['百分数', '分数', '百分数', '分数'],
    rows
  }
}

const BAIHUAFEN_TABLE = buildTwoPairTable(BAIHUAFEN_PAIRS)

function defaultTable() {
  return {
    columns: ['项目', '内容', '备注'],
    rows: [
      ['', '', ''],
      ['', '', ''],
      ['', '', '']
    ]
  }
}

function emptyEditor() {
  return {
    visible: false,
    id: null,
    title: '',
    summary: '',
    cardType: 'text',
    moduleId: null,
    tags: '',
    source: '',
    content: '',
    table: defaultTable()
  }
}

function decodeTable(raw) {
  try {
    const value = typeof raw === 'string' ? JSON.parse(raw || '{}') : raw
    const columns = Array.isArray(value.columns) ? value.columns.map(item => String(item)) : []
    const rows = Array.isArray(value.rows)
      ? value.rows.map(row => columns.map((_, index) => String((row || [])[index] || '')))
      : []
    if (!columns.length) {
      return defaultTable()
    }
    return {
      columns,
      rows: rows.length ? rows : [columns.map(() => '')]
    }
  } catch (e) {
    return defaultTable()
  }
}

function normalizeCard(card) {
  const sourceTable = decodeTable(card.contentJson)
  const table = card.title === '百化分速记表'
    ? buildTwoPairTable(sourceTable.rows.reduce((pairs, row) => {
      for (let index = 0; index < row.length; index += 2) {
        if (row[index] || row[index + 1]) {
          pairs.push([row[index] || '', row[index + 1] || ''])
        }
      }
      return pairs
    }, []))
    : sourceTable
  return Object.assign({}, card, {
    cardType: card.cardType === 'table' ? 'table' : 'text',
    _table: table,
    _html: renderMarkdown(card.content || '')
  })
}

function splitMarkdownRow(line) {
  let source = line.trim()
  if (source.startsWith('|')) {
    source = source.slice(1)
  }
  if (source.endsWith('|') && !source.endsWith('\\|')) {
    source = source.slice(0, -1)
  }
  const cells = []
  let current = ''
  for (let index = 0; index < source.length; index += 1) {
    const char = source[index]
    if (char === '\\' && source[index + 1] === '|') {
      current += '|'
      index += 1
    } else if (char === '|') {
      cells.push(current.trim())
      current = ''
    } else {
      current += char
    }
  }
  cells.push(current.trim())
  return cells
}

export default {
  name: 'XingceCardsPanel',
  data() {
    return {
      loading: false,
      loadError: false,
      saving: false,
      cards: [],
      modules: [],
      mode: 'browse',
      activeModuleId: null,
      keyword: '',
      detailVisible: false,
      detailCard: null,
      editor: emptyEditor(),
      markdownPasteOpen: false,
      markdownPaste: '',
      reviewQueue: [],
      reviewIndex: 0,
      reviewTotal: 0,
      reviewRevealed: false,
      reviewSaving: false,
      reviewMasteredIds: [],
      reviewAgainCount: 0
    }
  },
  computed: {
    moduleChipOptions() {
      const options = this.modules.map(module => ({
        key: 'm-' + module.id,
        id: module.id,
        label: this.moduleLabel(module.name),
        count: this.cards.filter(card => card.moduleId === module.id).length
      })).filter(item => item.count > 0)
      const uncategorized = this.cards.filter(card => !card.moduleId).length
      if (uncategorized) {
        options.push({
          key: 'uncategorized',
          id: 0,
          label: '未分类',
          count: uncategorized
        })
      }
      return options
    },
    filteredCards() {
      const keyword = this.keyword.trim().toLowerCase()
      return this.cards.filter(card => {
        if (this.activeModuleId === 0 && card.moduleId) {
          return false
        }
        if (this.activeModuleId !== null && this.activeModuleId !== 0 && card.moduleId !== this.activeModuleId) {
          return false
        }
        if (!keyword) {
          return true
        }
        const tableText = card.cardType === 'table'
          ? card._table.columns.concat(card._table.rows.reduce((all, row) => all.concat(row), [])).join(' ')
          : ''
        const haystack = [
          card.title,
          card.summary,
          card.content,
          tableText,
          card.tags,
          card.source,
          this.moduleLabel(card.moduleName)
        ].join(' ').toLowerCase()
        return haystack.indexOf(keyword) >= 0
      })
    },
    listTitle() {
      if (this.activeModuleId === null) {
        return '全部速记'
      }
      if (this.activeModuleId === 0) {
        return '未分类速记'
      }
      const module = this.modules.find(item => item.id === this.activeModuleId)
      return module ? this.moduleLabel(module.name) + '速记' : '素材速记'
    },
    currentReviewCard() {
      return this.reviewQueue[this.reviewIndex] || null
    },
    reviewMasteredCount() {
      return this.reviewMasteredIds.length
    },
    reviewProgress() {
      if (!this.reviewTotal) {
        return 0
      }
      return Math.min(100, Math.round(this.reviewMasteredCount / this.reviewTotal * 100))
    },
    reviewFinished() {
      return this.reviewQueue.length > 0 && this.reviewIndex >= this.reviewQueue.length
    },
    reviewBadge() {
      return this.cards.length ? this.cards.length + ' 张' : '暂无'
    },
    editorGridStyle() {
      const count = this.editor.table.columns.length
      return {
        gridTemplateColumns: '34px repeat(' + count + ', minmax(120px, 1fr)) 36px',
        minWidth: Math.max(560, count * 132 + 82) + 'px'
      }
    }
  },
  created() {
    this.loadModules()
    this.loadCards()
  },
  methods: {
    moduleLabel(name) {
      if (!name) {
        return '未分类'
      }
      return MODULE_LABELS[name] || name
    },
    loadModules() {
      listModules()
        .then(res => {
          if (res.code === 200 || res.code === 0) {
            this.modules = res.data || []
            if (this.editor.moduleId === null && this.modules.length) {
              const preferred = this.modules.find(item => item.name === '资料') || this.modules[0]
              this.editor.moduleId = preferred.id
            }
          }
        })
        .catch(() => {})
    },
    loadCards() {
      this.loading = true
      this.loadError = false
      listMaterialCard({ pageNum: 1, pageSize: 200 })
        .then(res => {
          if (res.code === 200 || res.code === 0) {
            this.cards = (res.rows || []).map(normalizeCard)
          } else {
            this.loadError = true
          }
        })
        .catch(() => {
          this.loadError = true
        })
        .finally(() => {
          this.loading = false
        })
    },
    openReviewMode() {
      if (this.mode !== 'review') {
        this.startReviewMode()
      }
    },
    startReviewMode() {
      const source = this.filteredCards.slice().sort((a, b) => {
        const aTime = a.lastReviewTime ? Date.parse(a.lastReviewTime) : 0
        const bTime = b.lastReviewTime ? Date.parse(b.lastReviewTime) : 0
        if (!aTime && bTime) {
          return -1
        }
        if (aTime && !bTime) {
          return 1
        }
        return aTime - bTime
      })
      this.mode = 'review'
      this.reviewQueue = source
      this.reviewIndex = 0
      this.reviewTotal = source.length
      this.reviewRevealed = false
      this.reviewSaving = false
      this.reviewMasteredIds = []
      this.reviewAgainCount = 0
    },
    restartReviewMode() {
      this.startReviewMode()
    },
    exitReviewMode() {
      this.mode = 'browse'
      this.reviewRevealed = false
      this.reviewSaving = false
    },
    recordReview(result) {
      const card = this.currentReviewCard
      if (!card || this.reviewSaving) {
        return
      }
      this.reviewSaving = true
      reviewMaterialCard(card.id)
        .then(res => {
          if (res.code !== 200 && res.code !== 0) {
            return
          }
          const updated = normalizeCard(res.data)
          const cardIndex = this.cards.findIndex(item => item.id === updated.id)
          if (cardIndex >= 0) {
            this.cards.splice(cardIndex, 1, updated)
          }
          this.reviewQueue.splice(this.reviewIndex, 1, updated)

          if (result === 'mastered') {
            if (this.reviewMasteredIds.indexOf(updated.id) < 0) {
              this.reviewMasteredIds.push(updated.id)
            }
            this.reviewIndex += 1
          } else {
            this.reviewAgainCount += 1
            const current = this.reviewQueue.splice(this.reviewIndex, 1)[0]
            const insertAt = Math.min(this.reviewQueue.length, this.reviewIndex + 2)
            this.reviewQueue.splice(insertAt, 0, current)
          }
          this.reviewRevealed = false
        })
        .catch(() => {})
        .finally(() => {
          this.reviewSaving = false
        })
    },
    tableColumnCount(card) {
      return card._table.columns.length
    },
    tableRowCount(card) {
      return card._table.rows.length
    },
    previewColumns(card) {
      return card._table.columns.slice(0, 4)
    },
    previewCells(card) {
      const columns = this.previewColumns(card)
      return card._table.rows.slice(0, 3).reduce((all, row) => {
        return all.concat(columns.map((_, index) => row[index] || ''))
      }, [])
    },
    miniTableStyle(card) {
      const count = this.previewColumns(card).length || 1
      return {
        gridTemplateColumns: 'repeat(' + count + ', minmax(72px, 1fr))'
      }
    },
    hasHiddenTableContent(card) {
      return card._table.columns.length > 4 || card._table.rows.length > 3
    },
    cardMetric(card) {
      return card.cardType === 'table'
        ? card._table.columns.length + ' 列 × ' + card._table.rows.length + ' 行'
        : 'Markdown'
    },
    openDetail(card) {
      this.detailCard = card
      this.detailVisible = true
    },
    openCreate() {
      const state = emptyEditor()
      state.visible = true
      const preferred = this.modules.find(item => item.name === '资料') || this.modules[0]
      state.moduleId = preferred ? preferred.id : null
      this.editor = state
      this.markdownPasteOpen = false
      this.markdownPaste = ''
    },
    openEdit(card) {
      this.editor = {
        visible: true,
        id: card.id,
        title: card.title || '',
        summary: card.summary || '',
        cardType: card.cardType,
        moduleId: card.moduleId || null,
        tags: card.tags || '',
        source: card.source || '',
        content: card.content || '',
        table: {
          columns: card._table.columns.slice(),
          rows: card._table.rows.map(row => row.slice())
        }
      }
      this.markdownPasteOpen = false
      this.markdownPaste = ''
    },
    editFromDetail() {
      const card = this.detailCard
      this.detailVisible = false
      if (card) {
        this.openEdit(card)
      }
    },
    saveCard() {
      if (!this.editor.title.trim()) {
        this.$message.warning('请先填写标题')
        return
      }

      let content = ''
      let contentJson = ''
      if (this.editor.cardType === 'text') {
        content = this.editor.content.trim()
        if (!content) {
          this.$message.warning('文字卡需要填写正文')
          return
        }
      } else {
        const columns = this.editor.table.columns.map(item => item.trim())
        const rows = this.editor.table.rows
          .map(row => row.map(cell => cell.trim()))
          .filter(row => row.some(Boolean))
        if (columns.some(column => !column)) {
          this.$message.warning('请补全列表头')
          return
        }
        if (!rows.length) {
          this.$message.warning('表格卡至少需要一行内容')
          return
        }
        contentJson = JSON.stringify({
          columns,
          rows: rows.map(row => columns.map((_, index) => row[index] || ''))
        })
      }

      const payload = {
        id: this.editor.id,
        title: this.editor.title.trim(),
        summary: this.editor.summary.trim(),
        cardType: this.editor.cardType,
        moduleId: this.editor.moduleId || null,
        tags: this.editor.tags.trim(),
        source: this.editor.source.trim(),
        content,
        contentJson
      }
      this.saving = true
      const request = this.editor.id
        ? updateMaterialCard(payload)
        : addMaterialCard(payload)
      request
        .then(res => {
          if (res.code === 200 || res.code === 0) {
            this.$message.success(this.editor.id ? '素材卡已更新' : '素材卡已创建')
            this.editor.visible = false
            this.loadCards()
          }
        })
        .catch(() => {})
        .finally(() => {
          this.saving = false
        })
    },
    removeCard(card) {
      this.$confirm('删除「' + card.title + '」？删除后无法恢复。', '提示', {
        type: 'warning',
        confirmButtonText: '删除',
        cancelButtonText: '取消'
      })
        .then(() => delMaterialCard(card.id))
        .then(res => {
          if (res && (res.code === 200 || res.code === 0)) {
            this.$message.success('已删除')
            if (this.detailCard && this.detailCard.id === card.id) {
              this.detailVisible = false
            }
            this.loadCards()
          }
        })
        .catch(() => {})
    },
    setColumn(columnIndex, value) {
      this.editor.table.columns[columnIndex] = value
    },
    setCell(rowIndex, columnIndex, value) {
      this.editor.table.rows[rowIndex][columnIndex] = value
    },
    addColumn() {
      this.editor.table.columns.push('新列 ' + (this.editor.table.columns.length + 1))
      this.editor.table.rows.forEach(row => row.push(''))
    },
    removeColumn(columnIndex) {
      if (this.editor.table.columns.length <= 1) {
        return
      }
      this.editor.table.columns.splice(columnIndex, 1)
      this.editor.table.rows.forEach(row => row.splice(columnIndex, 1))
    },
    addRow() {
      this.editor.table.rows.push(this.editor.table.columns.map(() => ''))
    },
    removeRow(rowIndex) {
      if (this.editor.table.rows.length <= 1) {
        return
      }
      this.editor.table.rows.splice(rowIndex, 1)
    },
    toggleMarkdownPaste() {
      this.markdownPasteOpen = !this.markdownPasteOpen
    },
    parseMarkdownTable() {
      const lines = this.markdownPaste
        .split(/\r?\n/)
        .map(line => line.trim())
        .filter(line => line.includes('|'))
      const cells = lines.map(splitMarkdownRow)
      const dataRows = cells.filter(row => !row.every(cell => /^:?-{3,}:?$/.test(cell)))
      if (dataRows.length < 2) {
        this.$message.warning('没有识别到有效的 Markdown 表格')
        return
      }
      const width = Math.max.apply(null, dataRows.map(row => row.length))
      const normalized = dataRows.map(row => {
        return Array.from({ length: width }, (_, index) => row[index] || '')
      })
      this.editor.table = {
        columns: normalized[0],
        rows: normalized.slice(1)
      }
      this.markdownPasteOpen = false
      this.$message.success('已解析 ' + width + ' 列 × ' + (normalized.length - 1) + ' 行')
    },
    importBaihuafen() {
      if (this.cards.some(card => card.title === '百化分速记表')) {
        this.$message.info('百化分速记表已经在素材库中')
        return
      }
      const module = this.modules.find(item => item.name === '资料')
      const payload = {
        title: '百化分速记表',
        summary: '百分数、分数与常用近似值的快速换算，资料分析估算时直接调用。',
        cardType: 'table',
        moduleId: module ? module.id : null,
        tags: '百化分,资料分析,速记',
        source: '行测 · 资料分析 · 百化分',
        content: '',
        contentJson: JSON.stringify(BAIHUAFEN_TABLE)
      }
      addMaterialCard(payload)
        .then(res => {
          if (res.code === 200 || res.code === 0) {
            this.$message.success('百化分速记表已导入')
            this.loadCards()
          }
        })
        .catch(() => {})
    }
  }
}
</script>

<style lang="scss" scoped>
@use "sass:color";

.xingce-cards-page {
  @include wb-pane;
  overflow-y: auto;
}

.page-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  padding-bottom: 18px;
  border-bottom: 1px solid rgba(74, 124, 116, 0.14);

  h1 {
    margin: 3px 0 6px;
    font-family: $blog-font-kaiti;
    font-size: 27px;
    line-height: 1.25;
    letter-spacing: 3px;
    color: $gk-text-main;
  }

  p {
    margin: 0;
    font-size: 13.5px;
    line-height: 1.8;
    color: $gk-text-soft;
  }
}

.eyebrow {
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 3px;
  color: $gk-accent-coral;
}

.head-actions {
  display: flex;
  align-items: center;
  gap: 9px;
  flex-shrink: 0;
}

.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  min-height: 36px;
  padding: 8px 15px;
  border: 1px solid transparent;
  border-radius: 8px;
  outline: none;
  font-family: inherit;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.18s ease, border-color 0.18s ease, color 0.18s ease;

  &.primary {
    background: $gk-accent-blue;
    color: #fff;
    box-shadow: 0 5px 16px rgba(74, 124, 116, 0.2);

    &:hover:not(:disabled) {
      background: color.adjust($gk-accent-blue, $lightness: -5%);
    }
  }

  &.ghost {
    border-color: rgba(74, 124, 116, 0.28);
    background: rgba(255, 255, 255, 0.55);
    color: $gk-accent-blue;

    &:hover:not(:disabled) {
      background: $gk-accent-soft;
    }
  }

  &:disabled {
    opacity: 0.5;
    cursor: default;
  }
}

.mode-row {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}

.segmented,
.type-switch {
  display: inline-flex;
  padding: 3px;
  border: 1px solid $gk-glass-border;
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.45);

  button {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    min-height: 31px;
    padding: 5px 12px;
    border: 0;
    border-radius: 6px;
    outline: none;
    background: transparent;
    color: $gk-text-soft;
    font-family: inherit;
    font-size: 12.5px;
    cursor: pointer;

    &.active {
      background: rgba(255, 255, 255, 0.94);
      color: $gk-accent-blue;
      font-weight: 600;
      box-shadow: 0 2px 8px rgba(60, 80, 72, 0.1);
    }

    &:disabled {
      cursor: not-allowed;
      opacity: 0.72;
    }
  }
}

.review-badge {
  min-width: 30px;
  padding: 1px 6px;
  border-radius: 9px;
  background: rgba(74, 124, 116, 0.1);
  color: $gk-accent-blue;
  font-size: 9px;
  font-weight: 700;
  text-align: center;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 18px;
}

.chips {
  display: flex;
  align-items: center;
  gap: 7px;
  flex-wrap: wrap;

  button {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    min-height: 31px;
    padding: 5px 12px;
    border: 1px solid $gk-glass-border;
    border-radius: 18px;
    outline: none;
    background: rgba(255, 255, 255, 0.52);
    color: $gk-text-main;
    font-family: inherit;
    font-size: 12px;
    cursor: pointer;
    transition: all 0.18s ease;

    span {
      color: $gk-text-soft;
      font-size: 10px;
    }

    &:hover {
      background: $gk-accent-soft;
    }

    &.active {
      border-color: $gk-accent-blue;
      background: $gk-accent-blue;
      color: #fff;
      font-weight: 600;

      span {
        color: rgba(255, 255, 255, 0.76);
      }
    }
  }
}

.search-box {
  display: flex;
  align-items: center;
  gap: 7px;
  width: 210px;
  min-height: 34px;
  margin-left: auto;
  padding: 0 12px;
  border: 1px solid $gk-glass-border;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.58);
  color: $gk-text-soft;

  &:focus-within {
    border-color: $gk-accent-blue;
    background: rgba(255, 255, 255, 0.86);
  }

  input {
    flex: 1;
    min-width: 0;
    border: 0;
    outline: none;
    background: transparent;
    color: $gk-text-main;
    font-family: inherit;
    font-size: 12.5px;
  }
}

.list-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 24px 0 12px;

  h2 {
    margin: 0;
    font-family: $blog-font-wenkai;
    font-size: 16px;
    color: $gk-text-main;
    letter-spacing: 1px;
  }

  span {
    color: $gk-text-soft;
    font-size: 11.5px;
  }
}

.card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  grid-auto-flow: dense;
  gap: 16px;
  min-height: 180px;
  padding-bottom: 24px;
}

.material-card {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 328px;
  padding: 17px 18px 14px;
  border: 1px solid $gk-glass-border;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.67);
  box-shadow: 0 5px 20px rgba(60, 80, 72, 0.08);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  transition: border-color 0.18s ease, box-shadow 0.18s ease, transform 0.18s ease;

  &:hover {
    border-color: rgba(74, 124, 116, 0.26);
    box-shadow: 0 9px 25px rgba(60, 80, 72, 0.12);
    transform: translateY(-1px);
  }

  &.wide {
    grid-column: span 2;
  }

  h3 {
    margin: 13px 0 5px;
    overflow: hidden;
    color: $gk-text-main;
    font-family: $blog-font-wenkai;
    font-size: 17px;
    line-height: 1.55;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.card-topline {
  display: flex;
  align-items: center;
  gap: 7px;
  min-width: 0;
}

.type-tag,
.module-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
  padding: 3px 8px;
  border-radius: 12px;
  font-size: 10.5px;
  line-height: 1.4;
}

.type-tag {
  background: rgba(74, 124, 116, 0.1);
  color: $gk-accent-blue;

  &.table {
    background: rgba(200, 121, 75, 0.11);
    color: $gk-accent-coral;
  }
}

.module-tag {
  background: rgba(255, 255, 255, 0.72);
  color: $gk-text-soft;
  border: 1px solid rgba(74, 124, 116, 0.11);
}

.card-metric {
  min-width: 0;
  margin-left: auto;
  overflow: hidden;
  color: $gk-text-soft;
  font-size: 10.5px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.card-summary {
  display: -webkit-box;
  min-height: 37px;
  margin: 0 0 10px;
  overflow: hidden;
  color: $gk-text-soft;
  font-size: 12px;
  line-height: 1.55;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.text-preview {
  position: relative;
  flex: 1;
  min-height: 145px;
  max-height: 180px;
  overflow: hidden;
  padding: 11px 12px;
  border-left: 2px solid rgba(74, 124, 116, 0.25);
  background: rgba(248, 249, 246, 0.64);
  color: #414b47;
  font-size: 12px;
  line-height: 1.75;

  &::after {
    position: absolute;
    right: 0;
    bottom: 0;
    left: 0;
    height: 38px;
    background: linear-gradient(transparent, rgba(248, 249, 246, 0.96));
    content: '';
  }
}

.table-preview {
  flex: 1;
  min-height: 145px;
  overflow: hidden;
}

.mini-table {
  display: grid;
  overflow: hidden;
  border: 1px solid rgba(74, 124, 116, 0.15);
  border-radius: 6px;
  background: rgba(255, 255, 255, 0.72);
}

.mini-cell {
  min-width: 0;
  padding: 6px 7px;
  overflow: hidden;
  border-right: 1px solid rgba(74, 124, 116, 0.1);
  border-bottom: 1px solid rgba(74, 124, 116, 0.1);
  color: #45504c;
  font-size: 10.5px;
  line-height: 1.45;
  text-overflow: ellipsis;
  white-space: nowrap;

  &.head {
    background: rgba(74, 124, 116, 0.08);
    color: $gk-accent-blue;
    font-weight: 600;
  }
}

.table-preview-meta {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  padding: 8px 2px 0;
  color: $gk-text-soft;
  font-size: 10.5px;
}

.card-footer {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 11px;
  padding-top: 10px;
  border-top: 1px dashed rgba(74, 124, 116, 0.14);
}

.card-source {
  min-width: 0;
  overflow: hidden;
  color: $gk-text-soft;
  font-size: 10.5px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.card-actions {
  display: flex;
  gap: 4px;
  margin-left: auto;

  button {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 28px;
    height: 28px;
    border: 1px solid transparent;
    border-radius: 6px;
    outline: none;
    background: transparent;
    color: $gk-text-soft;
    font-size: 14px;
    cursor: pointer;

    &:hover {
      border-color: rgba(74, 124, 116, 0.16);
      background: $gk-accent-soft;
      color: $gk-accent-blue;
    }

    &.danger:hover {
      border-color: rgba(185, 28, 28, 0.14);
      background: rgba(185, 28, 28, 0.07);
      color: #b91c1c;
    }
  }
}

.empty-state,
.load-error {
  grid-column: 1 / -1;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  min-height: 240px;
  color: $gk-text-soft;
  font-size: 13px;
  text-align: center;

  i {
    margin-bottom: 12px;
    color: rgba(74, 124, 116, 0.4);
    font-size: 34px;
  }

  strong {
    margin-bottom: 7px;
    color: $gk-text-main;
    font-family: $blog-font-wenkai;
    font-size: 16px;
  }

  .btn {
    margin-top: 16px;
  }
}

.load-error {
  min-height: 160px;

  button {
    margin-left: 4px;
    border: 0;
    background: transparent;
    color: $gk-accent-blue;
    font-family: inherit;
    font-weight: 600;
    text-decoration: underline;
    cursor: pointer;
  }
}

.review-stage {
  padding: 20px 0 32px;
}

.review-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 18px;
  padding-bottom: 17px;
  border-bottom: 1px solid rgba(74, 124, 116, 0.13);

  h2 {
    margin: 4px 0 0;
    color: $gk-text-main;
    font-family: $blog-font-wenkai;
    font-size: 21px;
    line-height: 1.5;
    letter-spacing: 1px;
  }
}

.review-empty {
  display: flex;
  align-items: center;
  flex-direction: column;
  justify-content: center;
  min-height: 380px;
  color: $gk-text-soft;
  text-align: center;

  > i {
    margin-bottom: 13px;
    color: rgba(74, 124, 116, 0.4);
    font-size: 38px;
  }

  strong {
    margin-bottom: 7px;
    color: $gk-text-main;
    font-family: $blog-font-wenkai;
    font-size: 18px;
  }

  span {
    margin-bottom: 18px;
    font-size: 13px;
  }
}

.review-complete {
  max-width: 680px;
  margin: 38px auto 0;
  padding: 36px 34px 32px;
  border: 1px solid $gk-glass-border;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.68);
  box-shadow: 0 12px 34px rgba(60, 80, 72, 0.11);
  text-align: center;

  h2 {
    margin: 8px 0 7px;
    color: $gk-text-main;
    font-family: $blog-font-wenkai;
    font-size: 25px;
    letter-spacing: 2px;
  }

  > p {
    margin: 0;
    color: $gk-text-soft;
    font-size: 13px;
  }
}

.complete-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 58px;
  height: 58px;
  margin-bottom: 14px;
  border: 1px solid rgba(74, 124, 116, 0.16);
  border-radius: 50%;
  background: $gk-accent-soft;
  color: $gk-accent-blue;
  font-size: 28px;
}

.review-result-stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  margin: 26px 0;
  padding: 18px 0;
  border-top: 1px dashed rgba(74, 124, 116, 0.15);
  border-bottom: 1px dashed rgba(74, 124, 116, 0.15);

  div {
    display: flex;
    align-items: center;
    flex-direction: column;
    gap: 5px;
  }

  div + div {
    border-left: 1px solid rgba(74, 124, 116, 0.1);
  }

  strong {
    color: $gk-accent-blue;
    font-family: $blog-font-wenkai;
    font-size: 24px;
    line-height: 1;
  }

  span {
    color: $gk-text-soft;
    font-size: 11px;
  }
}

.review-complete-actions {
  display: flex;
  justify-content: center;
  gap: 9px;
}

.review-card {
  max-width: 980px;
  margin: 22px auto 0;
  padding: 21px 23px 18px;
  border: 1px solid $gk-glass-border;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.7);
  box-shadow: 0 10px 32px rgba(60, 80, 72, 0.1);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
}

.review-card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.review-tags {
  display: flex;
  align-items: center;
  gap: 7px;
  flex-wrap: wrap;
}

.review-count {
  flex-shrink: 0;
  color: $gk-text-soft;
  font-size: 10.5px;
}

.review-progress {
  margin: 17px 0 20px;
}

.progress-text {
  display: flex;
  justify-content: space-between;
  margin-bottom: 7px;
  color: $gk-text-soft;
  font-size: 10.5px;
}

.progress-track {
  height: 5px;
  overflow: hidden;
  border-radius: 5px;
  background: rgba(74, 124, 116, 0.1);

  span {
    display: block;
    height: 100%;
    border-radius: inherit;
    background: $gk-accent-blue;
    transition: width 0.24s ease;
  }
}

.review-question {
  padding: 23px 22px 21px;
  border: 1px solid rgba(74, 124, 116, 0.12);
  border-radius: 8px;
  background: rgba(248, 249, 246, 0.65);
  text-align: center;

  h3 {
    margin: 8px auto 9px;
    max-width: 760px;
    color: $gk-text-main;
    font-family: $blog-font-wenkai;
    font-size: 24px;
    line-height: 1.55;
    letter-spacing: 1px;
  }

  p {
    max-width: 700px;
    margin: 0 auto;
    color: $gk-text-soft;
    font-size: 13px;
    line-height: 1.8;
  }
}

.question-kicker {
  color: $gk-accent-coral;
  font-size: 10.5px;
  font-weight: 600;
  letter-spacing: 2px;
}

.question-hint {
  color: rgba(74, 124, 116, 0.65) !important;
}

.review-locked {
  display: flex;
  align-items: center;
  flex-direction: column;
  justify-content: center;
  min-height: 190px;
  margin-top: 14px;
  padding: 20px;
  border: 1px dashed rgba(74, 124, 116, 0.22);
  border-radius: 8px;
  color: $gk-text-soft;
  text-align: center;

  > i {
    margin-bottom: 8px;
    color: rgba(74, 124, 116, 0.45);
    font-size: 26px;
  }

  strong {
    margin-bottom: 5px;
    color: $gk-text-main;
    font-family: $blog-font-wenkai;
    font-size: 16px;
  }

  span {
    margin-bottom: 15px;
    font-size: 12px;
  }
}

.review-answer {
  margin-top: 14px;
  padding: 14px;
  border: 1px solid rgba(74, 124, 116, 0.13);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.68);
}

.answer-label {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 11px;
  color: $gk-text-soft;
  font-size: 10.5px;

  span:first-child {
    color: $gk-accent-blue;
    font-weight: 600;
    letter-spacing: 1px;
  }
}

.review-table-wrap {
  max-width: 100%;
  overflow: auto;
  border: 1px solid rgba(74, 124, 116, 0.14);
  border-radius: 7px;
}

.review-table {
  font-size: 12.5px;
}

.review-markdown {
  max-height: 48vh;
  overflow: auto;
  padding: 5px 4px;
  font-size: 14px;
}

.review-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 9px;
  min-height: 42px;
  margin-top: 15px;

  > span {
    color: $gk-text-soft;
    font-size: 11px;
  }
}

.btn.review-again {
  border-color: rgba(200, 121, 75, 0.3);
  background: rgba(200, 121, 75, 0.07);
  color: $gk-accent-coral;

  &:hover:not(:disabled) {
    background: rgba(200, 121, 75, 0.13);
  }
}

.detail-body {
  min-height: 180px;
}

.detail-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  color: $gk-text-soft;
  font-size: 11px;
}

.detail-summary {
  margin: 14px 0;
  color: $gk-text-main;
  font-family: $blog-font-wenkai;
  font-size: 14px;
  line-height: 1.8;
}

.detail-table-wrap {
  max-width: 100%;
  overflow: auto;
  border: 1px solid rgba(74, 124, 116, 0.16);
  border-radius: 8px;
}

.detail-table {
  width: max-content;
  min-width: 100%;
  border-collapse: collapse;
  font-size: 12.5px;

  th,
  td {
    min-width: 92px;
    padding: 9px 11px;
    border-right: 1px solid rgba(74, 124, 116, 0.11);
    border-bottom: 1px solid rgba(74, 124, 116, 0.11);
    color: #3f4945;
    text-align: left;
    white-space: nowrap;
  }

  th {
    position: sticky;
    top: 0;
    background: #eef3ef;
    color: $gk-accent-blue;
    font-weight: 600;
  }

  tr:nth-child(even) td {
    background: rgba(74, 124, 116, 0.025);
  }
}

.detail-markdown {
  max-height: 62vh;
  overflow: auto;
  padding: 4px 2px;
  font-size: 14px;
}

.editor-intro {
  margin: -4px 0 16px;
  padding: 10px 12px;
  border-left: 3px solid rgba(200, 121, 75, 0.55);
  background: rgba(200, 121, 75, 0.07);
  color: $gk-text-soft;
  font-size: 12px;
  line-height: 1.7;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin-bottom: 13px;

  &.grow {
    flex: 1;
  }

  &.module-field {
    flex: 0 0 190px;
  }
}

.field-label {
  color: $gk-text-main;
  font-size: 12px;
  font-weight: 600;
}

.field-hint {
  color: $gk-text-soft;
  font-size: 10.5px;
}

.form-row {
  display: flex;
  gap: 12px;
}

.text-input,
.content-editor,
.markdown-input,
.cell-input {
  box-sizing: border-box;
  border: 1px solid #dcdfe6;
  border-radius: 7px;
  outline: none;
  background: #fff;
  color: $gk-text-main;
  font-family: inherit;

  &:focus {
    border-color: $gk-accent-blue;
    box-shadow: 0 0 0 2px rgba(74, 124, 116, 0.08);
  }
}

.text-input {
  width: 100%;
  height: 36px;
  padding: 0 11px;
  font-size: 12.5px;
}

.content-editor {
  width: 100%;
  min-height: 210px;
  padding: 12px 13px;
  font-size: 13px;
  line-height: 1.8;
  resize: vertical;
}

.type-switch button {
  min-width: 100px;
  justify-content: center;
}

.table-editor-section {
  margin-top: 3px;
  padding-top: 14px;
  border-top: 1px dashed rgba(74, 124, 116, 0.16);
}

.table-tools,
.table-builder-actions,
.markdown-actions {
  display: flex;
  align-items: center;
  gap: 9px;
}

.table-tools {
  justify-content: space-between;
  margin-bottom: 9px;
}

.mini-action {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  min-height: 30px;
  padding: 5px 10px;
  border: 1px solid rgba(74, 124, 116, 0.24);
  border-radius: 7px;
  outline: none;
  background: rgba(255, 255, 255, 0.65);
  color: $gk-accent-blue;
  font-family: inherit;
  font-size: 11.5px;
  cursor: pointer;

  &:hover {
    background: $gk-accent-soft;
  }

  &.solid {
    border-color: transparent;
    background: $gk-accent-blue;
    color: #fff;
  }
}

.markdown-paste {
  margin-bottom: 11px;
  padding: 10px;
  border: 1px solid rgba(74, 124, 116, 0.14);
  border-radius: 8px;
  background: rgba(248, 249, 246, 0.62);
}

.markdown-input {
  width: 100%;
  min-height: 105px;
  padding: 9px 10px;
  font-family: Consolas, Monaco, monospace;
  font-size: 11.5px;
  line-height: 1.65;
  resize: vertical;
}

.markdown-actions {
  justify-content: space-between;
  margin-top: 8px;
  color: $gk-text-soft;
  font-size: 10.5px;
}

.table-editor-scroll {
  overflow-x: auto;
  padding-bottom: 4px;
}

.table-editor {
  display: grid;
  align-items: stretch;
  gap: 5px;
}

.header-editor-cell {
  position: relative;
  min-width: 0;

  .cell-input {
    padding-right: 28px;
    background: #f3f7f4;
    font-weight: 600;
  }

  > button {
    position: absolute;
    top: 50%;
    right: 3px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 22px;
    height: 22px;
    border: 0;
    border-radius: 5px;
    background: transparent;
    color: $gk-text-soft;
    cursor: pointer;
    transform: translateY(-50%);

    &:hover:not(:disabled) {
      background: rgba(185, 28, 28, 0.08);
      color: #b91c1c;
    }

    &:disabled {
      opacity: 0.25;
      cursor: default;
    }
  }
}

.cell-input {
  width: 100%;
  height: 34px;
  padding: 0 9px;
  font-size: 11.5px;
}

.row-number {
  display: flex;
  align-items: center;
  justify-content: center;
  color: $gk-text-soft;
  font-size: 10.5px;
}

.row-remove {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 0;
  border-radius: 6px;
  background: transparent;
  color: $gk-text-soft;
  cursor: pointer;

  &:hover:not(:disabled) {
    background: rgba(185, 28, 28, 0.08);
    color: #b91c1c;
  }

  &:disabled {
    opacity: 0.25;
    cursor: default;
  }
}

.table-builder-actions {
  margin-top: 10px;

  span {
    margin-left: auto;
    color: $gk-text-soft;
    font-size: 10.5px;
  }
}

.dialog-footer {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 9px;
}

:deep(.xingce-card-dialog) {
  border-radius: 10px;
  overflow: hidden;

  .el-dialog__header {
    padding: 17px 20px 13px;
    border-bottom: 1px solid rgba(74, 124, 116, 0.12);
  }

  .el-dialog__title {
    color: $gk-text-main;
    font-family: $blog-font-wenkai;
    font-size: 18px;
    font-weight: 700;
  }

  .el-dialog__body {
    max-height: 72vh;
    overflow-y: auto;
    padding: 18px 20px;
    color: $gk-text-main;
  }

  .el-dialog__footer {
    padding: 12px 20px 16px;
    border-top: 1px solid rgba(74, 124, 116, 0.1);
  }
}

:deep(.markdown-body) {
  background: transparent;
  color: inherit;
  font-family: $blog-font-body;
  font-size: inherit;

  h1,
  h2,
  h3,
  h4 {
    font-family: $blog-font-wenkai;
    color: $gk-text-main;
  }

  p {
    margin-top: 0.45em;
    margin-bottom: 0.65em;
  }

  table {
    display: table;
    width: 100%;
  }

  code {
    background: rgba(74, 124, 116, 0.08);
  }

  .katex-display {
    overflow-x: auto;
    overflow-y: hidden;
  }

  .katex {
    font-size: 1.08em;
  }

  .katex .cjk_fallback {
    font-size: 0.82em;
  }
}

@media (max-width: 1100px) {
  .material-card.wide {
    grid-column: span 1;
  }
}

@media (max-width: 760px) {
  :deep(.xingce-card-dialog) {
    width: calc(100vw - 20px) !important;
    margin-top: 2vh !important;
  }

  :deep(.xingce-card-dialog .el-dialog__body) {
    max-height: 78vh;
    padding: 14px 12px;
  }

  .page-head {
    align-items: flex-start;
    flex-direction: column;
  }

  .head-actions {
    width: 100%;

    .btn {
      flex: 1;
    }
  }

  .mode-row {
    justify-content: flex-start;
  }

  .toolbar {
    align-items: stretch;
    flex-direction: column;
  }

  .search-box {
    width: 100%;
    margin-left: 0;
  }

  .form-row {
    flex-direction: column;
    gap: 0;
  }

  .field.module-field {
    flex-basis: auto;
  }

  .card-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .detail-table {
    th,
    td {
      min-width: 72px;
      padding: 8px 6px;
      font-size: 11.5px;
    }
  }

  .review-heading {
    align-items: flex-start;
    flex-direction: column;

    .btn {
      width: 100%;
    }
  }

  .review-complete {
    margin-top: 24px;
    padding: 28px 18px 24px;
  }

  .review-result-stats {
    strong {
      font-size: 21px;
    }
  }

  .review-card {
    margin-top: 16px;
    padding: 16px 14px 14px;
  }

  .review-card-top {
    align-items: flex-start;
    flex-direction: column;
    gap: 7px;
  }

  .review-question {
    padding: 20px 14px 18px;

    h3 {
      font-size: 21px;
    }
  }

  .review-locked {
    min-height: 180px;
    padding: 18px 13px;
  }

  .review-answer {
    padding: 11px;
  }

  .review-actions {
    align-items: stretch;
    flex-direction: column;

    > span {
      line-height: 1.7;
      text-align: center;
    }

    .btn {
      width: 100%;
    }
  }

  .review-complete-actions {
    flex-direction: column;

    .btn {
      width: 100%;
    }
  }
}
</style>
