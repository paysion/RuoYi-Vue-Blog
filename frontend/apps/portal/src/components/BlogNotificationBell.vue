<template>
  <el-popover
    v-model:visible="visible"
    placement="bottom-end"
    width="360"
    trigger="click"
    popper-class="blog-notification-popper"
    @after-enter="load"
  >
    <div class="notification-panel">
      <div class="notification-head">
        <div>
          <b>通知</b>
          <span v-if="unreadCount">{{ unreadCount }} 条未读</span>
          <span v-else>暂无未读</span>
        </div>
        <button v-if="unreadCount" type="button" class="mark-all" @click="readAll">全部已读</button>
      </div>

      <div v-loading="loading" class="notification-list">
        <button
          v-for="item in items"
          :key="item.id"
          type="button"
          class="notification-item"
          :class="{ unread: item.isRead === '0' }"
          @click="openNotification(item)"
        >
          <el-avatar :size="30" :src="resolveAvatar(item.actorAvatar)" class="notification-avatar">
            {{ (item.actorName || '会').slice(0, 1) }}
          </el-avatar>
          <span class="notification-copy">
            <span class="notification-line"><b>{{ item.actorName || '有人' }}</b>{{ item.content }}</span>
            <span class="notification-time">{{ formatTime(item.createTime) }}</span>
          </span>
          <i v-if="item.isRead === '0'" class="unread-dot"></i>
        </button>
        <el-empty v-if="!loading && !items.length" description="还没有通知" :image-size="56" />
      </div>

      <button type="button" class="notification-more" @click="openAll">查看全部通知</button>
    </div>

    <template #reference><button
      type="button"
      class="notification-trigger"
      data-tooltip="通知"
      aria-label="查看通知"
    >
      <svg-icon icon-class="ph-bell" />
      <span v-if="unreadCount" class="notification-badge">{{ unreadCount > 99 ? '99+' : unreadCount }}</span>
    </button></template>
  </el-popover>
</template>

<script>
import {
  getUnreadNotificationCount,
  listNotifications,
  markAllNotificationsRead,
  markNotificationRead
} from '@shared/api/blog_notification/notification'
import { resolveResourceUrl } from '@shared/utils/blogResource'

export default {
  name: 'BlogNotificationBell',
  data() {
    return {
      visible: false,
      loading: false,
      items: [],
      unreadCount: 0,
      timerId: null
    }
  },
  computed: {
    loggedIn() {
      return !!this.$store.state.user.token
    }
  },
  watch: {
    loggedIn(val) {
      if (val) {
        this.load()
        this.startPolling()
      } else {
        this.items = []
        this.unreadCount = 0
        this.stopPolling()
      }
    }
  },
  created() {
    if (this.loggedIn) {
      this.loadCount()
      this.startPolling()
    }
  },
  beforeUnmount() {
    this.stopPolling()
  },
  methods: {
    async load() {
      if (!this.loggedIn) return
      this.loading = true
      try {
        const res = await listNotifications({ pageNum: 1, pageSize: 6 })
        if (res.code === 0 || res.code === 200) {
          this.items = res.rows || []
          this.unreadCount = res.unreadCount || 0
        }
      } catch (error) {
        console.error('加载通知失败:', error)
      } finally {
        this.loading = false
      }
    },
    async loadCount() {
      if (!this.loggedIn) return
      try {
        const res = await getUnreadNotificationCount()
        if (res.code === 0 || res.code === 200) {
          this.unreadCount = res.count || 0
        }
      } catch (error) {
        // 导航栏通知不应影响博客浏览
      }
    },
    async readAll() {
      try {
        const res = await markAllNotificationsRead()
        if (res.code === 0 || res.code === 200) {
          this.items = this.items.map(item => ({ ...item, isRead: '1' }))
          this.unreadCount = 0
          this.$message.success('通知已全部标为已读')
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
        } catch (error) {
          // 已读失败不阻断跳转
        }
      }
      this.visible = false
      if (item.articleId) {
        this.$router.push({
          name: 'ArticleDetail',
          params: { id: item.articleId },
          hash: item.sourceType === 'comment' ? '#comments' : ''
        }).catch(() => {})
      }
    },
    openAll() {
      this.visible = false
      this.$router.push('/blog/notifications').catch(() => {})
    },
    resolveAvatar(value) {
      return resolveResourceUrl(value)
    },
    formatTime(value) {
      if (!value) return ''
      const date = new Date(String(value).replace('T', ' '))
      const diff = Date.now() - date.getTime()
      if (diff >= 0 && diff < 60000) return '刚刚'
      if (diff >= 0 && diff < 3600000) return `${Math.floor(diff / 60000)} 分钟前`
      if (diff >= 0 && diff < 86400000) return `${Math.floor(diff / 3600000)} 小时前`
      return String(value).replace('T', ' ').slice(0, 10)
    },
    startPolling() {
      this.stopPolling()
      this.timerId = setInterval(this.loadCount, 60000)
    },
    stopPolling() {
      if (this.timerId) {
        clearInterval(this.timerId)
        this.timerId = null
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.notification-trigger {
  position: relative;
  display: grid;
  width: 34px;
  height: 34px;
  flex: none;
  margin: 0;
  padding: 0;
  appearance: none;
  -webkit-appearance: none;
  place-items: center;
  border: 0;
  border-radius: 8px;
  outline: 0;
  background: transparent;
  color: #5b6674;
  font: inherit;
  cursor: pointer;
  transition: color 180ms ease, background-color 180ms ease;

  .svg-icon {
    width: 19px;
    height: 19px;
  }

  &:hover {
    color: $blog-nav-text-strong;
    background: rgba(123, 167, 217, 0.1);
  }

  &:focus-visible {
    outline: 2px solid rgba(95, 135, 185, 0.78);
    outline-offset: 2px;
  }
}

.notification-badge {
  position: absolute;
  top: 2px;
  right: 0;
  min-width: 15px;
  height: 15px;
  padding: 0 4px;
  border: 1px solid rgba(255, 255, 255, 0.9);
  border-radius: 99px;
  background: #c8794b;
  color: #fff;
  font-family: $blog-font-mono;
  font-size: 9px;
  line-height: 14px;
  text-align: center;
}

.notification-panel {
  margin: -6px;
  color: #39443f;
}

.notification-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 6px 5px 11px;
  border-bottom: 1px solid rgba(74, 124, 116, 0.12);

  b {
    margin-right: 7px;
    font-size: 14px;
  }

  span {
    color: #8a948f;
    font-size: 11px;
  }
}

.mark-all {
  flex: none;
  padding: 0;
  border: 0;
  background: transparent;
  color: #4a7c74;
  font-size: 11px;
  cursor: pointer;
}

.notification-list {
  min-height: 90px;
  max-height: 360px;
  overflow-y: auto;
}

.notification-item {
  position: relative;
  display: flex;
  width: 100%;
  align-items: flex-start;
  gap: 9px;
  padding: 11px 5px;
  border: 0;
  border-bottom: 1px solid rgba(74, 124, 116, 0.08);
  background: transparent;
  text-align: left;
  cursor: pointer;

  &:hover {
    background: rgba(74, 124, 116, 0.05);
  }

  &.unread {
    background: rgba(200, 121, 75, 0.045);
  }
}

.notification-avatar {
  flex: none;
  font-size: 11px;
}

.notification-copy {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 4px;
}

.notification-line {
  color: #5c6862;
  font-size: 12px;
  line-height: 1.55;

  b {
    margin-right: 3px;
    color: #33443d;
    font-weight: 600;
  }
}

.notification-time {
  color: #9aa29e;
  font-size: 10px;
}

.unread-dot {
  width: 6px;
  height: 6px;
  flex: none;
  margin-top: 7px;
  border-radius: 50%;
  background: #c8794b;
}

.notification-more {
  width: 100%;
  padding: 11px 0 2px;
  border: 0;
  background: transparent;
  color: #4a7c74;
  font-size: 11.5px;
  cursor: pointer;
}
</style>
