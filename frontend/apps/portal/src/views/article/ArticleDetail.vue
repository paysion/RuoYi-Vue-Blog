<template>
  <div class="module-article-detail-page">
    <div v-loading="loading" class="detail-inner" :class="{ 'detail-inner-with-toc': tocItems.length }">
      <div class="detail-toolbar">
        <span class="back-link" @click="goBack"><i class="el-icon-arrow-left"></i> 返回列表</span>
      </div>

      <div v-if="article" class="article-shell" :class="tocLayoutClass">
        <aside v-if="tocItems.length" class="reader-toc reader-toc-rail">
          <ArticleTableOfContents
            variant="rail"
            :headings="tocItems"
            :active-id="activeHeadingId"
            :progress="readingProgress"
            @navigate="scrollToHeading" />
        </aside>

        <div class="reader-card">
          <div class="reader-heading">
            <h1 class="reader-title">{{ article.title }}</h1>
            <el-button
              v-if="canEditArticle"
              class="edit-article-btn"
              size="small"
              icon="el-icon-edit"
              @click="openEditor">
              编辑文章
            </el-button>
          </div>
          <div class="reader-meta">
            <span class="meta-tag">👤 {{ article.authorName || '匿名' }}</span>
            <span class="meta-tag green">🕐 {{ (article.createTime || '').slice(0, 10) }}</span>
            <span class="meta-tag">👁 {{ article.viewCount || 0 }}</span>
            <span class="meta-tag">★ {{ article.likeCount || 0 }}</span>
          </div>
          <div class="reader-actions" aria-label="文章互动">
            <button
              type="button"
              class="action-button"
              :class="{ active: interaction.liked }"
              :aria-pressed="interaction.liked ? 'true' : 'false'"
              @click="toggleLike">
              <i :class="interaction.liked ? 'el-icon-star-on' : 'el-icon-star-off'"></i>
              <span>{{ interaction.liked ? '已点赞' : '点赞' }}</span>
              <b>{{ interaction.likeCount || article.likeCount || 0 }}</b>
            </button>
            <button
              type="button"
              class="action-button"
              :class="{ active: interaction.favorited }"
              :aria-pressed="interaction.favorited ? 'true' : 'false'"
              @click="toggleFavorite">
              <i :class="interaction.favorited ? 'el-icon-collection-fill' : 'el-icon-collection-tag'"></i>
              <span>{{ interaction.favorited ? '已收藏' : '收藏' }}</span>
              <b>{{ interaction.favoriteCount || 0 }}</b>
            </button>
            <button type="button" class="action-button" @click="scrollToComments">
              <i class="el-icon-chat-dot-round"></i>
              <span>评论</span>
              <b>{{ article.commentCount || 0 }}</b>
            </button>
          </div>
          <aside v-if="articleSummary" class="reader-summary" aria-labelledby="article-summary-heading">
            <div class="summary-heading">
              <span id="article-summary-heading" class="summary-label">文章摘要</span>
              <span class="summary-rule" aria-hidden="true"></span>
            </div>
            <div class="summary-copy">
              <p class="summary-text summary-placeholder" aria-hidden="true">{{ articleSummary }}</p>
              <p class="summary-text summary-output" aria-hidden="true">
                <span>{{ summaryTypingText }}</span><span v-if="summaryTyping" class="summary-cursor"></span>
              </p>
              <p class="summary-accessible">{{ articleSummary }}</p>
            </div>
          </aside>
          <div ref="readerContent" class="reader-content markdown-body" v-html="renderedContent"></div>
        </div>

        <div v-if="tocItems.length" class="toc-mobile">
          <ArticleTableOfContents
            variant="drawer"
            :headings="tocItems"
            :active-id="activeHeadingId"
            :progress="readingProgress"
            @navigate="scrollToHeading" />
        </div>
      </div>

      <section v-if="article" ref="commentsSection" class="engagement-section">
        <div class="engagement-heading">
          <div>
            <span class="engagement-kicker">DISCUSSION</span>
            <h2>评论与讨论</h2>
          </div>
          <span class="engagement-count">{{ commentTotal }} 条评论</span>
        </div>

        <div v-if="!loggedIn" class="comment-login">
          <i class="el-icon-chat-line-square"></i>
          <span>登录后可以参与讨论、点赞和收藏文章。</span>
          <button type="button" @click="openLogin">登录</button>
        </div>

        <div v-else class="comment-composer">
          <el-avatar :size="40" :src="userAvatar" class="composer-avatar">{{ userInitial }}</el-avatar>
          <div class="composer-body">
            <el-input
              v-model="commentContent"
              type="textarea"
              :rows="3"
              maxlength="500"
              show-word-limit
              resize="none"
              placeholder="写下你的理解、补充或问题..."
            />
            <div class="composer-actions">
              <span>请尊重彼此，聚焦内容本身。</span>
              <button type="button" :disabled="commentSubmitting || !commentContent.trim()" @click="submitComment">
                {{ commentSubmitting ? '发布中...' : '发表评论' }}
              </button>
            </div>
          </div>
        </div>

        <div v-loading="commentLoading" class="comment-list">
          <article v-for="comment in comments" :key="comment.id" class="comment-item">
            <el-avatar :size="40" :src="resolveAvatar(comment.userAvatar)" class="comment-avatar">
              {{ (comment.userName || '匿').slice(0, 1) }}
            </el-avatar>
            <div class="comment-main">
              <div class="comment-meta">
                <b>{{ comment.userName || '匿名用户' }}</b>
                <span>{{ formatCommentTime(comment.createTime) }}</span>
                <button
                  v-if="canDeleteComment(comment)"
                  type="button"
                  class="comment-delete"
                  @click="removeComment(comment)">
                  删除
                </button>
              </div>
              <p>{{ comment.content }}</p>
              <div class="comment-foot">
                <button
                  type="button"
                  :class="{ active: comment.isLiked }"
                  @click="likeCommentItem(comment)">
                  <i :class="comment.isLiked ? 'el-icon-star-on' : 'el-icon-star-off'"></i>
                  {{ comment.likeCount || 0 }}
                </button>
                <button type="button" @click="startReply(comment)">回复</button>
                <button
                  v-if="comment.replyCount"
                  type="button"
                  class="reply-toggle"
                  @click="toggleReplies(comment)">
                  {{ comment.repliesExpanded ? '收起回复' : `${comment.replyCount} 条回复` }}
                </button>
              </div>
              <div v-if="replyingTo === comment.id" class="reply-composer">
                <el-input
                  v-model="replyContent"
                  type="textarea"
                  :rows="2"
                  maxlength="500"
                  show-word-limit
                  resize="none"
                  :placeholder="`回复 ${comment.userName || '匿名用户'}`"
                />
                <div class="reply-actions">
                  <button type="button" @click="cancelReply">取消</button>
                  <button
                    type="button"
                    :disabled="replySubmitting || !replyContent.trim()"
                    @click="submitReply(comment)">
                    {{ replySubmitting ? '发布中...' : '发布回复' }}
                  </button>
                </div>
              </div>
              <div
                v-if="comment.repliesExpanded"
                v-loading="comment.repliesLoading"
                class="comment-replies"
              >
                <div v-for="reply in comment.children || []" :key="reply.id" class="reply-item">
                  <el-avatar :size="30" :src="resolveAvatar(reply.userAvatar)" class="comment-avatar">
                    {{ (reply.userName || '匿').slice(0, 1) }}
                  </el-avatar>
                  <div class="reply-main">
                    <div class="comment-meta">
                      <b>{{ reply.userName || '匿名用户' }}</b>
                      <span>{{ formatCommentTime(reply.createTime) }}</span>
                      <span v-if="reply.replyToUserName" class="reply-target">回复 @{{ reply.replyToUserName }}</span>
                      <button
                        v-if="canDeleteComment(reply)"
                        type="button"
                        class="comment-delete"
                        @click="removeComment(reply)">
                        删除
                      </button>
                    </div>
                    <p>{{ reply.content }}</p>
                    <div class="comment-foot">
                      <button
                        type="button"
                        :class="{ active: reply.isLiked }"
                        @click="likeCommentItem(reply)">
                        <i :class="reply.isLiked ? 'el-icon-star-on' : 'el-icon-star-off'"></i>
                        {{ reply.likeCount || 0 }}
                      </button>
                    </div>
                  </div>
                </div>
                <div v-if="!comment.repliesLoading && !(comment.children || []).length" class="reply-empty">
                  暂无回复
                </div>
              </div>
            </div>
          </article>
          <el-empty
            v-if="!commentLoading && !comments.length"
            description="还没有评论，来留下第一条讨论吧"
            :image-size="82"
          />
        </div>

        <div v-if="commentTotal > commentPageSize" class="comment-pager">
          <el-pagination
            background
            layout="prev, pager, next"
            :current-page="commentPageNum"
            :page-size="commentPageSize"
            :total="commentTotal"
            @current-change="changeCommentPage"
          />
        </div>
      </section>

      <div v-else-if="!loading" class="empty-state">
        <i class="el-icon-document empty-icon"></i>
        <div class="empty-title">文章不存在或已删除</div>
        <div class="empty-tip">可点击上方「返回列表」重新选择</div>
      </div>
    </div>
  </div>
</template>

<script>
import {
  getArticle,
  getArticleInteraction,
  toggleArticleFavorite,
  toggleArticleLike
} from '@shared/api/blog_article/article'
import {
  addComment,
  delComment,
  likeComment,
  listChildComments,
  listComments
} from '@shared/api/blog_comment/frontComment'
import { renderMarkdown } from '@shared/utils/markdown'
import { checkPermi, checkRole } from '@/utils/permission'
import { resolveResourceUrl } from '@shared/utils/blogResource'
import { isAdminOrigin, portalAdminUrl } from '@/utils/appUrls'
import ArticleTableOfContents from '@/components/ArticleTableOfContents.vue'
import 'github-markdown-css/github-markdown.css'

export default {
  name: 'ArticleDetail',
  components: {
    ArticleTableOfContents
  },
  props: {
    articleId: {
      type: [String, Number],
      required: true
    }
  },
  data() {
    return {
      article: null,
      loading: false,
      summaryTypingText: '',
      summaryTyping: false,
      summaryTypingTimer: null,
      loadSequence: 0,
      tocItems: [],
      activeHeadingId: '',
      readingProgress: 0,
      interaction: {
        liked: false,
        favorited: false,
        likeCount: 0,
        favoriteCount: 0
      },
      interactionLoading: false,
      comments: [],
      commentTotal: 0,
      commentPageNum: 1,
      commentPageSize: 8,
      commentLoading: false,
      commentContent: '',
      commentSubmitting: false,
      replyingTo: '',
      replyContent: '',
      replySubmitting: false
    }
  },
  computed: {
    detailKey() {
      return String(this.articleId)
    },
    channelCode() {
      if (!this.article) return ''
      const codes = [this.article.parentCategoryCode, this.article.categoryCode]
      return codes.find(code => ['xingce', 'shenlun', 'tech'].includes(code)) || ''
    },
    // markdown 渲染后再净化一层，防注入
    renderedContent() {
      if (!this.article || !this.article.content) return ''
      return renderMarkdown(this.article.content)
    },
    articleSummary() {
      if (!this.article || typeof this.article.summary !== 'string') return ''
      return this.article.summary.trim()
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
    },
    loggedIn() {
      return !!this.$store.state.user.token
    },
    currentUserId() {
      return this.$store.state.user.id
    },
    canManageComments() {
      return checkRole(['admin', 'editor'])
    },
    userAvatar() {
      return resolveResourceUrl(this.$store.state.user.avatar)
    },
    userName() {
      return this.$store.state.user.nickName || this.$store.state.user.name || '用户'
    },
    userInitial() {
      return this.userName.charAt(0).toUpperCase()
    },
    tocLayoutClass() {
      return this.tocItems.length ? 'article-shell-rail' : ''
    }
  },
  watch: {
    detailKey() { this.load() },
    loggedIn(val) {
      if (val && this.article) {
        this.loadInteraction()
      } else if (!val) {
        this.interaction = { liked: false, favorited: false, likeCount: 0, favoriteCount: 0 }
      }
    }
  },
  created() {
    this.load()
  },
  mounted() {
    window.addEventListener('message', this.onChildMessage)
  },
  beforeUnmount() {
    this.stopSummaryTyping()
    this.teardownToc()
    window.removeEventListener('message', this.onChildMessage)
  },
  methods: {
    async load() {
      if (!this.articleId) return
      const requestSequence = ++this.loadSequence
      this.teardownToc()
      this.stopSummaryTyping()
      this.summaryTypingText = ''
      this.loading = true
      this.article = null
      this.comments = []
      this.commentTotal = 0
      this.commentPageNum = 1
      this.cancelReply()
      this.interaction = { liked: false, favorited: false, likeCount: 0, favoriteCount: 0 }
      try {
        const res = await getArticle(this.articleId)
        if (requestSequence !== this.loadSequence) return
        this.article = res.data || null
        this.startSummaryTyping(this.articleSummary)
        this.$nextTick(this.setupToc)
        if (this.article) {
          this.loadComments()
          if (this.loggedIn) {
            this.loadInteraction()
          }
          if (this.$route.hash === '#comments') {
            setTimeout(() => this.scrollToComments(), 160)
          }
        }
      } catch (e) {
        if (requestSequence !== this.loadSequence) return
        console.error('加载文章详情失败:', e)
        this.article = null
      } finally {
        if (requestSequence === this.loadSequence) {
          this.loading = false
        }
      }
    },
    async loadInteraction() {
      if (!this.loggedIn || !this.articleId) return
      this.interactionLoading = true
      try {
        const res = await getArticleInteraction(this.articleId)
        if (res.code === 0 || res.code === 200) {
          this.interaction = {
            liked: !!res.data.liked,
            favorited: !!res.data.favorited,
            likeCount: res.data.likeCount || 0,
            favoriteCount: res.data.favoriteCount || 0
          }
          if (this.article) {
            this.article.likeCount = this.interaction.likeCount
          }
        }
      } catch (error) {
        console.error('加载文章互动状态失败:', error)
      } finally {
        this.interactionLoading = false
      }
    },
    async loadComments() {
      if (!this.articleId) return
      this.commentLoading = true
      try {
        const res = await listComments(this.articleId, this.commentPageNum, this.commentPageSize)
        if (res.code === 0 || res.code === 200) {
          this.comments = res.data || []
          this.commentTotal = res.total || 0
          this.comments.forEach(comment => {
            comment.repliesExpanded = false
            comment.repliesLoading = false
            comment.children = []
          })
          if (this.article && res.totalCommentCount != null) {
            this.article.commentCount = res.totalCommentCount
          }
        }
      } catch (error) {
        console.error('加载评论失败:', error)
      } finally {
        this.commentLoading = false
      }
    },
    ensureLogin() {
      if (this.loggedIn) return true
      this.openLogin()
      return false
    },
    openLogin() {
      this.$store.dispatch('blogLogin/open', { fallbackOnClose: '/blog/home' })
    },
    async toggleLike() {
      if (!this.ensureLogin() || this.interactionLoading) return
      this.interactionLoading = true
      try {
        const res = await toggleArticleLike(this.articleId)
        if (res.code === 0 || res.code === 200) {
          this.applyInteraction(res.data)
        }
      } catch (error) {
        this.$message.error('点赞失败，请稍后重试')
      } finally {
        this.interactionLoading = false
      }
    },
    async toggleFavorite() {
      if (!this.ensureLogin() || this.interactionLoading) return
      this.interactionLoading = true
      try {
        const res = await toggleArticleFavorite(this.articleId)
        if (res.code === 0 || res.code === 200) {
          this.applyInteraction(res.data)
          this.$message.success(res.data.favorited ? '已加入收藏' : '已取消收藏')
        }
      } catch (error) {
        this.$message.error('收藏失败，请稍后重试')
      } finally {
        this.interactionLoading = false
      }
    },
    applyInteraction(data) {
      this.interaction = {
        liked: !!data.liked,
        favorited: !!data.favorited,
        likeCount: data.likeCount || 0,
        favoriteCount: data.favoriteCount || 0
      }
      if (this.article) {
        this.article.likeCount = this.interaction.likeCount
      }
    },
    scrollToComments() {
      if (this.$refs.commentsSection) {
        this.$refs.commentsSection.scrollIntoView({ behavior: 'smooth', block: 'start' })
      }
    },
    async submitComment() {
      const content = this.commentContent.trim()
      if (!this.ensureLogin() || !content || this.commentSubmitting) return
      this.commentSubmitting = true
      try {
        const res = await addComment({ articleId: Number(this.articleId), content })
        if (res.code === 0 || res.code === 200) {
          this.commentContent = ''
          this.$message.success(res.msg || '评论已提交，审核通过后展示')
        } else {
          this.$message.error(res.msg || '评论发布失败')
        }
      } catch (error) {
        this.$message.error((error && error.message) || '评论发布失败')
      } finally {
        this.commentSubmitting = false
      }
    },
    startReply(comment) {
      if (!this.ensureLogin()) return
      this.replyingTo = comment.id
      this.replyContent = ''
    },
    cancelReply() {
      this.replyingTo = ''
      this.replyContent = ''
      this.replySubmitting = false
    },
    async submitReply(comment) {
      const content = this.replyContent.trim()
      if (!this.ensureLogin() || !content || this.replySubmitting) return
      this.replySubmitting = true
      try {
        const res = await addComment({
          articleId: Number(this.articleId),
          content,
          parentId: comment.id
        })
        if (res.code === 0 || res.code === 200) {
          this.cancelReply()
          this.$message.success(res.msg || '回复已提交，审核通过后展示')
        } else {
          this.$message.error(res.msg || '回复发布失败')
        }
      } catch (error) {
        this.$message.error((error && error.message) || '回复发布失败')
      } finally {
        this.replySubmitting = false
      }
    },
    async toggleReplies(comment) {
      comment.repliesExpanded = !comment.repliesExpanded
      if (comment.repliesExpanded && !(comment.children || []).length) {
        await this.loadReplies(comment)
      }
    },
    async loadReplies(comment) {
      comment.repliesLoading = true
      try {
        const res = await listChildComments(comment.id, 1, 50)
        if (res.code === 0 || res.code === 200) {
          comment.children = res.data || []
        }
      } catch (error) {
        console.error('加载回复失败:', error)
        this.$message.error('回复加载失败')
      } finally {
        comment.repliesLoading = false
      }
    },
    canDeleteComment(comment) {
      return this.loggedIn && (this.canManageComments || String(comment.userId) === String(this.currentUserId))
    },
    removeComment(comment) {
      this.$confirm('删除后这条评论将不再展示，确定删除吗？', '删除评论', {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        const res = await delComment(comment.id)
        if (res.code === 0 || res.code === 200) {
          this.$message.success('评论已删除')
          if (this.comments.length === 1 && this.commentPageNum > 1) {
            this.commentPageNum -= 1
          }
          await this.loadComments()
        } else {
          this.$message.error(res.msg || '删除失败')
        }
      }).catch(() => {})
    },
    async likeCommentItem(comment) {
      if (!this.ensureLogin()) return
      try {
        const res = await likeComment(comment.id)
        if (res.code === 0 || res.code === 200) {
          comment.isLiked = !!res.data.liked
          comment.likeCount = res.data.likeCount || 0
        }
      } catch (error) {
        this.$message.error('评论点赞失败')
      }
    },
    changeCommentPage(page) {
      this.commentPageNum = page
      this.loadComments()
      this.scrollToComments()
    },
    formatCommentTime(value) {
      if (!value) return ''
      return String(value).replace('T', ' ').slice(0, 16)
    },
    resolveAvatar(value) {
      return resolveResourceUrl(value)
    },
    startSummaryTyping(text) {
      this.stopSummaryTyping()
      this.summaryTypingText = ''
      if (!text) return

      const reduceMotion = window.matchMedia &&
        window.matchMedia('(prefers-reduced-motion: reduce)').matches
      if (reduceMotion) {
        this.summaryTypingText = text
        return
      }

      let index = 0
      this.summaryTyping = true
      const typeNextCharacter = () => {
        const character = text.charAt(index)
        this.summaryTypingText += character
        index += 1

        if (index >= text.length) {
          this.summaryTyping = false
          this.summaryTypingTimer = null
          return
        }

        const pause = /[，。；：！？、,.!?;:]/.test(character) ? 75 : 18
        this.summaryTypingTimer = setTimeout(typeNextCharacter, pause)
      }
      this.summaryTypingTimer = setTimeout(typeNextCharacter, 160)
    },
    stopSummaryTyping() {
      if (this.summaryTypingTimer) {
        clearTimeout(this.summaryTypingTimer)
        this.summaryTypingTimer = null
      }
      this.summaryTyping = false
    },
    setupToc() {
      this.teardownToc()
      this.tocItems = []
      this.activeHeadingId = ''
      this.readingProgress = 0

      const content = this.$refs.readerContent
      if (!content) return

      const headingNodes = Array.from(content.querySelectorAll('h2, h3, h4'))
      headingNodes.forEach((heading, index) => {
        if (!heading.id) {
          heading.id = 'article-section-' + (index + 1)
        }
      })

      this._tocHeadings = headingNodes
      this.tocItems = headingNodes.map(heading => ({
        id: heading.id,
        text: heading.textContent.trim(),
        level: Number(heading.tagName.slice(1))
      }))
      this.activeHeadingId = this.tocItems.length ? this.tocItems[0].id : ''

      window.addEventListener('scroll', this.handleTocScroll, { passive: true })
      window.addEventListener('resize', this.handleTocScroll)
      this.handleTocScroll()
      this.$nextTick(this.handleTocScroll)
    },
    teardownToc() {
      window.removeEventListener('scroll', this.handleTocScroll)
      window.removeEventListener('resize', this.handleTocScroll)
      if (this._tocScrollFrame) {
        window.cancelAnimationFrame(this._tocScrollFrame)
        this._tocScrollFrame = 0
      }
      this._tocHeadings = []
    },
    handleTocScroll() {
      if (!this._tocHeadings || !this._tocHeadings.length) return
      if (this._tocScrollFrame) return

      this._tocScrollFrame = window.requestAnimationFrame(() => {
        this._tocScrollFrame = 0
        const content = this.$refs.readerContent
        if (!content) return

        const marker = 150
        let currentId = this._tocHeadings[0].id
        this._tocHeadings.forEach(heading => {
          if (heading.getBoundingClientRect().top <= marker) {
            currentId = heading.id
          }
        })
        this.activeHeadingId = currentId

        const contentRect = content.getBoundingClientRect()
        const contentTop = window.pageYOffset + contentRect.top
        const readableDistance = Math.max(content.scrollHeight - window.innerHeight * 0.45, 1)
        const passed = window.pageYOffset + window.innerHeight * 0.28 - contentTop
        this.readingProgress = Math.min(100, Math.max(0, Math.round(passed / readableDistance * 100)))
      })
    },
    scrollToHeading(item) {
      const heading = document.getElementById(item.id)
      if (!heading) return

      const reduceMotion = window.matchMedia &&
        window.matchMedia('(prefers-reduced-motion: reduce)').matches
      const top = window.pageYOffset + heading.getBoundingClientRect().top - 28
      window.scrollTo({
        top,
        behavior: reduceMotion ? 'auto' : 'smooth'
      })
      this.activeHeadingId = item.id
    },
    // 根据文章所属频道返回对应列表
    goBack() {
      if (this.channelCode === 'tech') {
        const query = this.article.categoryCode && this.article.categoryCode !== 'tech'
          ? { category: this.article.categoryCode }
          : {}
        this.$router.push({ name: 'TechArticleList', query })
        return
      }
      if (this.channelCode === 'xingce' || this.channelCode === 'shenlun') {
        this.$router.push({
          name: this.channelCode === 'shenlun' ? 'ShenlunModuleList' : 'XingceModuleList'
        })
        return
      }
      this.$router.push('/blog/home')
    },
    openEditor() {
      const params = new URLSearchParams()
      if (this.channelCode === 'xingce' || this.channelCode === 'shenlun') {
        params.set('subject', this.channelCode)
      }
      if (this.article.categoryId) {
        params.set('categoryId', this.article.categoryId)
      }
      const query = params.toString()
      const url = portalAdminUrl('/blog-manage/articles/' + this.article.id + '/edit' + (query ? '?' + query : ''))
      window.open(url, '_blank')
    },
    onChildMessage(e) {
      if (!isAdminOrigin(e.origin)) return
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
  transition: max-width 0.24s ease;
}

.detail-inner-with-toc {
  max-width: 1112px;
}

.detail-toolbar {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}

.reader-heading :deep(.edit-article-btn) {
  flex: none;
  height: 34px;
  margin-top: 4px;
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

.article-shell {
  width: 100%;
}

.article-shell-rail {
  display: grid;
  grid-template-columns: minmax(0, 860px) 220px;
  gap: 32px;
  align-items: start;

  .reader-card {
    grid-column: 1;
    grid-row: 1;
    min-width: 0;
  }
}

.reader-toc-rail {
  position: sticky;
  top: 24px;
  grid-column: 2;
  grid-row: 1;
  min-height: 220px;
}

.toc-mobile {
  display: none;
}

.reader-card {
  padding: 32px 40px 40px;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(14px);
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 16px;
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.06);
}

.reader-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
}

.reader-title {
  min-width: 0;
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

.reader-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin: -8px 0 24px;
}

.action-button {
  display: inline-flex;
  min-height: 36px;
  align-items: center;
  gap: 6px;
  padding: 0 13px;
  border: 1px solid rgba(74, 124, 116, 0.18);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.54);
  color: #5a6560;
  font-size: 13px;
  cursor: pointer;
  transition: color 0.18s ease, border-color 0.18s ease, background 0.18s ease;

  i { font-size: 16px; }

  b {
    min-width: 12px;
    color: #7b8681;
    font-family: $blog-font-mono;
    font-size: 11px;
    font-weight: 600;
    text-align: center;
  }

  &:hover {
    border-color: rgba(74, 124, 116, 0.38);
    background: #fff;
    color: $gk-accent-blue;
  }

  &.active {
    border-color: rgba(200, 121, 75, 0.28);
    background: rgba(200, 121, 75, 0.09);
    color: #a86145;

    b { color: #a86145; }
  }
}

.reader-summary {
  padding: 18px 22px 19px;
  margin-bottom: 28px;
  border-left: 3px solid rgba(74, 124, 116, 0.55);
  border-radius: 0 8px 8px 0;
  background: rgba(246, 244, 236, 0.72);
}

.summary-heading {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 11px;
}

.summary-label {
  flex: none;
  color: $gk-accent-blue;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.12em;
}

.summary-rule {
  width: 34px;
  height: 1px;
  background: rgba(74, 124, 116, 0.24);
}

.summary-copy {
  display: grid;
}

.summary-text,
.summary-accessible {
  grid-area: 1 / 1;
  margin: 0;
  font-family: 'LXGW WenKai', 'STKaiti', 'KaiTi', serif;
  font-size: 15px;
  line-height: 1.95;
  white-space: pre-wrap;
}

.summary-text {
  color: #5a6560;
}

.summary-placeholder {
  visibility: hidden;
  user-select: none;
}

.summary-accessible {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: normal;
  border: 0;
}

.summary-cursor {
  display: inline-block;
  width: 2px;
  height: 1.05em;
  margin-left: 3px;
  vertical-align: -0.14em;
  background: $gk-accent-blue;
  animation: summary-cursor-blink 0.72s steps(1) infinite;
}

@keyframes summary-cursor-blink {
  0%, 49% { opacity: 1; }
  50%, 100% { opacity: 0; }
}

// 正文：github-markdown-css 负责基础排版，这里按页面主题收口配色与字体
// 嵌套在 .reader-card 下以提高优先级，压过 .markdown-body 的默认样式
.reader-card .reader-content {
  font-size: 18px;
  line-height: 1.9;
  color: #2b2b2f;
  background: transparent;
  font-family: 'LXGW WenKai', 'STKaiti', 'KaiTi', serif;

  :deep(h1), :deep(h2), :deep(h3), :deep(h4) { color: #2b2b2f; font-family: inherit; }
  :deep(h1) { font-size: 1.6em; border-bottom: 1px solid rgba(0, 0, 0, 0.08); padding-bottom: 0.3em; }
  :deep(h2) { font-size: 1.35em; border-bottom: 1px solid rgba(0, 0, 0, 0.06); padding-bottom: 0.3em; }
  :deep(p) { margin: 0 0 14px; }
  :deep(ul), :deep(ol) { padding-left: 20px; margin: 0 0 14px; li { margin-bottom: 6px; } }
  :deep(img) { max-width: 100%; height: auto; border-radius: 8px; }
  :deep(pre) { background: #f6f8f7; border: 1px solid rgba(74, 124, 116, 0.13); border-radius: 10px; padding: 16px 20px; }
  :deep(code) { font-family: $blog-font-mono; }
  :deep(pre code) { color: #2f3a36; background: transparent; font-size: 15px; line-height: 1.7; }
  :deep(.katex) { font-size: 1.08em; }
  :deep(.katex .mord:not(:has(*)):not(.mathnormal):not(.cjk_fallback):not(.text)) { font-size: 0.82em; }
  :deep(.katex .cjk_fallback) { font-family: $blog-font-wenkai; font-style: normal; font-size: 0.82em; }
  :deep(.markdown-callout) { padding: 12px; }
  :deep(.markdown-callout__header) { margin-bottom: 6px; }
  :deep(.markdown-callout--answer > .markdown-callout__summary) { padding: 3px 12px; }
  :deep(.markdown-callout--answer > .markdown-callout__body) { padding: 0 12px 12px; }
  :deep(.katex-display) {
    max-width: 100%;
    overflow-x: auto;
    overflow-y: hidden;
    padding: 8px 0 12px;
  }
  :deep(blockquote) {
    margin: 14px 0 16px;
    padding: 9px 14px;
    color: #5d625e;
    background: rgba(139, 155, 145, 0.075);
    border-left: 3px solid #8b9b91;
    border-radius: 0 6px 6px 0;
    font-size: 0.94em;
    line-height: 1.72;
  }
  :deep(blockquote p) {
    margin: 0;
  }
  :deep(blockquote > :first-child) {
    margin-top: 0;
  }
  :deep(blockquote > :last-child) {
    margin-bottom: 0;
  }
  :deep(a) { color: #4f6ef2; }
  :deep(table) { display: block; overflow-x: auto; }
}

.engagement-section {
  margin-top: 24px;
  padding: 30px 34px 34px;
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(14px);
  scroll-margin-top: 22px;
}

.engagement-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid rgba(74, 124, 116, 0.14);

  .engagement-kicker {
    display: block;
    margin-bottom: 5px;
    color: #6b8f86;
    font-family: $blog-font-mono;
    font-size: 9px;
    font-weight: 700;
    letter-spacing: 2px;
  }

  h2 {
    margin: 0;
    color: #2b3531;
    font-family: $blog-font-kaiti;
    font-size: 23px;
  }

  .engagement-count {
    flex: none;
    color: #8a918e;
    font-size: 12px;
  }
}

.comment-login {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 20px;
  padding: 14px 16px;
  border-left: 3px solid rgba(74, 124, 116, 0.42);
  background: rgba(74, 124, 116, 0.06);
  color: #69736f;
  font-size: 13px;

  i { color: $gk-accent-blue; font-size: 18px; }

  span { flex: 1; }

  button {
    padding: 5px 13px;
    border: 1px solid rgba(74, 124, 116, 0.25);
    border-radius: 6px;
    background: transparent;
    color: $gk-accent-blue;
    cursor: pointer;
  }
}

.comment-composer {
  display: flex;
  gap: 14px;
  margin-top: 20px;
  padding: 18px;
  border: 1px solid rgba(74, 124, 116, 0.12);
  border-radius: 8px;
  background: rgba(246, 244, 236, 0.54);
}

.composer-avatar {
  flex: none;
}

.composer-body {
  min-width: 0;
  flex: 1;

  :deep(.el-textarea__inner) {
    border-color: rgba(74, 124, 116, 0.15);
    background: rgba(255, 255, 255, 0.72);
    font-family: $blog-font-body;
    line-height: 1.7;
  }
}

.composer-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 10px;

  span { color: #9a9f9d; font-size: 11px; }

  button {
    flex: none;
    padding: 7px 16px;
    border: 0;
    border-radius: 7px;
    background: $gk-accent-blue;
    color: #fff;
    font-size: 13px;
    cursor: pointer;

    &:disabled {
      cursor: default;
      opacity: 0.45;
    }
  }
}

.comment-list {
  min-height: 110px;
  margin-top: 8px;
}

.comment-item {
  display: flex;
  gap: 14px;
  padding: 20px 0;
  border-bottom: 1px solid rgba(74, 124, 116, 0.1);
}

.comment-avatar {
  flex: none;
  border: 2px solid rgba(255, 255, 255, 0.9);
  box-shadow: 0 2px 8px rgba(68, 82, 77, 0.12);
  color: #5e7069;
  font-size: 13px;
}

.comment-main {
  min-width: 0;
  flex: 1;

  p {
    margin: 9px 0 8px;
    color: #3e4844;
    font-size: 14px;
    line-height: 1.8;
    white-space: pre-wrap;
    overflow-wrap: anywhere;
  }
}

.comment-meta {
  display: flex;
  align-items: center;
  gap: 10px;

  b { color: #34443f; font-size: 13px; }
  span { color: #969d99; font-size: 11px; }
}

.comment-delete {
  margin-left: auto;
  padding: 0;
  border: 0;
  background: transparent;
  color: #ad7862;
  font-size: 11px;
  cursor: pointer;

  &:hover { text-decoration: underline; }
}

.comment-foot {
  display: flex;
  align-items: center;
  gap: 14px;
  color: #919995;
  font-size: 11px;

  button {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 0;
    border: 0;
    background: transparent;
    color: #7f8d87;
    font-size: 11px;
    cursor: pointer;

    &:hover,
    &.active { color: #a86145; }

    &.reply-toggle {
      color: #5b766e;
      text-decoration: underline;
      text-underline-offset: 3px;
    }
  }
}

.reply-composer {
  margin-top: 10px;
  padding: 11px;
  border: 1px solid rgba(74, 124, 116, 0.14);
  border-radius: 8px;
  background: rgba(246, 244, 236, 0.54);

  :deep(.el-textarea__inner) {
    border-color: rgba(74, 124, 116, 0.15);
    background: rgba(255, 255, 255, 0.78);
    font-family: $blog-font-body;
    line-height: 1.65;
  }
}

.reply-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 8px;

  button {
    padding: 5px 12px;
    border: 1px solid rgba(74, 124, 116, 0.2);
    border-radius: 6px;
    background: transparent;
    color: #6a7771;
    font-size: 12px;
    cursor: pointer;

    &:last-child {
      border-color: transparent;
      background: $gk-accent-blue;
      color: #fff;
    }

    &:disabled {
      cursor: default;
      opacity: 0.45;
    }
  }
}

.comment-replies {
  min-height: 38px;
  margin-top: 10px;
  padding: 2px 0 2px 13px;
  border-left: 2px solid rgba(74, 124, 116, 0.16);
}

.reply-item {
  display: flex;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px dashed rgba(74, 124, 116, 0.12);

  &:last-child { border-bottom: 0; }

  .comment-avatar {
    font-size: 11px;
  }

  .reply-main {
    min-width: 0;
    flex: 1;

    p {
      margin: 6px 0 5px;
      color: #48524e;
      font-size: 13px;
      line-height: 1.7;
    }
  }

  .reply-target {
    color: #6e8d84;
  }
}

.reply-empty {
  padding: 9px 0;
  color: #9aa19e;
  font-size: 12px;
}

.comment-pager {
  display: flex;
  justify-content: center;
  padding-top: 20px;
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
  .reader-heading { gap: 12px; }
  .reader-heading :deep(.edit-article-btn) { padding: 0 10px; margin-top: 1px; }
  .reader-title { font-size: 21px; }
  .reader-summary { padding: 16px 16px 17px; margin-bottom: 24px; }
  .summary-text { font-size: 14px; line-height: 1.9; }
  .reader-actions { gap: 7px; }
  .action-button { padding: 0 10px; }
  .engagement-section { padding: 22px 16px 24px; }
  .comment-composer { padding: 14px; }
  .composer-actions {
    align-items: flex-end;
    flex-direction: column;
    gap: 8px;
  }
}

@media (max-width: 1120px) {
  .detail-inner-with-toc {
    max-width: 860px;
  }

  .article-shell-rail {
    display: block;
  }

  .reader-toc-rail {
    display: none;
  }

  .toc-mobile {
    position: fixed;
    right: 18px;
    bottom: 20px;
    z-index: 20;
    display: block;

    .toc-drawer {
      position: relative;
    }
  }
}

@media (prefers-reduced-motion: reduce) {
  .summary-cursor { animation: none; }
}
</style>
