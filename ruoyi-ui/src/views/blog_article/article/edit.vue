<template>
  <div class="article-edit-page">
    <!-- 顶部工具条 -->
    <header class="ae-header">
      <span class="ae-back" @click="goBack"><i class="el-icon-arrow-left"></i> 返回列表</span>
      <el-input
        v-model="form.title"
        class="ae-title"
        maxlength="20"
        show-word-limit
        placeholder="请输入文章标题"
      />
      <el-radio-group v-model="form.status" size="small" class="ae-status">
        <el-radio-button label="0">发布</el-radio-button>
        <el-radio-button label="1">草稿</el-radio-button>
      </el-radio-group>
      <el-button size="small" type="text" @click="metaOpen = !metaOpen">
        <i class="el-icon-tickets"></i> 文章信息 {{ metaOpen ? '▲' : '▼' }}
      </el-button>
      <el-button size="small" type="primary" :loading="saving" @click="save">保存</el-button>
    </header>

    <!-- 文章信息（默认折叠，把纵向空间留给正文） -->
    <section v-show="metaOpen" class="ae-meta">
      <div class="ae-meta-item ae-meta-wide">
        <label>摘要</label>
        <el-input
          v-model="form.summary"
          type="textarea"
          :rows="3"
          maxlength="500"
          show-word-limit
          placeholder="用于列表卡片展示，建议 1-2 句话"
        />
      </div>
      <div class="ae-meta-item">
        <label>分类</label>
        <el-select v-model="form.categoryId" filterable clearable placeholder="请选择分类">
          <el-option v-for="c in categoryList" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
      </div>
      <div class="ae-meta-item">
        <label>标签</label>
        <el-select v-model="form.tagIds" multiple filterable clearable placeholder="请选择标签">
          <el-option v-for="t in tagList" :key="t.id" :label="t.name" :value="t.id" />
        </el-select>
      </div>
      <div class="ae-meta-item">
        <label>封面</label>
        <image-upload v-model="form.cover" :limit="1" />
      </div>
    </section>

    <!-- 正文：吃掉剩余高度（md-editor 的 height 铺满父级） -->
    <div v-loading="loading" class="ae-body">
      <md-editor v-model="form.content" height="100%" />
    </div>
  </div>
</template>

<script>
import { getArticleForEdit, addArticle, updateArticle } from '@/api/blog_article/article'
import { listAllTag } from '@/api/blog_article/tag'
import { listCategory } from '@/api/blog_article/category'
import { checkPermi } from '@/utils/permission'
import MdEditor from '@/components/MdEditor'

export default {
  name: 'BlogArticleEdit',
  components: { MdEditor },
  data() {
    return {
      form: this.emptyForm(),
      categoryList: [],
      tagList: [],
      loading: false,
      saving: false,
      metaOpen: false
    }
  },
  created() {
    // 本页是静态路由，路由层不做权限校验，需页面自查
    const id = this.$route.params.id
    const requiredPermission = id ? 'blog_article:article:edit' : 'blog_article:article:add'
    if (!checkPermi([requiredPermission])) {
      this.$modal.msgError(id ? '没有编辑文章的权限' : '没有新增文章的权限')
      this.goBack()
      return
    }
    this.loadLists()
    if (id) {
      this.loadArticle(id)
    } else {
      this.initNew()
    }
  },
  methods: {
    emptyForm() {
      return {
        id: null,
        title: '',
        summary: '',
        content: '',
        cover: '',
        tagIds: [],
        categoryId: null,
        userId: null,
        status: '0',
        viewCount: 0,
        likeCount: 0,
        commentCount: 0
      }
    },

    // 分类（递归拍平）/ 标签下拉数据
    loadLists() {
      listAllTag().then(res => {
        this.tagList = res.data || []
      }).catch(() => {})
      listCategory().then(res => {
        const flat = []
        const flatten = nodes => {
          (nodes || []).forEach(n => {
            flat.push(n)
            if (n.children) flatten(n.children)
          })
        }
        flatten(res.data || [])
        this.categoryList = flat
      }).catch(() => {})
    },

    // 新增：标题等留空，作者取当前登录用户；状态跟随入口（从草稿箱进来默认就是草稿）
    initNew() {
      this.form = this.emptyForm()
      this.form.userId = this.$store.state.user.id || this.$store.state.user.userId
      this.form.status = this.$route.query.status === '1' ? '1' : '0'
      const categoryId = Number(this.$route.query.categoryId)
      this.form.categoryId = Number.isFinite(categoryId) && categoryId > 0 ? categoryId : null
    },

    // 编辑：读取单篇（该接口不加浏览量，且能看到草稿）
    async loadArticle(id) {
      this.loading = true
      try {
        const res = await getArticleForEdit(id)
        if (res.code === 200 && res.data) {
          this.form = { ...this.emptyForm(), ...res.data }
          this.form.tagIds = (res.data.tags || []).map(t => t.id)
        } else {
          this.$modal.msgError(res.msg || '文章不存在')
          this.goBack()
        }
      } catch (e) {
        this.$modal.msgError('加载文章失败')
      } finally {
        this.loading = false
      }
    },

    async save() {
      if (!this.form.title || !this.form.title.trim()) {
        this.$modal.msgWarning('请填写文章标题')
        return
      }
      if (!this.form.content || this.form.content.trim().length < 10) {
        this.$modal.msgWarning('文章内容不能少于 10 个字符')
        return
      }
      this.saving = true
      try {
        if (this.form.id) {
          const res = await updateArticle(this.form)
          if (res.code === 200) {
            this.$modal.msgSuccess('已保存')
            this.notifyOpener()
          } else {
            this.$modal.msgError(res.msg || '保存失败')
          }
        } else {
          const res = await addArticle(this.form)
          if (res.code === 200) {
            // 切到「编辑该篇」状态，避免再次保存时又新建一篇
            if (res.id) {
              this.form.id = res.id
              this.$router.replace({
                path: '/blog_manage/article-edit/' + res.id,
                query: this.form.categoryId ? { categoryId: this.form.categoryId } : {}
              })
            }
            this.$modal.msgSuccess('已新增，可继续编辑')
            this.notifyOpener()
          } else {
            this.$modal.msgError(res.msg || '新增失败')
          }
        }
      } catch (e) {
        this.$modal.msgError('保存失败')
      } finally {
        this.saving = false
      }
    },

    // 通知从列表页打开本窗口的父页面刷新（保存后列表即时可见）
    notifyOpener() {
      if (window.opener && !window.opener.closed) {
        try {
          window.opener.postMessage({ type: 'blog-article-saved' }, window.location.origin)
        } catch (e) {
          // 跨源时忽略
        }
      }
    },

    // window.open 打开的窗口允许脚本自关；直接输 URL 进来的退回列表路由
    goBack() {
      if (window.opener && !window.opener.closed) {
        window.close()
        return
      }
      // 回到与当前状态一致的列表：草稿回草稿箱，已发布回文章管理
      this.$router.push(this.form.status === '1' ? '/blog_manage/draft' : '/blog_manage/article')
    }
  }
}
</script>

<style lang="scss" scoped>
// 整页无滚动条，只有编辑器内部滚动
.article-edit-page {
  height: 100vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  background: #fff;
  color: #2b2b2f;
}

.ae-header {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 16px;
  border-bottom: 1px solid #e8e8e8;
  background: #fff;
}

.ae-back {
  flex-shrink: 0;
  font-size: 14px;
  color: #606266;
  cursor: pointer;
  white-space: nowrap;
  &:hover { color: #409eff; }
}

.ae-title {
  flex: 1 1 auto;
  min-width: 0;
  ::v-deep .el-input__inner { font-size: 16px; font-weight: 600; }
}

.ae-status { flex-shrink: 0; }

.ae-meta {
  flex-shrink: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  padding: 14px 16px;
  border-bottom: 1px solid #e8e8e8;
  background: #fafafa;
}

.ae-meta-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;

  label {
    flex-shrink: 0;
    width: 36px;
    padding-top: 8px;
    font-size: 13px;
    color: #606266;
  }

  ::v-deep .el-select { width: 220px; }
}

.ae-meta-wide { flex: 1 1 100%; }

.ae-body {
  flex: 1;
  min-height: 0;
}
</style>
