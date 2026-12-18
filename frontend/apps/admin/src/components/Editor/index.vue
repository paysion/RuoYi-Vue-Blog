<template>
  <div>
    <input
      ref="imageInput"
      class="editor-image-input"
      type="file"
      accept="image/*"
      @change="handleImageSelection"
    />
    <div ref="editor" class="editor" :style="styles"></div>
  </div>
</template>

<script>
import axios from "axios"
import Quill from "quill"
import { ElMessage } from "element-plus"
import { getToken } from "@shared/utils/auth"
import { resolveResourceUrl } from "@shared/utils/blogResource"
import "quill/dist/quill.core.css"
import "quill/dist/quill.snow.css"
import "quill/dist/quill.bubble.css"

export default {
  name: "Editor",
  props: {
    modelValue: {
      type: String,
      default: undefined
    },
    value: {
      type: String,
      default: undefined
    },
    height: {
      type: Number,
      default: null
    },
    minHeight: {
      type: Number,
      default: null
    },
    readOnly: {
      type: Boolean,
      default: false
    },
    fileSize: {
      type: Number,
      default: 5
    },
    type: {
      type: String,
      default: "url"
    }
  },
  emits: ["update:modelValue", "input", "on-change", "on-text-change", "on-selection-change", "on-editor-change"],
  data() {
    return {
      uploadUrl: import.meta.env.VITE_BASE_API + "/common/upload",
      headers: {
        Authorization: "Bearer " + getToken()
      },
      Quill: null,
      currentValue: "",
      options: {
        theme: "snow",
        bounds: document.body,
        debug: "warn",
        modules: {
          toolbar: [
            ["bold", "italic", "underline", "strike"],
            ["blockquote", "code-block"],
            [{ list: "ordered" }, { list: "bullet" }],
            [{ indent: "-1" }, { indent: "+1" }],
            [{ size: ["small", false, "large", "huge"] }],
            [{ header: [1, 2, 3, 4, 5, 6, false] }],
            [{ color: [] }, { background: [] }],
            [{ align: [] }],
            ["clean"],
            ["link", "image", "video"]
          ]
        },
        placeholder: "请输入内容",
        readOnly: this.readOnly
      }
    }
  },
  computed: {
    sourceValue() {
      if (this.modelValue !== undefined) return this.modelValue
      return this.value === undefined ? "" : this.value
    },
    styles() {
      const style = {}
      if (this.minHeight) {
        style.minHeight = `${this.minHeight}px`
      }
      if (this.height) {
        style.height = `${this.height}px`
      }
      return style
    }
  },
  watch: {
    sourceValue: {
      handler(val) {
        this.syncValue(val)
      },
      immediate: true
    },
    readOnly(value) {
      if (this.Quill) {
        this.Quill.enable(!value)
      }
    }
  },
  mounted() {
    this.init()
  },
  beforeUnmount() {
    if (this.Quill) {
      this.Quill.root.removeEventListener("paste", this.handlePasteCapture, true)
    }
    this.Quill = null
  },
  methods: {
    syncValue(value) {
      const nextValue = value == null ? "" : String(value)
      if (nextValue === this.currentValue) return
      this.currentValue = nextValue
      if (this.Quill) {
        this.Quill.clipboard.dangerouslyPasteHTML(nextValue)
      }
    },
    init() {
      const editor = this.$refs.editor
      this.Quill = new Quill(editor, this.options)
      if (this.type === "url") {
        const toolbar = this.Quill.getModule("toolbar")
        toolbar.addHandler("image", value => {
          if (value) {
            this.$refs.imageInput?.click()
          } else {
            this.Quill?.format("image", false)
          }
        })
        this.Quill.root.addEventListener("paste", this.handlePasteCapture, true)
      }
      this.Quill.clipboard.dangerouslyPasteHTML(this.currentValue)
      this.Quill.on("text-change", (delta, oldDelta, source) => {
        const html = this.$refs.editor.children[0]?.innerHTML || ""
        const text = this.Quill.getText()
        const quill = this.Quill
        this.currentValue = html
        this.$emit("update:modelValue", html)
        this.$emit("input", html)
        this.$emit("on-change", { html, text, quill })
        this.$emit("on-text-change", delta, oldDelta, source)
      })
      this.Quill.on("selection-change", (range, oldRange, source) => {
        this.$emit("on-selection-change", range, oldRange, source)
      })
      this.Quill.on("editor-change", (eventName, ...args) => {
        this.$emit("on-editor-change", eventName, ...args)
      })
    },
    validateImage(file) {
      const allowedTypes = ["image/jpeg", "image/jpg", "image/png", "image/gif", "image/webp", "image/svg+xml"]
      if (!allowedTypes.includes(file.type)) {
        ElMessage.error("图片格式错误!")
        return false
      }
      if (this.fileSize && file.size / 1024 / 1024 >= this.fileSize) {
        ElMessage.error(`上传文件大小不能超过 ${this.fileSize} MB!`)
        return false
      }
      return true
    },
    handleImageSelection(event) {
      const file = event.target.files?.[0]
      event.target.value = ""
      if (file) {
        this.insertImage(file)
      }
    },
    handleUploadSuccess(response) {
      if (response?.code !== 200) {
        ElMessage.error(response?.msg || "图片插入失败")
        return
      }
      const fileUrl = response.fileName || response.url
      if (!fileUrl || !this.Quill) {
        ElMessage.error("图片插入失败")
        return
      }
      const selection = this.Quill.getSelection(true)
      const index = selection?.index ?? this.Quill.getLength()
      this.Quill.insertEmbed(index, "image", resolveResourceUrl(fileUrl))
      this.Quill.setSelection(index + 1, 0)
    },
    handlePasteCapture(event) {
      const clipboard = event.clipboardData || window.clipboardData
      if (!clipboard?.items) return
      for (const item of clipboard.items) {
        if (item.type.startsWith("image/")) {
          event.preventDefault()
          const file = item.getAsFile()
          if (file) this.insertImage(file)
        }
      }
    },
    insertImage(file) {
      if (!this.validateImage(file)) return
      const formData = new FormData()
      formData.append("file", file)
      axios.post(this.uploadUrl, formData, {
        headers: {
          "Content-Type": "multipart/form-data",
          Authorization: this.headers.Authorization
        }
      }).then(response => {
        this.handleUploadSuccess(response.data)
      }).catch(() => {
        ElMessage.error("图片上传失败")
      })
    }
  }
}
</script>
<style>
.editor-image-input {
  display: none;
}

.editor, .ql-toolbar {
  white-space: pre-wrap !important;
  line-height: normal !important;
}
.quill-img {
  display: none;
}
.ql-snow .ql-tooltip[data-mode="link"]::before {
  content: "请输入链接地址:";
}
.ql-snow .ql-tooltip.ql-editing a.ql-action::after {
  border-right: 0px;
  content: "保存";
  padding-right: 0px;
}
.ql-snow .ql-tooltip[data-mode="video"]::before {
  content: "请输入视频地址:";
}
.ql-snow .ql-picker.ql-size .ql-picker-label::before,
.ql-snow .ql-picker.ql-size .ql-picker-item::before {
  content: "14px";
}
.ql-snow .ql-picker.ql-size .ql-picker-label[data-value="small"]::before,
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value="small"]::before {
  content: "10px";
}
.ql-snow .ql-picker.ql-size .ql-picker-label[data-value="large"]::before,
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value="large"]::before {
  content: "18px";
}
.ql-snow .ql-picker.ql-size .ql-picker-label[data-value="huge"]::before,
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value="huge"]::before {
  content: "32px";
}
.ql-snow .ql-picker.ql-header .ql-picker-label::before,
.ql-snow .ql-picker.ql-header .ql-picker-item::before {
  content: "文本";
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="1"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="1"]::before {
  content: "标题1";
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="2"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="2"]::before {
  content: "标题2";
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="3"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="3"]::before {
  content: "标题3";
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="4"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="4"]::before {
  content: "标题4";
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="5"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="5"]::before {
  content: "标题5";
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value="6"]::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value="6"]::before {
  content: "标题6";
}
.ql-snow .ql-picker.ql-font .ql-picker-label::before,
.ql-snow .ql-picker.ql-font .ql-picker-item::before {
  content: "标准字体";
}
.ql-snow .ql-picker.ql-font .ql-picker-label[data-value="serif"]::before,
.ql-snow .ql-picker.ql-font .ql-picker-item[data-value="serif"]::before {
  content: "衬线字体";
}
.ql-snow .ql-picker.ql-font .ql-picker-label[data-value="monospace"]::before,
.ql-snow .ql-picker.ql-font .ql-picker-item[data-value="monospace"]::before {
  content: "等宽字体";
}
</style>
