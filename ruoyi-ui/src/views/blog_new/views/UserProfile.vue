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
    <div v-else class="profile-container">
      <!-- 资料卡 -->
      <section class="profile-card">
        <div class="profile-decor"></div>
        <div class="profile-body">
          <el-avatar :size="96" :src="userAvatar" class="profile-avatar">{{ userInitial }}</el-avatar>
          <div class="profile-name">{{ userName }}</div>
          <p class="profile-bio">{{ userBio || '这个人很懒，还没有写介绍 ~' }}</p>
          <div class="profile-info">
            <div class="info-row"><i class="el-icon-male"></i><span>性别：{{ sexDisplay }}</span></div>
            <div class="info-row"><i class="el-icon-message"></i><span>邮箱：{{ emailDisplay }}</span></div>
            <div class="info-row"><i class="el-icon-phone-outline"></i><span>手机号：{{ phoneDisplay }}</span></div>
          </div>
          <el-button size="small" plain icon="el-icon-edit" class="bio-edit-btn" @click="openEditDialog">编辑资料</el-button>
        </div>
      </section>

      <!-- 编辑资料弹窗 -->
      <el-dialog title="编辑个人资料" :visible.sync="bioDialog.visible" width="480px" append-to-body>
        <el-form :model="bioDialog" label-width="70px">
          <el-form-item label="昵称">
            <el-input v-model="bioDialog.nickName" maxlength="30" placeholder="请输入昵称"></el-input>
          </el-form-item>
          <el-form-item label="性别">
            <el-select v-model="bioDialog.sex" placeholder="请选择性别" style="width: 100%">
              <el-option label="男" value="0"></el-option>
              <el-option label="女" value="1"></el-option>
              <el-option label="保密" value="2"></el-option>
            </el-select>
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="bioDialog.email" placeholder="请输入邮箱"></el-input>
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="bioDialog.phonenumber" placeholder="请输入手机号"></el-input>
          </el-form-item>
          <el-form-item label="简介">
            <el-input v-model="bioDialog.remark" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="介绍一下你自己 ~"></el-input>
          </el-form-item>
        </el-form>
        <span slot="footer" class="dialog-footer">
          <el-button @click="bioDialog.visible = false">取 消</el-button>
          <el-button type="primary" :loading="bioDialog.saving" @click="saveBio">保 存</el-button>
        </span>
      </el-dialog>

      <!-- 数据统计卡片 -->
      <section class="stats-card">
        <h3 class="card-title"><i class="el-icon-data-analysis"></i> 我的数据</h3>
        <div class="stats-grid">
          <div class="stat-item">
            <span class="stat-num accent-blue">{{ stat.articleCount }}</span>
            <span class="stat-label">文章</span>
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

      <div class="agg-grid">
        <!-- 文章分类聚合 -->
        <section class="agg-card">
          <h3 class="card-title"><i class="el-icon-folder-opened"></i> 文章分类</h3>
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
          <h3 class="card-title"><i class="el-icon-price-tag"></i> 标签云</h3>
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
import { getUserProfile, updateUserProfile } from '@/views/blog/api/article'
import { Message } from 'element-ui'

export default {
  name: 'UserProfile',
  data() {
    return {
      profile: { user: {}, statistics: {}, categories: [], tags: [] },
      bioDialog: { visible: false, nickName: '', sex: '2', email: '', phonenumber: '', remark: '', saving: false }
    }
  },
  computed: {
    loggedIn() {
      return !!this.$store.state.user.token
    },
    userAvatar() {
      const baseUrl = process.env.VUE_APP_BASE_API || ''
      const avatar = this.profile.user.avatar || this.$store.state.user.avatar
      if (!avatar) return ''
      return avatar.startsWith('http') ? avatar : baseUrl + avatar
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
    emailDisplay() { return this.profile.user.email || '未填写' },
    phoneDisplay() { return this.profile.user.phonenumber || '未填写' },
    stat() {
      const s = this.profile.statistics || {}
      return {
        articleCount: s.articleCount ?? 0,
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
      try {
        const res = await getUserProfile()
        if (res.code === 0 || res.code === 200) {
          const data = res.data || res
          this.profile = {
            user: data.user || {},
            statistics: data.statistics || {},
            categories: data.categories || [],
            tags: data.tags || []
          }
        }
      } catch (error) {
        console.error('加载个人主页失败:', error)
      }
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
    },
    /** 保存个人资料（昵称/性别/邮箱/手机号/简介） */
    async saveBio() {
      this.bioDialog.saving = true
      try {
        const res = await updateUserProfile({
          nickName: this.bioDialog.nickName,
          sex: this.bioDialog.sex,
          email: this.bioDialog.email,
          phonenumber: this.bioDialog.phonenumber,
          remark: this.bioDialog.remark
        })
        if (res.code === 0 || res.code === 200) {
          this.bioDialog.visible = false
          Message.success('资料已更新')
          this.getProfile()
        } else {
          Message.error(res.msg || '保存失败')
        }
      } catch (error) {
        Message.error('保存失败：' + (error && error.message ? error.message : '网络异常'))
      } finally {
        this.bioDialog.saving = false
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
      const colors = ['', 'success', 'warning', 'danger', 'info']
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

.profile-container { max-width: 1000px; margin: 0 auto; display: flex; flex-direction: column; gap: 20px; }

/* 资料卡 */
.profile-card { border-radius: $radius; overflow: hidden; background: #fff; box-shadow: 0 2px 12px rgba(0,0,0,0.06);
  .profile-decor { height: 90px; background: linear-gradient(120deg,$accent-blue,$accent-purple); }
  .profile-body { text-align: center; padding: 0 24px 32px; margin-top: -48px;
    .profile-avatar { border: 4px solid #fff; box-shadow: 0 4px 14px rgba(0,0,0,0.15); }
    .profile-name { margin-top: 14px; font-size: 24px; font-weight: 700; color: #2F2F38; }
    .profile-bio { margin: 10px auto 0; max-width: 560px; font-size: 14px; color: $text-gray; line-height: 1.7; }
    .profile-info { margin: 14px auto 0; max-width: 560px; display: flex; justify-content: center; flex-wrap: wrap; gap: 6px 22px;
      .info-row { display: inline-flex; align-items: center; gap: 5px; font-size: 13px; color: #7a7a84;
        i { color: $accent-blue; } } }
    .bio-edit-btn { margin-top: 16px; } } }

/* 通用卡片标题 */
.card-title { display: flex; align-items: center; gap: 6px; margin: 0; padding: 18px 20px; font-size: 16px; color: #2F2F38; border-bottom: 1px solid #f0f0f0;
  i { color: $accent-blue; } }

/* 数据统计 */
.stats-card { border-radius: $radius; background: #fff; overflow: hidden; box-shadow: 0 2px 12px rgba(0,0,0,0.06); }
.stats-grid { display: flex; padding: 20px;
  .stat-item { flex: 1; text-align: center; display: flex; flex-direction: column; gap: 6px; border-right: 1px solid #f0f0f0;
    &:last-child { border-right: none; }
    .stat-num { font-size: 26px; font-weight: 700; }
    .stat-label { font-size: 13px; color: $text-gray; } } }
.accent-blue { color: $accent-blue; } .accent-green { color: $accent-green; }
.accent-red { color: $accent-red; } .accent-orange { color: $accent-orange; }
.accent-purple { color: $accent-purple; }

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
  .agg-grid { grid-template-columns: 1fr; }
  .stats-grid { flex-wrap: wrap; .stat-item { flex: 0 0 33.33%; border-bottom: 1px solid #f0f0f0; padding: 12px 0; } }
}
</style>