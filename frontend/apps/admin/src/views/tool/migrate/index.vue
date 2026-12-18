<template>
  <div class="app-container">
    <el-alert
      title="从 VuePress 迁移 Markdown 文件到博客系统。选择包含 .md 文件的本地文件夹，勾选分类后批量导入。"
      type="info" :closable="false" show-icon style="margin-bottom: 20px"
    />

    <!-- 操作栏 -->
    <el-row :gutter="16" class="mb8">
      <el-col :span="12">
        <el-button type="primary" icon="el-icon-folder-opened" @click="selectFolder" :loading="scanning">
          {{ scannedFiles.length ? '重新选择文件夹' : '选择本地文件夹' }}
        </el-button>
        <input
          ref="folderInput"
          type="file"
          webkitdirectory
          multiple
          style="display: none"
          @change="onFolderSelected"
        />
        <span v-if="scannedFiles.length" style="margin-left: 12px; color: #666">
          已扫描 <b>{{ scannedFiles.length }}</b> 个 .md 文件
        </span>
      </el-col>
      <el-col :span="12" style="text-align: right">
        <el-select v-model="batchCategoryId" placeholder="批量设置分类" clearable size="small" style="width: 180px; margin-right: 10px">
          <el-option v-for="c in categoryList" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <el-button type="success" icon="el-icon-upload2" :disabled="!canMigrate" :loading="migrating" @click="startMigrate">
          批量迁移 {{ selectedCount > 0 ? '(' + selectedCount + ')' : '' }}
        </el-button>
      </el-col>
    </el-row>

    <!-- 文件列表 -->
    <el-table
      v-if="scannedFiles.length > 0"
      :data="scannedFiles"
      v-loading="scanning"
      @selection-change="onSelectionChange"
      max-height="520"
      row-key="name"
    >
      <el-table-column type="selection" width="50" />
      <el-table-column label="文件名" prop="name" min-width="200" show-overflow-tooltip>
        <template #default="scope">
          <el-tooltip :content="getPreview(scope.row.content, 300)" placement="right" :disabled="!scope.row.content">
            <span>{{ scope.row.name }}</span>
          </el-tooltip>
        </template>
      </el-table-column>
      <el-table-column label="标题" min-width="180">
        <template #default="scope">
          <el-input v-model="scope.row.title" size="small" placeholder="从文件名提取" />
        </template>
      </el-table-column>
      <el-table-column label="分类" width="180">
        <template #default="scope">
          <el-select v-model="scope.row.categoryId" size="small" placeholder="选择分类" clearable style="width: 100%">
            <el-option v-for="c in categoryList" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column label="标签" width="200">
        <template #default="scope">
          <el-select v-model="scope.row.tagIds" multiple size="small" placeholder="选择标签" clearable style="width: 100%">
            <el-option v-for="t in tagList" :key="t.id" :label="t.name" :value="t.id" />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column label="内容预览" min-width="200" show-overflow-tooltip>
        <template #default="scope">
          <span style="color: #999; font-size: 12px">
            {{ getPreview(scope.row.content, 100) }}
          </span>
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-else description="点击上方按钮选择一个包含 .md 文件的本地文件夹" />

    <!-- 进度 -->
    <el-dialog title="迁移进度" v-model="progressOpen" width="400px" :close-on-click-modal="false" :show-close="false">
      <el-progress :percentage="progressPercent" :status="progressStatus" />
      <p style="text-align: center; margin-top: 16px; color: #666">
        {{ progressText }}
      </p>
      <template #footer><div v-if="progressDone">
        <el-button type="primary" @click="progressOpen = false">关闭</el-button>
      </div></template>
    </el-dialog>
  </div>
</template>

<script>
import { migrateArticles } from '@shared/api/blog_article/article'
import { listCategory } from '@shared/api/blog_article/category'
import {listAllTag, listTag} from "@shared/api/blog_article/tag";

export default {
  name: 'ArticleMigrate',
  data() {
    return {
      scanning: false,
      scannedFiles: [],
      selectedRows: [],
      // 分类下拉列表
      categoryList: [],
      // 标签下拉列表
      tagList: [],
      batchCategoryId: null,
      migrating: false,
      progressOpen: false,
      progressPercent: 0,
      progressText: '',
      progressStatus: '',
      progressDone: false
    }
  },
  computed: {
    selectedCount() { return this.selectedRows.length },
    canMigrate() { return this.selectedRows.length > 0 && !this.migrating }
  },
  created() {
    this.getCategoryList()
    this.getTagList()
  },
  methods: {
    // 加载全部分类（树形 → 扁平），用于下拉选择和后续 ID→名称查找
    getCategoryList() {
      listCategory().then(res => {
        const flat = []
        function flatten(nodes) {
          (nodes || []).forEach(n => { flat.push(n); if (n.children) flatten(n.children) })
        }
        flatten(res.data || [])
        this.categoryList = flat
      })
    },
    // 加载全部标签
    getTagList() {
      listAllTag().then(res => {
        this.tagList = res.data || []
      })
    },

    // 截取文章内容前 len 个字符，去掉换行符，用于表格预览
    getPreview(content, len) {
      if (!content) return ''
      return content.substring(0, len).replace(/\n/g, ' ')
    },
    // 触发隐藏的文件夹选择器（webkitdirectory 只支持点击触发，不能 JS 直接调起）
    selectFolder() {
      this.$refs.folderInput.click()
    },

    // 用户选完文件夹后：过滤 .md 文件 → FileReader 逐个读取内容 → 组装数据对象
    onFolderSelected(e) {
      const files = Array.from(e.target.files).filter(f => f.name.endsWith('.md'))
      if (!files.length) {
        this.$message.warning('所选文件夹中没有 .md 文件')
        return
      }
      this.scanning = true
      this.scannedFiles = []
      const readers = files.map(f =>
        new Promise(resolve => {
          const reader = new FileReader()
          reader.onload = ev => {
            const content = ev.target.result
            const name = f.name.replace(/\.md$/, '')
            resolve({
              name: f.name,
              title: name,
              content,
              categoryId: this.batchCategoryId || null,
              tagIds: []
            })
          }
          // fileReader读取文件内容，结果会在 onload 回调中返回
          reader.readAsText(f)
        })
      )
      // Promise.all 等待所有文件读取完成后再更新 scannedFiles，避免表格渲染时数据不完整
      Promise.all(readers).then(results => {
        this.scannedFiles = results
        this.scanning = false
        this.$message.success(`成功扫描 ${results.length} 个文件`)
      })
    },

    // 表格勾选变化时更新选中列表，用于统计数量和后续批量操作
    onSelectionChange(rows) {
      this.selectedRows = rows
    },

    // 批量提交选中的文章到后端迁移接口，弹窗展示进度
    async startMigrate() {
      // 应用批量分类
      if (this.batchCategoryId) {
        this.selectedRows.forEach(r => { r.categoryId = this.batchCategoryId })
      }

      const articles = this.selectedRows.map(r => {
        // 删除 --- 包裹的元数据
        const content = (r.content || '').replace(/---[\s\S]*?---/g, '').trim()

        return {
          // title不能超过20字符
          title: r.title.substring(0, 20),
          content: content,
          categoryId: r.categoryId,
          summary: content.substring(0, 200),
          tagIds: r.tagIds || []
        }
      })

      this.migrating = true
      this.progressOpen = true
      this.progressPercent = 0
      this.progressText = `正在迁移 0 / ${articles.length} 篇...`
      this.progressStatus = ''
      this.progressDone = false

      try {
        const res = await migrateArticles(articles)
        this.progressPercent = 100
        this.progressStatus = 'success'
        this.progressText = res.msg || `成功迁移 ${articles.length} 篇文章`
        this.progressDone = true
      } catch (e) {
        this.progressPercent = 50
        this.progressStatus = 'exception'
        this.progressText = '迁移失败，请重试'
        this.progressDone = true
      } finally {
        this.migrating = false
      }
    }
  }
}
</script>
