<template>
  <i-frame :src="url" />
</template>
<script>
import iFrame from "@/components/iFrame/index.vue"
export default {
  name: "Druid",
  components: { iFrame },
  data() {
    return {
      url: import.meta.env.VITE_BASE_API + "/druid/login.html"
    }
  }
}
</script>
