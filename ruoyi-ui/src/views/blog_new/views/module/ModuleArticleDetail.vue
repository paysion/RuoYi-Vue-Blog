<template>
  <div class="module-article-detail-page">
    <div v-loading="loading" class="detail-inner">
      <div class="detail-toolbar">
        <span class="back-link" @click="goBack"><i class="el-icon-arrow-left"></i> 返回列表</span>
        <el-button
          v-if="canEditArticle"
          class="edit-article-btn"
          size="small"
          icon="el-icon-edit"
          @click="openEditor">
          编辑文章
        </el-button>
      </div>

      <div v-if="article" class="reader-card">
        <h1 class="reader-title">{{ article.title }}</h1>
        <div class="reader-meta">
          <span class="meta-tag">👤 {{ article.authorName || '匿名' }}</span>
          <span class="meta-tag green">🕐 {{ (article.createTime || '').slice(0, 10) }}</span>
          <span class="meta-tag">👁 {{ article.viewCount || 0 }}</span>
          <span class="meta-tag">★ {{ article.likeCount || 0 }}</span>
        </div>
        <div class="reader-content markdown-body" v-html="renderedContent"></div>
      </div>

      <div v-else-if="!loading" class="empty-state">
        <i class="el-icon-document empty-icon"></i>
        <div class="empty-title">文章不存在或已删除</div>
        <div class="empty-tip">可点击上方「返回列表」重新选择</div>
      </div>
    </div>
  </div>
</template>

<script>
import DOMPurify from 'dompurify'
import { getArticle } from '@/api/blog_article/article'
import { marked } from '@/utils/markdown'
import { checkPermi } from '@/utils/permission'
import 'github-markdown-css/github-markdown.css'

export default {
  name: 'ModuleArticleDetail',
  props: {
    subject: {
      type: String,
      required: true
    },
    articleId: {
      type: [String, Number],
      required: true
    }
  },
  data() {
    return {
      article: null,
      loading: false
    }
  },
  computed: {
    detailKey() {
      return `${this.subject}:${this.articleId}`
    },
    // markdown 渲染后再净化一层，防注入
    renderedContent() {
      if (!this.article || !this.article.content) return ''
      return DOMPurify.sanitize(marked(this.article.content))
    },
    canEditArticle() {
      if (!this.article || !checkPermi(['blog_article:article:edit'])) {
        return false
      }
      const roles = this.$store.getters.roles || []
      if (roles.includes('admin') || roles.includes('editor')) {
        return true
      }
      const userId = this.$store.state.user.id
      return this.article.userId != null && String(this.article.userId) === String(userId)
    }
  },
  watch: {
    detailKey() { this.load() }
  },
  created() {
    this.load()
  },
  mounted() {
    window.addEventListener('message', this.onChildMessage)
  },
  beforeDestroy() {
    window.removeEventListener('message', this.onChildMessage)
  },
  methods: {
    async load() {
      if (!this.articleId) return
      this.loading = true
      this.article = null
      try {
        const res = await getArticle(this.articleId)
        this.article = res.data || null
      } catch (e) {
        console.error('加载文章详情失败:', e)
        this.article = null
      } finally {
        this.loading = false
      }
    },
    // 返回对应科目的模块知识列表
    goBack() {
      this.$router.push({
        name: this.subject === 'shenlun' ? 'ShenlunModuleList' : 'XingceModuleList'
      })
    },
    openEditor() {
      const params = new URLSearchParams({ subject: this.subject })
      if (this.article.categoryId) {
        params.set('categoryId', this.article.categoryId)
      }
      window.open('/blog_manage/article-edit/' + this.article.id + '?' + params.toString(), '_blank')
    },
    onChildMessage(e) {
      if (e.origin !== window.location.origin) return
      if (e.data && e.data.type === 'blog-article-saved') {
        this.load()
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.module-article-detail-page {
  min-height: 100vh;
  background: #F5F5F7;
  padding: 24px 24px 80px; // 顶栏已隐藏，无需为固定导航让位
}

.detail-inner {
  max-width: 860px;
  margin: 0 auto;
  min-height: 200px;
}

.detail-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.detail-toolbar ::v-deep .edit-article-btn {
  height: 34px;
  padding: 0 15px;
  border: 1px solid rgba(74, 124, 116, 0.28);
  border-radius: 8px;
  color: $gk-accent-blue;
  background: rgba(246, 244, 236, 0.86);
  box-shadow: 0 3px 12px rgba(60, 80, 72, 0.08);
  transition: all 0.18s ease;

  &:hover,
  &:focus {
    color: #fff;
    border-color: $gk-accent-blue;
    background: $gk-accent-blue;
    box-shadow: 0 6px 18px rgba(74, 124, 116, 0.2);
  }
}

.back-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #86868b;
  font-size: 14px;
  cursor: pointer;
  transition: color 0.2s ease;
  &:hover { color: $gk-accent-blue; }
}

.reader-card {
  padding: 32px 40px 40px;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(14px);
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 16px;
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.06);
}

.reader-title {
  margin: 0 0 14px;
  font-size: 26px;
  font-weight: 600;
  line-height: 1.5;
  color: #2b2b2f;
  font-family: 'LXGW WenKai', 'STKaiti', 'KaiTi', serif;
}

.reader-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  padding-bottom: 20px;
  margin-bottom: 24px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
}

.meta-tag {
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 999px;
  background: rgba(79, 110, 242, 0.08);
  color: #4f6ef2;

  &.green { background: rgba(52, 168, 83, 0.10); color: #2f9e52; }
}

// 正文：github-markdown-css 负责基础排版，这里按页面主题收口配色与字体
// 嵌套在 .reader-card 下以提高优先级，压过 .markdown-body 的默认样式
.reader-card .reader-content {
  font-size: 15px;
  line-height: 1.9;
  color: #2b2b2f;
  background: transparent;
  font-family: 'LXGW WenKai', 'STKaiti', 'KaiTi', serif;

  ::v-deep h1, ::v-deep h2, ::v-deep h3, ::v-deep h4 { color: #2b2b2f; font-family: inherit; }
  ::v-deep h1 { font-size: 1.6em; border-bottom: 1px solid rgba(0, 0, 0, 0.08); padding-bottom: 0.3em; }
  ::v-deep h2 { font-size: 1.35em; border-bottom: 1px solid rgba(0, 0, 0, 0.06); padding-bottom: 0.3em; }
  ::v-deep p { margin: 0 0 14px; }
  ::v-deep ul, ::v-deep ol { padding-left: 20px; margin: 0 0 14px; li { margin-bottom: 6px; } }
  ::v-deep img { max-width: 100%; height: auto; border-radius: 8px; }
  ::v-deep pre { background: #f6f8fa; border-radius: 10px; padding: 16px 20px; }
  ::v-deep code { font-family: $blog-font-mono; }
  ::v-deep blockquote {
    border-left: 4px solid #4f6ef2;
    background: rgba(79, 110, 242, 0.05);
    color: #5a6560;
    padding: 10px 18px;
    border-radius: 0 8px 8px 0;
    margin: 0 0 14px;
  }
  ::v-deep a { color: #4f6ef2; }
  ::v-deep table { display: block; overflow-x: auto; }
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 80px 20px;
  color: #86868b;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 16px;

  .empty-icon { font-size: 52px; opacity: 0.5; }
  .empty-title { font-size: 16px; }
  .empty-tip { font-size: 13px; }
}

@media (max-width: 760px) {
  .module-article-detail-page { padding: 16px 12px 60px; }
  .reader-card { padding: 22px 18px 26px; }
  .reader-title { font-size: 21px; }
}
</style>
