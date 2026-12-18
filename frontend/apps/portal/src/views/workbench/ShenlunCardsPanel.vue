<template>
  <div class="cards-page">
    <div class="view-title">素材卡</div>
    <div class="view-sub">
      点卡片翻转。正面只给类别和首句 —— 素材卡的价值在于能不能想起来，平铺一个列表就退化成收藏夹了。
    </div>

    <div class="bar">
      <div class="chips">
        <span :class="{ on: activeCat === '' }" @click="activeCat = ''">全部 {{ cards.length }}</span>
        <span
          v-for="c in catOptions"
          :key="c.name"
          :class="{ on: activeCat === c.name }"
          @click="activeCat = c.name">{{ c.name }} {{ c.count }}</span>
      </div>
      <input v-model="keyword" class="search" placeholder="🔍 搜索素材…" />
      <button class="btn mini" @click="openCreate">＋ 新建素材卡</button>
    </div>

    <div v-if="loadError" class="side-err">
      没取到素材卡 —— 请求失败了。<span class="retry" @click="load()">重试</span>
    </div>

    <div v-else v-loading="loading" class="grid">
      <div
        v-for="c in filtered"
        :key="c.id"
        class="mcard"
        :class="{ flipped: !!flipped[c.id] }"
        @click="toggleFlip(c)">
        <!-- 正面：类别 + 首句 -->
        <div class="mface front">
          <div class="mf-top">
            <span class="tag">{{ primaryCat(c) }}</span>
            <span v-if="c.reviewCount" class="rev-cnt">复习 {{ c.reviewCount }} 次</span>
          </div>
          <div class="mf-phrase">{{ firstLine(c) }}</div>
          <div class="mf-hint">点击翻转查看全文 →</div>
        </div>
        <!-- 背面：全文 + 操作 -->
        <div class="mface back" @click.stop>
          <div class="mf-top">
            <span class="tag">{{ primaryCat(c) }}</span>
            <span class="mf-ops">
              <i class="el-icon-refresh" title="抽卡复习 +1" @click="review(c)"></i>
              <i class="el-icon-edit" title="编辑" @click="openEdit(c)"></i>
              <i class="el-icon-delete" title="删除" @click="remove(c)"></i>
            </span>
          </div>
          <div class="mf-title">{{ c.title }}</div>
          <div class="mf-body">{{ stripHtml(c.content) }}</div>
          <div class="mf-src">
            <span v-if="c.source">源自：{{ c.source }}</span>
            <span v-if="c.lastReviewTime" class="soft">最近复习 {{ (c.lastReviewTime || '').slice(0, 10) }}</span>
          </div>
        </div>
      </div>
    </div>

    <div v-if="!loading && !loadError && !filtered.length" class="empty-line">
      <template v-if="cards.length">这个筛选下没有卡片</template>
      <template v-else>
        还没有素材卡 · 两个来源：<br>
        · 精读时划出好句 → 在「真题精读」里标记，复盘时沉淀<br>
        · 直接点右上角「＋ 新建素材卡」
      </template>
    </div>

    <!-- 新建 / 编辑 -->
    <el-dialog :title="dialog.id ? '编辑素材卡' : '新建素材卡'" v-model="dialog.visible" width="620px" append-to-body>
      <div class="dlg-row">
        <label>标题</label>
        <input v-model="dialog.title" placeholder="如：「千村示范、万村整治」二十年接力" />
      </div>
      <div class="dlg-row">
        <label>类别</label>
        <select v-model="dialog.tags">
          <option v-for="c in categories" :key="c" :value="c">{{ c }}</option>
        </select>
        <label style="margin-left:16px">来源</label>
        <input v-model="dialog.source" placeholder="可选，如：2023 国考 · 材料第 5 段" />
      </div>
      <textarea v-model="dialog.content" class="dlg-editor" placeholder="卡片内容：句子本身 + 可以用在什么主题上"></textarea>
      <template #footer><div>
        <button class="btn ghost mini" @click="dialog.visible = false">取消</button>
        <button class="btn mini" :disabled="saving || !dialog.title.trim()" @click="save">
          {{ saving ? '保存中…' : '保存' }}
        </button>
      </div></template>
    </el-dialog>
  </div>
</template>

<script>
import { listMaterial, addMaterial, updateMaterial, delMaterial, reviewMaterial } from '@shared/api/blog_workbench/shenlun'
import { stripHtml } from '../../utils/xingce'

/** 预置类别：不做自由输入 —— 自由输入会把标签碎成几十个同义词（「基层治理」「基层」「社会治理」） */
const CATEGORIES = ['未分类', '基层治理', '数字政府', '生态文明', '乡村振兴',
  '文化自信', '民生保障', '科技创新', '法治建设', '党建']

/**
 * 工作台 · 素材卡
 *
 * 卡片的本质是「可回忆性」，所以做成可翻转而不是平铺列表：
 * 正面只给类别 + 首句，逼你先想起来，再翻背面看全文。
 *
 * 不带排期：「抽卡复习」只累加次数与最近时间。素材卡要的是「还能不能想起来」，
 * 不需要费曼卡那套掌握度调度。
 */
export default {
  name: 'ShenlunCardsPanel',
  data() {
    return {
      loading: false,
      loadError: false,
      cards: [],
      activeCat: '',
      keyword: '',
      flipped: {},
      categories: CATEGORIES,
      dialog: { visible: false, id: null, title: '', content: '', tags: '未分类', source: '' },
      saving: false
    }
  },
  computed: {
    // 类别 chips：预置类别里出现过的 + 数据里实际有但不在预置列表里的（历史数据兜底）
    catOptions() {
      const counter = {}
      this.cards.forEach(c => {
        const name = this.primaryCat(c)
        counter[name] = (counter[name] || 0) + 1
      })
      // 注意别写成 { name, count } —— 简写的 count 会指向整个 counter 对象而不是 counter[name]
      return Object.keys(counter)
        .map(name => ({ name: name, count: counter[name] }))
        .sort((a, b) => b.count - a.count)
    },
    filtered() {
      const kw = (this.keyword || '').trim()
      return this.cards.filter(c => {
        const catOk = !this.activeCat || this.primaryCat(c) === this.activeCat
        if (!catOk) {
          return false
        }
        if (!kw) {
          return true
        }
        const hay = (c.title || '') + ' ' + stripHtml(c.content || '') + ' ' + (c.tags || '')
        return hay.indexOf(kw) >= 0
      })
    }
  },
  created() {
    this.load()
  },
  methods: {
    stripHtml,

    load() {
      this.loading = true
      this.loadError = false
      listMaterial({ pageNum: 1, pageSize: 200 })
        .then(res => {
          if (res.code === 200 || res.code === 0) {
            this.cards = res.rows || []
          } else {
            this.loadError = true
          }
        })
        .catch(() => {
          this.loadError = true
        })
        .finally(() => {
          this.loading = false
        })
    },

    // 一张卡只取一个类别（tags 可能是逗号串，取第一个）
    primaryCat(c) {
      const t = (c.tags || '').split(',')[0].trim()
      return t || '未分类'
    },

    // 正面显示的首句：第一行或第一个句号前
    firstLine(c) {
      const text = stripHtml(c.content || '').replace(/\s+/g, ' ').trim()
      if (!text) {
        return '（无内容）点击翻转'
      }
      const m = text.split(/[。！？]/)[0]
      return (m ? m + '。' : text).slice(0, 60)
    },

    toggleFlip(c) {
      this.flipped[c.id] = !this.flipped[c.id]
    },

    openCreate() {
      this.dialog = { visible: true, id: null, title: '', content: '', tags: '未分类', source: '' }
    },

    openEdit(c) {
      this.dialog = {
        visible: true,
        id: c.id,
        title: c.title || '',
        content: stripHtml(c.content || ''),
        tags: this.primaryCat(c),
        source: c.source || ''
      }
    },

    save() {
      this.saving = true
      const payload = {
        title: this.dialog.title,
        content: this.dialog.content,
        tags: this.dialog.tags,
        source: this.dialog.source
      }
      const req = this.dialog.id
        ? updateMaterial(Object.assign({ id: this.dialog.id }, payload))
        : addMaterial(payload)
      req
        .then(res => {
          if (res.code === 200 || res.code === 0) {
            this.$message.success('已保存')
            this.dialog.visible = false
            this.load()
          }
        })
        .catch(() => {})
        .finally(() => {
          this.saving = false
        })
    },

    review(c) {
      reviewMaterial(c.id)
        .then(res => {
          if (res.code === 200 || res.code === 0) {
            const updated = res.data || {}
            const i = this.cards.findIndex(x => x.id === c.id)
            if (i >= 0) {
              this.cards.splice(i, 1, updated)
            }
            this.$message.success('已记一次复习')
          }
        })
        .catch(() => {})
    },

    remove(c) {
      this.$confirm(`删除「${c.title}」？素材卡是手工产物，误删代价高。`, '提示', { type: 'warning' })
        .then(() => delMaterial(c.id))
        .then(res => {
          if (res && (res.code === 200 || res.code === 0)) {
            this.$message.success('已删除')
            this.load()
          }
        })
        .catch(() => {})
    }
  }
}
</script>

<style lang="scss" scoped>
.cards-page {
  @include wb-pane;
  overflow-y: auto;
}

.view-title {
  font-size: 26px;
  font-weight: 700;
  font-family: $blog-font-kaiti;
  color: $gk-text-main;
  letter-spacing: 3px;
}
.view-sub {
  font-size: 13.5px;
  color: $gk-text-soft;
  margin: 6px 0 18px;
  line-height: 1.9;
  max-width: 820px;
}

.bar {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}
.chips {
  display: flex;
  gap: 7px;
  flex-wrap: wrap;
  span {
    padding: 6px 14px;
    border-radius: 20px;
    font-size: 12.5px;
    cursor: pointer;
    background: rgba(255, 255, 255, 0.55);
    border: 1px solid $gk-glass-border;
    color: $gk-text-main;
    transition: all 0.18s;
    &:hover { background: $gk-accent-soft; }
    &.on { background: $gk-accent-blue; color: #fff; border-color: transparent; font-weight: 600; }
  }
}
.search {
  margin-left: auto;
  padding: 7px 14px;
  border-radius: 20px;
  border: 1px solid $gk-glass-border;
  background: rgba(255, 255, 255, 0.6);
  outline: none;
  font-size: 13px;
  width: 190px;
  &:focus { border-color: $gk-accent-blue; }
}

// ---------- 翻转卡片 ----------
.grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 18px;
  perspective: 1400px;
  min-height: 120px;
}
.mcard {
  height: 190px;
  cursor: pointer;
  transform-style: preserve-3d;
  transition: transform 0.5s;
  position: relative;
  &.flipped { transform: rotateY(180deg); }
}
.mface {
  position: absolute;
  inset: 0;
  backface-visibility: hidden;
  border-radius: $blog-radius-lg;
  padding: 16px 18px;
  display: flex;
  flex-direction: column;
  background: rgba(255, 255, 255, 0.62);
  backdrop-filter: blur(14px);
  border: 1px solid $gk-glass-border;
  box-shadow: 0 4px 20px rgba(60, 80, 72, 0.1);
  overflow: hidden;
}
.mface.back {
  transform: rotateY(180deg);
  background: rgba(255, 253, 250, 0.92);
  cursor: default;
}
.mf-top {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
  .rev-cnt { margin-left: auto; font-size: 11px; color: $gk-text-soft; }
  .mf-ops { margin-left: auto; }
}
.mf-ops i {
  font-size: 14px;
  color: #b9b9be;
  cursor: pointer;
  margin-left: 6px;
  padding: 2px;
  &:hover { color: $gk-accent-blue; }
  &.el-icon-delete:hover { color: #b91c1c; }
}
.mf-phrase {
  margin-top: auto;
  font-size: 14.5px;
  line-height: 1.75;
  color: $gk-text-main;
  font-family: $blog-font-wenkai;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.mf-hint { font-size: 11.5px; color: $gk-text-soft; margin-top: 10px; flex-shrink: 0; }
.mf-title {
  font-size: 14.5px;
  font-weight: 700;
  color: $gk-text-main;
  margin: 10px 0 8px;
  flex-shrink: 0;
  font-family: $blog-font-wenkai;
}
.mf-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  font-size: 13px;
  line-height: 1.85;
  color: #3a3a40;
  white-space: pre-wrap;
}
.mf-src {
  flex-shrink: 0;
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px dashed rgba(74, 124, 116, 0.16);
  font-size: 11.5px;
  color: $gk-text-soft;
  display: flex;
  gap: 12px;
  .soft { margin-left: auto; }
}

// ---------- 弹窗 ----------
.dlg-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
  label { font-size: 13px; color: $gk-text-soft; flex-shrink: 0; }
  input, select {
    padding: 8px 12px;
    border-radius: 9px;
    border: 1px solid #dcdfe6;
    background: #fff;
    outline: none;
    font-size: 13px;
    color: $gk-text-main;
    flex: 1;
    min-width: 120px;
    &:focus { border-color: $gk-accent-blue; }
  }
  select { flex: 0 0 150px; }
}
.dlg-editor {
  width: 100%;
  min-height: 150px;
  border: 1px solid #dcdfe6;
  border-radius: 10px;
  background: #fff;
  padding: 12px 14px;
  font-size: 13.5px;
  line-height: 1.85;
  color: $gk-text-main;
  outline: none;
  resize: vertical;
  &:focus { border-color: $gk-accent-blue; }
}

.tag {
  display: inline-block;
  font-size: 11px;
  padding: 2px 9px;
  border-radius: 20px;
  background: $gk-accent-soft;
  color: $gk-accent-blue;
  flex-shrink: 0;
}
.empty-line {
  font-size: 13px;
  color: $gk-text-soft;
  padding: 16px 4px;
  line-height: 2;
}
.side-err {
  padding: 12px 14px;
  font-size: 13px;
  line-height: 1.8;
  color: $gk-accent-coral;
  background: rgba(200, 121, 75, 0.1);
  border: 1px solid rgba(200, 121, 75, 0.32);
  border-radius: 10px;
  .retry { color: $gk-accent-blue; cursor: pointer; font-weight: 600; margin-left: 4px; text-decoration: underline; }
}
.btn {
  padding: 9px 18px;
  border-radius: $blog-radius-sm;
  border: none;
  cursor: pointer;
  font-size: 14px;
  font-weight: 600;
  background: $gk-accent-blue;
  color: #fff;
  transition: all 0.2s;
  &:hover:not(:disabled) { filter: brightness(1.06); }
  &:disabled { opacity: 0.45; cursor: default; }
  &.ghost { background: transparent; color: $gk-accent-blue; border: 1px solid $gk-accent-blue; }
  &.mini { padding: 6px 13px; font-size: 13px; border-radius: 8px; }
}

@media (max-width: 1200px) {
  .grid { grid-template-columns: repeat(2, 1fr); }
}
@media (max-width: 800px) {
  .grid { grid-template-columns: 1fr; }
}
</style>
