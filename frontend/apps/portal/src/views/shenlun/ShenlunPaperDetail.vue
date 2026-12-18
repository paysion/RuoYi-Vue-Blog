<template>
  <!-- 薄壳：内容整体在 ShenlunReader 里，工作台内嵌的也是同一个组件 -->
  <ShenlunReader
    :paper-id="$route.params.paperId"
    back-label="返回往年真题"
    @back="$router.push({ name: 'ShenlunPaperList' })" />
</template>

<script>
import ShenlunReader from '@/components/ShenlunReader.vue'

/**
 * 申论真题阅读（独立页）
 *
 * 只做两件事：从路由取 paperId、返回时跳回列表页。
 * 三栏阅读、划选标记、批注全部在 ShenlunReader 组件里，与工作台「真题精读」共用一份实现。
 *
 * 这样拆的理由：工作台要内嵌同一个阅读器，如果直接塞进去会两头不是人 ——
 * 原来的实现 height:100vh + 读 $route.params.id，内嵌后前者会溢出、后者拿不到 paperId。
 */
export default {
  name: 'ShenlunPaperDetail',
  components: { ShenlunReader }
}
</script>
