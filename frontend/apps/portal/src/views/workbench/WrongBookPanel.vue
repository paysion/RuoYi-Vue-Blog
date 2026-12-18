<template>
  <div class="wrong-page">
    <div class="page-head">
      <div>
        <div class="pane-title">错题本</div>
        <div class="pane-sub">按模块回看答错题目，标记已掌握，或直接去讲台讲清它。</div>
      </div>
      <button type="button" class="refresh-btn" title="刷新" @click="loadList">
        <i class="el-icon-refresh"></i>
      </button>
    </div>

    <div class="filter-bar">
      <div class="status-tabs" role="tablist" aria-label="错题状态">
        <button
          v-for="tab in statusTabs"
          :key="tab.value"
          type="button"
          :class="{ active: status === tab.value }"
          @click="changeStatus(tab.value)">
          {{ tab.label }}
        </button>
      </div>
      <el-select v-model="moduleId" clearable size="small" placeholder="全部模块" class="module-select" @change="search">
        <el-option v-for="item in modules" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
    </div>

    <div v-loading="loading" class="wrong-list">
      <article v-for="row in rows" :key="row.id" class="wrong-item" @click="openDetail(row)">
        <div class="wrong-status" :class="{ mastered: row.status === '1' }">
          <i :class="row.status === '1' ? 'el-icon-check' : 'el-icon-close'"></i>
        </div>
        <div class="wrong-main">
          <div class="wrong-meta">
            <span class="module-tag">{{ row.moduleName }}</span>
            <span>累计错 {{ row.wrongCount || 1 }} 次</span>
            <span>最近 {{ formatTime(row.lastWrongTime) }}</span>
            <span v-if="row.hasCard" class="card-tag">已建讲台卡</span>
          </div>
          <h3>{{ compactStem(row.stem) }}</h3>
          <p>
            正确答案 <b>{{ row.answer || '—' }}</b>
            <span v-if="row.analysis"> · 已有解析</span>
            <span v-else class="missing-analysis"> · 暂无解析</span>
          </p>
        </div>
        <div class="wrong-actions" @click.stop>
          <button type="button" class="ghost-btn" @click="goFeynman(row)">去讲台</button>
          <button type="button" class="ghost-btn" @click="toggleMastered(row)">
            {{ row.status === '1' ? '放回错题' : '标记掌握' }}
          </button>
        </div>
      </article>

      <el-empty v-if="!loading && !rows.length" description="当前筛选下没有错题" :image-size="90" />
    </div>

    <div v-if="total > pageSize" class="pager">
      <el-pagination
        background
        layout="prev, pager, next"
        :current-page="pageNum"
        :page-size="pageSize"
        :total="total"
        @current-change="changePage"
      />
    </div>

    <el-dialog title="错题详情" v-model="detailVisible" width="min(720px, 92vw)" append-to-body>
      <div v-if="detail" class="detail-box">
        <div class="detail-meta">
          <span class="module-tag">{{ detail.moduleName }}</span>
          <span>累计错 {{ detail.wrongCount || 1 }} 次</span>
          <span>{{ detail.status === '1' ? '已掌握' : '错题中' }}</span>
        </div>
        <div class="question-stem" v-html="detail.stem"></div>
        <div v-for="option in detailOptions" :key="option.letter" class="option-row">
          <span class="option-key">{{ option.letter }}</span>
          <span class="option-text">{{ option.text }}</span>
        </div>
        <div class="answer-box">
          <div class="answer-line">正确答案：<b>{{ detail.answer || '—' }}</b></div>
          <div v-if="detail.analysis" class="analysis-text" v-html="detail.analysis"></div>
          <div v-else class="analysis-empty">本题暂无解析，可联系编辑在题库管理中补充。</div>
        </div>
      </div>
      <template #footer><span class="dialog-actions">
        <button type="button" class="danger-btn" @click="removeWrong(detail)">移出错题本</button>
        <span class="right-actions">
          <button type="button" class="ghost-btn" @click="toggleMastered(detail)">
            {{ detail && detail.status === '1' ? '放回错题' : '标记掌握' }}
          </button>
          <button type="button" class="primary-btn" @click="goFeynman(detail)">去讲台讲清</button>
        </span>
      </span></template>
    </el-dialog>
  </div>
</template>

<script>
import { delWrong, listWrong, updateWrongStatus } from '@shared/api/blog_workbench/wrong'
import { listModules } from '@shared/api/blog_workbench/xingce'
import { parseOptions, stripHtml } from '../../utils/xingce'

export default {
  name: 'WrongBookPanel',
  data() {
    return {
      loading: false,
      modules: [],
      status: '0',
      moduleId: null,
      rows: [],
      total: 0,
      pageNum: 1,
      pageSize: 10,
      detail: null,
      detailVisible: false,
      statusTabs: [
        { label: '错题中', value: '0' },
        { label: '已掌握', value: '1' },
        { label: '全部', value: '' }
      ]
    }
  },
  computed: {
    detailOptions() {
      return parseOptions(this.detail && this.detail.options)
    }
  },
  created() {
    this.loadModules()
    this.loadList()
  },
  methods: {
    loadModules() {
      listModules().then(res => {
        if (res.code === 0 || res.code === 200) {
          this.modules = res.data || []
        }
      }).catch(() => {})
    },
    async loadList() {
      this.loading = true
      try {
        const res = await listWrong({
          pageNum: this.pageNum,
          pageSize: this.pageSize,
          status: this.status,
          moduleId: this.moduleId
        })
        if (res.code === 0 || res.code === 200) {
          this.rows = res.rows || []
          this.total = res.total || 0
        } else {
          this.$message.error(res.msg || '错题加载失败')
        }
      } catch (error) {
        this.$message.error('错题加载失败，请稍后重试')
      } finally {
        this.loading = false
      }
    },
    changeStatus(status) {
      this.status = status
      this.pageNum = 1
      this.loadList()
    },
    search() {
      this.pageNum = 1
      this.loadList()
    },
    changePage(page) {
      this.pageNum = page
      this.loadList()
    },
    openDetail(row) {
      this.detail = { ...row }
      this.detailVisible = true
    },
    compactStem(stem) {
      const text = stripHtml(stem || '')
      return text.length > 110 ? text.slice(0, 110) + '...' : text
    },
    formatTime(value) {
      if (!value) return ''
      return String(value).replace('T', ' ').slice(0, 16)
    },
    async toggleMastered(row) {
      if (!row) return
      const nextStatus = row.status === '1' ? '0' : '1'
      try {
        const res = await updateWrongStatus(row.id, nextStatus)
        if (res.code === 0 || res.code === 200) {
          this.$message.success(nextStatus === '1' ? '已标记掌握' : '已放回错题')
          if (this.detail && this.detail.id === row.id) {
            this.detail.status = nextStatus
          }
          await this.loadList()
        } else {
          this.$message.error(res.msg || '状态更新失败')
        }
      } catch (error) {
        this.$message.error('状态更新失败')
      }
    },
    removeWrong(row) {
      if (!row) return
      this.$confirm('移出后本题将不再出现在错题本中，确定继续吗？', '移出错题本', {
        confirmButtonText: '移出',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        const res = await delWrong(row.id)
        if (res.code === 0 || res.code === 200) {
          this.$message.success('已移出错题本')
          this.detailVisible = false
          await this.loadList()
        } else {
          this.$message.error(res.msg || '移出失败')
        }
      }).catch(() => {})
    },
    goFeynman(row) {
      if (!row) return
      this.detailVisible = false
      this.$router.push({
        name: 'GongkaoWorkbenchFeynman',
        query: { questionId: String(row.questionId) }
      }).catch(() => {})
    }
  }
}
</script>

<style lang="scss" scoped>
.wrong-page {
  @include wb-pane;
}

.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
}

.pane-title {
  margin-bottom: 6px;
  color: $gk-text-main;
  font-size: 19px;
  font-weight: 700;
}

.pane-sub {
  margin-bottom: 20px;
  color: $gk-text-soft;
  font-size: 13px;
  line-height: 1.7;
}

.refresh-btn {
  display: grid;
  width: 34px;
  height: 34px;
  flex: none;
  place-items: center;
  border: 1px solid $gk-glass-border;
  border-radius: 7px;
  background: rgba(255, 255, 255, 0.48);
  color: $gk-text-soft;
  cursor: pointer;

  &:hover { color: $gk-accent-blue; }
}

.filter-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
  padding-bottom: 14px;
  border-bottom: 1px solid $gk-glass-border;
}

.status-tabs {
  display: inline-flex;
  gap: 4px;
  padding: 3px;
  border-radius: 8px;
  background: rgba(122, 140, 160, 0.1);

  button {
    padding: 7px 14px;
    border: 0;
    border-radius: 6px;
    background: transparent;
    color: $gk-text-soft;
    font-size: 12px;
    cursor: pointer;

    &.active {
      background: rgba(255, 255, 255, 0.8);
      color: $gk-accent-blue;
      font-weight: 600;
      box-shadow: 0 2px 8px rgba(62, 78, 72, 0.08);
    }
  }
}

.module-select {
  width: 150px;
}

.wrong-list {
  min-height: 260px;
}

.wrong-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 17px 12px;
  border-bottom: 1px solid rgba(74, 124, 116, 0.1);
  cursor: pointer;
  transition: padding 0.18s ease, background 0.18s ease;

  &:hover {
    padding-right: 16px;
    padding-left: 16px;
    background: rgba(74, 124, 116, 0.05);
  }
}

.wrong-status {
  display: grid;
  width: 30px;
  height: 30px;
  flex: none;
  place-items: center;
  border-radius: 50%;
  background: rgba(200, 121, 75, 0.12);
  color: $gk-accent-coral;

  &.mastered {
    background: rgba(91, 155, 107, 0.14);
    color: #5b9b6b;
  }
}

.wrong-main {
  min-width: 0;
  flex: 1;

  h3 {
    overflow: hidden;
    margin: 8px 0 6px;
    color: $gk-text-main;
    font-size: 14px;
    font-weight: 600;
    line-height: 1.65;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  p {
    margin: 0;
    color: $gk-text-soft;
    font-size: 11.5px;

    b { color: #5b9b6b; }
  }
}

.wrong-meta,
.detail-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 7px 12px;
  color: $gk-text-soft;
  font-size: 11px;
}

.module-tag,
.card-tag {
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(74, 124, 116, 0.11);
  color: $gk-accent-blue;
}

.card-tag {
  background: rgba(122, 140, 160, 0.14);
  color: #5e7186;
}

.missing-analysis { color: $gk-accent-coral; }

.wrong-actions {
  display: flex;
  flex: none;
  gap: 7px;
}

.ghost-btn,
.primary-btn,
.danger-btn {
  padding: 6px 12px;
  border-radius: 7px;
  font-size: 12px;
  cursor: pointer;
}

.ghost-btn {
  border: 1px solid rgba(74, 124, 116, 0.22);
  background: transparent;
  color: $gk-accent-blue;
}

.primary-btn {
  border: 1px solid $gk-accent-blue;
  background: $gk-accent-blue;
  color: #fff;
}

.danger-btn {
  border: 1px solid rgba(200, 121, 75, 0.24);
  background: rgba(200, 121, 75, 0.06);
  color: $gk-accent-coral;
}

.pager {
  display: flex;
  justify-content: center;
  padding-top: 20px;
}

.dialog-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.right-actions {
  display: inline-flex;
  gap: 8px;
}

.detail-box {
  color: $gk-text-main;
}

.detail-meta {
  margin-bottom: 16px;
}

.question-stem {
  margin-bottom: 16px;
  font-size: 15px;
  line-height: 1.8;

  :deep(p) { margin: 0 0 8px; }
  :deep(img) { max-width: 100%; border-radius: 7px; }
}

.option-row {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 8px;
  padding: 10px 12px;
  border-radius: 7px;
  background: rgba(122, 140, 160, 0.09);
  font-size: 13.5px;
  line-height: 1.65;
}

.option-key {
  display: grid;
  width: 24px;
  height: 24px;
  flex: none;
  place-items: center;
  border-radius: 50%;
  background: rgba(122, 140, 160, 0.18);
  color: #5e7186;
  font-size: 12px;
  font-weight: 700;
}

.answer-box {
  margin-top: 16px;
  padding: 14px 16px;
  border-left: 3px solid rgba(74, 124, 116, 0.42);
  border-radius: 0 7px 7px 0;
  background: rgba(246, 244, 236, 0.68);
  font-size: 13.5px;
  line-height: 1.8;
}

.answer-line b {
  color: #5b9b6b;
}

.analysis-text {
  margin-top: 8px;

  :deep(p) { margin: 0 0 7px; }
}

.analysis-empty {
  margin-top: 8px;
  color: $gk-text-soft;
}

@media (max-width: 760px) {
  .filter-bar {
    align-items: stretch;
    flex-direction: column;
  }

  .module-select { width: 100%; }
  .wrong-actions { display: none; }
  .wrong-item { align-items: flex-start; }
  .wrong-main h3 { white-space: normal; }
  .dialog-actions { align-items: stretch; flex-direction: column; }
}
</style>
