<template>
  <div class="app-container pdf-convert-page">
    <div class="page-heading">
      <div>
        <h2>PDF 转 Word</h2>
        <p>转换结果保存在后台，仅通过登录后的管理页面下载。</p>
      </div>
      <el-tag :type="serviceReady ? 'success' : 'warning'" effect="plain" round>
        {{ serviceStateText }}
      </el-tag>
    </div>

    <el-alert
      v-if="config.enabled === false"
      title="PDF 转 Word 服务已停用，请联系管理员修改 WPS_CONVERT_ENABLED 配置。"
      type="warning"
      :closable="false"
      show-icon
      class="mb16"
    />
    <el-alert
      v-else-if="config.enabled && config.configured === false"
      title="WPS 转换应用尚未配置，请设置 WPS_CONVERT_APP_ID 和 WPS_CONVERT_APP_SECRET。"
      type="warning"
      :closable="false"
      show-icon
      class="mb16"
    />

    <section class="convert-workbench">
      <div class="upload-area">
        <el-upload
          ref="upload"
          drag
          action="#"
          accept=".pdf,application/pdf"
          :auto-upload="false"
          :show-file-list="false"
          :disabled="!serviceReady || submitting"
          :on-change="handleFileChange"
          :on-exceed="handleExceed"
        >
          <el-icon class="upload-icon"><UploadFilled /></el-icon>
          <div class="upload-title">拖拽 PDF 到此处，或点击选择文件</div>
          <div class="upload-hint">最大 {{ maxFileMb }} MB，仅支持 PDF</div>
        </el-upload>

        <div v-if="selectedFile" class="selected-file">
          <div class="file-main">
            <el-icon><Document /></el-icon>
            <div class="file-copy">
              <span class="file-name" :title="selectedFile.name">{{ selectedFile.name }}</span>
              <span class="file-size">{{ formatBytes(selectedFile.size) }}</span>
            </div>
          </div>
          <el-tooltip content="移除文件" placement="top">
            <el-button circle text :icon="Close" aria-label="移除文件" @click="removeSelected" />
          </el-tooltip>
        </div>
      </div>

      <div class="convert-options">
        <div class="option-group">
          <label class="option-label">转换页码</label>
          <el-radio-group v-model="rangeMode" :disabled="submitting">
            <el-radio-button value="all">全部页面</el-radio-button>
            <el-radio-button value="custom">指定范围</el-radio-button>
          </el-radio-group>
          <div v-if="rangeMode === 'custom'" class="range-inputs">
            <el-input-number v-model="pageBegin" :min="1" :max="99999" controls-position="right" />
            <span class="range-separator">至</span>
            <el-input-number v-model="pageEnd" :min="pageBegin || 1" :max="99999" controls-position="right" />
          </div>
        </div>

        <div class="option-row">
          <div>
            <span class="option-label">统一文本格式</span>
            <span class="option-note">统一段落字体与字号</span>
          </div>
          <el-switch v-model="textUnify" :disabled="submitting" />
        </div>

        <el-button
          type="primary"
          size="large"
          :icon="Promotion"
          :loading="submitting"
          :disabled="!selectedFile || !serviceReady"
          class="submit-button"
          @click="submitConvert"
        >
          {{ submitting ? '正在提交转换' : '开始转换' }}
        </el-button>
      </div>
    </section>

    <section class="history-section">
      <div class="section-heading">
        <div>
          <h3>转换记录</h3>
          <span>结果默认保留 {{ config.resultRetentionDays || 7 }} 天</span>
        </div>
        <div class="history-actions">
          <el-select v-model="statusFilter" clearable placeholder="全部状态" class="status-filter" @change="loadTasks()">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <el-tooltip content="刷新记录" placement="top">
            <el-button circle :icon="Refresh" :loading="loading" aria-label="刷新记录" @click="loadTasks()" />
          </el-tooltip>
        </div>
      </div>

      <el-table v-loading="loading" :data="tasks" row-key="id" empty-text="暂无转换记录">
        <el-table-column label="文件" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">
            <div class="table-file">
              <el-icon><Document /></el-icon>
              <span :title="row.originalName">{{ row.originalName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="105">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">{{ getStatusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="进度" width="150">
          <template #default="{ row }">
            <el-progress
              :percentage="normalizeProgress(row.progress)"
              :status="getProgressStatus(row.status)"
              :stroke-width="6"
            />
          </template>
        </el-table-column>
        <el-table-column label="转换范围" width="115">
          <template #default="{ row }">{{ formatPageRange(row) }}</template>
        </el-table-column>
        <el-table-column label="结果大小" width="105">
          <template #default="{ row }">{{ row.resultSize ? formatBytes(row.resultSize) : '-' }}</template>
        </el-table-column>
        <el-table-column label="提交时间" width="170">
          <template #default="{ row }">{{ formatDate(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="信息" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.errorMsg" class="error-text">{{ row.errorMsg }}</span>
            <span v-else-if="row.status === 'SUCCESS'" class="success-text">转换完成</span>
            <span v-else class="muted-text">处理中</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="112" fixed="right" align="center">
          <template #default="{ row }">
            <el-tooltip v-if="row.status === 'SUCCESS'" content="下载 Word" placement="top">
              <el-button
                circle
                type="primary"
                plain
                :icon="Download"
                aria-label="下载 Word"
                @click="downloadResult(row)"
              />
            </el-tooltip>
            <el-tooltip v-if="!isActive(row.status)" content="删除记录" placement="top">
              <el-button
                circle
                type="danger"
                plain
                :icon="Delete"
                aria-label="删除记录"
                @click="removeTask(row)"
              />
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
    </section>
  </div>
</template>

<script>
import {
  Close,
  Delete,
  Document,
  Download,
  Promotion,
  Refresh,
  UploadFilled
} from '@element-plus/icons-vue'
import { formatDate } from '@shared/utils'
import {
  deletePdfConvertTask,
  downloadPdfConvertTask,
  getPdfConvertConfig,
  listPdfConvertTasks,
  submitPdfConvert
} from '@shared/api/tool/pdfConvert'

const ACTIVE_STATUSES = ['CREATED', 'SUBMITTING', 'QUEUED', 'PROCESSING', 'DOWNLOADING']

export default {
  name: 'PdfConvertTool',
  components: { Close, Delete, Document, Download, Promotion, Refresh, UploadFilled },
  data() {
    return {
      Close,
      Delete,
      Document,
      Download,
      Promotion,
      Refresh,
      UploadFilled,
      loading: false,
      submitting: false,
      polling: false,
      pollTimer: null,
      selectedFile: null,
      rangeMode: 'all',
      pageBegin: 1,
      pageEnd: 1,
      textUnify: true,
      statusFilter: '',
      tasks: [],
      config: {
        enabled: true,
        configured: false,
        maxFileSizeBytes: 52428800,
        resultRetentionDays: 7,
        pollIntervalMs: 3000
      },
      statusOptions: [
        { label: '排队中', value: 'QUEUED' },
        { label: '转换中', value: 'PROCESSING' },
        { label: '已完成', value: 'SUCCESS' },
        { label: '失败', value: 'FAILED' },
        { label: '已中断', value: 'INTERRUPTED' },
        { label: '已过期', value: 'EXPIRED' }
      ]
    }
  },
  computed: {
    serviceReady() {
      return this.config.enabled !== false && this.config.configured !== false
    },
    serviceStateText() {
      if (this.config.enabled === false) return '服务已停用'
      if (this.config.configured === false) return '等待配置'
      return '服务可用'
    },
    maxFileMb() {
      return Math.floor((this.config.maxFileSizeBytes || 52428800) / 1024 / 1024)
    }
  },
  mounted() {
    this.loadConfig()
    this.loadTasks()
    this.startPolling()
  },
  beforeUnmount() {
    this.stopPolling()
  },
  methods: {
    formatDate,
    async loadConfig() {
      try {
        const response = await getPdfConvertConfig()
        this.config = { ...this.config, ...(response.data || {}) }
      } catch (error) {
        console.error(error)
      }
    },
    async loadTasks(silent = false) {
      if (!silent) this.loading = true
      try {
        const response = await listPdfConvertTasks(this.statusFilter)
        this.tasks = response.data || []
      } catch (error) {
        if (!silent) console.error(error)
      } finally {
        if (!silent) this.loading = false
      }
    },
    startPolling() {
      this.stopPolling()
      const interval = Math.max(2000, Number(this.config.pollIntervalMs) || 3000)
      this.pollTimer = window.setInterval(async () => {
        if (this.polling || document.hidden) return
        this.polling = true
        try {
          await this.loadTasks(true)
        } catch (error) {
          console.error(error)
        } finally {
          this.polling = false
        }
      }, interval)
    },
    stopPolling() {
      if (this.pollTimer) {
        window.clearInterval(this.pollTimer)
        this.pollTimer = null
      }
    },
    handleFileChange(uploadFile) {
      this.selectFile(uploadFile.raw)
      this.$refs.upload?.clearFiles()
    },
    handleExceed(files) {
      this.selectFile(files[0])
    },
    selectFile(file) {
      if (!file) return
      if (!file.name.toLowerCase().endsWith('.pdf')) {
        this.$modal.msgWarning('仅支持 PDF 文件')
        return
      }
      if (file.size > this.config.maxFileSizeBytes) {
        this.$modal.msgWarning(`PDF 文件不能超过 ${this.maxFileMb} MB`)
        return
      }
      this.selectedFile = file
    },
    removeSelected() {
      this.selectedFile = null
      this.$refs.upload?.clearFiles()
    },
    validatePageRange() {
      if (this.rangeMode !== 'custom') return true
      if (!this.pageBegin || !this.pageEnd || this.pageBegin < 1 || this.pageEnd < this.pageBegin) {
        this.$modal.msgWarning('请输入有效的起止页码')
        return false
      }
      return true
    },
    async submitConvert() {
      if (!this.selectedFile || !this.serviceReady) return
      if (!this.validatePageRange()) return

      const formData = new FormData()
      formData.append('file', this.selectedFile)
      formData.append('textUnify', String(this.textUnify))
      if (this.rangeMode === 'custom') {
        formData.append('pageBegin', String(this.pageBegin))
        formData.append('pageEnd', String(this.pageEnd))
      }

      this.submitting = true
      try {
        await submitPdfConvert(formData)
        this.$modal.msgSuccess('转换任务已提交')
        this.statusFilter = ''
        this.selectedFile = null
        this.$refs.upload?.clearFiles()
        await this.loadTasks()
      } finally {
        this.submitting = false
      }
    },
    async downloadResult(row) {
      try {
        const data = await downloadPdfConvertTask(row.id)
        const blob = data instanceof Blob ? data : new Blob([data])
        if (blob.type.includes('application/json')) {
          const result = JSON.parse(await blob.text())
          throw new Error(result.msg || '下载转换结果失败')
        }
        this.$download.saveAs(blob, row.resultName || 'document.docx')
      } catch (error) {
        this.$modal.msgError(error.message || '下载转换结果失败')
      }
    },
    removeTask(row) {
      this.$modal.confirm(`确认删除“${row.originalName}”的转换记录？`).then(() => {
        return deletePdfConvertTask(row.id)
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        return this.loadTasks()
      }).catch(() => {})
    },
    isActive(status) {
      return ACTIVE_STATUSES.includes(status)
    },
    getStatusLabel(status) {
      return {
        CREATED: '创建中',
        SUBMITTING: '提交中',
        QUEUED: '排队中',
        PROCESSING: '转换中',
        DOWNLOADING: '接收中',
        SUCCESS: '已完成',
        FAILED: '失败',
        INTERRUPTED: '已中断',
        EXPIRED: '已过期'
      }[status] || status || '-'
    },
    getStatusType(status) {
      if (status === 'SUCCESS') return 'success'
      if (status === 'FAILED' || status === 'INTERRUPTED') return 'danger'
      if (status === 'EXPIRED') return 'info'
      return 'warning'
    },
    getProgressStatus(status) {
      if (status === 'SUCCESS') return 'success'
      if (status === 'FAILED' || status === 'INTERRUPTED' || status === 'EXPIRED') return 'exception'
      return undefined
    },
    normalizeProgress(progress) {
      return Math.min(100, Math.max(0, Number(progress) || 0))
    },
    formatPageRange(row) {
      return row.pageBegin && row.pageEnd ? `${row.pageBegin}-${row.pageEnd} 页` : '全部页面'
    },
    formatBytes(bytes) {
      const value = Number(bytes) || 0
      if (value < 1024) return `${value} B`
      if (value < 1024 * 1024) return `${(value / 1024).toFixed(1)} KB`
      return `${(value / 1024 / 1024).toFixed(1)} MB`
    }
  }
}
</script>

<style scoped>
.pdf-convert-page {
  --pdf-border: #e4e7ed;
  --pdf-muted: #7a8494;
}

.page-heading,
.section-heading,
.history-actions,
.selected-file,
.file-main,
.option-row,
.table-file {
  display: flex;
  align-items: center;
}

.page-heading,
.section-heading {
  justify-content: space-between;
  gap: 16px;
}

.page-heading {
  margin-bottom: 18px;
}

.page-heading h2,
.section-heading h3 {
  margin: 0;
  color: #1f2937;
  letter-spacing: 0;
}

.page-heading h2 {
  font-size: 22px;
  line-height: 1.35;
}

.page-heading p,
.section-heading span,
.option-note,
.upload-hint,
.file-size,
.muted-text {
  color: var(--pdf-muted);
}

.page-heading p {
  margin: 5px 0 0;
  font-size: 13px;
}

.mb16 {
  margin-bottom: 16px;
}

.convert-workbench {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(300px, 0.65fr);
  gap: 28px;
  padding: 22px;
  border: 1px solid var(--pdf-border);
  border-radius: 8px;
  background: #fff;
}

.upload-area {
  min-width: 0;
}

.upload-area :deep(.el-upload) {
  display: block;
}

.upload-area :deep(.el-upload-dragger) {
  width: 100%;
  min-height: 208px;
  padding: 44px 20px 32px;
  border: 1px dashed #aeb8c5;
  border-radius: 8px;
  background: #fafbfc;
  transition: border-color 0.2s, background-color 0.2s;
}

.upload-area :deep(.el-upload-dragger:hover) {
  border-color: #409eff;
  background: #f5f9ff;
}

.upload-icon {
  margin-bottom: 16px;
  color: #409eff;
  font-size: 42px;
}

.upload-title {
  color: #303845;
  font-size: 16px;
  font-weight: 600;
}

.upload-hint {
  margin-top: 9px;
  font-size: 12px;
}

.selected-file {
  justify-content: space-between;
  gap: 12px;
  margin-top: 12px;
  padding: 11px 12px;
  border: 1px solid #dfe5ec;
  border-radius: 6px;
  background: #fff;
}

.file-main {
  min-width: 0;
  gap: 10px;
}

.file-main > .el-icon {
  flex: 0 0 auto;
  color: #409eff;
  font-size: 22px;
}

.file-copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 2px;
}

.file-name {
  overflow: hidden;
  color: #303845;
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.file-size {
  font-size: 12px;
}

.convert-options {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 22px;
  padding-left: 2px;
}

.option-group {
  display: flex;
  flex-direction: column;
  gap: 11px;
}

.option-label {
  color: #303845;
  font-size: 13px;
  font-weight: 600;
}

.option-note {
  display: block;
  margin-top: 4px;
  font-size: 12px;
}

.option-row {
  justify-content: space-between;
  gap: 16px;
  padding: 16px 0;
  border-top: 1px solid #edf0f3;
  border-bottom: 1px solid #edf0f3;
}

.range-inputs {
  display: flex;
  align-items: center;
  gap: 9px;
}

.range-inputs :deep(.el-input-number) {
  width: 112px;
}

.range-separator {
  color: var(--pdf-muted);
  font-size: 13px;
}

.submit-button {
  width: 100%;
  margin-top: auto;
}

.history-section {
  margin-top: 24px;
  padding-top: 22px;
  border-top: 1px solid var(--pdf-border);
}

.section-heading {
  margin-bottom: 14px;
}

.section-heading h3 {
  font-size: 17px;
}

.section-heading span {
  display: block;
  margin-top: 4px;
  font-size: 12px;
}

.history-actions {
  gap: 10px;
}

.status-filter {
  width: 140px;
}

.table-file {
  min-width: 0;
  gap: 8px;
}

.table-file > .el-icon {
  flex: 0 0 auto;
  color: #5b7cfa;
}

.table-file > span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.error-text {
  color: #d14343;
}

.success-text {
  color: #2f9e62;
}

@media (max-width: 900px) {
  .convert-workbench {
    grid-template-columns: 1fr;
    gap: 20px;
  }

  .convert-options {
    padding-left: 0;
  }

  .submit-button {
    margin-top: 4px;
  }
}

@media (max-width: 640px) {
  .page-heading,
  .section-heading {
    align-items: flex-start;
    flex-direction: column;
  }

  .history-actions {
    width: 100%;
  }

  .status-filter {
    flex: 1;
    width: auto;
  }

  .convert-workbench {
    padding: 15px;
  }

  .upload-area :deep(.el-upload-dragger) {
    min-height: 176px;
    padding: 32px 14px 24px;
  }

  .range-inputs {
    flex-wrap: wrap;
  }
}
</style>
