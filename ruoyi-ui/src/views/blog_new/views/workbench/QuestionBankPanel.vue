<template>
  <div class="qb-panel">
    <div class="pane-title">题库管理</div>
    <div class="pane-sub">只读浏览 · 按模块 / 来源卷筛选 · 点开看题干、选项与答案</div>

    <!-- 模块 chips：数据来自模块字典表（/question/modules），不硬编码模块名单 -->
    <div v-loading="modulesLoading" class="chips">
      <div class="chip-btn" :class="{ active: activeModuleId === null }" @click="onModuleChip(null)">全部</div>
      <div
        v-for="m in modules"
        :key="m.id"
        class="chip-btn"
        :class="{ active: activeModuleId === m.id }"
        @click="onModuleChip(m.id)">{{ m.name }}</div>
    </div>

    <!-- 来源卷 chips -->
    <div v-if="papers.length" class="chips">
      <div class="chip-btn" :class="{ active: activeSource === '' }" @click="onSourceChip('')">全部来源</div>
      <div
        v-for="p in papers"
        :key="p.id"
        class="chip-btn chip-source"
        :class="{ active: activeSource === p.title }"
        :title="p.title"
        @click="onSourceChip(p.title)">{{ p.title }}</div>
    </div>

    <!-- ==================== 题目表格 ==================== -->
    <div v-loading="loading" class="tbl-wrap">
      <table class="tbl">
        <thead>
          <tr>
            <th>题干</th>
            <th>模块</th>
            <th>题型</th>
            <th>答案</th>
            <th>来源</th>
            <th class="col-op">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in list" :key="row.id">
            <!-- stem 是 HTML，表格里必须先剥标签，否则显示字面量 <p> -->
            <td class="col-stem" :title="stemPreview(row)">{{ stemPreview(row) }}</td>
            <td><span class="tag" :class="moduleTagClass(row.moduleName)">{{ row.moduleName }}</span></td>
            <td class="col-type">{{ questionTypeText(row.questionType) }}</td>
            <td class="col-answer">{{ row.answer || '—' }}</td>
            <td class="col-source" :title="row.source">{{ row.source || '—' }}</td>
            <td class="col-op"><span class="link-btn" @click="openDetail(row)">查看</span></td>
          </tr>
        </tbody>
      </table>
      <el-empty v-if="!loading && list.length === 0" description="没有符合条件的题目" :image-size="90" />
    </div>

    <!-- ==================== 分页 ==================== -->
    <div v-if="total > queryParams.pageSize" class="tbl-pager">
      <span class="pager-total">共 {{ total }} 题</span>
      <div class="pager">
        <button class="pg" :disabled="queryParams.pageNum <= 1" @click="goPage(queryParams.pageNum - 1)">‹</button>
        <button
          v-for="p in pagerPages"
          :key="p"
          class="pg"
          :class="{ active: p === queryParams.pageNum }"
          @click="goPage(p)">{{ p }}</button>
        <button class="pg" :disabled="queryParams.pageNum >= pageCount" @click="goPage(queryParams.pageNum + 1)">›</button>
      </div>
    </div>

    <!-- ==================== 题目详情弹窗 ==================== -->
    <el-dialog title="题目详情" :visible.sync="detailVisible" width="680px" append-to-body>
      <div v-if="detail" class="detail-box">
        <div class="detail-origin">
          <span class="tag" :class="moduleTagClass(detail.moduleName)">{{ detail.moduleName }}</span>
          <span class="detail-type">{{ questionTypeText(detail.questionType) }}</span>
          <span v-if="detail.source" class="detail-src" :title="detail.source">{{ detail.source }}</span>
        </div>

        <!-- 题面与材料均为自家爬虫入库的题库内容（非用户输入，数据源单一），不做 XSS 过滤 -->
        <div class="q-stem" v-html="detail.stem"></div>

        <div v-for="opt in detailOptions" :key="opt.letter" class="option">
          <span class="k">{{ opt.letter }}</span>
          <span class="opt-text">{{ opt.text }}</span>
        </div>

        <div class="analysis show">
          <div class="analysis-answer">正确答案：<b class="correct">{{ detail.answer || '—' }}</b></div>
          <div v-if="detail.analysis" class="analysis-text" v-html="detail.analysis"></div>
          <div v-else class="analysis-empty">本题暂无解析</div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listModules, listQuestion, listPaper } from '@/api/blog_workbench/xingce'
import { stripHtml, parseOptions, moduleTagClass, questionTypeText } from '../../utils/xingce'

export default {
  name: 'QuestionBankPanel',
  data() {
    return {
      // 模块字典（[{id, name, sort}]）。原先由 GongkaoWorkbench.vue 加载后用 props 透传，
      // 工作台改成子路由后本组件自己取
      modules: [],
      modulesLoading: false,
      papers: [],
      activeModuleId: null,
      activeSource: '',
      list: [],
      total: 0,
      loading: false,
      queryParams: { pageNum: 1, pageSize: 10 },
      detail: null,
      detailVisible: false
    }
  },
  computed: {
    pageCount() {
      return Math.max(1, Math.ceil(this.total / this.queryParams.pageSize))
    },
    // 页码窗口：最多 7 个按钮，防止 40 页时按钮铺满一行
    pagerPages() {
      const count = this.pageCount
      const cur = this.queryParams.pageNum
      const span = 7
      if (count <= span) {
        return Array.from({ length: count }, (_, i) => i + 1)
      }
      let start = Math.max(1, cur - 3)
      let end = start + span - 1
      if (end > count) {
        end = count
        start = end - span + 1
      }
      return Array.from({ length: end - start + 1 }, (_, i) => start + i)
    },
    detailOptions() {
      return parseOptions(this.detail && this.detail.options)
    }
  },
  created() {
    this.loadModules()
    this.loadPapers()
    this.loadList()
  },
  methods: {
    // 模块字典：筛选 chips 的数据源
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

    // 来源卷列表：用作筛选 chips（爬虫入库的真题卷，数量很少，一次取够）
    loadPapers() {
      listPaper({ pageNum: 1, pageSize: 50 })
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            this.papers = res.rows || []
          }
        })
        .catch(() => {})
    },

    // 题目列表：moduleId 为 null / source 为空串时（axios 默认不传 null 参数）XML 的 <if> 不成立，等价于不筛选
    loadList() {
      this.loading = true
      listQuestion({
        pageNum: this.queryParams.pageNum,
        pageSize: this.queryParams.pageSize,
        moduleId: this.activeModuleId,
        source: this.activeSource
      })
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            this.list = res.rows || []
            this.total = res.total || 0
          }
        })
        .catch(() => {})
        .finally(() => {
          this.loading = false
        })
    },

    // 切模块 chip（null 表示全部）：回到第 1 页
    onModuleChip(m) {
      this.activeModuleId = m
      this.goPage(1)
    },

    // 切来源卷 chip：回到第 1 页
    onSourceChip(s) {
      this.activeSource = s
      this.goPage(1)
    },

    goPage(p) {
      if (p < 1 || p > this.pageCount || p === this.queryParams.pageNum) {
        return
      }
      this.queryParams.pageNum = p
      this.loadList()
    },

    // 打开详情：列表接口已下发题干/选项/答案/解析，无需再请求详情接口
    openDetail(row) {
      this.detail = row
      this.detailVisible = true
    },

    // 题干纯文本预览（剥离 HTML 标签）
    stemPreview(row) {
      return stripHtml(row.stem)
    },

    moduleTagClass,
    questionTypeText
  }
}
</script>

<style lang="scss" scoped>
// 青瓷墨色 token（$gk-*）由 vue.config.js additionalData 全局注入
// 工作台改成子路由后，本组件自己拥有外壳（@mixin wb-pane，见 blog-theme.scss）
.qb-panel { @include wb-pane; }

.pane-title { font-size: 19px; font-weight: 700; color: $gk-text-main; margin-bottom: 6px; }
.pane-sub { font-size: 13px; color: $gk-text-soft; margin-bottom: 20px; line-height: 1.7; }

// ==================== 筛选 chips ====================
.chips { display: flex; gap: 8px; margin-bottom: 16px; flex-wrap: wrap; min-height: 34px; }
.chip-btn {
  padding: 7px 16px; border-radius: 20px; font-size: 13px; cursor: pointer;
  background: rgba(255, 255, 255, 0.5);
  border: 1px solid $gk-glass-border;
  color: $gk-text-main;
  transition: all 0.2s;
  &:hover { background: $gk-accent-soft; }
  &.active { background: $gk-accent-blue; color: #fff; border-color: transparent; }
}
// 来源卷标题较长，chips 里截断显示，完整标题靠 title 悬浮提示
.chip-source { max-width: 260px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

// ==================== 表格 ====================
.tbl-wrap { min-height: 120px; }
table.tbl { width: 100%; border-collapse: collapse; font-size: 13.5px; table-layout: fixed; }
.tbl th {
  text-align: left; color: $gk-text-soft; font-weight: 600;
  padding: 10px 12px; border-bottom: 1px solid rgba(74, 124, 116, 0.22);
}
.tbl td {
  padding: 13px 12px; border-bottom: 1px solid rgba(74, 124, 116, 0.14);
  color: $gk-text-main; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.tbl tr:hover td { background: rgba(74, 124, 116, 0.08); }

// table-layout:fixed 下列宽由首行/显式宽度决定，题干列按比例吃掉剩余空间
.col-stem { width: 38%; }
.col-type { width: 84px; }
.col-answer { width: 56px; font-weight: 700; color: $gk-accent-blue; }
.col-source { width: 160px; color: $gk-text-soft; }
.col-op { width: 60px; }

.link-btn {
  color: $gk-accent-blue; cursor: pointer; font-size: 13px;
  &:hover { text-decoration: underline; }
}

// ==================== tag（模块色轮换）====================
.tag { display: inline-block; font-size: 11.5px; padding: 2px 9px; border-radius: 20px; }
.tag.blue { background: rgba(74, 124, 116, 0.18); color: #3D6B64; }
.tag.coral { background: rgba(200, 121, 75, 0.18); color: #B06840; }
.tag.lav { background: rgba(122, 140, 160, 0.20); color: #5E7186; }
.tag.gray { background: rgba(155, 143, 160, 0.16); color: $gk-text-soft; }

// ==================== 分页 ====================
.tbl-pager { display: flex; align-items: center; justify-content: space-between; margin-top: 20px; flex-wrap: wrap; gap: 12px; }
.pager-total { font-size: 13px; color: $gk-text-soft; }
.pager { display: inline-flex; gap: 6px; }
.pager .pg {
  min-width: 32px; height: 32px; padding: 0 8px; border-radius: 6px;
  border: 1px solid $gk-glass-border; cursor: pointer; font-size: 13px;
  background: rgba(255, 255, 255, 0.5); color: $gk-text-main;
}
.pager .pg.active { background: $gk-accent-blue; color: #fff; border-color: transparent; }
.pager .pg:disabled { opacity: 0.4; cursor: default; }

// ==================== 详情弹窗内容 ====================
// 弹窗走 append-to-body，但内容节点仍带本组件的 scope id，故普通 scoped 选择器即可命中
.detail-box { font-family: $blog-font-body; }
.detail-origin { display: flex; align-items: center; gap: 10px; margin-bottom: 18px; flex-wrap: wrap; }
.detail-type { font-size: 12px; color: $gk-text-soft; }
.detail-src {
  font-size: 12px; color: $gk-text-soft;
  max-width: 300px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}

.q-stem {
  font-size: 15px; line-height: 1.8; color: $gk-text-main; margin-bottom: 18px;
  ::v-deep p { margin: 0 0 10px; }
  ::v-deep img { max-width: 100%; border-radius: 8px; }
  ::v-deep table { border-collapse: collapse; max-width: 100%; }
  ::v-deep td, ::v-deep th { border: 1px solid rgba(74, 124, 116, 0.25); padding: 5px 9px; font-size: 13px; }
}

.option {
  display: flex; align-items: flex-start; gap: 12px; padding: 11px 16px; border-radius: 11px;
  background: rgba(255, 255, 255, 0.45); margin-bottom: 9px; font-size: 14px; line-height: 1.6;
  color: $gk-text-main;
  .k {
    width: 26px; height: 26px; flex-shrink: 0; border-radius: 50%;
    background: rgba(122, 140, 160, 0.28); color: #5E7186;
    display: flex; align-items: center; justify-content: center;
    font-weight: 700; font-size: 13px;
  }
  .opt-text { padding-top: 2px; }
}

.analysis {
  margin-top: 18px; background: rgba(122, 140, 160, 0.12);
  border-radius: 12px; padding: 16px 20px; font-size: 14px; line-height: 1.8; color: $gk-text-main;
  .analysis-answer { margin-bottom: 6px; }
  b.correct { color: #5B9B6B; }
  .analysis-empty { color: $gk-text-soft; font-size: 13px; }
  .analysis-text ::v-deep p { margin: 0 0 8px; }
}

@media (max-width: 900px) {
  .col-source { display: none; }
  .tbl th:nth-child(5) { display: none; }
  .col-stem { max-width: 160px; }
  .chip-source { max-width: 160px; }
}
</style>
