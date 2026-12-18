<template>
  <div class="user-profile-page">
    <!-- 未登录引导 -->
    <div v-if="!loggedIn" class="login-guard">
      <div class="guard-card">
        <i class="el-icon-user guard-icon"></i>
        <h2>请先登录</h2>
        <p>登录后才能查看你的个人主页与统计数据</p>
        <el-button type="primary" round @click="goLogin">去登录</el-button>
      </div>
    </div>

    <!-- 个人主页内容 -->
    <div v-else v-loading="loading" class="profile-container">
      <div v-if="loadError" class="profile-error">
        <i class="el-icon-warning-outline"></i>
        <span>{{ loadError }}</span>
        <el-button link type="primary" @click="getProfile">重新加载</el-button>
      </div>

      <!-- 资料卡 -->
      <section class="profile-card">
        <div class="profile-decor"></div>
        <div class="profile-body">
          <el-upload
            ref="avatarUpload"
            class="avatar-uploader"
            action="#"
            accept=".jpg,.jpeg,.png,.gif,.webp,.bmp"
            :show-file-list="false"
            :before-upload="beforeAvatarUpload"
            :http-request="uploadUserAvatar"
            :disabled="avatarUploading"
          >
            <button
              type="button"
              class="avatar-trigger"
              aria-label="更换头像"
              :disabled="avatarUploading"
            >
              <el-avatar :key="userAvatar" :size="96" :src="userAvatar" class="profile-avatar">
                {{ userInitial }}
              </el-avatar>
              <span class="avatar-overlay">
                <i :class="avatarUploading ? 'el-icon-loading' : 'el-icon-camera'"></i>
                <span>{{ avatarUploading ? '上传中' : '更换头像' }}</span>
              </span>
            </button>
          </el-upload>
          <div class="profile-name">{{ userName }}</div>
          <p class="profile-bio">{{ userBio || '这个人很懒，还没有写介绍 ~' }}</p>
          <div class="profile-info">
            <div class="info-row"><i :class="sexIcon"></i><span>性别：{{ sexDisplay }}</span></div>
            <div class="info-row"><i class="el-icon-message"></i><span>邮箱：{{ emailDisplay }}</span></div>
            <div class="info-row"><i class="el-icon-phone-outline"></i><span>手机号：{{ phoneDisplay }}</span></div>
          </div>
          <el-button size="small" plain icon="el-icon-edit" class="bio-edit-btn" @click="openEditDialog">编辑资料</el-button>
        </div>
      </section>

      <!-- 账号安全 -->
      <section class="security-card">
        <div class="security-copy">
          <span class="security-icon"><i class="el-icon-lock"></i></span>
          <div>
            <h3>账号安全</h3>
            <p>修改当前密码，或通过绑定邮箱找回密码</p>
          </div>
        </div>
        <div class="security-actions">
          <el-button icon="el-icon-edit-outline" @click="openPasswordDialog('change')">修改密码</el-button>
          <el-button type="primary" plain icon="el-icon-key" @click="openPasswordDialog('forgot')">忘记密码</el-button>
        </div>
      </section>

      <!-- 编辑资料弹窗 -->
      <el-dialog
        title="编辑个人资料"
        v-model="bioDialog.visible"
        width="min(480px, 92vw)"
        class="profile-dialog"
        append-to-body
        :close-on-click-modal="!bioDialog.saving"
        :close-on-press-escape="!bioDialog.saving"
        :show-close="!bioDialog.saving"
        @closed="resetBioDialog"
      >
        <el-form ref="bioForm" :model="bioDialog" :rules="bioRules" label-width="76px">
          <el-form-item label="昵称" prop="nickName">
            <el-input v-model="bioDialog.nickName" maxlength="30" placeholder="请输入昵称"></el-input>
          </el-form-item>
          <el-form-item label="性别" prop="sex">
            <el-select v-model="bioDialog.sex" placeholder="请选择性别" style="width: 100%">
              <el-option label="男" value="0"></el-option>
              <el-option label="女" value="1"></el-option>
              <el-option label="保密" value="2"></el-option>
            </el-select>
          </el-form-item>
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="bioDialog.email" maxlength="50" placeholder="请输入邮箱"></el-input>
          </el-form-item>
          <el-form-item label="手机号" prop="phonenumber">
            <el-input v-model="bioDialog.phonenumber" maxlength="11" placeholder="请输入手机号"></el-input>
          </el-form-item>
          <el-form-item label="简介" prop="remark">
            <el-input v-model="bioDialog.remark" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="介绍一下你自己 ~"></el-input>
          </el-form-item>
        </el-form>
        <template #footer><span class="dialog-footer">
          <el-button @click="bioDialog.visible = false">取 消</el-button>
          <el-button type="primary" :loading="bioDialog.saving" @click="saveBio">保 存</el-button>
        </span></template>
      </el-dialog>

      <BlogPasswordDialog
        v-model:visible="passwordDialog.visible"
        :mode="passwordDialog.mode"
        :initial-email="emailDisplay === '未填写' ? '' : emailDisplay"
        @success="onPasswordSuccess"
      />

      <!-- 数据统计卡片 -->
      <section class="stats-card">
        <h3 class="card-title"><i class="el-icon-data-analysis"></i> 我的数据</h3>
        <div class="stats-grid">
          <div class="stat-item">
            <span class="stat-num accent-blue">{{ stat.articleCount }}</span>
            <span class="stat-label">全部文章</span>
          </div>
          <div class="stat-item">
            <span class="stat-num accent-slate">{{ stat.draftCount }}</span>
            <span class="stat-label">草稿</span>
          </div>
          <div class="stat-item">
            <span class="stat-num accent-green">{{ stat.viewCount }}</span>
            <span class="stat-label">浏览</span>
          </div>
          <div class="stat-item">
            <span class="stat-num accent-red">{{ stat.likeCount }}</span>
            <span class="stat-label">点赞</span>
          </div>
          <div class="stat-item">
            <span class="stat-num accent-orange">{{ stat.commentCount }}</span>
            <span class="stat-label">评论</span>
          </div>
          <div class="stat-item">
            <span class="stat-num accent-purple">{{ stat.tagCount }}</span>
            <span class="stat-label">标签</span>
          </div>
        </div>
      </section>

      <section class="favorites-card">
        <h3 class="card-title">
          <span><i class="el-icon-collection-tag"></i> 我的收藏</span>
          <span class="title-note">{{ favoriteTotal }} 篇</span>
        </h3>
        <div v-loading="favoriteLoading" class="favorite-list">
          <article
            v-for="article in favoriteArticles"
            :key="article.id"
            class="favorite-item"
            tabindex="0"
            role="link"
            @click="goArticle(article.id)"
            @keydown.enter="goArticle(article.id)"
          >
            <div class="favorite-main">
              <div class="favorite-meta">
                <span>{{ article.categoryName || '未分类' }}</span>
                <span>收藏于 {{ formatDate(article.favoriteTime) }}</span>
              </div>
              <h4>{{ article.title }}</h4>
              <p>{{ article.summary || '暂无摘要' }}</p>
            </div>
            <button type="button" class="favorite-remove" title="取消收藏" @click.stop="removeFavorite(article)">
              <i class="el-icon-delete"></i>
            </button>
          </article>
          <el-empty
            v-if="!favoriteLoading && !favoriteArticles.length"
            description="还没有收藏文章"
            :image-size="76"
          />
        </div>
      </section>

      <div class="agg-grid">
        <!-- 文章分类聚合 -->
        <section class="agg-card">
          <h3 class="card-title">
            <span><i class="el-icon-folder-opened"></i> 文章分类</span>
            <span class="title-note">仅统计已发布文章</span>
          </h3>
          <div v-if="profile.categories.length" class="category-list">
            <div v-for="cat in profile.categories" :key="cat.id" class="category-item">
              <i class="el-icon-folder icon"></i>
              <span class="name">{{ cat.name }}</span>
              <span class="count">{{ cat.articleCount }}</span>
            </div>
          </div>
          <div v-else class="empty-tip">
            <el-empty description="暂无已发布文章" :image-size="80"></el-empty>
          </div>
        </section>

        <!-- 文章标签聚合（标签云） -->
        <section class="agg-card">
          <h3 class="card-title">
            <span><i class="el-icon-price-tag"></i> 标签云</span>
            <span class="title-note">仅统计已发布文章</span>
          </h3>
          <div v-if="profile.tags.length" class="tag-cloud">
            <el-tag
              v-for="(tag, index) in profile.tags"
              :key="tag.id"
              :class="'size-' + tagSize(tag.articleCount)"
              :type="tagColor(index)"
              effect="light"
              class="tag-chip"
            >{{ tag.name }} <span class="tag-count">{{ tag.articleCount }}</span></el-tag>
          </div>
          <div v-else class="empty-tip">
            <el-empty description="暂无标签" :image-size="80"></el-empty>
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<script>
import { getUserProfile, updateUserProfile } from '@shared/api/blog_article/article'
import { listFavoriteArticles, toggleArticleFavorite } from '@shared/api/blog_article/article'
import { uploadAvatar } from '@shared/api/system/user'
import BlogPasswordDialog from '@/components/BlogPasswordDialog.vue'
import { resolveResourceUrl } from '@shared/utils/blogResource'
import { validEmail } from '@shared/utils/validate'
import { ElMessage } from 'element-plus'

const AVATAR_MAX_SIZE = 5 * 1024 * 1024
const AVATAR_EXTENSIONS = ['jpg', 'jpeg', 'png', 'gif', 'webp', 'bmp']
const AVATAR_MIME_TYPES = ['image/jpeg', 'image/png', 'image/gif', 'image/webp', 'image/bmp', 'image/x-ms-bmp']

export default {
  name: 'UserProfile',
  components: { BlogPasswordDialog },
  data() {
    return {
      profile: { user: {}, statistics: {}, categories: [], tags: [] },
      bioDialog: { visible: false, nickName: '', sex: '2', email: '', phonenumber: '', remark: '', saving: false },
      passwordDialog: { visible: false, mode: 'change' },
      loading: false,
      favoriteLoading: false,
      favoriteArticles: [],
      favoriteTotal: 0,
      loadError: '',
      avatarUploading: false,
      bioRules: {
        nickName: [
          {
            validator: (rule, value, callback) => {
              if (!value || !value.trim()) {
                callback(new Error('昵称不能为空'))
              } else {
                callback()
              }
            },
            trigger: 'blur'
          }
        ],
        sex: [
          { required: true, message: '请选择性别', trigger: 'change' }
        ],
        email: [
          {
            validator: (rule, value, callback) => {
              const email = (value || '').trim()
              if (!email || validEmail(email)) {
                callback()
              } else {
                callback(new Error('请输入正确的邮箱地址'))
              }
            },
            trigger: 'blur'
          }
        ],
        phonenumber: [
          {
            validator: (rule, value, callback) => {
              const phone = (value || '').trim()
              if (!phone || /^1[3-9]\d{9}$/.test(phone)) {
                callback()
              } else {
                callback(new Error('请输入正确的手机号码'))
              }
            },
            trigger: 'blur'
          }
        ]
      }
    }
  },
  computed: {
    loggedIn() {
      return !!this.$store.state.user.token
    },
    userAvatar() {
      const avatar = this.profile.user.avatar || this.$store.state.user.avatar
      return resolveResourceUrl(avatar)
    },
    userName() {
      return this.profile.user.nickName || this.$store.state.user.nickName || this.$store.state.user.name || '用户'
    },
    userInitial() { return this.userName.charAt(0).toUpperCase() },
    userBio() { return this.profile.user.remark || '' },
    /** 性别显示文案 */
    sexDisplay() {
      const map = { '0': '男', '1': '女', '2': '保密' }
      return map[String(this.profile.user.sex)] || '保密'
    },
    sexIcon() {
      const map = { '0': 'el-icon-male', '1': 'el-icon-female', '2': 'el-icon-lock' }
      return map[String(this.profile.user.sex)] || 'el-icon-lock'
    },
    emailDisplay() { return this.profile.user.email || '未填写' },
    phoneDisplay() { return this.profile.user.phonenumber || '未填写' },
    stat() {
      const s = this.profile.statistics || {}
      return {
        articleCount: s.articleCount ?? 0,
        draftCount: s.draftCount ?? 0,
        viewCount: s.viewCount ?? 0,
        likeCount: s.likeCount ?? 0,
        commentCount: s.commentCount ?? 0,
        tagCount: s.tagCount ?? 0
      }
    }
  },
  watch: {
    // 弹窗里登录成功后就地加载数据；退出登录后本页已无内容可看，回博客首页
    loggedIn(val) {
      if (val) {
        this.getProfile()
      } else {
        this.$router.replace('/blog/home').catch(() => {})
      }
    }
  },
  created() {
    if (this.loggedIn) {
      this.getProfile()
    } else {
      this.goLogin()
    }
  },
  methods: {
    /** 拉取个人主页聚合数据 */
    async getProfile() {
      this.loading = true
      this.loadError = ''
      try {
        const res = await getUserProfile()
        if (res.code !== 0 && res.code !== 200) {
          throw new Error(res.msg || '加载个人主页失败')
        }
        const data = res.data || res
        this.profile = {
          user: data.user || {},
          statistics: data.statistics || {},
          categories: data.categories || [],
          tags: data.tags || []
        }
        this.getFavorites()
      } catch (error) {
        this.loadError = error && error.message ? error.message : '加载个人主页失败，请稍后重试'
      } finally {
        this.loading = false
      }
    },
    async getFavorites() {
      if (!this.loggedIn) return
      this.favoriteLoading = true
      try {
        const res = await listFavoriteArticles({ pageNum: 1, pageSize: 6 })
        if (res.code === 0 || res.code === 200) {
          this.favoriteArticles = res.rows || []
          this.favoriteTotal = res.total || 0
        }
      } catch (error) {
        console.error('加载收藏文章失败:', error)
      } finally {
        this.favoriteLoading = false
      }
    },
    goArticle(id) {
      this.$router.push({ name: 'ArticleDetail', params: { id } }).catch(() => {})
    },
    async removeFavorite(article) {
      try {
        const res = await toggleArticleFavorite(article.id)
        if ((res.code === 0 || res.code === 200) && !res.data.favorited) {
          this.favoriteArticles = this.favoriteArticles.filter(item => item.id !== article.id)
          this.favoriteTotal = Math.max(0, this.favoriteTotal - 1)
          ElMessage.success('已取消收藏')
        }
      } catch (error) {
        ElMessage.error('取消收藏失败')
      }
    },
    formatDate(value) {
      if (!value) return ''
      return String(value).replace('T', ' ').slice(0, 10)
    },
    /** 未登录（/blog/** 可匿名进入，本页需登录）：原地弹登录框，关掉不登就回首页 */
    goLogin() {
      this.$store.dispatch('blogLogin/open', { fallbackOnClose: '/blog/home' })
    },
    /** 打开编辑资料弹窗，预填当前资料 */
    openEditDialog() {
      const u = this.profile.user || {}
      this.bioDialog.nickName = u.nickName || ''
      this.bioDialog.sex = u.sex != null ? String(u.sex) : '2'
      this.bioDialog.email = u.email || ''
      this.bioDialog.phonenumber = u.phonenumber || ''
      this.bioDialog.remark = this.userBio || ''
      this.bioDialog.visible = true
      this.$nextTick(() => {
        if (this.$refs.bioForm) this.$refs.bioForm.clearValidate()
      })
    },
    /** 保存个人资料（昵称/性别/邮箱/手机号/简介） */
    saveBio() {
      this.$refs.bioForm.validate(async valid => {
        if (!valid) return

        const payload = {
          nickName: this.bioDialog.nickName.trim(),
          sex: String(this.bioDialog.sex),
          email: this.bioDialog.email.trim(),
          phonenumber: this.bioDialog.phonenumber.trim(),
          remark: this.bioDialog.remark.trim()
        }

        this.bioDialog.saving = true
        try {
          const res = await updateUserProfile(payload)
          if (res.code === 0 || res.code === 200) {
            this.profile.user = { ...this.profile.user, ...payload }
            this.$store.commit('SET_NICK_NAME', payload.nickName)
            this.bioDialog.visible = false
            ElMessage.success('资料已更新')
          } else {
            ElMessage.error(res.msg || '保存失败')
          }
        } catch (error) {
          ElMessage.error('保存失败：' + (error && error.message ? error.message : '网络异常'))
        } finally {
          this.bioDialog.saving = false
        }
      })
    },
    resetBioDialog() {
      this.bioDialog.saving = false
      this.$nextTick(() => {
        if (this.$refs.bioForm) this.$refs.bioForm.clearValidate()
      })
    },
    openPasswordDialog(mode) {
      this.passwordDialog.mode = mode
      this.passwordDialog.visible = true
    },
    onPasswordSuccess(mode) {
      if (mode !== 'forgot') return
      this.$store.dispatch('FedLogOut').then(() => {
        this.$router.replace('/blog/login')
      })
    },
    /** 头像上传前校验格式和大小 */
    beforeAvatarUpload(file) {
      const extension = (file.name.split('.').pop() || '').toLowerCase()
      if (!AVATAR_EXTENSIONS.includes(extension) || (file.type && !AVATAR_MIME_TYPES.includes(file.type))) {
        ElMessage.error('仅支持 JPG、PNG、GIF、WEBP、BMP 格式的图片')
        return false
      }
      if (file.size > AVATAR_MAX_SIZE) {
        ElMessage.error('头像大小不能超过 5MB')
        return false
      }
      return true
    },
    /** 上传头像并同步到 Vuex，导航栏会立即刷新 */
    async uploadUserAvatar({ file, onSuccess, onError }) {
      const formData = new FormData()
      formData.append('avatarfile', file)
      this.avatarUploading = true
      try {
        const res = await uploadAvatar(formData)
        if ((res.code !== 0 && res.code !== 200) || !res.imgUrl) {
          throw new Error(res.msg || '头像上传失败')
        }
        this.profile.user = { ...this.profile.user, avatar: res.imgUrl }
        this.$store.commit('SET_AVATAR', resolveResourceUrl(res.imgUrl))
        ElMessage.success('头像已更新')
        if (onSuccess) onSuccess(res)
      } catch (error) {
        const message = error && error.message ? error.message : '头像上传失败'
        ElMessage.error('头像上传失败：' + message)
        if (onError) onError(error)
      } finally {
        this.avatarUploading = false
        this.$nextTick(() => {
          if (this.$refs.avatarUpload) this.$refs.avatarUpload.clearFiles()
        })
      }
    },
    /** 按文章数映射标签云字号档位（1-3 级） */
    tagSize(count) {
      if (count >= 5) return 'xl'
      if (count >= 3) return 'lg'
      return 'md'
    },
    /** 标签云配色轮换 */
    tagColor(index) {
      const colors = ['primary', 'success', 'warning', 'danger', 'info']
      return colors[index % colors.length]
    }
  }
}
</script>

<style lang="scss" scoped>
$bg-light: #F5F5F7; $card-dark: #1A2A3A; $accent-red: #E64545; $accent-orange: #FF6B4A;
$accent-green: #2FBF71; $accent-purple: #8B5CF6; $accent-blue: #3B82F6;
$text-white: #FFFFFF; $text-gray: #8c8c8c; $radius: 14px;

.user-profile-page { min-height: calc(100vh - 64px); background: $bg-light; padding: 32px 24px 60px;
  background-image: radial-gradient(ellipse at 15% 10%,rgba($accent-purple,0.03) 0%,transparent 50%), radial-gradient(ellipse at 85% 80%,rgba($accent-blue,0.03) 0%,transparent 50%);
}

/* 未登录引导 */
.login-guard { max-width: 480px; margin: 0 auto; padding-top: 80px;
  .guard-card { background: #fff; border-radius: $radius; text-align: center; padding: 56px 32px; box-shadow: 0 2px 12px rgba(0,0,0,0.06);
    .guard-icon { font-size: 64px; color: $accent-blue; }
    h2 { margin: 16px 0 8px; color: #2F2F38; }
    p { color: $text-gray; margin-bottom: 24px; } } }

.profile-container { max-width: 1000px; min-height: 320px; margin: 0 auto; display: flex; flex-direction: column; gap: 20px; }

.profile-error { display: flex; align-items: center; gap: 8px; padding: 12px 16px; color: #A33A3A; background: #FFF1F0; border: 1px solid #FFD6D2; border-radius: 8px;
  .el-button { margin-left: auto; padding: 0; }
}

/* 资料卡 */
.profile-card { border-radius: $radius; overflow: hidden; background: #fff; box-shadow: 0 2px 12px rgba(0,0,0,0.06);
  .profile-decor { height: 90px; background: linear-gradient(120deg,$accent-blue,$accent-purple); }
  .profile-body { text-align: center; padding: 0 24px 32px; margin-top: -48px;
    .avatar-uploader { display: inline-block; width: 96px; height: 96px; vertical-align: top; }
    .avatar-trigger { position: relative; display: block; width: 96px; height: 96px; padding: 0; border: 0; border-radius: 50%; background: transparent; cursor: pointer;
      &:disabled { cursor: wait; }
      &:disabled .avatar-overlay { opacity: 1; }
      &:hover .avatar-overlay, &:focus-visible .avatar-overlay { opacity: 1; }
      &:focus-visible { outline: 3px solid rgba($accent-blue,0.35); outline-offset: 2px; }
    }
    .avatar-overlay { position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 4px; color: #fff; font-size: 12px; line-height: 1; border-radius: 50%; background: rgba(20,30,42,0.66); opacity: 0; transition: opacity 0.2s;
      i { font-size: 20px; }
    }
    .profile-avatar { box-sizing: border-box; border: 4px solid #fff; box-shadow: 0 4px 14px rgba(0,0,0,0.15); }
    .profile-name { margin-top: 14px; font-size: 24px; font-weight: 700; color: #2F2F38; }
    .profile-bio { margin: 10px auto 0; max-width: 560px; font-size: 14px; color: $text-gray; line-height: 1.7; }
    .profile-info { margin: 14px auto 0; max-width: 560px; display: flex; justify-content: center; flex-wrap: wrap; gap: 6px 22px;
      .info-row { display: inline-flex; align-items: center; gap: 5px; font-size: 13px; color: #7a7a84;
        i { color: $accent-blue; } } }
    .bio-edit-btn { margin-top: 16px; } } }

/* 账号安全 */
.security-card { display: flex; align-items: center; justify-content: space-between; gap: 24px; padding: 20px 24px; border-radius: $radius; background: #fff; box-shadow: 0 2px 12px rgba(0,0,0,0.06);
  .security-copy { display: flex; align-items: center; gap: 14px; min-width: 0;
    .security-icon { display: grid; place-items: center; width: 42px; height: 42px; flex: 0 0 42px; border-radius: 10px; color: $accent-blue; background: rgba($accent-blue,0.1);
      i { font-size: 20px; } }
    h3 { margin: 0 0 4px; font-size: 15px; color: #2F2F38; }
    p { margin: 0; color: $text-gray; font-size: 13px; line-height: 1.6; } }
  .security-actions { display: flex; flex-shrink: 0; gap: 10px; }
}

/* 通用卡片标题 */
.card-title { display: flex; align-items: center; gap: 6px; margin: 0; padding: 18px 20px; font-size: 16px; color: #2F2F38; border-bottom: 1px solid #f0f0f0;
  i { color: $accent-blue; } }
.title-note { margin-left: auto; color: $text-gray; font-size: 12px; font-weight: 400; }

/* 数据统计 */
.stats-card { border-radius: $radius; background: #fff; overflow: hidden; box-shadow: 0 2px 12px rgba(0,0,0,0.06); }
.stats-grid { display: flex; padding: 20px;
  .stat-item { flex: 1; text-align: center; display: flex; flex-direction: column; gap: 6px; border-right: 1px solid #f0f0f0;
    &:last-child { border-right: none; }
    .stat-num { font-size: 26px; font-weight: 700; }
    .stat-label { font-size: 13px; color: $text-gray; } } }
.accent-blue { color: $accent-blue; } .accent-green { color: $accent-green; }
.accent-red { color: $accent-red; } .accent-orange { color: $accent-orange; }
.accent-purple { color: $accent-purple; } .accent-slate { color: #64748B; }

.favorites-card {
  overflow: hidden;
  border-radius: $radius;
  background: #fff;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.favorite-list {
  min-height: 100px;
  padding: 4px 20px 12px;
}

.favorite-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 15px 4px;
  border-bottom: 1px solid #f0f0f0;
  cursor: pointer;
  transition: padding 0.18s ease, background 0.18s ease;

  &:last-child { border-bottom: 0; }

  &:hover,
  &:focus-visible {
    padding-right: 10px;
    padding-left: 10px;
    outline: none;
    background: rgba($accent-blue, 0.04);

    h4 { color: $accent-blue; }
  }

  .favorite-main {
    min-width: 0;
    flex: 1;
  }

  .favorite-meta {
    display: flex;
    flex-wrap: wrap;
    gap: 8px 14px;
    color: #9a9aa2;
    font-size: 11px;
  }

  h4 {
    margin: 7px 0 5px;
    color: #33343d;
    font-size: 15px;
    line-height: 1.5;
    transition: color 0.18s ease;
  }

  p {
    display: -webkit-box;
    overflow: hidden;
    margin: 0;
    color: #81818b;
    font-size: 12px;
    line-height: 1.65;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 1;
  }
}

.favorite-remove {
  display: grid;
  width: 32px;
  height: 32px;
  flex: none;
  place-items: center;
  border: 1px solid #ececf0;
  border-radius: 7px;
  background: #fff;
  color: #a0a0a8;
  cursor: pointer;
  transition: color 0.18s ease, border-color 0.18s ease, background 0.18s ease;

  &:hover {
    border-color: rgba($accent-red, 0.25);
    background: rgba($accent-red, 0.06);
    color: $accent-red;
  }
}

/* 分类/标签聚合两栏 */
.agg-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }
.agg-card { border-radius: $radius; background: #fff; overflow: hidden; box-shadow: 0 2px 12px rgba(0,0,0,0.06); min-height: 200px; }

.category-list { padding: 16px 20px; display: flex; flex-direction: column; gap: 4px;
  .category-item { display: flex; align-items: center; gap: 10px; padding: 10px 12px; border-radius: 8px; transition: background 0.2s;
    &:hover { background: rgba($accent-blue,0.06); }
    .icon { color: #FBBF24; }
    .name { flex: 1; font-size: 14px; color: #55565F; }
    .count { font-size: 12px; color: $accent-blue; background: rgba($accent-blue,0.1); padding: 2px 10px; border-radius: 12px; font-weight: 600; } } }

.tag-cloud { padding: 20px; display: flex; flex-wrap: wrap; gap: 10px; align-items: center;
  .tag-chip { cursor: default; border-radius: 20px;
    .tag-count { margin-left: 4px; opacity: 0.65; }
    &.size-xl { font-size: 18px; padding: 2px 18px; }
    &.size-lg { font-size: 15px; }
    &.size-md { font-size: 12px; opacity: 0.85; } } }

.empty-tip { padding: 12px; }

@media (max-width: 768px) {
  .user-profile-page { padding: 20px 14px 40px; }
  .profile-card .profile-body { padding-left: 16px; padding-right: 16px; }
  .security-card { align-items: stretch; flex-direction: column; gap: 16px; padding: 18px;
    .security-actions { display: grid; grid-template-columns: 1fr 1fr; }
  }
  .card-title { padding: 16px; }
  .title-note { display: none; }
  .agg-grid { grid-template-columns: 1fr; }
  .favorite-list { padding-right: 14px; padding-left: 14px; }
  .favorite-item p { -webkit-line-clamp: 2; }
  .stats-grid { padding: 12px; flex-wrap: wrap;
    .stat-item { flex: 0 0 33.33%; border-right: 1px solid #f0f0f0; border-bottom: 1px solid #f0f0f0; padding: 12px 4px;
      &:nth-child(3n) { border-right: none; }
      &:nth-last-child(-n + 3) { border-bottom: none; }
      .stat-num { font-size: 22px; }
    }
  }
}
</style>
