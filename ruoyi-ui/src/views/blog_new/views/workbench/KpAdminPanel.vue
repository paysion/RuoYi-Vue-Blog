<template>
  <div class="kp-page">
    <div class="kp-tabs">
      <div :class="{ on: tab === 'tree' }" @click="tab = 'tree'">大纲树</div>
      <div :class="{ on: tab === 'link' }" @click="switchToLink">题目挂载</div>
    </div>

    <div class="kp-cols">
      <!-- ==================== 左：知识点树 ==================== -->
      <aside class="kp-left">
        <div class="qgroup">行测知识点树 · {{ count }} 个节点</div>
        <div v-if="treeError" class="side-err">
          没取到知识点树 —— 请求失败了。
          <span class="retry" @click="loadTree()">重试</span>
        </div>
        <div v-else v-loading="treeLoading" class="kp-tree">
          <template v-for="lv1 in tree">
            <div
              :key="'n1' + lv1.id"
              class="tnode l1"
              :class="{ on: selected && selected.id === lv1.id }"
              @click="selectNode(lv1)">
              <span class="arw" @click.stop="toggleNode(lv1)">{{ isOpen(lv1) ? '▾' : '▸' }}</span>
              {{ lv1.name }}
              <span v-if="lv1.userId" class="scope">个人</span>
              <span class="qcnt">{{ lv1.questionCount || 0 }} 题</span>
            </div>
            <template v-if="isOpen(lv1)">
              <template v-for="lv2 in (lv1.children || [])">
                <div
                  :key="'n2' + lv2.id"
                  class="tnode l2"
                  :class="{ on: selected && selected.id === lv2.id }"
                  @click="selectNode(lv2)">
                  <span class="arw" @click.stop="toggleNode(lv2)">{{ isOpen(lv2) ? '▾' : '▸' }}</span>
                  {{ lv2.name }}
                  <span v-if="lv2.userId" class="scope">个人</span>
                  <span class="qcnt">{{ lv2.questionCount || 0 }} 题</span>
                </div>
                <div
                  v-for="lv3 in (isOpen(lv2) ? (lv2.children || []) : [])"
                  :key="'n3' + lv3.id"
                  class="tnode l3"
                  :class="{ on: selected && selected.id === lv3.id }"
                  @click="selectNode(lv3)">
                  {{ lv3.name }}
                  <span v-if="lv3.userId" class="scope">个人</span>
                  <span class="qcnt">{{ lv3.questionCount || 0 }} 题</span>
                </div>
              </template>
            </template>
          </template>
        </div>
        <div class="kp-left-foot">
          <button class="btn mini ghost" @click="openCreate">＋ 新增知识点</button>
        </div>
      </aside>

      <!-- ==================== 右：详情 / 挂题 ==================== -->
      <main class="kp-right">
        <div v-if="!selected" class="kp-idle">
          <div class="idle-title">从左边选一个知识点</div>
          <div class="idle-desc">
            这里是费曼闭环的最后一块拼图：<br>
            讲台建卡时让你选的「这题考的是什么」，写的就是这张题目-知识点关联表。
            没有它，错题就挂不到任何知识点上，也就建不了卡。
          </div>
        </div>

        <template v-else>
          <div class="kp-head">
            <div>
              <h2>{{ selected.name }}</h2>
              <div class="crumb">{{ pathOf(selected) }}</div>
            </div>
            <div class="hright">
              <span class="tag">{{ selected.module }}</span>
              <span class="tag" :class="selected.userId ? 'lav' : 'ok'">
                {{ selected.userId ? '个人扩展' : '公共大纲' }}
              </span>
              <span v-if="isLeaf(selected)" class="tag ok">叶子 · 可建卡可挂题</span>
              <span v-else class="tag lav">父节点 · 不可建卡</span>
            </div>
          </div>

          <!-- ---------- 大纲树：节点编辑 ---------- -->
          <div v-if="tab === 'tree'" class="kp-body">
            <div class="field-row">
              <label>节点名称</label>
              <input v-model="form.name" :disabled="!canManageSelected" placeholder="如：削弱加强" />
            </div>
            <div class="field-row">
              <label>题型描述</label>
              <input v-model="form.questionType" :disabled="!canManageSelected" placeholder="如：逻辑判断（叶子节点会继承）" />
            </div>
            <div class="field-row">
              <label>显示排序</label>
              <input v-model.number="form.sort" :disabled="!canManageSelected" type="number" style="width:110px" />
              <label style="margin-left:18px">状态</label>
              <select v-model="form.status" :disabled="!canManageSelected" style="width:110px">
                <option value="0">正常</option>
                <option value="1">停用</option>
              </select>
            </div>
            <div class="field-row">
              <label>节点说明</label>
              <input v-model="form.description" :disabled="!canManageSelected" placeholder="可选" />
            </div>

            <div class="kp-meta">
              父节点：{{ parentName(selected) || '（根节点）' }}　·
              已挂题目：{{ selected.questionCount || 0 }} 道　·
              祖级路径：<code>{{ selected.ancestors }}</code>
            </div>

            <div class="kp-actions">
              <button class="btn" :disabled="saving || !canManageSelected" @click="saveNode">
                {{ saving ? '保存中…' : '保存修改' }}
              </button>
              <button class="btn ghost" @click="openCreate">在此节点下新增子节点</button>
              <button class="btn danger" :disabled="saving || !canManageSelected" @click="removeNode">删除这个节点</button>
            </div>

            <div v-if="!canManageSelected" class="notice">
              <b>公共大纲只读：</b>你可以在它下面新增自己的个人知识点，再挂题、建卡；
              公共节点的修改需要作者、编辑或管理员角色。
            </div>
            <div class="notice">
              <b>删除保护：</b>有子节点、或已被费曼卡引用时，服务端会拒绝删除并给出具体数量。
              表上没有外键，这道校验只能写在服务层 —— 所以别指望数据库帮你拦。
              已挂题目不会被拦（题目归属会随节点一起清理）。
            </div>
          </div>

          <!-- ---------- 题目挂载 ---------- -->
          <div v-else class="kp-body">
            <div class="link-head">
              <div class="link-title">
                已挂题目 ({{ linked.length }})
                <span class="hint">挂上题目后，讲台里讲这张卡时就能拿它们练兵</span>
              </div>
              <button class="btn mini" :disabled="!isLeaf(selected) || !canManageSelected" @click="openPicker">＋ 挂题</button>
            </div>

            <div v-if="!isLeaf(selected)" class="notice">
              「{{ selected.name }}」是父节点，不能挂题 —— 请选到具体的叶子知识点。
            </div>
            <div v-else-if="!canManageSelected" class="notice">
              这是公共知识点，当前账号只读。可回到大纲树，在它下面新增个人知识点再挂题。
            </div>
            <div v-if="linkedError" class="side-err">
              没取到已挂题目 —— 请求失败了。<span class="retry" @click="loadLinked()">重试</span>
            </div>
            <div v-else v-loading="linkedLoading">
              <div v-if="!linked.length" class="empty-line">
                还没有挂载题目 · 点右上角「＋ 挂题」按模块或关键词搜题
              </div>
              <ul v-else class="q-list">
                <li v-for="q in linked" :key="q.id">
                  <div class="q-stem">{{ stripHtml(q.stem) }}</div>
                  <div class="q-meta">
                    <span class="tag lav">{{ q.moduleName }}</span>
                    <span>答案 {{ q.answer }}</span>
                    <span v-if="q.source" class="q-src">{{ q.source }}</span>
                    <span v-if="canManageSelected" class="q-ops" @click="unlink(q)">解除挂载</span>
                  </div>
                </li>
              </ul>
            </div>
          </div>
        </template>
      </main>
    </div>

    <!-- ==================== 挂题弹窗 ==================== -->
    <el-dialog title="挂题到知识点" :visible.sync="pickerVisible" width="760px" append-to-body>
      <div class="picker-target">
        目标知识点：<b>{{ selected && selected.name }}</b>
        <span class="hint">同一道题可以挂到多个知识点，重复挂载是幂等的</span>
      </div>
      <div class="picker-bar">
        <select v-model="candQuery.moduleId" @change="searchCandidates(1)">
          <option :value="null">全部模块</option>
          <option v-for="m in modules" :key="m.id" :value="m.id">{{ m.name }}</option>
        </select>
        <input
          v-model="candQuery.keyword"
          placeholder="按题干关键词搜（如：削弱、行程、成语）"
          @keyup.enter.native="searchCandidates(1)" />
        <button class="btn mini" @click="searchCandidates(1)">搜索</button>
        <span class="cand-total">命中 {{ candTotal }} 题</span>
      </div>

      <div v-loading="candLoading" class="cand-box">
        <div v-if="candError" class="side-err">
          搜题失败 —— 请求失败了。<span class="retry" @click="searchCandidates(1)">重试</span>
        </div>
        <div v-else-if="!candidates.length" class="empty-line">没有匹配的题目 · 换个关键词或模块试试</div>
        <label v-for="q in candidates" :key="q.id" class="cand-item" :class="{ checked: picked.indexOf(q.id) >= 0 }">
          <input type="checkbox" :value="q.id" v-model="picked" />
          <span class="cand-stem">{{ stripHtml(q.stem) }}</span>
          <span class="cand-tag">{{ q.moduleName }}</span>
        </label>
      </div>

      <div class="cand-pager">
        <button class="btn mini ghost" :disabled="candQuery.pageNum <= 1" @click="searchCandidates(candQuery.pageNum - 1)">‹ 上一页</button>
        <span>第 {{ candQuery.pageNum }} / {{ candPages }} 页</span>
        <button class="btn mini ghost" :disabled="candQuery.pageNum >= candPages" @click="searchCandidates(candQuery.pageNum + 1)">下一页 ›</button>
      </div>

      <div slot="footer">
        <span class="picked-cnt">已选 {{ picked.length }} 题</span>
        <button class="btn ghost mini" @click="pickerVisible = false">取消</button>
        <button class="btn mini" :disabled="!picked.length || linking" @click="doLink">
          {{ linking ? '挂载中…' : '挂载到该知识点' }}
        </button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { getKpTree, addKp, updateKp, delKp, listLinkedQuestions, linkQuestions, unlinkQuestions } from '@/api/blog_workbench/kp'
import { listQuestion, listModules } from '@/api/blog_workbench/xingce'
import { stripHtml } from '../../utils/xingce'

/**
 * 工作台 · 知识点大纲维护（数据区）
 *
 * 两个页签：大纲树（节点 CRUD）与题目挂载（题目↔知识点关联）。
 * 后者是费曼闭环的最后一块拼图 —— 讲台建卡时让用户选的「这题考的是什么」，
 * 写的就是这张关联表；没有它，错题挂不到知识点，也就建不了卡。
 */
export default {
  name: 'KpAdminPanel',
  data() {
    return {
      tab: 'tree',
      tree: [],
      treeLoading: false,
      treeError: false,
      openNodes: {},
      selected: null,
      form: { name: '', questionType: '', sort: 0, description: '', status: '0' },
      saving: false,
      modules: [],
      // 已挂题目
      linked: [],
      linkedLoading: false,
      linkedError: false,
      // 挂题弹窗
      pickerVisible: false,
      candidates: [],
      candTotal: 0,
      candLoading: false,
      candError: false,
      candQuery: { moduleId: null, keyword: '', pageNum: 1, pageSize: 10 },
      picked: [],
      linking: false
    }
  },
  computed: {
    currentUser() {
      return this.$store.state.user || {}
    },
    canManagePublic() {
      const roles = this.$store.getters.roles || []
      return this.currentUser.id === 1 || roles.includes('admin') || roles.includes('editor') || roles.includes('author')
    },
    canManageSelected() {
      if (!this.selected) {
        return false
      }
      if (!this.selected.id) {
        return true
      }
      if (!this.selected.userId) {
        return this.canManagePublic
      }
      return String(this.selected.userId) === String(this.currentUser.id) || this.currentUser.id === 1
    },
    count() {
      let n = 0
      const walk = list => (list || []).forEach(x => {
        n += 1
        walk(x.children)
      })
      walk(this.tree)
      return n
    },
    candPages() {
      return Math.max(1, Math.ceil(this.candTotal / this.candQuery.pageSize))
    }
  },
  created() {
    this.loadTree().then(() => this.applyRouteQuery())
    listModules()
      .then(res => {
        if (res.code === 0 || res.code === 200) {
          this.modules = res.data || []
        }
      })
      .catch(() => {})
  },
  methods: {
    stripHtml,

    // ---------- 树 ----------
    loadTree() {
      this.treeLoading = true
      this.treeError = false
      return getKpTree()
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            this.tree = res.data || []
            this.applyRouteQuery()
          } else {
            this.treeError = true
          }
        })
        .catch(() => {
          this.treeError = true
        })
        .finally(() => {
          this.treeLoading = false
        })
    },

    isOpen(node) {
      return !!this.openNodes[node.id]
    },

    toggleNode(node) {
      this.$set(this.openNodes, node.id, !this.openNodes[node.id])
    },

    isLeaf(node) {
      return !node.children || !node.children.length
    },

    // 从扁平树里按 id 找节点
    findById(id) {
      let hit = null
      const walk = list => (list || []).forEach(x => {
        if (x.id === id) {
          hit = x
        }
        walk(x.children)
      })
      walk(this.tree)
      return hit
    },

    applyRouteQuery() {
      const kpId = Number(this.$route.query.kpId || 0)
      if (!kpId || !this.tree.length) {
        return
      }
      const node = this.findById(kpId)
      if (!node) {
        return
      }
      String(node.ancestors || '')
        .split(',')
        .forEach(idStr => {
          const id = Number(idStr)
          if (id) {
            this.$set(this.openNodes, id, true)
          }
        })
      this.selectNode(node)
      if (this.$route.query.tab === 'link') {
        this.switchToLink()
      }
    },

    parentName(node) {
      const p = this.findById(node.parentId)
      return p ? p.name : ''
    },

    // 祖级路径名称（用于头部面包屑）
    pathOf(node) {
      const names = []
      String(node.ancestors || '')
        .split(',')
        .forEach(idStr => {
          if (!idStr || idStr === '0') {
            return
          }
          const n = this.findById(Number(idStr))
          if (n) {
            names.push(n.name)
          }
        })
      names.push(node.name)
      return names.join(' / ')
    },

    selectNode(node) {
      this.selected = node
      this.form = {
        name: node.name,
        questionType: node.questionType || '',
        sort: node.sort || 0,
        description: node.description || '',
        status: node.status || '0'
      }
      // 展开它自己，方便看到子节点
      this.$set(this.openNodes, node.id, true)
      if (this.tab === 'link') {
        this.loadLinked()
      }
    },

    // ---------- 节点 CRUD ----------
    openCreate() {
      // 建在当前选中节点之下；没选就建在根
      const parent = this.selected
      const node = {
        id: null,
        name: '',
        parentId: parent ? parent.id : 0,
        ancestors: '',
        module: parent ? parent.module : '',
        questionCount: 0
      }
      this.tab = 'tree'
      this.selected = node
      this.form = { name: '', questionType: parent ? parent.questionType : '', sort: 0, description: '', status: '0' }
    },

    saveNode() {
      if (!this.canManageSelected) {
        this.$message.warning('公共知识点只读，请在它下面新增个人知识点')
        return
      }
      if (!this.form.name || !this.form.name.trim()) {
        this.$message.warning('节点名称不能为空')
        return
      }
      this.saving = true
      const isCreate = !this.selected.id
      const payload = Object.assign({}, this.form)
      if (isCreate) {
        payload.parentId = this.selected.parentId
        payload.module = this.selected.module
      } else {
        payload.id = this.selected.id
      }
      const req = isCreate ? addKp(payload) : updateKp(payload)
      req
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            this.$message.success(isCreate ? '已新增' : '已保存')
            const keepId = isCreate ? null : this.selected.id
            this.loadTree().then(() => {
              if (keepId) {
                const n = this.findById(keepId)
                if (n) {
                  this.selectNode(n)
                }
              } else {
                this.selected = null
              }
            })
          }
        })
        .catch(() => {})
        .finally(() => {
          this.saving = false
        })
    },

    removeNode() {
      if (!this.canManageSelected) {
        this.$message.warning('没有权限删除这个知识点')
        return
      }
      if (!this.selected || !this.selected.id) {
        this.$message.warning('新节点还没保存，无需删除')
        return
      }
      const node = this.selected
      this.$confirm(`确定删除「${node.name}」？有子节点或已有费曼卡时会被服务端拒绝。`, '提示', {
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning'
      })
        .then(() => {
          this.saving = true
          return delKp(node.id)
        })
        .then(res => {
          if (res && (res.code === 0 || res.code === 200)) {
            this.$message.success('已删除')
            this.selected = null
            this.loadTree()
          }
        })
        .catch(() => {
          // 用户取消，或服务端拒绝（request.js 已弹具体原因，如「已有 2 张费曼卡」）
        })
        .finally(() => {
          this.saving = false
        })
    },

    // ---------- 题目挂载 ----------
    switchToLink() {
      this.tab = 'link'
      if (this.selected && this.selected.id) {
        this.loadLinked()
      }
    },

    loadLinked() {
      if (!this.selected || !this.selected.id) {
        return
      }
      this.linkedLoading = true
      this.linkedError = false
      listLinkedQuestions(this.selected.id)
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            this.linked = res.data || []
          } else {
            this.linkedError = true
          }
        })
        .catch(() => {
          this.linkedError = true
        })
        .finally(() => {
          this.linkedLoading = false
        })
    },

    unlink(q) {
      this.$confirm(`把这道题从「${this.selected.name}」下解挂？`, '提示', { type: 'warning' })
        .then(() => unlinkQuestions(this.selected.id, [q.id]))
        .then(res => {
          if (res && (res.code === 0 || res.code === 200)) {
            this.$message.success('已解除')
            this.loadLinked()
            this.loadTree()
          }
        })
        .catch(() => {})
    },

    openPicker() {
      if (!this.canManageSelected) {
        this.$message.warning('没有权限给这个知识点挂题')
        return
      }
      this.picked = []
      this.candQuery = { moduleId: null, keyword: '', pageNum: 1, pageSize: 10 }
      this.pickerVisible = true
      this.searchCandidates(1)
    },

    searchCandidates(page) {
      this.candQuery.pageNum = page || 1
      this.candLoading = true
      this.candError = false
      listQuestion({
        moduleId: this.candQuery.moduleId,
        keyword: this.candQuery.keyword,
        pageNum: this.candQuery.pageNum,
        pageSize: this.candQuery.pageSize
      })
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            this.candidates = res.rows || []
            this.candTotal = res.total || 0
          } else {
            this.candError = true
          }
        })
        .catch(() => {
          this.candError = true
        })
        .finally(() => {
          this.candLoading = false
        })
    },

    doLink() {
      if (!this.picked.length) {
        return
      }
      this.linking = true
      linkQuestions(this.selected.id, this.picked)
        .then(res => {
          if (res.code === 0 || res.code === 200) {
            // 服务端返回实际新增条数：重复挂载返回 0，属于正常幂等行为
            const added = res.data || 0
            this.$message.success(
              added > 0 ? `已挂载 ${added} 道题` : '这些题之前已挂过，未重复挂载'
            )
            this.pickerVisible = false
            this.loadLinked()
            this.loadTree()
          }
        })
        .catch(() => {})
        .finally(() => {
          this.linking = false
        })
    }
  }
}
</script>

<style lang="scss" scoped>
.kp-page {
  @include wb-bleed;
  height: 100%;
}

.kp-tabs {
  display: flex;
  flex-shrink: 0;
  border-bottom: 1px solid $gk-glass-border;
  background: rgba(246, 244, 236, 0.6);
  div {
    padding: 14px 30px;
    font-size: 13.5px;
    color: $gk-text-soft;
    cursor: pointer;
    border-bottom: 2px solid transparent;
    transition: all 0.2s;
    &.on { color: $gk-accent-blue; font-weight: 600; border-bottom-color: $gk-accent-blue; }
  }
}

.kp-cols {
  flex: 1;
  min-height: 0;
  display: flex;
}

// ---------- 左栏 ----------
.kp-left {
  width: 300px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  min-height: 0;
  background: rgba(246, 244, 236, 0.5);
  backdrop-filter: blur(18px);
  border-right: 1px solid $gk-glass-border;
}
.kp-tree {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 4px 8px 12px;
}
.kp-left-foot {
  flex-shrink: 0;
  padding: 12px;
  border-top: 1px solid $gk-glass-border;
  .btn { width: 100%; }
}

.qgroup {
  font-size: 11.5px;
  color: #5A6560;
  letter-spacing: 1.5px;
  padding: 14px 14px 7px;
}

.tnode {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 8px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 13.5px;
  color: $gk-text-main;
  &:hover { background: $gk-accent-soft; }
  &.on { background: rgba(74, 124, 116, 0.2); font-weight: 600; }
  &.l1 { font-weight: 600; }
  &.l2 { padding-left: 22px; }
  &.l3 { padding-left: 38px; font-size: 13px; }
  .arw { font-size: 9px; color: $gk-text-soft; width: 10px; flex-shrink: 0; }
  .scope {
    font-size: 10px;
    color: $gk-accent-blue;
    background: $gk-accent-soft;
    border-radius: 9px;
    padding: 1px 6px;
    flex-shrink: 0;
  }
  .qcnt { margin-left: auto; font-size: 11px; color: $gk-text-soft; flex-shrink: 0; }
}

// ---------- 右栏 ----------
.kp-right {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.kp-idle {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 40px;
  text-align: center;
  .idle-title { font-size: 17px; font-weight: 700; color: $gk-text-main; }
  .idle-desc { font-size: 13.5px; line-height: 2; color: $gk-text-soft; max-width: 560px; }
}

.kp-head {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 18px 22px 14px;
  flex-shrink: 0;
  border-bottom: 1px solid $gk-glass-border;
  h2 { font-size: 19px; font-family: $blog-font-kaiti; letter-spacing: 1px; color: $gk-text-main; }
  .crumb { font-size: 12px; color: $gk-text-soft; margin-top: 5px; }
  .hright { margin-left: auto; display: flex; gap: 8px; align-items: center; }
}

.kp-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 20px 22px 30px;
}

.field-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
  label { font-size: 13px; color: $gk-text-soft; width: 72px; flex-shrink: 0; }
  input, select {
    flex: 1;
    max-width: 420px;
    padding: 9px 13px;
    border-radius: 10px;
    border: 1px solid $gk-glass-border;
    background: rgba(255, 255, 255, 0.6);
    outline: none;
    font-size: 13.5px;
    color: $gk-text-main;
    &:focus { border-color: $gk-accent-blue; }
    &:disabled {
      color: $gk-text-soft;
      background: rgba(74, 124, 116, 0.06);
      cursor: not-allowed;
    }
  }
}

.kp-meta {
  font-size: 12.5px;
  color: $gk-text-soft;
  line-height: 2;
  padding: 12px 4px;
  code {
    background: $gk-accent-soft;
    border-radius: 5px;
    padding: 1px 6px;
    font-family: $blog-font-mono;
    color: $gk-accent-blue;
  }
}

.kp-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  padding-top: 10px;
}

.notice {
  margin-top: 20px;
  font-size: 12.5px;
  line-height: 1.9;
  color: $gk-text-soft;
  background: rgba(255, 255, 255, 0.5);
  border-left: 3px solid $gk-accent-lavender;
  border-radius: 8px;
  padding: 11px 14px;
  b { color: $gk-text-main; }
}

// ---------- 挂题 ----------
.link-head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
  .link-title { font-size: 14.5px; font-weight: 700; color: $gk-text-main; }
  .hint { font-size: 12px; color: $gk-text-soft; font-weight: 400; margin-left: 8px; }
  .btn { margin-left: auto; }
}

.q-list {
  list-style: none;
  li {
    background: rgba(255, 255, 255, 0.5);
    border: 1px solid $gk-glass-border;
    border-radius: $blog-radius;
    padding: 12px 14px;
    margin-bottom: 10px;
  }
  .q-stem { font-size: 13.5px; line-height: 1.75; color: $gk-text-main; }
  .q-meta {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-top: 8px;
    font-size: 12px;
    color: $gk-text-soft;
    .q-src { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 240px; }
    .q-ops { margin-left: auto; color: $gk-accent-coral; cursor: pointer; }
  }
}

// ---------- 弹窗内 ----------
.picker-target {
  font-size: 13px;
  color: $gk-text-main;
  margin-bottom: 12px;
  b { color: $gk-accent-blue; }
  .hint { font-size: 12px; color: $gk-text-soft; margin-left: 10px; }
}
.picker-bar {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 12px;
  select, input {
    padding: 8px 12px;
    border-radius: 9px;
    border: 1px solid $gk-glass-border;
    background: #fff;
    outline: none;
    font-size: 13px;
  }
  input { flex: 1; }
  .cand-total { font-size: 12.5px; color: $gk-text-soft; white-space: nowrap; }
}
.cand-box {
  max-height: 340px;
  overflow-y: auto;
  border: 1px solid $gk-glass-border;
  border-radius: $blog-radius;
  padding: 6px;
  background: rgba(255, 255, 255, 0.5);
}
.cand-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 9px 11px;
  border-radius: 9px;
  cursor: pointer;
  font-size: 13px;
  line-height: 1.7;
  &:hover { background: rgba(74, 124, 116, 0.08); }
  &.checked { background: rgba(74, 124, 116, 0.16); }
  input { margin-top: 4px; accent-color: $gk-accent-blue; flex-shrink: 0; }
  .cand-stem { flex: 1; min-width: 0; color: $gk-text-main; }
  .cand-tag { font-size: 11.5px; color: $gk-text-soft; flex-shrink: 0; }
}
.cand-pager {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 14px;
  margin-top: 12px;
  font-size: 12.5px;
  color: $gk-text-soft;
}
.picked-cnt { float: left; font-size: 12.5px; color: $gk-text-soft; line-height: 32px; }

// ---------- 通用 ----------
.tag {
  display: inline-block;
  font-size: 11.5px;
  padding: 2px 9px;
  border-radius: 20px;
  background: $gk-accent-soft;
  color: $gk-accent-blue;
  &.lav { background: rgba(122, 140, 160, 0.18); color: #5E7186; }
  &.ok { background: rgba(91, 155, 107, 0.16); color: #5B9B6B; }
}

.empty-line {
  font-size: 13px;
  color: $gk-text-soft;
  padding: 10px 4px;
  line-height: 1.8;
}

.side-err {
  margin: 8px 0;
  padding: 10px 12px;
  font-size: 12.5px;
  line-height: 1.8;
  color: $gk-accent-coral;
  background: rgba(200, 121, 75, 0.1);
  border: 1px solid rgba(200, 121, 75, 0.32);
  border-radius: 10px;
  .retry {
    color: $gk-accent-blue;
    cursor: pointer;
    font-weight: 600;
    margin-left: 4px;
    text-decoration: underline;
  }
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
  &.danger { background: transparent; color: $gk-accent-coral; border: 1px solid $gk-accent-coral; }
}
</style>
