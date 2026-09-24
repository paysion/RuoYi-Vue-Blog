<template>
  <div class="md-editor" :class="{ 'md-editor-fill': height }" :style="rootStyle">
    <!-- 工具栏 -->
    <div class="md-toolbar">
      <el-button-group>
        <el-button size="small" @click="insert('**', '**')" title="加粗 (Ctrl+B)">B</el-button>
        <el-button size="small" @click="insert('*', '*')" title="斜体 (Ctrl+I)"><i>I</i></el-button>
        <el-button size="small" @click="insert('~~', '~~')" title="删除线"><s>S</s></el-button>
        <el-button size="small" @click="insert('`', '`')" title="行内代码"><i class="el-icon-edit-outline"></i></el-button>
      </el-button-group>

      <el-button-group>
        <el-button size="small" @click="insertLineStart('# ')" title="一级标题">H1</el-button>
        <el-button size="small" @click="insertLineStart('## ')" title="二级标题">H2</el-button>
        <el-button size="small" @click="insertLineStart('### ')" title="三级标题">H3</el-button>
      </el-button-group>

      <el-button-group>
        <el-button size="small" @click="insert('```\n', '\n```')" title="代码块"><i class="el-icon-document"></i></el-button>
        <el-button size="small" @click="insertLineStart('> ')" title="引用"><i class="el-icon-chat-dot-round"></i></el-button>
        <el-button size="small" @click="insertLineStart('- ')" title="无序列表"><i class="el-icon-menu"></i></el-button>
        <el-button size="small" @click="insertLineStart('1. ')" title="有序列表"><i class="el-icon-tickets"></i></el-button>
      </el-button-group>

      <el-button-group>
        <el-button size="small" @click="insertLink" title="插入链接"><i class="el-icon-link"></i></el-button>
        <el-button size="small" @click="insertImage" title="插入图片"><i class="el-icon-picture-outline"></i></el-button>
      </el-button-group>

      <el-button size="small" @click="togglePreview" class="md-btn-preview">
        <i :class="showPreview ? 'el-icon-edit' : 'el-icon-view'"></i>
        {{ showPreview ? '编辑' : '预览' }}
      </el-button>
    </div>

    <!-- 编辑区 -->
    <div class="md-editor-body" :class="{ 'md-split': showPreview }">
      <el-input
        ref="textarea"
        v-model="content"
        type="textarea"
        :rows="rows"
        :placeholder="placeholder"
        :readonly="readonly"
        class="md-textarea"
        @keydown.tab.native.prevent="insert('  ')"
      />

      <!-- 实时预览 -->
      <div v-if="showPreview" class="md-preview markdown-body" v-html="renderedHtml"></div>
    </div>
  </div>
</template>

<script>
import MarkdownIt from 'markdown-it'

const md = new MarkdownIt({ html: true, linkify: true, breaks: true })

export default {
  name: 'MdEditor',
  props: {
    value: { type: String, default: '' },
    minHeight: { type: Number, default: 560 },
    // 传了 height（如 '100%'）则铺满父级 flex 容器，忽略 minHeight；用于整页编辑器
    height: { type: String, default: '' },
    rows: { type: Number, default: 12 },
    placeholder: { type: String, default: '在此编写 Markdown 内容...' },
    readonly: { type: Boolean, default: false }
  },
  data() {
    return {
      content: this.value,
      showPreview: false
    }
  },
  computed: {
    rootStyle() {
      // minHeight 是 Number（会被拼成 px），无法表达 100%/calc，故铺满模式改走 height
      return this.height ? { height: this.height } : { minHeight: this.minHeight + 'px' }
    },
    renderedHtml() {
      // 仅预览打开时才渲染，避免每次按键都跑一遍 markdown（长文明显卡顿）
      return this.showPreview && this.content ? md.render(this.content) : ''
    }
  },
  watch: {
    value(val) {
      if (val !== this.content) this.content = val
    },
    content(val) {
      this.$emit('input', val)
    }
  },
  methods: {
    getTextarea() {
      return this.$refs.textarea?.$refs?.textarea || this.$refs.textarea?.$el?.querySelector('textarea')
    },
    insert(prefix, suffix) {
      const el = this.getTextarea()
      if (!el) return
      const start = el.selectionStart
      const end = el.selectionEnd
      const text = el.value
      const selected = text.substring(start, end)
      const replacement = prefix + selected + suffix
      this.content = text.substring(0, start) + replacement + text.substring(end)
      this.$nextTick(() => {
        el.focus()
        el.setSelectionRange(start + prefix.length, start + replacement.length)
      })
    },
    insertLineStart(prefix) {
      const el = this.getTextarea()
      if (!el) return
      const start = el.selectionStart
      const text = el.value
      // 在当前光标所在行的开头插入
      const lineStart = text.lastIndexOf('\n', start - 1) + 1
      this.content = text.substring(0, lineStart) + prefix + text.substring(lineStart)
      this.$nextTick(() => {
        el.focus()
        const pos = lineStart + prefix.length
        el.setSelectionRange(pos, pos)
      })
    },
    insertLink() {
      const el = this.getTextarea()
      if (!el) return
      const start = el.selectionStart
      const end = el.selectionEnd
      const selected = el.value.substring(start, end) || 'link text'
      const replacement = `[${selected}](url)`
      this.content = el.value.substring(0, start) + replacement + el.value.substring(end)
      this.$nextTick(() => {
        el.focus()
        el.setSelectionRange(start + replacement.length - 4, start + replacement.length - 1)
      })
    },
    insertImage() {
      const el = this.getTextarea()
      if (!el) return
      const start = el.selectionStart
      const end = el.selectionEnd
      const selected = el.value.substring(start, end) || 'image'
      const replacement = `![${selected}](url)`
      this.content = el.value.substring(0, start) + replacement + el.value.substring(end)
      this.$nextTick(() => {
        el.focus()
        el.setSelectionRange(start + replacement.length - 4, start + replacement.length - 1)
      })
    },
    togglePreview() {
      this.showPreview = !this.showPreview
    }
  }
}
</script>

<style lang="scss">
.md-editor {
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

// 铺满模式（整页编辑器）：去掉自带边框与圆角，交给页面自己的框架
.md-editor-fill {
  border: none;
  border-radius: 0;
}

.md-toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
  padding: 6px 10px;
  background: #fafafa;
  border-bottom: 1px solid #e8e8e8;
  flex-shrink: 0;

  .el-button-group {
    margin-right: 4px;
    .el-button {
      border-radius: 3px;
      min-width: 32px;
      padding: 5px 8px;
    }
  }

  .md-btn-preview {
    margin-left: auto;
  }
}

.md-editor-body {
  flex: 1;
  display: flex;
  overflow: hidden;
}

.md-textarea {
  flex: 1;
  display: flex;

  // Element UI textarea 结构: .el-textarea > .el-textarea__inner
  // 让整条链都 flex 撑满
  ::v-deep .el-textarea {
    flex: 1;
    display: flex;
    height: 100%;
  }

  ::v-deep .el-textarea__inner {
    flex: 1;
    border: none;
    border-radius: 0;
    resize: none;
    font-family: 'JetBrains Mono', 'Fira Code', 'Consolas', monospace;
    font-size: 14px;
    line-height: 1.7;
  }
}

// 分屏模式：编辑器 + 预览并排
.md-split {
  .md-textarea {
    border-right: 1px solid #e8e8e8;
  }

  .md-preview {
    flex: 1;
    overflow-y: auto;
    padding: 12px 16px;
    background: #fff;
  }
}
</style>
