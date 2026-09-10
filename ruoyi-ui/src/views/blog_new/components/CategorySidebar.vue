<template>
  <aside class="category-sidebar">
    <div class="sidebar-inner">
      <div class="sidebar-title"><i class="ico">📓</i> 模块目录</div>
      <ul class="module-nav">
        <li
          v-for="m in treeData"
          :key="m.id"
          class="module-item"
          :class="{ active: activeId === m.id }"
          @click="$emit('select', m.id)"
        >
          <span class="module-icon">{{ m.icon }}</span>
          <div class="module-info">
            <span class="module-name">{{ m.name }}</span>
            <span class="module-count">{{ m.articleCount != null ? m.articleCount + '篇' : '' }}</span>
          </div>
        </li>
      </ul>
    </div>
  </aside>
</template>

<script>
export default {
  name: 'CategorySidebar',
  props: {
    treeData: { type: Array, default: () => [] },
    activeId: { type: Number, default: null }
  }
}
</script>

<style lang="scss" scoped>
// 左侧目录栏样式
// $gk-*（青瓷墨色）由 vue.config.js additionalData 全局注入 blog-theme.scss，无需手动 @import
// 中性 token（圆角）复用 $blog-*，与 GongKao.vue / ArticleListItem.vue 同主题
$sidebar-w: 210px;

.category-sidebar {
  width: $sidebar-w; flex-shrink: 0; align-self: flex-start;
  height: 80%; overflow: hidden;
}
.sidebar-inner {
  height: 100%; overflow: hidden;
  display: flex; flex-direction: column;
  background: $gk-sidebar-glass;
  backdrop-filter: blur(18px); -webkit-backdrop-filter: blur(18px);
  border-radius: $blog-radius-lg; box-shadow: $gk-soft-shadow;
  border: 1px solid $gk-glass-border;
}
.sidebar-title {
  flex-shrink: 0;
  padding: 16px 18px; font-size: 14px; font-weight: 600; color: $gk-text-main;
  border-bottom: 1px solid rgba(74,124,116,0.18);
  display: flex; align-items: center; gap: 8px;
  i { color: $gk-accent-blue; font-size: 16px; }
}
.module-nav {
  flex: 1 1 auto; min-height: 0;
  list-style: none; padding: 8px; margin: 0;
  overflow-y: auto; overflow-x: hidden;
}
.module-item {
  display: flex; align-items: center; gap: 12px;
  padding: 12px 14px; border-radius: 10px; cursor: pointer;
  transition: background 0.25s ease; margin-bottom: 2px;
  &:hover { background: $gk-accent-soft; }
  &.active {
    background: linear-gradient(135deg, rgba(74,124,116,0.22), rgba(200,121,75,0.14));
    border-left: 3px solid $gk-accent-blue;
    .module-name { color: $gk-accent-blue; font-weight: 600; }
    .module-icon { transform: scale(1.15); }
  }
  .module-icon { font-size: 22px; transition: transform 0.2s; flex-shrink: 0; }
  .module-info { flex: 1; min-width: 0;
    .module-name { display: block; font-size: 14px; color: $gk-text-main; transition: color 0.2s; }
    .module-count { font-size: 11px; color: $gk-text-soft; }
  }
}

@media (max-width: 900px) {
  .category-sidebar { width: 100%; height: auto; overflow: visible; }
  .sidebar-inner { height: auto; }
  .module-nav { overflow: visible; }
}
</style>
