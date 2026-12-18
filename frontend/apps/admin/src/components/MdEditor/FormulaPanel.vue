<template>
  <el-dialog
    v-model="dialogVisible"
    title="插入数学公式"
    width="760px"
    class="formula-panel-dialog"
    :append-to-body="true"
    :close-on-click-modal="false"
    @open="handleOpen"
  >
    <div class="formula-panel">
      <section class="formula-panel__section">
        <div class="formula-panel__heading">
          <span>常用符号</span>
          <small>点击插入到光标位置</small>
        </div>
        <div class="formula-panel__symbols">
          <button
            v-for="symbol in symbols"
            :key="symbol.label"
            type="button"
            class="formula-panel__symbol"
            :title="symbol.token.trim()"
            @click="insertToken(symbol.token)"
          >
            {{ symbol.label }}
          </button>
        </div>
      </section>

      <section class="formula-panel__section">
        <div class="formula-panel__heading">
          <span>常用算式</span>
          <small>点击插入到光标位置</small>
        </div>
        <div class="formula-panel__expressions">
          <button
            v-for="expression in expressions"
            :key="expression.name"
            type="button"
            class="formula-panel__expression"
            :title="expression.title"
            @click="insertExpression(expression)"
          >
            <span class="formula-panel__fraction-mark" aria-hidden="true">
              <span>a</span>
              <span>b</span>
            </span>
            <span>{{ expression.name }}</span>
          </button>
        </div>
      </section>

      <section class="formula-panel__section">
        <div class="formula-panel__heading">
          <span>资料分析模板</span>
          <small>点击套用，再修改具体数值或文字</small>
        </div>
        <div class="formula-panel__templates">
          <button
            v-for="item in templates"
            :key="item.name"
            type="button"
            class="formula-panel__template"
            :class="{ 'is-active': formula === item.latex }"
            @click="useTemplate(item)"
          >
            <span>{{ item.name }}</span>
            <small>{{ item.description }}</small>
          </button>
        </div>
      </section>

      <div class="formula-panel__workspace">
        <section class="formula-panel__editor">
          <div class="formula-panel__heading">
            <span>LaTeX 源码</span>
            <small>可直接继续编辑</small>
          </div>
          <el-input
            ref="latexInput"
            v-model="formula"
            type="textarea"
            :rows="7"
            resize="none"
            placeholder="例如：\frac{现期量}{1 + 增长率}"
            @select="rememberSelection"
            @click="rememberSelection"
            @keyup="rememberSelection"
          />
        </section>

        <section class="formula-panel__preview">
          <div class="formula-panel__heading">
            <span>预览</span>
            <small>KaTeX 实时渲染</small>
          </div>
          <div class="formula-panel__preview-box">
            <div
              v-if="formula.trim() && !previewError"
              class="formula-panel__preview-content"
              v-html="previewHtml"
            ></div>
            <div v-else-if="previewError" class="formula-panel__preview-error">
              <strong>公式暂未通过校验</strong>
              <span>{{ previewError }}</span>
            </div>
            <div v-else class="formula-panel__preview-empty">
              输入公式后在这里预览
            </div>
          </div>
        </section>
      </div>
    </div>

    <template #footer><span class="formula-panel__footer">
      <el-button size="small" @click="closePanel">取消</el-button>
      <el-button
        type="primary"
        size="small"
        :disabled="!canInsert"
        @click="$emit('insert', { latex: normalizedFormula, displayMode: 'inline' })"
      >
        插入行内公式
      </el-button>
      <el-button
        type="primary"
        size="small"
        :disabled="!canInsert"
        @click="$emit('insert', { latex: normalizedFormula, displayMode: 'block' })"
      >
        插入独立公式
      </el-button>
      <el-button
        type="primary"
        size="small"
        :disabled="!canInsert"
        @click="$emit('insert', { latex: normalizedFormula, displayMode: 'block', aligned: true })"
      >
        插入块级公式
      </el-button>
    </span></template>
  </el-dialog>
</template>

<script>
import katex from 'katex'

const SYMBOLS = [
  { label: '+', token: '+' },
  { label: '−', token: '-' },
  { label: '×', token: '\\times ' },
  { label: '·', token: '\\cdot ' },
  { label: '÷', token: '\\div ' },
  { label: '=', token: '=' },
  { label: '≈', token: '\\approx ' },
  { label: '≤', token: '\\le ' },
  { label: '≥', token: '\\ge ' },
  { label: '⇒', token: '\\Rightarrow ' },
  { label: '⟹', token: '\\Longrightarrow ' },
  { label: '⇔', token: '\\Leftrightarrow ' },
  { label: '␣', token: '\\quad ' },
  { label: '␣␣', token: '\\qquad ' },
  { label: '%', token: '\\%' },
  { label: '‰', token: '\\text{‰}' },
  { label: '( )', token: '\\left(\\right)' },
  { label: 'x²', token: '^{2}' },
  { label: 'xₙ', token: '_{n}' },
  { label: '√', token: '\\sqrt{}' }
]

const EXPRESSIONS = [
  {
    name: '分式',
    title: '插入分式',
    token: '\\frac{}{}',
    cursorOffset: 6
  }
]

const TEMPLATES = [
  {
    name: '基期量',
    description: '现期量 ÷ (1 + 增长率)',
    latex: '\\frac{\\text{现期量}}{1+\\text{增长率}}'
  },
  {
    name: '增长量',
    description: '现期量 - 基期量',
    latex: '\\text{现期量}-\\text{基期量}'
  },
  {
    name: '增长率',
    description: '增长量 ÷ 基期量',
    latex: '\\frac{\\text{现期量}-\\text{基期量}}{\\text{基期量}}\\times100\\%'
  },
  {
    name: '比重',
    description: '部分量 ÷ 整体量',
    latex: '\\frac{\\text{部分量}}{\\text{整体量}}\\times100\\%'
  },
  {
    name: '平均数',
    description: '总量 ÷ 份数',
    latex: '\\frac{\\text{总量}}{\\text{份数}}'
  },
  {
    name: '基期比重',
    description: '结合部分与整体的增长率',
    latex: '\\frac{\\text{部分现期量}}{\\text{整体现期量}}\\times\\frac{1+\\text{整体增长率}}{1+\\text{部分增长率}}'
  }
]

export default {
  name: 'FormulaPanel',
  props: {
    visible: {
      type: Boolean,
      default: false
    }
  },
  data() {
    return {
      formula: '',
      symbols: SYMBOLS,
      expressions: EXPRESSIONS,
      templates: TEMPLATES,
      selectionStart: 0,
      selectionEnd: 0
    }
  },
  computed: {
    dialogVisible: {
      get() {
        return this.visible
      },
      set(value) {
        this.$emit('update:visible', value)
      }
    },
    normalizedFormula() {
      return this.formula.trim()
    },
    previewResult() {
      if (!this.normalizedFormula) {
        return { html: '', error: '' }
      }
      try {
        return {
          html: katex.renderToString(this.normalizedFormula, {
            throwOnError: true,
            displayMode: true,
            strict: 'ignore',
            trust: false
          }),
          error: ''
        }
      } catch (error) {
        return {
          html: '',
          error: error.message || '请检查 LaTeX 语法'
        }
      }
    },
    previewHtml() {
      return this.previewResult.html
    },
    previewError() {
      return this.previewResult.error
    },
    canInsert() {
      return !this.previewError
    }
  },
  methods: {
    handleOpen() {
      this.$nextTick(() => {
        this.setSelectionToEnd()
      })
    },
    closePanel() {
      this.$emit('update:visible', false)
    },
    rememberSelection() {
      const textarea = this.getTextarea()
      if (!textarea) return
      this.selectionStart = textarea.selectionStart
      this.selectionEnd = textarea.selectionEnd
    },
    getTextarea() {
      const input = this.$refs.latexInput
      return input && input.$refs && input.$refs.textarea
    },
    setFormula(value) {
      this.formula = value
      this.$nextTick(() => {
        this.setSelectionToEnd()
      })
    },
    setSelectionToEnd() {
      const textarea = this.getTextarea()
      if (!textarea) return
      this.selectionStart = this.formula.length
      this.selectionEnd = this.formula.length
      textarea.focus()
      textarea.setSelectionRange(this.selectionStart, this.selectionEnd)
    },
    insertFragment(fragment, cursorOffset = fragment.length) {
      const value = this.formula
      const start = Math.min(this.selectionStart, value.length)
      const end = Math.min(this.selectionEnd, value.length)
      const cursorPosition = start + cursorOffset

      this.formula = value.slice(0, start) + fragment + value.slice(end)
      this.$nextTick(() => {
        const textarea = this.getTextarea()
        if (!textarea) return
        this.selectionStart = cursorPosition
        this.selectionEnd = cursorPosition
        textarea.focus()
        textarea.setSelectionRange(cursorPosition, cursorPosition)
      })
    },
    insertToken(token) {
      this.insertFragment(token)
    },
    insertExpression(expression) {
      const value = this.formula
      const start = Math.min(this.selectionStart, value.length)
      const end = Math.min(this.selectionEnd, value.length)
      const selectedText = value.slice(start, end)
      const fragment = expression.token.replace('{}{}', `{${selectedText}}{}`)
      const cursorOffset = selectedText
        ? fragment.length - 1
        : expression.cursorOffset
      this.insertFragment(fragment, cursorOffset)
    },
    useTemplate(item) {
      this.setFormula(item.latex)
    },
    reset() {
      this.formula = ''
      this.selectionStart = 0
      this.selectionEnd = 0
    }
  }
}
</script>

<style lang="scss">
.formula-panel-dialog {
  max-width: calc(100vw - 32px);
  border-radius: 10px;
  background: #fffdf8;
  box-shadow: 0 24px 72px rgba(47, 58, 54, 0.22);

  .el-dialog__header {
    padding: 20px 24px 14px;
    border-bottom: 1px solid rgba(74, 124, 116, 0.12);
  }

  .el-dialog__title {
    color: $gk-text-main;
    font-family: $blog-font-wenkai;
    font-size: 21px;
    font-weight: 700;
    letter-spacing: 0;
  }

  .el-dialog__headerbtn {
    top: 20px;
    right: 20px;
  }

  .el-dialog__headerbtn .el-dialog__close {
    color: $gk-text-soft;
  }

  .el-dialog__body {
    padding: 20px 24px 12px;
    color: $gk-text-main;
  }

  .el-dialog__footer {
    padding: 14px 24px 20px;
    border-top: 1px solid rgba(74, 124, 116, 0.1);
  }

  .el-input__inner,
  .el-textarea__inner {
    border-color: rgba(74, 124, 116, 0.2);
    border-radius: 7px;
    background: #fffefa;
    color: $gk-text-main;
  }

  .el-input__inner:focus,
  .el-textarea__inner:focus {
    border-color: $gk-accent-blue;
  }

  .el-button {
    border-radius: 7px;
  }

  .el-button--primary {
    border-color: $gk-accent-blue;
    background: $gk-accent-blue;
  }

  .el-button--primary:hover,
  .el-button--primary:focus {
    border-color: #3f6b65;
    background: #3f6b65;
  }
}

.formula-panel {
  box-sizing: border-box;
  max-height: min(68vh, 680px);
  overflow-y: auto;
  padding-right: 3px;
}

.formula-panel__section {
  margin-bottom: 18px;
}

.formula-panel__heading {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 9px;
  color: $gk-text-main;
  font-size: 14px;
  font-weight: 700;

  small {
    color: $gk-text-soft;
    font-size: 12px;
    font-weight: 400;
  }
}

.formula-panel__symbols {
  display: grid;
  grid-template-columns: repeat(14, minmax(36px, 1fr));
  gap: 6px;
}

.formula-panel__symbol {
  min-width: 36px;
  height: 34px;
  padding: 0 4px;
  border: 1px solid rgba(74, 124, 116, 0.18);
  border-radius: 6px;
  background: #f8f7f1;
  color: $gk-text-main;
  font-family: $blog-font-mono;
  font-size: 15px;
  cursor: pointer;
  transition: all 0.18s ease;

  &:hover {
    border-color: rgba(74, 124, 116, 0.42);
    background: rgba(74, 124, 116, 0.09);
    color: $gk-accent-blue;
  }
}

.formula-panel__expressions {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.formula-panel__expression {
  display: inline-flex;
  min-width: 86px;
  height: 34px;
  align-items: center;
  justify-content: center;
  gap: 9px;
  padding: 0 12px;
  border: 1px solid rgba(74, 124, 116, 0.18);
  border-radius: 6px;
  background: #f8f7f1;
  color: $gk-text-main;
  font-family: inherit;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.18s ease;

  &:hover {
    border-color: rgba(74, 124, 116, 0.42);
    background: rgba(74, 124, 116, 0.09);
    color: $gk-accent-blue;
  }
}

.formula-panel__fraction-mark {
  display: inline-flex;
  min-width: 20px;
  flex-direction: column;
  color: $gk-accent-blue;
  font-family: $blog-font-mono;
  font-size: 11px;
  line-height: 1.1;
  text-align: center;

  span + span {
    border-top: 1px solid rgba(74, 124, 116, 0.5);
  }
}

.formula-panel__templates {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
}

.formula-panel__template {
  min-height: 62px;
  padding: 9px 11px;
  border: 1px solid rgba(74, 124, 116, 0.16);
  border-radius: 7px;
  background: #fbfaf5;
  color: $gk-text-main;
  text-align: left;
  cursor: pointer;
  transition: all 0.18s ease;

  span,
  small {
    display: block;
  }

  span {
    margin-bottom: 4px;
    font-size: 14px;
    font-weight: 700;
  }

  small {
    color: $gk-text-soft;
    font-size: 12px;
    line-height: 1.45;
  }

  &:hover,
  &.is-active {
    border-color: rgba(74, 124, 116, 0.45);
    background: rgba(74, 124, 116, 0.08);
  }

  &.is-active span {
    color: $gk-accent-blue;
  }
}

.formula-panel__workspace {
  display: grid;
  grid-template-columns: minmax(0, 1.12fr) minmax(250px, 0.88fr);
  gap: 14px;
}

.formula-panel__editor .el-textarea__inner {
  min-height: 156px !important;
  padding: 12px 14px;
  font-family: $blog-font-mono;
  font-size: 13px;
  line-height: 1.7;
}

.formula-panel__preview-box {
  display: flex;
  align-items: center;
  justify-content: center;
  box-sizing: border-box;
  min-height: 156px;
  padding: 18px;
  overflow: auto;
  border: 1px dashed rgba(74, 124, 116, 0.24);
  border-radius: 7px;
  background: #fbfaf5;
}

.formula-panel__preview-content {
  max-width: 100%;
  color: $gk-text-main;
  font-size: 18px;
  overflow-x: auto;

  .katex {
    font-size: 1.08em;
  }

  .katex .cjk_fallback {
    font-size: 0.82em;
  }
}

.formula-panel__preview-empty {
  color: #9aa49f;
  font-size: 13px;
}

.formula-panel__preview-error {
  max-height: 118px;
  overflow-y: auto;
  color: #a5523c;
  font-size: 12px;
  line-height: 1.6;
  text-align: left;

  strong,
  span {
    display: block;
  }

  strong {
    margin-bottom: 4px;
    font-size: 13px;
  }

  span {
    word-break: break-word;
  }
}

.formula-panel__footer {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px;

  .el-button + .el-button {
    margin-left: 0;
  }
}

@media (max-width: 720px) {
  .formula-panel-dialog {
    margin-top: 4vh !important;
  }

  .formula-panel__symbols {
    grid-template-columns: repeat(7, minmax(36px, 1fr));
  }

  .formula-panel__templates {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .formula-panel__workspace {
    grid-template-columns: 1fr;
  }
}
</style>
