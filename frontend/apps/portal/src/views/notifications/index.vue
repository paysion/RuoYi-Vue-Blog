<template>
  <div class="notification-page">
    <div class="notification-page-inner">
      <div class="page-head">
        <div>
          <span class="page-kicker">INBOX</span>
          <h1>通知中心</h1>
          <p>评论、点赞和收藏都会在这里留下记录。</p>
        </div>
        <button v-if="unreadCount" type="button" class="read-all" @click="readAll">全部标为已读</button>
      </div>

      <div class="filter-bar">
        <button type="button" :class="{ active: !unreadOnly }" @click="switchFilter(false)">全部</button>
        <button type="button" :class="{ active: unreadOnly }" @click="switchFilter(true)">
          未读 <span v-if="unreadCount">{{ unreadCount }}</span>
        </button>
      </div>

      <div v-loading="loading" class="notification-card">
        <button
          v-for="item in items"
          :key="item.id"
          type="button"
          class="notification-row"
          :class="{ unread: item.isRead === '0' }"
          @click="openNotification(item)"
        >
          <el-avatar :size="40" :src="resolveAvatar(item.actorAvatar)" class="actor-avatar">
            {{ (item.actorName || '会').slice(0, 1) }}
          </el-avatar>
          <div class="notification-main">
            <div class="notification-copy">
              <b>{{ item.actorName || '有人' }}</b>{{ item.content }}
            </div>
            <div class="notification-meta">
              <span>{{ formatTime(item.createTime) }}</span>
              <span v-if="item.articleTitle" class="article-title">{{ item.articleTitle }}</span>
            </div>
          </div>
          <span v-if="item.isRead === '0'" class="unread-label">未读</span>
          <i v-else class="el-icon-check read-icon"></i>
        </button>

        <el-empty v-if="!loading && !items.length" description="这里还没有通知" :image-size="88" />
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
    </div>
  </div>
</template>

<script>
import {
  listNotifications,
  markAllNotificationsRead,
  markNotificationRead
} from '@shared/api/blog_notification/notification'
import { resolveResourceUrl } from '@shared/utils/blogResource'

export default {
  name: 'NotificationCenter',
  data() {
    return {
      loading: false,
      items: [],
      total: 0,
      unreadCount: 0,
      unreadOnly: false,
      pageNum: 1,
      pageSize: 12
    }
  },
  created() {
    this.load()
  },
  methods: {
    async load() {
      this.loading = true
      try {
        const res = await listNotifications({
          pageNum: this.pageNum,
          pageSize: this.pageSize,
          unreadOnly: this.unreadOnly
        })
        if (res.code === 0 || res.code === 200) {
          this.items = res.rows || []
          this.total = res.total || 0
          this.unreadCount = res.unreadCount || 0
        }
      } catch (error) {
        console.error('加载通知失败:', error)
      } finally {
        this.loading = false
      }
    },
    switchFilter(unreadOnly) {
      this.unreadOnly = unreadOnly
      this.pageNum = 1
      this.load()
    },
    changePage(page) {
      this.pageNum = page
      this.load()
    },
    async readAll() {
      try {
        const res = await markAllNotificationsRead()
        if (res.code === 0 || res.code === 200) {
          this.$message.success('通知已全部标为已读')
          if (this.unreadOnly) {
            this.load()
          } else {
            this.items = this.items.map(item => ({ ...item, isRead: '1' }))
            this.unreadCount = 0
          }
        }
      } catch (error) {
        this.$message.error('操作失败')
      }
    },
    async openNotification(item) {
      if (item.isRead === '0') {
        try {
          await markNotificationRead(item.id)
          item.isRead = '1'
          this.unreadCount = Math.max(0, this.unreadCount - 1)
          if (this.unreadOnly) {
            this.load()
          }
        } catch (error) {
          // 已读失败不阻断跳转
        }
      }
      if (item.articleId) {
        this.$router.push({
          name: 'ArticleDetail',
          params: { id: item.articleId },
          hash: item.sourceType === 'comment' ? '#comments' : ''
        }).catch(() => {})
      }
    },
    resolveAvatar(value) {
      return resolveResourceUrl(value)
    },
    formatTime(value) {
      if (!value) return ''
      return String(value).replace('T', ' ').slice(0, 16)
    }
  }
}
</script>

<style lang="scss" scoped>
.notification-page {
  min-height: 100vh;
  padding: 88px 24px 72px; // 固定导航 64px + 首屏留白
  background:
    radial-gradient(circle at 85% 8%, rgba(200, 121, 75, 0.08), transparent 32%),
    #f5f5f7;
}

.notification-page-inner {
  max-width: 860px;
  margin: 0 auto;
}

.page-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 24px;

  h1 {
    margin: 4px 0 7px;
    color: #2f3935;
    font-family: $blog-font-kaiti;
    font-size: 30px;
    letter-spacing: 2px;
  }

  p {
    margin: 0;
    color: #89928d;
    font-size: 13px;
  }
}

.page-kicker {
  color: #6b8f86;
  font-family: $blog-font-mono;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 2px;
}

.read-all {
  flex: none;
  padding: 8px 13px;
  border: 1px solid rgba(74, 124, 116, 0.24);
  border-radius: 7px;
  background: transparent;
  color: #4a7c74;
  font-size: 12px;
  cursor: pointer;

  &:hover {
    background: rgba(74, 124, 116, 0.08);
  }
}

.filter-bar {
  display: flex;
  gap: 5px;
  margin-bottom: 12px;

  button {
    padding: 7px 14px;
    border: 1px solid transparent;
    border-radius: 7px;
    background: transparent;
    color: #88928d;
    font-size: 12px;
    cursor: pointer;

    &.active {
      border-color: rgba(74, 124, 116, 0.18);
      background: rgba(255, 255, 255, 0.72);
      color: #3f5e56;
    }

    span {
      display: inline-flex;
      min-width: 15px;
      height: 15px;
      align-items: center;
      justify-content: center;
      margin-left: 4px;
      padding: 0 4px;
      border-radius: 99px;
      background: #c8794b;
      color: #fff;
      font-size: 9px;
    }
  }
}

.notification-card {
  min-height: 160px;
  overflow: hidden;
  border: 1px solid rgba(74, 124, 116, 0.1);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.74);
  box-shadow: 0 10px 30px rgba(54, 70, 63, 0.06);
}

.notification-row {
  position: relative;
  display: flex;
  width: 100%;
  align-items: flex-start;
  gap: 13px;
  padding: 17px 19px;
  border: 0;
  border-bottom: 1px solid rgba(74, 124, 116, 0.09);
  background: transparent;
  text-align: left;
  cursor: pointer;

  &:last-child {
    border-bottom: 0;
  }

  &:hover {
    background: rgba(74, 124, 116, 0.045);
  }

  &.unread {
    background: rgba(200, 121, 75, 0.045);
  }
}

.actor-avatar {
  flex: none;
  font-size: 12px;
}

.notification-main {
  min-width: 0;
  flex: 1;
}

.notification-copy {
  color: #47544e;
  font-size: 14px;
  line-height: 1.65;

  b {
    margin-right: 4px;
    color: #2f4038;
  }
}

.notification-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 14px;
  margin-top: 7px;
  color: #929c97;
  font-size: 11px;
}

.article-title {
  overflow: hidden;
  max-width: 420px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.unread-label {
  flex: none;
  padding: 2px 7px;
  border-radius: 99px;
  background: rgba(200, 121, 75, 0.12);
  color: #a86145;
  font-size: 10px;
}

.read-icon {
  flex: none;
  margin-top: 4px;
  color: #aab3ae;
  font-size: 14px;
}

.pager {
  display: flex;
  justify-content: center;
  padding-top: 22px;
}

@media (max-width: 640px) {
  .notification-page {
    padding: 80px 12px 48px;
  }

  .page-head {
    align-items: flex-start;
    flex-direction: column;
    gap: 13px;

    h1 {
      font-size: 25px;
    }
  }

  .notification-row {
    padding: 14px 13px;
  }

  .notification-copy {
    font-size: 13px;
  }

  .article-title {
    max-width: 220px;
  }
}
</style>
