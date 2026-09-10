<template>
  <div class="article-card" @click="$emit('select', article)">
    <!-- 顶部：标题 + 标签 chips -->
    <div class="card-head">
      <h3 class="card-title">{{ article.title }}</h3>
      <div v-if="tags.length" class="card-tags">
        <span v-for="(t, i) in tags" :key="t.id != null ? t.id : i" class="tag" :class="tagClass(i)">{{ t.name }}</span>
      </div>
    </div>

    <!-- 摘要（两行省略） -->
    <p class="card-excerpt">{{ article.summary || '暂无摘要' }}</p>

    <!-- 底部：meta + 阅读链接 -->
    <div class="card-foot">
      <div class="card-meta">
        <span class="meta-author"><i class="ico">👤</i>{{ article.authorName || '匿名' }}</span>
        <span><i class="ico">🕐</i>{{ (article.createTime || '').substring(0, 10) }}</span>
        <span><i class="ico">👁</i>{{ article.viewCount || 0 }}</span>
        <span><i class="ico">💬</i>{{ article.commentCount || 0 }}</span>
      </div>
      <span class="card-read">阅读 →</span>
    </div>
  </div>
</template>

<script>
// 标签 chips 四色轮换：与原型 .tag.blue / .coral / .lav / .gray 对应，青瓷色调
const TAG_CLASSES = ['blue', 'coral', 'lav', 'gray']

export default {
  name: 'ArticleListItem',
  props: {
    article: { type: Object, required: true }
  },
  computed: {
    // 列表接口未返回标签时隐藏 chips，避免空占位
    tags() {
      return this.article.tags || []
    }
  },
  methods: {
    tagClass(i) {
      return TAG_CLASSES[i % TAG_CLASSES.length]
    }
  }
}
</script>

<style lang="scss" scoped>
// 青瓷墨色文章卡片（主题 token $gk-* 由 vue.config.js additionalData 全局注入）

.article-card {
  display: block;
  background: $gk-glass-bg;
  backdrop-filter: blur(18px); -webkit-backdrop-filter: blur(18px);
  border-radius: $blog-radius-lg; box-shadow: $gk-soft-shadow;
  border: 1px solid $gk-glass-border;
  padding: 20px 24px;
  cursor: pointer;
  transition: transform 0.25s, box-shadow 0.25s, border-color 0.25s;
  color: inherit; text-decoration: none;

  &:hover {
    transform: translateY(-3px);
    box-shadow: 0 14px 40px rgba(70,100,88,0.28);
    border-color: $gk-accent-blue;
    .card-title { color: $gk-accent-blue; }
    .card-read { gap: 7px; }
  }
}

.card-head { display: flex; align-items: flex-start; gap: 12px; margin-bottom: 10px; }
.card-title {
  flex: 1; min-width: 0;
  font-size: 18px; font-weight: 700; color: $gk-text-main;
  line-height: 1.45; letter-spacing: 0.5px; transition: color 0.2s;
}
.card-tags { display: flex; gap: 6px; flex-shrink: 0; padding-top: 3px; }
.tag {
  display: inline-block; font-size: 11px; padding: 2px 10px; border-radius: 20px;
  font-weight: 600; letter-spacing: 0.5px; white-space: nowrap;
}
.tag.blue  { background: rgba(168,200,232,0.22); color: #4A7BB5; }
.tag.coral { background: rgba(240,168,160,0.22); color: #C46B60; }
.tag.lav   { background: rgba(200,182,232,0.24); color: #8A6FB8; }
.tag.gray  { background: rgba(155,143,160,0.16); color: $gk-text-soft; }

.card-excerpt {
  font-size: 13.5px; color: $gk-text-soft; line-height: 1.7; margin-bottom: 14px;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}

.card-foot { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.card-meta {
  display: flex; align-items: center; gap: 16px; font-size: 12px; color: $gk-text-soft; flex-wrap: wrap;
  i { margin-right: 3px; font-size: 12px; color: $gk-accent-lavender; }
  .meta-author { color: $gk-text-main; font-weight: 600; }
}
.card-read {
  font-size: 13px; color: $gk-accent-blue; font-weight: 600; white-space: nowrap;
  display: inline-flex; align-items: center; gap: 3px; transition: gap 0.2s;
}
</style>