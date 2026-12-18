<template>
  <div class="profile-card">
    <div class="profile-decor"></div>
    <div class="profile-body">
      <el-avatar :size="72" :src="avatarUrl" class="profile-avatar" @click="$emit('to-profile')" title="进入个人中心">{{ userInitial }}</el-avatar>
      <div class="profile-name">{{ userName }}</div>
      <p class="profile-bio">{{ userBio }}</p>
      <div class="profile-stats">
        <div class="stat-item"><span class="stat-num">{{ stats.articles }}</span><span class="stat-label">文章</span></div>
        <div class="stat-item"><span class="stat-num">{{ stats.comments }}</span><span class="stat-label">评论</span></div>
        <div class="stat-item"><span class="stat-num">{{ stats.tags }}</span><span class="stat-label">标签</span></div>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: 'ProfileCard',
  props: {
    userName: { type: String, default: '用户' },
    userBio: { type: String, default: '' },
    avatarUrl: { type: String, default: '' },
    stats: { type: Object, default: () => ({ articles: 0, comments: 0, tags: 0 }) }
  },
  computed: {
    userInitial() { return (this.userName || 'U').charAt(0).toUpperCase() }
  }
}
</script>

<style lang="scss" scoped>
// 用户信息卡：浅色马卡龙治愈风，对齐全站 pastel 色板（token 全局注入，免 import）
.profile-card {
  border-radius: $blog-radius-lg; overflow: hidden; background: $blog-card-bg-solid;
  border: 1px solid $blog-glass-border; box-shadow: $blog-shadow-card;
  transition: border-color 0.3s, box-shadow 0.3s;
  &:hover { border-color: rgba($blog-accent-blue, 0.35); box-shadow: $blog-shadow-hover; }

  .profile-decor {
    height: 80px; position: relative;
    // 浅色马卡龙渐变底 + 彩色圆点点缀（原深蓝黑 powershell 头 → 浅 pastel）
    background:
      radial-gradient(circle at 20% 50%, $blog-accent-blue 6px, transparent 6px),
      radial-gradient(circle at 40% 30%, $blog-accent-lavender 8px, transparent 8px),
      radial-gradient(circle at 55% 70%, $blog-accent-coral 5px, transparent 5px),
      radial-gradient(circle at 70% 25%, $blog-accent-blue 7px, transparent 7px),
      radial-gradient(circle at 85% 55%, $blog-accent-lavender 5px, transparent 5px),
      radial-gradient(circle at 10% 80%, $blog-accent-coral 4px, transparent 4px),
      linear-gradient(135deg, #E8F0FA 0%, #F3E9FB 50%, #FBE9E6 100%);
    &::after { content: ''; position: absolute; inset: 0; background: repeating-linear-gradient(45deg, transparent, transparent 8px, rgba(255,255,255,0.2) 8px, rgba(255,255,255,0.2) 9px); }
  }

  .profile-body {
    padding: 0 24px 24px; text-align: center; margin-top: -36px; position: relative;
    .profile-avatar { border: 3px solid #fff; box-shadow: 0 4px 12px rgba(0,0,0,0.08); cursor: pointer; transition: transform 0.2s;
      &:hover { transform: scale(1.05); } }
    .profile-name { margin-top: 12px; font-size: 18px; font-weight: 700; display: inline-block; background: rgba($blog-accent-blue, 0.12); color: $blog-text-strong; padding: 2px 16px; border-radius: 20px; }
    .profile-bio { margin: 10px 0 16px; font-size: 13px; color: $blog-text-soft; }
    .profile-stats { display: flex; justify-content: center; gap: 32px; padding-top: 14px; border-top: 1px solid $blog-border-soft;
      .stat-item { text-align: center; .stat-num { display: block; font-size: 22px; font-weight: 700; color: $blog-text-strong; } .stat-label { font-size: 12px; color: $blog-text-soft; } }
    }
  }
}
</style>