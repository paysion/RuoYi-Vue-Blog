<template>
  <div class="blog-article">
    <!-- ==================== Hero 封面背景 ==================== -->
    <section class="hero-section" :style="{ backgroundImage: `url(${coverUrl})` }">
      <div class="hero-overlay"></div>
      <div class="hero-content">
        <h1 class="hero-title">{{ article.title || '文章标题' }}</h1>
        <div class="hero-meta">
          <span><i class="el-icon-view"></i> {{ article.viewCount || 0 }} 阅读</span>
          <span class="meta-sep">·</span>
          <span><i class="el-icon-date"></i> {{ formatDate(article.createTime) }}</span>
          <span class="meta-sep">·</span>
          <span><i class="el-icon-chat-dot-round"></i> {{ comments.length }} 评论</span>
        </div>
      </div>
    </section>

    <!-- 波浪分割线 -->
    <div class="wave-divider">
      <svg viewBox="0 0 1440 100" preserveAspectRatio="none">
        <path d="M0,40 C240,100 480,0 720,40 C960,80 1200,0 1440,40 L1440,100 L0,100 Z" fill="#F5F5F7" />
      </svg>
    </div>

    <!-- ==================== 主体内容区 ==================== -->
    <main class="main-content-area">
      <div class="content-wrapper">
        <!-- 左栏 -->
        <div class="left-column">
          <div class="breadcrumb">
            <span @click="$router.push('/blog/home')">首页</span>
            <i class="el-icon-arrow-right"></i>
            <span>{{ article.categoryName || '文章' }}</span>
            <i class="el-icon-arrow-right"></i>
            <span class="current">正文</span>
          </div>

          <div class="article-body">
            <div v-if="article.content" class="content markdown-body" v-html="renderedContent"></div>
            <el-empty v-else description="暂无内容" />
          </div>

          <!-- 1. 文章标签 -->
          <div class="article-tags">
            <span v-for="tag in article.tags" :key="tag.id" class="tag">{{ tag.name }}</span>
            <span v-if="!article.tags || article.tags.length === 0" class="tag">未分类</span>
          </div>

          <!-- 2. 版权声明 -->
          <div class="copyright-box">
            <div class="copyright-item">
              <i class="el-icon-warning-outline"></i>
              <strong>版权声明：</strong>本文为博主原创文章，遵循 CC 4.0 BY-SA 版权协议，转载请附上原文出处链接和本声明。
            </div>
            <div class="copyright-item">
              <i class="el-icon-user"></i>
              <strong>本文作者：</strong>{{ article.authorName || '云烟' }}
            </div>
            <div class="copyright-item">
              <i class="el-icon-link"></i>
              <strong>本文链接：</strong><a :href="currentUrl" target="_blank">{{ currentUrl }}</a>
            </div>
            <div class="copyright-item">
              <i class="el-icon-date"></i>
              <strong>发布时间：</strong>{{ formatDate(article.createTime) }}
            </div>
          </div>

          <!-- 3. 点赞按钮 -->
          <div class="like-section">
            <div class="like-btn" :class="{ liked: hasLiked }" @click="doLike">
              <i :class="hasLiked ? 'el-icon-star-on' : 'el-icon-star-off'"></i>
              <span class="like-count">{{ likeCount }}</span>
            </div>
            <p class="like-hint">{{ hasLiked ? '感谢你的支持' : '觉得不错就点个赞吧' }}</p>
          </div>

          <!-- 4. 上一篇 / 下一篇 -->
          <div class="prev-next-nav">
            <div class="nav-card prev-card" :style="{ backgroundImage: `url(${prevArticle.cover})` }" @click="goPrev">
              <div class="nav-overlay"></div>
              <span class="nav-label"><i class="el-icon-arrow-left"></i> 上一篇</span>
              <h4 class="nav-title">{{ prevArticle.title }}</h4>
            </div>
            <div class="nav-card next-card" :style="{ backgroundImage: `url(${nextArticle.cover})` }" @click="goNext">
              <div class="nav-overlay"></div>
              <span class="nav-label">下一篇 <i class="el-icon-arrow-right"></i></span>
              <h4 class="nav-title">{{ nextArticle.title }}</h4>
            </div>
          </div>

          <!-- 5. 评论区 -->
          <div class="comments-section">
            <h3 class="comments-title">
              <i class="el-icon-chat-dot-round"></i> 评论 ({{ comments.length }})
            </h3>

            <div class="comment-form">
              <div class="form-row">
                <el-input v-model="commentForm.nickName" placeholder="昵称" class="form-half" size="small" />
                <el-input v-model="commentForm.email" placeholder="邮箱（选填）" class="form-half" size="small" />
              </div>
              <div class="form-row">
                <el-input v-model="commentForm.content" type="textarea" :rows="3" placeholder="说点什么吧..." />
              </div>
              <div class="form-row form-submit-row">
                <el-button type="primary" size="small" @click="submitComment">发表评论</el-button>
              </div>
            </div>

            <div class="comment-list">
              <div v-for="item in comments" :key="item.id" class="comment-item">
                <el-avatar :size="40" class="comment-avatar">{{ item.nickName.charAt(0) }}</el-avatar>
                <div class="comment-body">
                  <div class="comment-header">
                    <span class="comment-nick">{{ item.nickName }}</span>
                    <span class="comment-time">{{ item.time }}</span>
                  </div>
                  <p class="comment-content">{{ item.content }}</p>
                </div>
              </div>
              <div v-if="comments.length === 0" class="no-comments">暂无评论，来说两句吧</div>
            </div>
          </div>
        </div>

        <!-- 右栏 -->
        <div class="right-column">
          <div class="profile-card">
            <div class="profile-decor"></div>
            <div class="profile-body">
              <el-avatar :size="72" :src="authorAvatar" class="profile-avatar">{{ authorInitial }}</el-avatar>
              <div class="profile-name">{{ article.authorName || '匿名用户' }}</div>
              <p class="profile-bio">文章作者</p>
              <div class="profile-stats">
                <div class="stat-item"><span class="stat-num">{{ article.viewCount || 0 }}</span><span class="stat-label">阅读</span></div>
                <div class="stat-item"><span class="stat-num">{{ likeCount }}</span><span class="stat-label">点赞</span></div>
                <div class="stat-item"><span class="stat-num">{{ comments.length }}</span><span class="stat-label">评论</span></div>
              </div>
            </div>
          </div>

          <div class="back-card" @click="$router.push('/blog/home')">
            <i class="el-icon-arrow-left"></i> 返回首页
          </div>
        </div>
      </div>
    </main>
  </div>
</template>

<script>
import defaultArticleBg from '@/assets/images/default-article-bg.jpg'
import prevArticleBg from '@/assets/images/bg-1.png'
import nextArticleBg from '@/assets/images/bg-3.png'
import { getArticleDetail } from '@/views/blog/api/article'
import { marked } from '@/utils/markdown'
import DOMPurify from 'dompurify'
import 'github-markdown-css/github-markdown.css'

export default {
  name: 'BlogArticleDetail',
  data() {
    return {
      article: {},
      loading: true,
      // 点赞
      hasLiked: false,
      likeCount: 24,
      // 上一篇 / 下一篇（写死，后续接入文章数据）
      prevArticle: {
        id: 1,
        title: 'Spring Boot 整合 MyBatis-Plus 快速入门指南',
        cover: prevArticleBg
      },
      nextArticle: {
        id: 3,
        title: 'Vue3 组合式 API 实战：从入门到精通',
        cover: nextArticleBg
      },
      // 评论
      commentForm: { nickName: '', email: '', content: '' },
      comments: [
        { id: 1, nickName: '技术爱好者', time: '2024-12-15 14:30', content: '写得太好了，受益匪浅！期待更多技术分享。' },
        { id: 2, nickName: '小明', time: '2024-12-16 09:15', content: '请问作者，Spring Boot 3.x 版本中有什么需要注意的变化吗？' }
      ]
    }
  },
  computed: {
    coverUrl() {
      return this.$route.query.cover || defaultArticleBg
    },
    renderedContent() {
      if (!this.article.content) return ''
      // markdown 渲染后再净化一层，防注入（与 ModuleArticleDetail / RenminReviewDetail 同一写法）
      return DOMPurify.sanitize(marked(this.article.content))
    },
    authorAvatar() {
      if (!this.article.authorAvatar) return ''
      const baseUrl = process.env.VUE_APP_BASE_API || ''
      return this.article.authorAvatar.startsWith('http') ? this.article.authorAvatar : baseUrl + this.article.authorAvatar
    },
    authorInitial() {
      return (this.article.authorName || 'U').charAt(0).toUpperCase()
    },
    currentUrl() {
      return window.location.href
    }
  },
  mounted() {
    this.loadArticle()
  },
  methods: {
    async loadArticle() {
      const id = this.$route.params.id
      if (!id) { this.$message.error('文章不存在'); this.$router.push('/blog/home'); return }
      try {
        const res = await getArticleDetail(id)
        if (res.code === 0 || res.code === 200) {
          this.article = res.data || res
        } else {
          this.$message.error(res.msg || '加载失败')
          this.$router.push('/blog/home')
        }
      } catch (e) {
        console.error('加载文章失败:', e)
        this.$message.error('加载文章失败')
      } finally {
        this.loading = false
      }
    },
    formatDate(time) {
      if (!time) return ''
      const d = new Date(time)
      return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
    },
    doLike() {
      this.hasLiked = !this.hasLiked
      this.likeCount += this.hasLiked ? 1 : -1
    },
    goPrev() {
      if (!this.prevArticle.id) return
      this.$router.push({ name: 'BlogArticleDetail', params: { id: this.prevArticle.id }, query: { cover: this.prevArticle.cover } })
    },
    goNext() {
      if (!this.nextArticle.id) return
      this.$router.push({ name: 'BlogArticleDetail', params: { id: this.nextArticle.id }, query: { cover: this.nextArticle.cover } })
    },
    submitComment() {
      if (!this.commentForm.nickName.trim()) { this.$message.warning('请输入昵称'); return }
      if (!this.commentForm.content.trim()) { this.$message.warning('请输入评论内容'); return }
      this.comments.push({
        id: Date.now(),
        nickName: this.commentForm.nickName,
        time: new Date().toLocaleString('zh-CN', { hour12: false }),
        content: this.commentForm.content
      })
      this.commentForm = { nickName: '', email: '', content: '' }
      this.$message.success('评论成功')
    }
  }
}
</script>

<style lang="scss" scoped>
$bg-light: #F5F5F7; $accent-blue: #3B82F6; $accent-orange: #FF6B4A;
$accent-purple: #8B5CF6; $accent-red: #E64545; $accent-green: #2FBF71;
$text-white: #FFFFFF; $text-gray: #9CA3AF; $radius: 14px;

.blog-article { font-family: 'Microsoft YaHei','PingFang SC',sans-serif; }

.hero-section { position: relative; width: 100%; height: 420px; display: flex; align-items: center; justify-content: center; overflow: hidden; background-size: cover; background-position: center;
  .hero-overlay { position: absolute; inset: 0; background: linear-gradient(to bottom,rgba(0,0,0,0.4) 0%,rgba(0,0,0,0.2) 35%,rgba(0,0,0,0.55) 100%); z-index: 1; }
  .hero-content { position: relative; z-index: 2; text-align: center; padding: 0 24px; }
  .hero-title { font-size: 36px; font-weight: 800; color: $text-white; margin: 0 0 16px; letter-spacing: 4px; text-shadow: 0 4px 24px rgba(0,0,0,0.5); }
  .hero-meta { display: flex; align-items: center; justify-content: center; gap: 8px; font-size: 14px; color: rgba(255,255,255,0.85); i { margin-right: 4px; color: $accent-orange; } .meta-sep { margin: 0 6px; color: rgba(255,255,255,0.4); } }
}

.wave-divider { width: 100%; height: 50px; margin-top: -1px; position: relative; z-index: 3; svg { width: 100%; height: 100%; } }

.main-content-area { background: $bg-light; padding: 0 24px 60px;
  .content-wrapper { max-width: 1200px; margin: 0 auto; display: flex; gap: 24px; padding-top: 20px; }
  .left-column { flex: 1; min-width: 0; }
  .right-column { width: 300px; flex-shrink: 0; display: flex; flex-direction: column; gap: 20px; }
}

.breadcrumb { display: flex; align-items: center; gap: 8px; font-size: 13px; color: $text-gray; margin-bottom: 20px; span { cursor: pointer; &:hover { color: $accent-blue; } } i { font-size: 11px; } .current { color: #333; cursor: default; } }

.article-body { margin-bottom: 24px; background: #fff; border-radius: $radius; box-shadow: 0 2px 16px rgba(0,0,0,0.06); overflow: hidden;
  &::before { content: ''; display: block; height: 3px; background: linear-gradient(90deg,$accent-orange 0%,$accent-blue 35%,$accent-purple 65%,$accent-green 100%); }
  .content { padding: 36px 40px; }
}

// ===== 品牌色覆盖 github-markdown-css =====
::v-deep .markdown-body {
  font-size: 15px; line-height: 1.85; color: #374151;
  a { color: $accent-blue; &:hover { color: #2563EB; } }
  h1 { font-size: 1.7em; font-weight: 700; color: #111827; border-bottom: 2px solid #e5e7eb; padding-bottom: .3em; }
  h2 { font-size: 1.35em; font-weight: 700; color: #111827; border-left: 4px solid $accent-blue; padding: 4px 0 4px 14px; border-bottom: none; }
  h3 { font-size: 1.15em; font-weight: 600; color: #1f2937; }
  h4, h5, h6 { font-weight: 600; color: #374151; }
  code { color: #e8590c; background-color: rgba(232,89,12,.08); font-family: 'JetBrains Mono','Fira Code','Consolas',monospace; }
  mark { color: #1a1a1a; background: #fef08a; padding: 2px 4px; border-radius: 3px; }
  pre { background: #1a1a2e; border-radius: 8px; padding: 20px 24px;
    code { color: #e5e7eb; background: none; font-size: 13px; line-height: 1.65; }
  }
  blockquote { border-left: 4px solid $accent-purple; background: rgba($accent-purple,.04); color: #6b7280; padding: 12px 20px; border-radius: 0 6px 6px 0; }
  table { border-radius: 8px; overflow: hidden; }
  th { background: #f8fafc; font-weight: 600; color: #374151; }
  tr:nth-child(even) { background: #f9fafb; }
  li > strong { color: inherit; }
  img { border-radius: 10px; box-shadow: 0 2px 12px rgba(0,0,0,.08); }
  hr { height: 2px; background: linear-gradient(90deg,transparent,#e5e7eb 20%,#e5e7eb 80%,transparent); border: none; }
}

// ==================== 1. 文章标签 ====================
.article-tags { margin-bottom: 20px; display: flex; flex-wrap: wrap; gap: 10px;
  .tag { display: inline-block; background: linear-gradient(135deg,$accent-purple,$accent-blue); color: #fff; padding: 4px 16px; border-radius: 20px; font-size: 13px; }
}

// ==================== 2. 版权声明 ====================
.copyright-box {
  background: #fff; border-radius: $radius; padding: 20px 24px; margin-bottom: 20px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.06); border-left: 4px solid $accent-blue;
  .copyright-item { font-size: 13px; color: #6b7280; line-height: 2; display: flex; align-items: center; gap: 6px;
    i { color: $accent-blue; font-size: 15px; flex-shrink: 0; }
    a { color: $accent-blue; text-decoration: none; word-break: break-all; &:hover { text-decoration: underline; } }
  }
}

// ==================== 3. 点赞按钮 ====================
.like-section { text-align: center; margin-bottom: 28px; padding: 24px 0;
  .like-btn { display: inline-flex; flex-direction: column; align-items: center; justify-content: center;
    width: 72px; height: 72px; border-radius: 50%; background: #fff;
    box-shadow: 0 4px 16px rgba(0,0,0,0.1); cursor: pointer; transition: all 0.35s cubic-bezier(0.4,0,0.2,1);
    i { font-size: 30px; color: $text-gray; transition: all 0.3s; }
    .like-count { font-size: 14px; font-weight: 700; color: $text-gray; margin-top: 2px; }
    &:hover { transform: translateY(-3px); box-shadow: 0 8px 24px rgba($accent-orange,0.25); i { color: $accent-orange; } }
    &.liked { background: linear-gradient(135deg,$accent-orange,#ff8a65); box-shadow: 0 4px 16px rgba($accent-orange,0.35);
      i { color: #fff; } .like-count { color: #fff; }
    }
  }
  .like-hint { font-size: 12px; color: $text-gray; margin-top: 10px; }
}

// ==================== 4. 上一篇 / 下一篇 ====================
.prev-next-nav { display: flex; gap: 16px; margin-bottom: 28px;
  .nav-card { flex: 1; min-height: 140px; border-radius: $radius; overflow: hidden;
    background-size: cover; background-position: center; position: relative;
    cursor: pointer; padding: 24px; display: flex; flex-direction: column; justify-content: flex-end;
    transition: transform 0.3s ease; box-shadow: 0 2px 12px rgba(0,0,0,0.1);
    &:hover { transform: translateY(-3px); box-shadow: 0 8px 24px rgba(0,0,0,0.2); }
    .nav-overlay { position: absolute; inset: 0; background: linear-gradient(to top,rgba(0,0,0,0.7) 0%,rgba(0,0,0,0.2) 100%); z-index: 1; }
    .nav-label { position: relative; z-index: 2; font-size: 12px; color: rgba(255,255,255,0.75); display: flex; align-items: center; gap: 4px; margin-bottom: 8px; }
    .nav-title { position: relative; z-index: 2; font-size: 16px; font-weight: 700; color: #fff; margin: 0;
      display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
      text-shadow: 0 1px 4px rgba(0,0,0,0.3); line-height: 1.4;
    }
  }
  .next-card { text-align: right; .nav-label { justify-content: flex-end; } }
}

// ==================== 5. 评论区 ====================
.comments-section {
  background: #fff; border-radius: $radius; padding: 28px; box-shadow: 0 2px 12px rgba(0,0,0,0.06);
  .comments-title { font-size: 18px; font-weight: 700; color: #1a1a1a; margin: 0 0 20px; display: flex; align-items: center; gap: 8px;
    i { color: $accent-red; font-size: 20px; }
  }
  .comment-form { margin-bottom: 28px; padding-bottom: 24px; border-bottom: 1px solid #f0f0f0;
    .form-row { display: flex; gap: 14px; margin-bottom: 14px; }
    .form-half { width: 50%; }
    .form-submit-row { justify-content: flex-end; margin-bottom: 0; }
  }
  .comment-list { display: flex; flex-direction: column; gap: 20px; }
  .comment-item { display: flex; gap: 14px;
    .comment-avatar { flex-shrink: 0; background: linear-gradient(135deg,$accent-blue,$accent-purple); color: #fff; font-weight: 600; }
    .comment-body { flex: 1; min-width: 0; }
    .comment-header { display: flex; align-items: center; gap: 12px; margin-bottom: 6px;
      .comment-nick { font-size: 14px; font-weight: 600; color: #1a1a1a; }
      .comment-time { font-size: 12px; color: $text-gray; }
    }
    .comment-content { font-size: 14px; color: #4b5563; margin: 0; line-height: 1.6; }
  }
  .no-comments { text-align: center; color: $text-gray; font-size: 14px; padding: 24px 0; }
}

// ===== 右侧栏 =====
.profile-card { border-radius: $radius; overflow: hidden; background: #fff; box-shadow: 0 2px 12px rgba(0,0,0,0.06);
  .profile-decor { height: 64px; background: radial-gradient(circle at 20% 50%,$accent-orange 6px,transparent 6px), radial-gradient(circle at 40% 30%,$accent-blue 8px,transparent 8px), radial-gradient(circle at 55% 70%,$accent-green 5px,transparent 5px), radial-gradient(circle at 70% 25%,$accent-purple 7px,transparent 7px), radial-gradient(circle at 85% 55%,$accent-red 5px,transparent 5px), linear-gradient(135deg,#1a1a2e 0%,#16213e 50%,#0f3460 100%); }
  .profile-body { padding: 0 20px 20px; text-align: center; margin-top: -36px; position: relative;
    .profile-avatar { border: 3px solid #fff; box-shadow: 0 4px 12px rgba(0,0,0,0.1); }
    .profile-name { margin-top: 10px; font-size: 16px; font-weight: 700; color: #1a1a1a; }
    .profile-bio { margin: 6px 0 14px; font-size: 12px; color: #8c8c8c; }
    .profile-stats { display: flex; justify-content: center; gap: 28px; padding-top: 12px; border-top: 1px solid #f0f0f0;
      .stat-item { text-align: center; .stat-num { display: block; font-size: 20px; font-weight: 700; color: #1a1a1a; } .stat-label { font-size: 11px; color: $text-gray; } }
    }
  }
}

.back-card { border-radius: $radius; background: #fff; padding: 18px; text-align: center; font-size: 14px; color: $accent-blue; cursor: pointer; box-shadow: 0 2px 12px rgba(0,0,0,0.06); transition: all 0.2s; &:hover { background: $accent-blue; color: #fff; } i { margin-right: 6px; } }

@media (max-width: 768px) {
  .hero-section { height: 320px; .hero-title { font-size: 26px; } .hero-meta { font-size: 12px; gap: 4px; } }
  .main-content-area { padding: 0 12px 40px; .content-wrapper { flex-direction: column; .right-column { width: 100%; } } }
  .article-body .content { padding: 24px 18px; }
  .prev-next-nav { flex-direction: column; .nav-card { min-height: 110px; } }
  .comments-section { padding: 20px 16px;
    .comment-form .form-row { flex-direction: column; .form-half { width: 100%; } }
  }
}
</style>
