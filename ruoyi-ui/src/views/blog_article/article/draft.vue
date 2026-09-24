<template>
  <!-- 草稿箱：与「文章管理」共用同一个列表组件，只是把状态固定为草稿。
       用薄包装而不是复制整页，也不是靠菜单 query 传参（那走的是无 try/catch 的 JSON.parse，容易连带搞崩侧边栏） -->
  <article-list status="1" />
</template>

<script>
import ArticleList from './index.vue'

export default {
  name: 'ArticleDraft',
  components: { ArticleList }
}
</script>
