<template>
  <div>
    <div class="user-info-head" @click="editCropper">
      <img :src="options.img" title="点击上传头像" class="img-circle img-lg" alt="用户头像" />
    </div>
    <el-dialog
      :title="title"
      v-model="open"
      width="800px"
      append-to-body
      @opened="modalOpened"
      @closed="closeDialog"
    >
      <el-row :gutter="24">
        <el-col :xs="24" :md="12">
          <div v-show="visible" ref="cropperStage" class="avatar-cropper-stage">
            <img ref="cropperImage" :src="options.img" alt="头像裁剪" />
          </div>
        </el-col>
        <el-col :xs="24" :md="12">
          <div class="avatar-upload-preview">
            <img :src="previewUrl" alt="头像预览" />
          </div>
        </el-col>
      </el-row>
      <br />
      <el-row :gutter="8">
        <el-col :lg="3" :sm="4" :xs="6">
          <el-upload
            ref="avatarUpload"
            action="#"
            accept="image/*"
            :auto-upload="false"
            :show-file-list="false"
            :on-change="handleFileChange"
          >
            <el-button size="small">
              选择
              <i class="el-icon-upload el-icon--right"></i>
            </el-button>
          </el-upload>
        </el-col>
        <el-col :lg="2" :sm="3" :xs="3" :offset="2">
          <el-button icon="el-icon-plus" size="small" @click="changeScale(0.1)"></el-button>
        </el-col>
        <el-col :lg="2" :sm="3" :xs="3">
          <el-button icon="el-icon-minus" size="small" @click="changeScale(-0.1)"></el-button>
        </el-col>
        <el-col :lg="2" :sm="3" :xs="3">
          <el-button icon="el-icon-refresh-left" size="small" @click="rotateLeft"></el-button>
        </el-col>
        <el-col :lg="2" :sm="3" :xs="3">
          <el-button icon="el-icon-refresh-right" size="small" @click="rotateRight"></el-button>
        </el-col>
        <el-col :lg="3" :sm="4" :xs="6" :offset="5">
          <el-button type="primary" size="small" :loading="uploading" @click="uploadImg">提 交</el-button>
        </el-col>
      </el-row>
    </el-dialog>
  </div>
</template>

<script>
import Cropper from "cropperjs"
import "cropperjs/dist/cropper.css"
import store from "@/stores/compat"
import { uploadAvatar } from "@shared/api/system/user"
import { resolveResourceUrl } from "@shared/utils/blogResource"
import { debounce } from '@shared/utils'

export default {
  name: "UserAvatar",
  data() {
    const avatar = store.getters.avatar || ""
    return {
      open: false,
      visible: false,
      uploading: false,
      title: "修改头像",
      options: {
        img: avatar,
        filename: "avatar.png"
      },
      previewUrl: avatar,
      cropper: null,
      resizeHandler: null,
      previewFrame: 0
    }
  },
  beforeUnmount() {
    this.cleanup()
  },
  methods: {
    editCropper() {
      const avatar = store.getters.avatar || ""
      this.options.img = avatar
      this.options.filename = "avatar.png"
      this.previewUrl = avatar
      this.open = true
    },
    modalOpened() {
      this.visible = true
      this.$nextTick(() => {
        this.initCropper()
      })
      if (!this.resizeHandler) {
        this.resizeHandler = debounce(() => {
          this.cropper?.resize()
        }, 100)
      }
      window.addEventListener("resize", this.resizeHandler)
    },
    initCropper() {
      const image = this.$refs.cropperImage
      if (!this.options.img || !image) return
      this.destroyCropper()
      this.cropper = new Cropper(image, {
        aspectRatio: 1,
        viewMode: 1,
        dragMode: "move",
        autoCropArea: 1,
        background: false,
        responsive: true,
        guides: false,
        center: true,
        highlight: false,
        ready: () => this.updatePreview(),
        crop: () => this.schedulePreview()
      })
    },
    destroyCropper() {
      if (this.cropper) {
        this.cropper.destroy()
        this.cropper = null
      }
      if (this.previewFrame) {
        cancelAnimationFrame(this.previewFrame)
        this.previewFrame = 0
      }
    },
    schedulePreview() {
      if (this.previewFrame) return
      this.previewFrame = requestAnimationFrame(() => {
        this.previewFrame = 0
        this.updatePreview()
      })
    },
    updatePreview() {
      if (!this.cropper) return
      const canvas = this.cropper.getCroppedCanvas({
        width: 200,
        height: 200,
        imageSmoothingEnabled: true,
        imageSmoothingQuality: "high"
      })
      if (canvas) {
        this.previewUrl = canvas.toDataURL("image/png")
      }
    },
    handleFileChange(uploadFile) {
      const file = uploadFile?.raw
      if (!file) return
      if (!file.type.startsWith("image/")) {
        this.$modal.msgError("文件格式错误，请上传图片类型,如：JPG，PNG后缀的文件。")
        this.$refs.avatarUpload?.clearFiles()
        return
      }
      if (file.size > 5 * 1024 * 1024) {
        this.$modal.msgError("头像大小不能超过 5MB")
        this.$refs.avatarUpload?.clearFiles()
        return
      }
      const reader = new FileReader()
      reader.onload = () => {
        const imageUrl = String(reader.result || "")
        if (!imageUrl) return
        this.options.img = imageUrl
        this.options.filename = `${file.name.replace(/\.[^.]+$/, "") || "avatar"}.png`
        this.$nextTick(() => {
          if (this.cropper) {
            this.cropper.replace(imageUrl).then(() => this.updatePreview())
          } else {
            this.initCropper()
          }
        })
      }
      reader.readAsDataURL(file)
    },
    rotateLeft() {
      this.cropper?.rotate(-90)
    },
    rotateRight() {
      this.cropper?.rotate(90)
    },
    changeScale(ratio) {
      this.cropper?.zoom(ratio)
    },
    uploadImg() {
      if (!this.cropper || this.uploading) return
      const canvas = this.cropper.getCroppedCanvas({
        width: 400,
        height: 400,
        imageSmoothingEnabled: true,
        imageSmoothingQuality: "high"
      })
      if (!canvas) {
        this.$modal.msgError("头像裁剪失败，请重新选择图片。")
        return
      }
      canvas.toBlob(async blob => {
        if (!blob) {
          this.$modal.msgError("头像处理失败，请稍后重试。")
          return
        }
        const formData = new FormData()
        formData.append("avatarfile", blob, this.options.filename || "avatar.png")
        this.uploading = true
        try {
          const response = await uploadAvatar(formData)
          if (!response?.imgUrl) {
            throw new Error(response?.msg || "头像上传失败")
          }
          const avatar = resolveResourceUrl(response.imgUrl)
          this.options.img = avatar
          this.previewUrl = avatar
          store.commit("SET_AVATAR", avatar)
          this.open = false
          this.$modal.msgSuccess("修改成功")
        } catch (error) {
          this.$modal.msgError(error?.message || "头像上传失败")
        } finally {
          this.uploading = false
        }
      }, "image/png")
    },
    closeDialog() {
      this.visible = false
      this.destroyCropper()
      const avatar = store.getters.avatar || ""
      this.options.img = avatar
      this.options.filename = "avatar.png"
      this.previewUrl = avatar
      this.$refs.avatarUpload?.clearFiles()
      if (this.resizeHandler) {
        window.removeEventListener("resize", this.resizeHandler)
        this.resizeHandler = null
      }
    },
    cleanup() {
      this.destroyCropper()
      if (this.resizeHandler) {
        window.removeEventListener("resize", this.resizeHandler)
        this.resizeHandler = null
      }
    }
  }
}
</script>

<style scoped lang="scss">
.user-info-head {
  position: relative;
  display: inline-block;
  height: 120px;
}

.user-info-head:hover:after {
  content: '+';
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  bottom: 0;
  color: #eee;
  background: rgba(0, 0, 0, 0.5);
  font-size: 24px;
  font-style: normal;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  cursor: pointer;
  line-height: 110px;
  border-radius: 50%;
}

.avatar-cropper-stage {
  width: 100%;
  height: 350px;
  overflow: hidden;
  background: #f5f7f6;
  border-radius: 8px;
}

.avatar-cropper-stage img {
  display: block;
  max-width: 100%;
}

.avatar-upload-preview {
  width: 200px;
  height: 200px;
  margin: 75px auto 0;
  overflow: hidden;
  border-radius: 50%;
  background: #f5f7f6;
  box-shadow: 0 8px 24px rgba(31, 45, 61, 0.14);
}

.avatar-upload-preview img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
</style>