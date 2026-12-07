<template>
  <div class="md-editor-shell">
    <v-md-editor
      ref="editor"
      v-model="content"
      :height="editorHeight"
      :left-toolbar="leftToolbar"
      :right-toolbar="rightToolbar"
      :disabled-menus="[]"
      :codemirror-config="codemirrorConfig"
      :upload-image-config="uploadImageConfig"
      :placeholder="placeholder"
      @formula-toolbar="openFormulaPanel"
      @upload-image="handleUploadImage"
      @save="handleSave"
    />
    <formula-panel
      ref="formulaPanel"
      :visible.sync="formulaPanelVisible"
      @insert="handleFormulaInsert"
    />
  </div>
</template>

<script>
import VMdEditor from '@kangc/v-md-editor/lib/codemirror-editor'
import githubTheme from '@kangc/v-md-editor/lib/theme/github.js'
import createKatexPlugin from '@kangc/v-md-editor/lib/plugins/katex/npm'
import markdownItContainer from '@kangc/v-md-editor/lib/utils/markdown-it-container'
import Codemirror from 'codemirror'
import Prism from 'prismjs'
import { uploadArticleImage } from '@/api/blog_article/article'
import { MAX_ARTICLE_IMAGE_SIZE as MAX_IMAGE_SIZE, prepareArticleImage } from '@/utils/articleImage'
import {
  CALLOUT_TYPES,
  getCalloutDefinition,
  renderCalloutClose,
  renderCalloutOpen
} from '@/utils/markdownCallouts'
import FormulaPanel from './FormulaPanel'

import '@kangc/v-md-editor/lib/style/codemirror-editor.css'
import '@kangc/v-md-editor/lib/theme/style/github.css'
import 'katex/dist/katex.min.css'
import 'codemirror/lib/codemirror.css'
import 'codemirror/mode/markdown/markdown'
import 'codemirror/addon/edit/closebrackets'
import 'codemirror/addon/edit/matchbrackets'
import 'codemirror/addon/selection/active-line'
import 'prismjs/components/prism-bash'
import 'prismjs/components/prism-json'
import 'prismjs/components/prism-java'
import 'prismjs/components/prism-python'
import 'prismjs/components/prism-sql'

const CALLOUT_COMMAND = 'callout'
const FORMULA_TOOLBAR = 'formula'

const calloutContainerPlugin = {
  install(VMdEditor) {
    VMdEditor.extendMarkdown(mdParser => {
      if (!mdParser) return
      CALLOUT_TYPES.forEach(type => {
        markdownItContainer(mdParser, {
          type,
          render(tokens, index) {
            const token = tokens[index]
            const title = token.info.trim().slice(type.length).trim()
            if (token.nesting === 1) {
              return renderCalloutOpen(type, title)
            }
            return renderCalloutClose(type)
          }
        })
      })
    })
  }
}

VMdEditor.Codemirror = Codemirror
VMdEditor.command(CALLOUT_COMMAND, (editor, type = 'tip') => {
  const definition = getCalloutDefinition(type)
  editor.insert(selected => {
    const content = selected || definition.placeholder
    return {
      text: `::: ${definition.type}\n${content}\n:::`,
      selected: content
    }
  })
})
VMdEditor.toolbar(CALLOUT_COMMAND, {
  title: '插入卡片',
  icon: 'v-md-icon-tip',
  menus: CALLOUT_TYPES.map(type => ({
    name: type,
    text: getCalloutDefinition(type).label,
    action(editor) {
      editor.execCommand(CALLOUT_COMMAND, type)
    }
  }))
})
VMdEditor.toolbar(FORMULA_TOOLBAR, {
  title: '插入数学公式',
  text: '∑',
  action(editor) {
    editor.$emit('formula-toolbar')
  }
})
VMdEditor.use(githubTheme, {
  Prism
})
VMdEditor.use(createKatexPlugin({
  throwOnError: false,
  errorColor: '#c0392b',
  strict: 'ignore'
}))
VMdEditor.use(calloutContainerPlugin)

export default {
  name: 'MdEditor',
  components: {
    VMdEditor,
    FormulaPanel
  },
  props: {
    value: { type: String, default: '' },
    minHeight: { type: Number, default: 560 },
    // 传 100% 时铺满父容器；不传则使用 minHeight
    height: { type: String, default: '' },
    placeholder: { type: String, default: '开始书写正文，支持 Markdown、LaTeX 公式、卡片、表格、代码块与图片上传...' },
    readonly: { type: Boolean, default: false }
  },
  data() {
    return {
      content: this.value,
      formulaPanelVisible: false,
      leftToolbar: 'undo redo clear | h bold italic strikethrough quote callout | ul ol table hr | link image code | formula | save',
      rightToolbar: 'preview toc sync-scroll fullscreen',
      codemirrorConfig: {
        scrollbarStyle: 'native'
      },
      uploadImageConfig: {
        accept: '.jpg,.jpeg,.png,.gif,.webp,.bmp',
        multiple: false
      }
    }
  },
  computed: {
    editorHeight() {
      return this.height || this.minHeight + 'px'
    }
  },
  watch: {
    value(val) {
      if (val === this.content) return
      this.content = val
      this.$nextTick(() => {
        const editor = this.$refs.editor
        if (editor && editor.text !== val) {
          editor.text = val
        }
      })
    },
    content(val) {
      this.$emit('input', val)
    }
  },
  methods: {
    handleSave() {
      this.$emit('save')
    },
    openFormulaPanel() {
      this.formulaPanelVisible = true
    },
    handleFormulaInsert({ latex, displayMode }) {
      const editor = this.$refs.editor
      if (!editor || !latex) return

      const text = displayMode === 'block'
        ? `$$\n${latex}\n$$`
        : `$${latex}$`

      editor.insert(() => ({
        text,
        selected: latex
      }))
      this.formulaPanelVisible = false
      if (this.$refs.formulaPanel) {
        this.$refs.formulaPanel.reset()
      }
    },
    async handleUploadImage(event, insertImage, files) {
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
        const res = await uploadArticleImage(formData)
        if (res.code !== 200 || !res.data) {
          throw new Error(res.msg || '图片上传失败')
        }
        insertImage({
          url: res.data,
          desc: uploadFile.name.replace(/\.[^.]+$/, '')
        })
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

.md-editor-shell ::v-deep .v-md-editor {
  height: 100%;
  width: 100%;
  border: 1px solid rgba(74, 124, 116, 0.16);
  border-radius: 8px;
  background: #FFFDF8;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.75);
}

.md-editor-shell ::v-deep .v-md-editor__right-area {
  flex: 1;
  min-width: 0;
}

.md-editor-shell ::v-deep .v-md-editor__toolbar {
  flex-shrink: 0;
  min-height: 46px;
  padding: 6px 10px;
  border-bottom: 1px solid rgba(74, 124, 116, 0.12);
  background: rgba(246, 244, 236, 0.94);
  color: $gk-text-soft;
}

.md-editor-shell ::v-deep .v-md-editor__toolbar-item {
  height: 30px;
  line-height: 30px;
  border-radius: 6px;
  color: $gk-text-soft;
}

.md-editor-shell ::v-deep .v-md-editor__toolbar-item:hover,
.md-editor-shell ::v-deep .v-md-editor__toolbar-item--active {
  color: $gk-accent-blue;
  background: rgba(74, 124, 116, 0.1);
}

.md-editor-shell ::v-deep .v-md-editor__toolbar-divider {
  background: rgba(74, 124, 116, 0.13);
}

.md-editor-shell ::v-deep .v-md-editor__main {
  flex: 1;
  min-height: 0;
  background: #FFFDF8;
}

.md-editor-shell ::v-deep .v-md-editor__editor-wrapper,
.md-editor-shell ::v-deep .v-md-editor__preview-wrapper {
  height: 100%;
  background: #FFFDF8;
}

.md-editor-shell ::v-deep .v-md-codemirror-editor,
.md-editor-shell ::v-deep .CodeMirror {
  height: 100%;
  border-radius: 0;
  background: #FFFDF8;
  color: #2F3A36;
  font-family: $blog-font-mono;
  font-size: 14px;
  line-height: 1.8;
}

.md-editor-shell ::v-deep .CodeMirror-gutters {
  border-right-color: rgba(74, 124, 116, 0.08);
  background: #FAF8F1;
  color: #A3AAA5;
}

.md-editor-shell ::v-deep .CodeMirror-lines {
  padding: 22px 8px;
}

.md-editor-shell ::v-deep .CodeMirror-cursor {
  border-left-color: $gk-accent-coral;
}

.md-editor-shell ::v-deep .CodeMirror-selected {
  background: rgba(74, 124, 116, 0.13);
}

.md-editor-shell ::v-deep .v-md-editor__preview-wrapper {
  border-left-color: rgba(74, 124, 116, 0.12);
}

.md-editor-shell ::v-deep .github-markdown-body {
  padding: 24px 30px 48px;
  color: #2F3A36;
  background: #FFFDF8;
  font-family: $blog-font-wenkai;
  font-size: 18px;
  line-height: 1.9;
}

.md-editor-shell ::v-deep .github-markdown-body h1,
.md-editor-shell ::v-deep .github-markdown-body h2,
.md-editor-shell ::v-deep .github-markdown-body h3,
.md-editor-shell ::v-deep .github-markdown-body h4 {
  color: #2F3A36;
  border-bottom-color: rgba(74, 124, 116, 0.12);
}

.md-editor-shell ::v-deep .github-markdown-body blockquote {
  color: $gk-text-soft;
  border-left-color: $gk-accent-coral;
  background: rgba(200, 121, 75, 0.06);
}

.md-editor-shell ::v-deep .github-markdown-body code {
  border-radius: 4px;
  background: rgba(74, 124, 116, 0.08);
}

.md-editor-shell ::v-deep .github-markdown-body .katex .cjk_fallback {
  font-family: $blog-font-wenkai;
  font-style: normal;
}

.md-editor-shell ::v-deep .github-markdown-body div[class*="v-md-pre-wrapper-"] {
  background: #F6F8F7;
  border: 1px solid rgba(74, 124, 116, 0.13);
}

.md-editor-shell ::v-deep .github-markdown-body pre {
  padding: 16px 20px;
  border: 1px solid rgba(74, 124, 116, 0.13);
  border-radius: 8px;
  background: #F6F8F7;
  color: #2F3A36;
}

.md-editor-shell ::v-deep .github-markdown-body pre code {
  color: #2F3A36;
  background: transparent;
  font-size: 15px;
  line-height: 1.7;
}

.md-editor-shell ::v-deep .github-markdown-body table tr {
  background: transparent;
  border-top-color: rgba(74, 124, 116, 0.12);
}

.md-editor-shell ::v-deep .github-markdown-body table tr:nth-child(2n) {
  background: rgba(74, 124, 116, 0.04);
}

.md-editor-shell ::v-deep .github-markdown-body table th,
.md-editor-shell ::v-deep .github-markdown-body table td {
  border-color: rgba(74, 124, 116, 0.15);
}

</style>
