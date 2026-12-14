<template>
  <div
    class="md-editor-shell"
    @keydown.capture="handleEditorShortcut"
  >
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
import Hljs from 'highlight.js/lib/highlight'
import bash from 'highlight.js/lib/languages/bash'
import java from 'highlight.js/lib/languages/java'
import json from 'highlight.js/lib/languages/json'
import python from 'highlight.js/lib/languages/python'
import sql from 'highlight.js/lib/languages/sql'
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
import 'codemirror/addon/hint/show-hint'
import 'codemirror/addon/hint/show-hint.css'
import 'codemirror/addon/selection/active-line'

Hljs.registerLanguage('bash', bash)
Hljs.registerLanguage('java', java)
Hljs.registerLanguage('json', json)
Hljs.registerLanguage('python', python)
Hljs.registerLanguage('sql', sql)

const CALLOUT_COMMAND = 'callout'
const FORMULA_TOOLBAR = 'formula'
const CALLOUT_LINE_PATTERN = /^(\s*):::(\s*([\w-]*))?$/

const calloutContainerPlugin = {
  install(VMdEditor) {
    VMdEditor.extendMarkdown(mdParser => {
      if (!mdParser) return
      mdParser.options.breaks = true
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
  title: '插入数学公式（Alt+X）',
  text: '∑',
  action(editor) {
    editor.$emit('formula-toolbar')
  }
})
VMdEditor.use(githubTheme, {
  Hljs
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
    title: { type: String, default: '' },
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
  mounted() {
    this.$nextTick(this.bindCalloutHint)
  },
  beforeDestroy() {
    if (this._codemirror && this._handleCalloutInputRead) {
      this._codemirror.off('inputRead', this._handleCalloutInputRead)
    }
  },
  methods: {
    getCodeMirrorInstance() {
      const editor = this.$refs.editor
      return editor && editor.codemirrorInstance
    },
    bindCalloutHint() {
      const codemirror = this.getCodeMirrorInstance()
      if (!codemirror) return

      this._codemirror = codemirror
      this._handleCalloutInputRead = (instance, change) => {
        if (change.origin !== '+input') return
        this.showCalloutHint(instance)
      }
      codemirror.on('inputRead', this._handleCalloutInputRead)
    },
    isInsideFencedCode(codemirror, lineNumber) {
      let fenceMarker = ''
      for (let index = 0; index < lineNumber; index++) {
        const match = codemirror.getLine(index).match(/^\s*(`{3,}|~{3,})/)
        if (!match) continue
        const marker = match[1].charAt(0)
        if (!fenceMarker) {
          fenceMarker = marker
        } else if (fenceMarker === marker) {
          fenceMarker = ''
        }
      }
      return Boolean(fenceMarker)
    },
    showCalloutHint(codemirror) {
      const getHints = () => {
        const cursor = codemirror.getCursor()
        const line = codemirror.getLine(cursor.line)
        const match = line.match(CALLOUT_LINE_PATTERN)
        if (!match || this.isInsideFencedCode(codemirror, cursor.line)) return null

        const query = (match[3] || '').toLowerCase()
        const list = CALLOUT_TYPES
          .filter(type => type.includes(query))
          .map(type => {
            const definition = getCalloutDefinition(type)
            return {
              displayText: definition.label,
              className: 'CodeMirror-callout-hint',
              render(element) {
                const label = document.createElement('span')
                label.className = 'callout-hint-label'
                label.textContent = definition.label

                const syntax = document.createElement('span')
                syntax.className = 'callout-hint-syntax'
                syntax.textContent = `::: ${definition.type}`

                element.appendChild(label)
                element.appendChild(syntax)
              },
              hint(instance, data) {
                const indentation = data.from.ch > 0
                  ? instance.getLine(data.from.line).slice(0, data.from.ch)
                  : ''
                const text = `::: ${definition.type}\n${indentation}${definition.placeholder}\n${indentation}:::`
                instance.replaceRange(text, data.from, data.to, 'complete')
                instance.setSelection(
                  { line: data.from.line + 1, ch: indentation.length },
                  { line: data.from.line + 1, ch: indentation.length + definition.placeholder.length }
                )
                instance.focus()
              }
            }
          })

        if (!list.length) return null
        return {
          list,
          from: { line: cursor.line, ch: match[1].length },
          to: { line: cursor.line, ch: line.length }
        }
      }

      if (!getHints()) return

      codemirror.showHint({
        hint: getHints,
        completeSingle: false,
        updateOnCursorActivity: true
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
      let text
      if (aligned) {
        text = `$$\n\\begin{aligned}\n${content}\n\\end{aligned}\n$$`
      } else if (displayMode === 'block') {
        text = `$$\n${content}\n$$`
      } else {
        text = `$${content}$`
      }

      editor.insert(() => ({
        text,
        selected: content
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
        formData.append('title', this.title || '')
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
  margin: 14px 0 16px;
  padding: 9px 14px;
  color: $gk-text-soft;
  background: rgba(139, 155, 145, 0.075);
  border-left: 3px solid #8B9B91;
  border-radius: 0 6px 6px 0;
  font-size: 0.94em;
  line-height: 1.72;
}

.md-editor-shell ::v-deep .github-markdown-body blockquote p {
  margin: 0;
}

.md-editor-shell ::v-deep .github-markdown-body blockquote > :first-child {
  margin-top: 0;
}

.md-editor-shell ::v-deep .github-markdown-body blockquote > :last-child {
  margin-bottom: 0;
}

.md-editor-shell ::v-deep .github-markdown-body code {
  border-radius: 4px;
  background: rgba(74, 124, 116, 0.08);
}

.md-editor-shell ::v-deep .github-markdown-body .katex {
  font-size: 1.08em;
}

.md-editor-shell ::v-deep .github-markdown-body .katex .mord:not(:has(*)):not(.mathnormal):not(.cjk_fallback):not(.text) {
  font-size: 0.82em;
}

.md-editor-shell ::v-deep .github-markdown-body .katex .cjk_fallback {
  font-family: $blog-font-wenkai;
  font-style: normal;
  font-size: 0.82em;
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

<style lang="scss">
.CodeMirror-hints {
  z-index: 3000;
  min-width: 210px;
  max-height: 320px;
  padding: 6px;
  border: 1px solid rgba(74, 124, 116, 0.18);
  border-radius: 8px;
  background: #FFFDF8;
  box-shadow: 0 14px 34px rgba(47, 58, 54, 0.16);
  font-family: $blog-font-mono;
}

.CodeMirror-hint {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 8px 10px;
  border-radius: 6px;
  color: #2F3A36;
  font-size: 13px;
}

.CodeMirror-hint-active {
  background: rgba(74, 124, 116, 0.12);
  color: #2F3A36;
}

.callout-hint-label {
  font-family: $blog-font-wenkai;
  font-size: 15px;
  font-weight: 600;
}

.callout-hint-syntax {
  color: #89928D;
  font-size: 12px;
}
</style>
