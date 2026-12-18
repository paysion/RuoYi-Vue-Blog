<template>
  <div
    class="md-editor-shell"
    @keydown.capture="handleEditorShortcut"
  >
    <md-editor-v3
      ref="editor"
      v-model="contentValue"
      :style="editorStyle"
      :toolbars="toolbars"
      :def-toolbars="customToolbars"
      :placeholder="placeholder"
      :read-only="readonly"
      :no-prettier="true"
      :no-mermaid="true"
      :no-echarts="true"
      :show-code-row-number="true"
      preview-theme="github"
      language="zh-CN"
      @on-save="handleSave"
      @on-upload-img="handleUploadImage"
    />
    <formula-panel
      ref="formulaPanel"
      v-model:visible="formulaPanelVisible"
      @insert="handleFormulaInsert"
    />
  </div>
</template>

<script>
import { h } from 'vue'
import { config, MdEditor as MdEditorV3, NormalToolbar, DropdownToolbar } from 'md-editor-v3'
import hljs from 'highlight.js'
import katex from 'katex'
import Cropper from 'cropperjs'
import screenfull from 'screenfull'
import markdownItContainer from 'markdown-it-container'
import { uploadArticleImage } from '@shared/api/blog_article/article'
import { MAX_ARTICLE_IMAGE_SIZE as MAX_IMAGE_SIZE, prepareArticleImage } from '@shared/utils/articleImage'
import {
  CALLOUT_TYPES,
  getCalloutDefinition,
  renderCalloutClose,
  renderCalloutOpen
} from '@shared/utils/markdownCallouts'
import FormulaPanel from './FormulaPanel.vue'

import 'md-editor-v3/lib/style.css'
import 'highlight.js/styles/github.css'
import 'katex/dist/katex.min.css'
import 'cropperjs/dist/cropper.css'

config({
  editorExtensions: {
    highlight: { instance: hljs },
    katex: { instance: katex },
    cropper: { instance: Cropper },
    screenfull: { instance: screenfull }
  },
  markdownItConfig(markdown) {
    markdown.options.breaks = true
    CALLOUT_TYPES.forEach(type => {
      markdown.use(markdownItContainer, type, {
        render(tokens, index) {
          const token = tokens[index]
          if (token.nesting === 1) {
            const title = (token.info || '').trim().slice(type.length).trim()
            return renderCalloutOpen(type, title)
          }
          return renderCalloutClose(type)
        }
      })
    })
  }
})

export default {
  name: 'MdEditor',
  components: {
    MdEditorV3,
    FormulaPanel
  },
  props: {
    modelValue: {
      type: String,
      default: undefined
    },
    value: {
      type: String,
      default: undefined
    },
    title: {
      type: String,
      default: ''
    },
    minHeight: {
      type: Number,
      default: 560
    },
    // 传 100% 时铺满父容器；不传则使用 minHeight
    height: {
      type: String,
      default: ''
    },
    placeholder: {
      type: String,
      default: '开始书写正文，支持 Markdown、LaTeX 公式、卡片、表格、代码块与图片上传...'
    },
    readonly: {
      type: Boolean,
      default: false
    }
  },
  emits: ['update:modelValue', 'input', 'save'],
  data() {
    return {
      formulaPanelVisible: false,
      toolbars: [
        'bold',
        'underline',
        'italic',
        'strikeThrough',
        '-',
        'title',
        'quote',
        '-',
        0,
        'unorderedList',
        'orderedList',
        'task',
        '-',
        'codeRow',
        'code',
        'link',
        'image',
        'table',
        '-',
        1,
        '-',
        'revoke',
        'next',
        'save',
        '-',
        'pageFullscreen',
        'fullscreen',
        'preview',
        'catalog'
      ]
    }
  },
  computed: {
    contentValue: {
      get() {
        if (this.modelValue !== undefined) return this.modelValue
        return this.value || ''
      },
      set(value) {
        this.$emit('update:modelValue', value)
        this.$emit('input', value)
      }
    },
    editorStyle() {
      const height = this.height || `${this.minHeight}px`
      return {
        width: '100%',
        height,
        minHeight: `${this.minHeight}px`
      }
    },
    customToolbars() {
      const calloutToolbar = h(
        DropdownToolbar,
        { title: '插入卡片' },
        {
          default: () => h('span', { class: 'md-custom-toolbar' }, '卡片'),
          overlay: () => h(
            'div',
            { class: 'md-callout-overlay' },
            CALLOUT_TYPES.map(type => {
              const definition = getCalloutDefinition(type)
              return h(
                'button',
                {
                  type: 'button',
                  class: 'md-callout-overlay-item',
                  onClick: () => this.insertCallout(type)
                },
                [
                  h('strong', definition.label),
                  h('small', `::: ${definition.type}`)
                ]
              )
            })
          )
        }
      )

      const formulaToolbar = h(
        NormalToolbar,
        {
          title: '插入数学公式（Alt+X）',
          onClick: () => this.openFormulaPanel()
        },
        {
          default: () => h('span', { class: 'md-custom-toolbar md-custom-toolbar--formula' }, '∑')
        }
      )

      return [calloutToolbar, formulaToolbar]
    }
  },
  methods: {
    insertCallout(type) {
      const editor = this.$refs.editor
      if (!editor) return
      const definition = getCalloutDefinition(type)
      editor.insert(selectedText => {
        const content = selectedText || definition.placeholder
        const prefix = `::: ${definition.type}\n`
        const suffix = '\n:::'
        return {
          targetValue: `${prefix}${content}${suffix}`,
          select: true,
          deviationStart: prefix.length,
          deviationEnd: -suffix.length
        }
      })
    },
    handleSave() {
      this.$emit('save')
    },
    openFormulaPanel() {
      this.formulaPanelVisible = true
    },
    handleEditorShortcut(event) {
      if (
        event.repeat ||
        !event.altKey ||
        event.key.toLowerCase() !== 'x' ||
        this.formulaPanelVisible
      ) {
        return
      }
      event.preventDefault()
      event.stopPropagation()
      this.openFormulaPanel()
    },
    handleFormulaInsert({ latex, displayMode, aligned = false }) {
      const editor = this.$refs.editor
      if (!editor) return

      const content = latex || ' '
      let prefix
      let suffix
      if (aligned) {
        prefix = '$$\n\\begin{aligned}\n'
        suffix = '\n\\end{aligned}\n$$'
      } else if (displayMode === 'block') {
        prefix = '$$\n'
        suffix = '\n$$'
      } else {
        prefix = '$'
        suffix = '$'
      }

      editor.insert(() => ({
        targetValue: `${prefix}${content}${suffix}`,
        select: true,
        deviationStart: prefix.length,
        deviationEnd: -suffix.length
      }))
      this.formulaPanelVisible = false
      if (this.$refs.formulaPanel) {
        this.$refs.formulaPanel.reset()
      }
    },
    async handleUploadImage(files, callback) {
      const file = files && files[0]
      if (!file) return

      this.$modal.loading('正在上传图片...')
      try {
        const uploadFile = await prepareArticleImage(file)
        if (uploadFile.size > MAX_IMAGE_SIZE) {
          throw new Error('图片压缩后仍超过 8 MB')
        }
        const formData = new FormData()
        formData.append('file', uploadFile)
        formData.append('title', this.title || '')
        const res = await uploadArticleImage(formData)
        if (res.code !== 200 || !res.data) {
          throw new Error(res.msg || '图片上传失败')
        }
        callback([{
          url: res.data,
          alt: uploadFile.name.replace(/\.[^.]+$/, ''),
          title: uploadFile.name
        }])
        this.$modal.msgSuccess('图片已插入')
      } catch (e) {
        this.$modal.msgError(e.message || '图片上传失败')
      } finally {
        this.$modal.closeLoading()
      }
    },
    focus() {
      if (this.$refs.editor) {
        this.$refs.editor.focus()
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.md-editor-shell {
  height: 100%;
  min-height: 0;
  overflow: hidden;
}

.md-editor-shell :deep(.md-editor) {
  width: 100%;
  height: 100%;
  border: 1px solid rgba(74, 124, 116, 0.16);
  border-radius: 8px;
  background: #fffdf8;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.75);
}

.md-editor-shell :deep(.md-editor-toolbar-wrapper) {
  min-height: 46px;
  border-bottom: 1px solid rgba(74, 124, 116, 0.12);
  background: rgba(246, 244, 236, 0.94);
}

.md-editor-shell :deep(.md-editor-toolbar-item) {
  border-radius: 6px;
  color: $gk-text-soft;
}

.md-editor-shell :deep(.md-editor-toolbar-item:hover),
.md-editor-shell :deep(.md-editor-toolbar-active) {
  color: $gk-accent-blue;
  background: rgba(74, 124, 116, 0.1);
}

.md-editor-shell :deep(.md-editor-content),
.md-editor-shell :deep(.md-editor-input-wrapper),
.md-editor-shell :deep(.md-editor-preview-wrapper) {
  background: #fffdf8;
}

.md-editor-shell :deep(.md-editor-input-wrapper .cm-editor) {
  height: 100%;
  background: #fffdf8;
  color: #2f3a36;
  font-family: $blog-font-mono;
  font-size: 14px;
}

.md-editor-shell :deep(.md-editor-input-wrapper .cm-gutters) {
  border-right-color: rgba(74, 124, 116, 0.08);
  background: #faf8f1;
  color: #a3aaa5;
}

.md-editor-shell :deep(.md-editor-input-wrapper .cm-content) {
  padding: 18px 6px;
  line-height: 1.8;
}

.md-editor-shell :deep(.md-editor-preview-wrapper) {
  border-left-color: rgba(74, 124, 116, 0.12);
}

.md-editor-shell :deep(.md-editor-preview) {
  padding: 24px 30px 48px;
  color: #2f3a36;
  background: #fffdf8;
  font-family: $blog-font-wenkai;
  font-size: 18px;
  line-height: 1.9;
}

.md-editor-shell :deep(.md-editor-preview h1),
.md-editor-shell :deep(.md-editor-preview h2),
.md-editor-shell :deep(.md-editor-preview h3),
.md-editor-shell :deep(.md-editor-preview h4) {
  color: #2f3a36;
  border-bottom-color: rgba(74, 124, 116, 0.12);
}

.md-editor-shell :deep(.md-editor-preview blockquote) {
  margin: 14px 0 16px;
  padding: 9px 14px;
  color: $gk-text-soft;
  background: rgba(139, 155, 145, 0.075);
  border-left: 3px solid #8b9b91;
  border-radius: 0 6px 6px 0;
  font-size: 0.94em;
  line-height: 1.72;
}

.md-editor-shell :deep(.md-editor-preview pre) {
  padding: 16px 20px;
  border: 1px solid rgba(74, 124, 116, 0.13);
  border-radius: 8px;
  background: #f6f8f7;
  color: #2f3a36;
}

.md-editor-shell :deep(.md-editor-preview code) {
  border-radius: 4px;
}

.md-editor-shell :deep(.md-editor-preview .katex) {
  font-size: 1.08em;
}

.md-editor-shell :deep(.md-editor-preview .katex .cjk_fallback) {
  font-family: $blog-font-wenkai;
  font-style: normal;
  font-size: 0.82em;
}

.md-editor-shell :deep(.md-editor-footer) {
  border-top-color: rgba(74, 124, 116, 0.1);
  background: #faf8f1;
  color: $gk-text-soft;
}

.md-custom-toolbar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 22px;
  color: inherit;
  font-size: 12px;
  font-weight: 600;
  line-height: 1;
}

.md-custom-toolbar--formula {
  font-family: $blog-font-mono;
  font-size: 20px;
  font-weight: 500;
}
</style>

<style lang="scss">
.md-callout-overlay {
  display: grid;
  width: 164px;
  gap: 2px;
  padding: 6px;
  border: 1px solid rgba(74, 124, 116, 0.16);
  border-radius: 8px;
  background: #fffdf8;
  box-shadow: 0 12px 30px rgba(47, 58, 54, 0.16);
}

.md-callout-overlay-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 7px 10px;
  border: 0;
  border-radius: 6px;
  background: transparent;
  color: #2f3a36;
  text-align: left;
  cursor: pointer;
}

.md-callout-overlay-item:hover {
  background: rgba(74, 124, 116, 0.1);
}

.md-callout-overlay-item strong {
  font-size: 13px;
}

.md-callout-overlay-item small {
  color: #89928d;
  font-family: $blog-font-mono;
  font-size: 11px;
}
</style>