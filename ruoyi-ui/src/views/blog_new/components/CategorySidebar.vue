<template>
  <aside class="category-sidebar">
    <div class="sidebar-inner">
      <div class="sidebar-title"><i class="el-icon-notebook-2"></i> 模块目录</div>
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
