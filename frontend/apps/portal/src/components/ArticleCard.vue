<template>
  <div class="article-card" :class="{ 'article-reverse': reverse }" @click="$emit('select', article)">
    <div class="article-cover" :style="{ backgroundImage: `url(${article.cover || coverPlaceholder})` }">
      <div class="cover-overlay"><span class="cover-read">READ MORE</span></div>
    </div>
    <div class="article-info">
      <div class="article-meta-top">
        <span class="meta-date"><i class="el-icon-date"></i> {{ formatDate(article.createTime) }}</span>
        <span class="meta-views"><i class="el-icon-view"></i> {{ article.viewCount || 0 }}</span>
        <span class="meta-category"><i class="el-icon-collection-tag"></i> {{ article.categoryName || '未分类' }}</span>
      </div>
      <h3 class="article-title">{{ article.title }}</h3>
      <!-- 摘要 hover 平滑展开（借鉴 chortle.asia） -->
      <div class="article-summary-wrapper">
        <p class="article-summary">{{ article.summary || '暂无摘要' }}</p>
      </div>
      <div class="article-footer"><span class="read-link">阅读全文 <i class="el-icon-arrow-right"></i></span></div>
    </div>
  </div>
</template>

<script>
export default {
  name: 'ArticleCard',
  props: {
    article: { type: Object, required: true },
    reverse: { type: Boolean, default: false },
    coverPlaceholder: { type: String, default: '' }
  },
  methods: {
    /** 格式化时间为 YYYY-MM-DD */
    formatDate(time) {
      if (!time) return ''
      const d = new Date(time)
      return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
    }
  }
}
</script>

<style lang="scss" scoped>
// 文章卡片：浅玻璃治愈风（主题 token 由 vue.config.js additionalData 全局注入，免 import）
.article-card {
  display: flex; border-radius: $blog-radius-lg; overflow: hidden; cursor: pointer;
  background: $blog-card-bg; backdrop-filter: blur(20px); -webkit-backdrop-filter: blur(20px);
  border: 1px solid $blog-glass-border; box-shadow: $blog-shadow-card;
  transition: $blog-transition;

  &:hover {
    transform: translateY(-4px); box-shadow: $blog-shadow-hover;
    .article-cover .cover-overlay { opacity: 1; }
  }
  &.article-reverse { flex-direction: row-reverse; }

  .article-cover {
    width: 42%; min-height: 200px; background-size: cover; background-position: center;
    flex-shrink: 0; position: relative;
    .cover-overlay { position: absolute; inset: 0; background: rgba(0,0,0,0.35); display: flex; align-items: center; justify-content: center; opacity: 0; transition: opacity 0.3s;
      .cover-read { color: $blog-text-invert; font-size: 14px; font-weight: 700; letter-spacing: 3px; border: 1px solid rgba(255,255,255,0.7); padding: 8px 20px; border-radius: 20px; }
    }
  }

  .article-info {
    flex: 1; padding: 24px 28px; display: flex; flex-direction: column; justify-content: center;
    background: linear-gradient(135deg, rgba(255,255,255,0.72) 0%, rgba(255,255,255,0.5) 100%);
  }

  .article-meta-top {
    display: flex; align-items: center; gap: 16px; font-size: 12px; color: $blog-text-soft; margin-bottom: 12px;
    .meta-category { margin-left: auto; color: $blog-accent-blue; i { color: $blog-accent-blue; } }
    i { margin-right: 4px; font-size: 13px; }
  }

  .article-title {
    font-size: 18px; font-weight: 700; color: $blog-text-strong; margin: 0 0 12px; line-height: 1.4;
    display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
  }

  .article-summary { font-size: 13px; color: $blog-text-soft; line-height: 1.7; margin: 0; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
  /* 摘要 hover 平滑展开（借鉴 chortle.asia）：默认收起，悬停展开 */
  .article-summary-wrapper { max-height: 0; opacity: 0; transform: translateY(10px); overflow: hidden; transition: max-height 0.4s ease, opacity 0.3s ease, transform 0.3s ease, margin 0.3s ease; }
  &:hover .article-summary-wrapper { max-height: 80px; opacity: 1; transform: translateY(0); margin-top: 8px; }

  .article-footer {
    margin-top: 14px; padding-top: 12px; border-top: 1px solid $blog-border-soft;
    .read-link { font-size: 12px; color: $blog-accent-coral-deep; display: inline-flex; align-items: center; gap: 4px; transition: gap 0.3s; i { font-size: 11px; } }
    &:hover .read-link { gap: 8px; }
  }
}

@media (max-width: 768px) {
  .article-card {
    flex-direction: column;
    .article-cover { width: 100%; height: 160px; min-height: auto; }
    /* 移动端无 hover：摘要常显 */
    .article-summary-wrapper { max-height: 60px; opacity: 1; transform: none; }
  }
}
</style>