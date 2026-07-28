<template>
  <aside class="category-sidebar">
    <div class="sidebar-inner">
      <div class="sidebar-title"><i class="el-icon-notebook-2"></i> 模块目录</div>
      <ul class="module-nav">
        <li
          v-for="m in modules"
          :key="m.key"
          class="module-item"
          :class="{ active: activeKey === m.key }"
          @click="$emit('select', m.key)"
        >
          <span class="module-icon">{{ m.icon }}</span>
          <div class="module-info">
            <span class="module-name">{{ m.name }}</span>
            <span class="module-count">{{ m.sections.length }} 节</span>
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
    modules: { type: Array, default: () => [] },
    activeKey: { type: String, default: '' }
  }
}
</script>
