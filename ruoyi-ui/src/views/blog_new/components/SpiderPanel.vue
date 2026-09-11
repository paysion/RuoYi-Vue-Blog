<template>
  <div class="spider-panel">
    <div class="pane-title">真题爬取</div>
    <div class="pane-sub">从公开真题库同步试卷 · 行测逐题入库题库，申论整卷入库「往年真题」 · 按来源卷幂等去重，重复触发不会产生重复数据</div>

    <!-- 爬取参数 -->
    <div class="form-row">
      <div class="form-item">
        <div class="form-label">类型</div>
        <el-select v-model="form.cls" size="small" style="width: 120px">
          <el-option label="行测" value="行测" />
          <el-option label="申论" value="申论" />
        </el-select>
      </div>
      <div class="form-item">
        <div class="form-label">地区</div>
        <el-select v-model="form.province" size="small" style="width: 120px">
          <el-option label="国考" value="国考" />
          <el-option label="江西" value="江西" />
        </el-select>
      </div>
      <div class="form-item">
        <div class="form-label">近 N 年</div>
        <el-select v-model="form.years" size="small" style="width: 90px">
          <el-option v-for="n in 5" :key="n" :label="n + ' 年'" :value="n" />
        </el-select>
      </div>
      <el-button type="primary" size="small" class="crawl-btn" :loading="submitting" @click="crawl">
        {{ submitting ? '任务启动中…' : '开始爬取' }}
      </el-button>
    </div>

    <div class="tips">
      <i class="el-icon-info"></i>
      爬取在后台异步执行（含逐卷限速，耗时与卷量相关），页面不会实时显示进度；
      完成后请到对应列表刷新查看 —— 行测看「题库管理」，申论看「往年真题」页面。
    </div>
  </div>
</template>

<script>
import { triggerCrawl } from '@/api/blog_workbench/xingce'
import { triggerShenlunCrawl } from '@/api/blog_workbench/shenlun'

export default {
  name: 'SpiderPanel',
  props: {
    // 默认爬取类型：行测区/申论区共用本组件，仅初始值不同
    defaultCls: { type: String, default: '行测' }
  },
  data() {
    return {
      form: { cls: this.defaultCls, province: '国考', years: 3 },
      submitting: false
    }
  },
  methods: {
    crawl() {
      this.submitting = true
      // 行测/申论后端已拆成两个接口，按当前选中的类型分别触发；cls 不再传给后端。
      // 申论已全量抓取无年份限制，只传省份；行测仍支持近 N 年过滤。
      const trigger = this.form.cls === '申论' ? triggerShenlunCrawl : triggerCrawl
      const params = this.form.cls === '申论'
        ? { province: this.form.province }
        : { province: this.form.province, years: this.form.years }
      trigger(params)
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            this.$message.success('爬取任务已启动，稍后到对应列表刷新查看结果')
          }
        })
        .catch(() => {})
        .finally(() => {
          // 后端为异步执行，这里的 loading 只防手抖连点
          setTimeout(() => { this.submitting = false }, 1500)
        })
    }
  }
}
</script>

<style lang="scss" scoped>
// 青瓷墨色 token（$gk-*）由 vue.config.js additionalData 全局注入
// 面板外壳（.pane 的毛玻璃底）由 Workbench.vue 提供，本组件只负责内容

.pane-title { font-size: 19px; font-weight: 700; color: $gk-text-main; margin-bottom: 6px; }
.pane-sub { font-size: 13px; color: $gk-text-soft; margin-bottom: 20px; line-height: 1.7; }

.form-row {
  display: flex;
  align-items: flex-end;
  gap: 18px;
  flex-wrap: wrap;
}

.form-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.form-label { font-size: 12.5px; color: $gk-text-soft; }

.crawl-btn { margin-left: 4px; }

.tips {
  margin-top: 22px;
  padding: 12px 14px;
  border-radius: 10px;
  background: rgba(74, 124, 116, 0.10);
  border: 1px solid rgba(74, 124, 116, 0.18);
  color: $gk-text-soft;
  font-size: 13px;
  line-height: 1.8;

  i { color: $gk-accent-blue; margin-right: 6px; }
}
</style>
