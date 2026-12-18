<template>
  <div class="app-container admin-page comment-workspace">
    <header class="admin-page-heading">
      <div>
        <div class="page-kicker">COMMUNITY INBOX</div>
        <h1>评论审核</h1>
        <p>先看内容语境，再决定通过、隐藏或恢复审核。</p>
      </div>
      <div class="admin-heading-actions">
        <el-button icon="el-icon-refresh" size="small" :loading="loading" @click="loadAll">刷新</el-button>
      </div>
    </header>

    <section class="comment-metrics admin-surface" v-loading="countsLoading">
      <article>
        <span>待审核</span>
        <strong>{{ formatNumber(counts.pending) }}</strong>
        <small>{{ overdueCount ? `本页 ${overdueCount} 条等待较久` : '等待确认后展示' }}</small>
      </article>
      <article>
        <span>已展示</span>
        <strong>{{ formatNumber(counts.visible) }}</strong>
        <small>读者当前可见</small>
      </article>
      <article>
        <span>已隐藏</span>
        <strong>{{ formatNumber(counts.hidden) }}</strong>
        <small>不在前台展示</small>
      </article>
      <article>
        <span>审核总量</span>
        <strong>{{ formatNumber(totalComments) }}</strong>
        <small>待审核、已展示与已隐藏</small>
      </article>
    </section>

    <div class="admin-toolbar comment-toolbar">
      <div class="admin-toolbar-left">
        <span class="admin-chip-tabs">
          <button
            v-for="tab in statusTabs"
            :key="tab.value"
            :class="{ 'is-active': queryParams.status === tab.value }"
            @click="changeTab(tab.value)"
          >
            {{ tab.label }}
            <b>{{ tab.count }}</b>
          </button>
        </span>
      </div>
      <div class="admin-toolbar-right">
        <label class="admin-search">
          <i class="el-icon-search"></i>
          <input
            v-model="queryParams.keyword"
            placeholder="搜索评论、用户或文章"
            @keyup.enter="handleQuery"
          >
        </label>
        <el-button size="small" @click="handleQuery">搜索</el-button>
        <el-button size="small" icon="el-icon-refresh-left" @click="resetQuery">重置</el-button>
      </div>
    </div>

    <section class="moderation-shell admin-surface" v-loading="loading">
      <div class="moderation-list-panel">
        <button
          v-for="comment in commentList"
          :key="comment.id"
          class="comment-row"
          :class="{ 'is-selected': selected && selected.id === comment.id }"
          @click="selectComment(comment)"
        >
          <span class="comment-avatar">
            <img v-if="comment.userAvatar" :src="comment.userAvatar" alt="">
            <span v-else>{{ userInitial(comment) }}</span>
          </span>
          <span class="comment-copy">
            <span class="comment-topline">
              <strong>{{ comment.userNickName || `用户 ${comment.userId}` }}</strong>
              <time>{{ formatTime(comment.createTime) }}</time>
            </span>
            <span class="comment-text">{{ comment.content }}</span>
            <span class="comment-source">评论文章：<b>{{ comment.articleTitle || `文章 ${comment.articleId}` }}</b></span>
          </span>
          <span v-if="comment.status === '3' && isOverdue(comment)" class="comment-overdue">等待较久</span>
        </button>

        <div v-if="!loading && commentList.length === 0" class="admin-empty comment-empty">
          <i class="el-icon-chat-dot-square"></i>
          <strong>当前没有{{ activeStatusLabel }}评论</strong>
          <span>{{ emptyDescription }}</span>
        </div>

        <pagination
          v-show="total > 0"
          :total="total"
          v-model:page="queryParams.pageNum"
          v-model:limit="queryParams.pageSize"
          :page-sizes="[8, 15, 30]"
          @pagination="getList"
        />
      </div>

      <aside class="comment-detail-panel">
        <div v-if="!selected" class="comment-detail-empty">
          <i class="el-icon-chat-line-square"></i>
          <strong>选择一条评论</strong>
          <span>这里会显示完整内容和所在文章。</span>
        </div>

        <template v-else>
          <div class="comment-detail-head">
            <div class="comment-author">
              <span class="comment-avatar large">
                <img v-if="selected.userAvatar" :src="selected.userAvatar" alt="">
                <span v-else>{{ userInitial(selected) }}</span>
              </span>
              <span>
                <strong>{{ selected.userNickName || `用户 ${selected.userId}` }}</strong>
                <small>{{ formatDateTime(selected.createTime) }} · 来自博客文章</small>
              </span>
            </div>
            <span class="detail-status" :class="statusClass(selected.status)">
              {{ statusLabel(selected.status) }}
            </span>
          </div>

          <div class="comment-bubble">{{ selected.content }}</div>

          <div class="context-card">
            <span>评论所在文章</span>
            <h3>{{ selected.articleTitle || `文章 ${selected.articleId}` }}</h3>
            <p>{{ selected.articleSummary || '这篇文章暂未填写摘要。' }}</p>
            <div class="context-meta">
              <span>评论 ID {{ selected.id }}</span>
              <span v-if="selected.parentId && String(selected.parentId) !== '0'">回复评论 {{ selected.parentId }}</span>
              <span>{{ selected.replyCount || 0 }} 条可见回复</span>
            </div>
          </div>

          <div v-if="selected.status === '3' && isOverdue(selected)" class="moderation-note">
            <i class="el-icon-warning-outline"></i>
            <span>这条评论已等待超过 24 小时，建议优先处理。</span>
          </div>

          <div class="comment-detail-actions">
            <el-button
              v-if="selected.status === '3'"
              v-hasPermi="['blog_comment:comment:edit']"
              type="primary"
              size="small"
              icon="el-icon-check"
              :loading="updating"
              @click="setStatus(selected, '0')"
            >通过审核</el-button>
            <el-button
              v-if="selected.status !== '3'"
              v-hasPermi="['blog_comment:comment:edit']"
              type="primary"
              plain
              size="small"
              icon="el-icon-refresh-left"
              :loading="updating"
              @click="setStatus(selected, '3')"
            >{{ selected.status === '1' ? '恢复审核' : '移回待审核' }}</el-button>
            <el-button
              v-if="selected.status !== '1'"
              v-hasPermi="['blog_comment:comment:edit']"
              size="small"
              icon="el-icon-view"
              :loading="updating"
              @click="confirmHide(selected)"
            >隐藏</el-button>
            <el-button size="small" icon="el-icon-link" @click="openArticle(selected)">查看文章</el-button>
            <el-button
              v-hasPermi="['blog_comment:comment:remove']"
              size="small"
              link
              class="delete-action"
              icon="el-icon-delete"
              @click="handleDelete(selected)"
            >删除</el-button>
          </div>
        </template>
      </aside>
    </section>
  </div>
</template>

<script>
import { listComment, delComment, updateComment } from '@shared/api/blog_comment/comment'
import { parseTime } from '@shared/utils/ruoyi'
import { portalUrl } from '@/utils/appUrls'

const STATUS_LABELS = {
  '0': '已展示',
  '1': '已隐藏',
  '2': '已删除',
  '3': '待审核'
}

export default {
  name: 'CommentWorkspace',
  data() {
    return {
      loading: false,
      countsLoading: false,
      updating: false,
      commentList: [],
      selected: null,
      total: 0,
      counts: {
        pending: 0,
        visible: 0,
        hidden: 0
      },
      queryParams: {
        pageNum: 1,
        pageSize: 8,
        status: '3',
        keyword: ''
      }
    }
  },
  computed: {
    statusTabs() {
      return [
        { label: '待审核', value: '3', count: this.counts.pending },
        { label: '已展示', value: '0', count: this.counts.visible },
        { label: '已隐藏', value: '1', count: this.counts.hidden }
      ]
    },
    totalComments() {
      return this.counts.pending + this.counts.visible + this.counts.hidden
    },
    activeStatusLabel() {
      const tab = this.statusTabs.find(item => item.value === this.queryParams.status)
      return tab ? tab.label : ''
    },
    emptyDescription() {
      if (this.queryParams.keyword) {
        return '换个关键词，或清空搜索后再试。'
      }
      if (this.queryParams.status === '3') {
        return '新的读者留言会出现在这里。'
      }
      return '这个状态下暂时没有需要处理的评论。'
    },
    overdueCount() {
      return this.commentList.filter(comment => comment.status === '3' && this.isOverdue(comment)).length
    }
  },
  created() {
    this.loadAll()
  },
  methods: {
    async loadAll() {
      await Promise.all([this.getList(), this.loadCounts()])
    },
    async getList() {
      this.loading = true
      try {
        const response = await listComment({
          pageNum: this.queryParams.pageNum,
          pageSize: this.queryParams.pageSize,
          status: this.queryParams.status,
          keyword: this.queryParams.keyword || undefined
        })
        this.commentList = response.rows || []
        this.total = response.total || 0
        const selectedId = this.selected && this.selected.id
        this.selected = this.commentList.find(item => item.id === selectedId) || this.commentList[0] || null
      } finally {
        this.loading = false
      }
    },
    async loadCounts() {
      this.countsLoading = true
      try {
        const [pending, visible, hidden] = await Promise.all([
          listComment({ pageNum: 1, pageSize: 1, status: '3' }),
          listComment({ pageNum: 1, pageSize: 1, status: '0' }),
          listComment({ pageNum: 1, pageSize: 1, status: '1' })
        ])
        this.counts = {
          pending: pending.total || 0,
          visible: visible.total || 0,
          hidden: hidden.total || 0
        }
      } finally {
        this.countsLoading = false
      }
    },
    changeTab(status) {
      if (this.queryParams.status === status) return
      this.queryParams.status = status
      this.queryParams.pageNum = 1
      this.selected = null
      this.getList()
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.queryParams.keyword = ''
      this.queryParams.pageNum = 1
      this.getList()
    },
    selectComment(comment) {
      this.selected = comment
    },
    async setStatus(comment, status) {
      if (this.updating) return
      this.updating = true
      try {
        await updateComment({ ...comment, status })
        const message = status === '0'
          ? '评论已通过审核'
          : status === '1' ? '评论已隐藏' : '评论已移回待审核'
        this.$modal.msgSuccess(message)
        await this.loadAll()
      } finally {
        this.updating = false
      }
    },
    confirmHide(comment) {
      this.$modal.confirm('隐藏后这条评论将不再展示在前台，是否继续？').then(() => {
        return this.setStatus(comment, '1')
      }).catch(() => {})
    },
    handleDelete(comment) {
      this.$modal.confirm('删除后无法恢复，是否确认删除这条评论？').then(() => {
        return delComment(comment.id)
      }).then(() => {
        if (this.commentList.length === 1 && this.queryParams.pageNum > 1) {
          this.queryParams.pageNum -= 1
        }
        this.selected = null
        this.$modal.msgSuccess('评论已删除')
        return this.loadAll()
      }).catch(() => {})
    },
    openArticle(comment) {
      window.open(portalUrl(`/blog/article/${comment.articleId}#comments`), '_blank', 'noopener')
    },
    isOverdue(comment) {
      if (!comment.createTime) return false
      const created = new Date(String(comment.createTime).replace(/-/g, '/')).getTime()
      return Number.isFinite(created) && Date.now() - created > 24 * 60 * 60 * 1000
    },
    statusLabel(status) {
      return STATUS_LABELS[status] || '未知状态'
    },
    statusClass(status) {
      return status === '0' ? 'visible' : status === '1' ? 'hidden' : 'pending'
    },
    userInitial(comment) {
      return String(comment.userNickName || '匿').trim().slice(0, 1)
    },
    formatNumber(value) {
      return Number(value || 0).toLocaleString('zh-CN')
    },
    formatTime(value) {
      if (!value) return '-'
      return String(value).replace('T', ' ').slice(5, 16)
    },
    formatDateTime(value) {
      return value ? parseTime(value, '{y}-{m}-{d} {h}:{i}') : '-'
    }
  }
}
</script>

<style lang="scss" scoped>
.comment-workspace {
  overflow-x: hidden;
}

.comment-metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  margin-bottom: 14px;

  article {
    display: grid;
    min-height: 82px;
    padding: 14px 17px;
    border-right: 1px solid #e8eeeb;

    &:last-child {
      border-right: 0;
    }
  }

  span {
    color: #7c8d86;
    font-size: 10px;
  }

  strong {
    align-self: end;
    margin-top: 5px;
    color: #273f37;
    font-size: 23px;
    font-variant-numeric: tabular-nums;
    line-height: 1;
  }

  small {
    align-self: end;
    justify-self: end;
    color: #9aa8a3;
    font-size: 9px;
  }
}

.comment-toolbar {
  min-height: 58px;
}

.admin-chip-tabs b {
  margin-left: 4px;
  color: #9aa8a3;
  font-size: 9px;
  font-weight: 500;
}

.admin-chip-tabs button.is-active b {
  color: #4f796b;
}

.moderation-shell {
  display: grid;
  min-height: 590px;
  grid-template-columns: minmax(340px, .9fr) minmax(420px, 1.2fr);
  overflow: hidden;
}

.moderation-list-panel {
  min-width: 0;
  border-right: 1px solid #e7ede9;
}

.comment-row {
  display: grid;
  width: 100%;
  min-height: 126px;
  grid-template-columns: 34px minmax(0, 1fr) auto;
  gap: 11px;
  padding: 15px 16px;
  border: 0;
  border-bottom: 1px solid #edf1ef;
  background: transparent;
  text-align: left;
  cursor: pointer;
  transition: background .15s ease, box-shadow .15s ease;

  &:hover,
  &.is-selected {
    background: #f6f9f7;
  }

  &.is-selected {
    box-shadow: inset 3px 0 0 #2f6f5e;
  }
}

.comment-avatar {
  display: grid;
  width: 34px;
  height: 34px;
  place-items: center;
  overflow: hidden;
  border-radius: 50%;
  background: #dfece5;
  color: #356451;
  font-size: 12px;
  font-weight: 700;

  &.large {
    width: 40px;
    height: 40px;
    font-size: 14px;
  }

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }
}

.comment-copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
}

.comment-topline {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;

  strong {
    overflow: hidden;
    color: #3d524a;
    font-size: 11px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  time {
    flex-shrink: 0;
    color: #9aa8a3;
    font-size: 9px;
  }
}

.comment-text {
  display: -webkit-box;
  margin: 7px 0 8px;
  overflow: hidden;
  color: #56675f;
  font-size: 10px;
  line-height: 1.7;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.comment-source {
  overflow: hidden;
  color: #8a9a94;
  font-size: 9px;
  text-overflow: ellipsis;
  white-space: nowrap;

  b {
    color: #467565;
    font-weight: 600;
  }
}

.comment-overdue {
  align-self: flex-start;
  padding: 2px 6px;
  border-radius: 5px;
  background: #fbf0ea;
  color: #b36a4d;
  font-size: 8px;
  white-space: nowrap;
}

.comment-empty {
  display: flex;
  min-height: 420px;
  align-items: center;
  justify-content: center;
  flex-direction: column;

  i {
    margin-bottom: 10px;
    color: #aebdb7;
    font-size: 30px;
  }

  strong,
  span {
    display: block;
  }

  strong {
    color: #52665e;
    font-size: 12px;
  }

  span {
    margin-top: 6px;
    color: #96a49f;
    font-size: 10px;
  }
}

.comment-detail-panel {
  min-width: 0;
  padding: 22px 25px 26px;
  background: #fff;
}

.comment-detail-empty {
  display: flex;
  height: 100%;
  min-height: 400px;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  color: #8a9a94;
  text-align: center;

  i {
    margin-bottom: 10px;
    color: #afbeb8;
    font-size: 31px;
  }

  strong {
    color: #50645c;
    font-size: 12px;
  }

  span {
    margin-top: 5px;
    font-size: 10px;
  }
}

.comment-detail-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.comment-author {
  display: flex;
  align-items: center;
  gap: 10px;

  > span:last-child {
    display: flex;
    min-width: 0;
    flex-direction: column;
  }

  strong {
    color: #344a42;
    font-size: 12px;
  }

  small {
    margin-top: 3px;
    color: #8a9a94;
    font-size: 9px;
  }
}

.detail-status {
  display: inline-flex;
  min-height: 24px;
  align-items: center;
  padding: 2px 9px;
  border-radius: 20px;
  font-size: 9px;
  font-weight: 600;

  &.pending {
    background: #fbf2e6;
    color: #9b6a2c;
  }

  &.visible {
    background: #edf4f0;
    color: #397664;
  }

  &.hidden {
    background: #f3f4f4;
    color: #77827e;
  }
}

.comment-bubble {
  padding: 17px 18px;
  border: 1px solid #e5ebe7;
  border-radius: 8px;
  background: #f7f9f8;
  color: #32463e;
  font-size: 12px;
  line-height: 1.85;
  overflow-wrap: anywhere;
}

.context-card {
  margin-top: 16px;
  padding: 15px 16px;
  border: 1px solid #e7ede9;
  border-radius: 8px;
  background: #fbfcfb;

  > span {
    color: #8a9a94;
    font-size: 9px;
    font-weight: 600;
  }

  h3 {
    margin: 7px 0 6px;
    overflow: hidden;
    color: #344a42;
    font-size: 12px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  p {
    display: -webkit-box;
    margin: 0;
    overflow: hidden;
    color: #7d8e87;
    font-size: 10px;
    line-height: 1.7;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
  }
}

.context-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 10px;
  color: #9aa8a3;
  font-size: 9px;
}

.moderation-note {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-top: 14px;
  padding: 10px 12px;
  border: 1px solid #f0e1c7;
  border-radius: 7px;
  background: #fbf5ea;
  color: #85622f;
  font-size: 10px;
}

.comment-detail-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 22px;

  .el-button + .el-button {
    margin-left: 0;
  }

  .delete-action {
    margin-left: auto;
    color: #b05f5f;
  }
}

:deep(.el-pagination) {
  justify-content: flex-end;
  padding: 16px 12px 18px;
}

@media (max-width: 1000px) {
  .comment-metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));

    article:nth-child(2) {
      border-right: 0;
    }

    article:nth-child(-n + 2) {
      border-bottom: 1px solid #e8eeeb;
    }
  }

  .moderation-shell {
    grid-template-columns: 1fr;
  }

  .moderation-list-panel {
    border-right: 0;
    border-bottom: 1px solid #e7ede9;
  }
}

@media (max-width: 640px) {
  .comment-metrics {
    article {
      min-height: 76px;
      padding: 12px 13px;
    }

    small {
      display: none;
    }
  }

  .comment-toolbar .admin-toolbar-right {
    flex-wrap: wrap;
  }

  .moderation-shell {
    min-height: 0;
  }

  .comment-row {
    min-height: 118px;
    padding: 13px;
  }

  .comment-detail-panel {
    padding: 18px 15px 21px;
  }

  .comment-detail-actions {
    .delete-action {
      width: 100%;
      margin-left: 0;
      text-align: left;
    }
  }
}
</style>
