<template>
  <div class="article-row" @click="$emit('select', article)">
    <div class="row-title-line">
      <span class="row-title">{{ article.title }}</span>
      <el-tag v-if="article.status === '1'" size="mini" type="warning" effect="plain">草稿</el-tag>
    </div>
    <div class="row-excerpt">{{ article.summary || '暂无摘要' }}</div>
    <div class="row-meta">
      <span class="meta-author"><i class="el-icon-user"></i>{{ article.authorName || '匿名' }}</span>
      <span class="meta-time"><i class="el-icon-time"></i>{{ (article.createTime || '').substring(0, 10) }}</span>
      <span class="meta-views"><i class="el-icon-view"></i>{{ article.viewCount || 0 }}</span>
      <span class="meta-comments"><i class="el-icon-chat-dot-round"></i>{{ article.commentCount || 0 }}</span>
    </div>
  </div>
</template>

<script>
export default {
  name: 'ArticleListItem',
  props: {
    article: { type: Object, required: true }
  }
}
</script>

<style lang="scss" scoped>
// 与 GongKao.vue 水彩治愈风同色板（子组件无法共享父级 SCSS 变量，此处内联）
$accent-blue: #7BA7D9;
$accent-lavender: #C8B6E8;
$text-main: #6B5D6B;
$text-soft: #9B8FA0;

.article-row {
  padding: 14px 20px;
  border-bottom: 1px solid rgba(200, 182, 168, 0.18);
  cursor: pointer;
  transition: background 0.2s ease;

  &:last-child { border-bottom: none; }
  &:hover {
    background: rgba(168, 200, 232, 0.10);
    .row-title { color: $accent-blue; }
  }
}

.row-title-line {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.row-title {
  flex: 1;
  min-width: 0;
  font-size: 15px;
  font-weight: 600;
  color: $text-main;
  transition: color 0.2s;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.row-excerpt {
  font-size: 13px;
  color: $text-soft;
  line-height: 1.5;
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.row-meta {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 12px;
  color: $text-soft;

  i { margin-right: 3px; font-size: 12px; color: $accent-lavender; }
  .meta-author { color: $text-main; }
}
</style>
