<template>
  <div class="navbar" :class="'nav' + navType">
    <hamburger id="hamburger-container" :is-active="sidebar.opened" class="hamburger-container" @toggleClick="toggleSideBar" />

    <breadcrumb v-if="navType == 1" id="breadcrumb-container" class="breadcrumb-container" />
    <top-nav v-if="navType == 2" id="topmenu-container" class="topmenu-container" />
    <template v-if="navType == 3">
      <logo v-show="showLogo" :collapse="false"></logo>
      <top-bar id="topbar-container" class="topbar-container" />
    </template>

    <label v-if="navType == 1 && device !== 'mobile'" class="workspace-search">
      <i class="el-icon-search" aria-hidden="true"></i>
      <input
        v-model="globalQuery"
        type="search"
        placeholder="搜索文章标题或评论内容"
        @keyup.enter="submitGlobalSearch"
      >
      <kbd>Enter</kbd>
    </label>

    <div class="right-menu">
      <template v-if="device!=='mobile'">
        <a class="topbar-site-link" :href="portalHomeUrl" target="_blank" rel="noopener">
          <i class="el-icon-top-right"></i>
          <span>访问网站</span>
        </a>

        <el-tooltip content="消息通知" effect="dark" placement="bottom">
          <header-notice id="header-notice" class="right-menu-item hover-effect" />
        </el-tooltip>

        <screenfull id="screenfull" class="right-menu-item hover-effect" />
      </template>

      <el-dropdown class="avatar-container right-menu-item hover-effect" trigger="hover">
        <div class="avatar-wrapper">
          <img :src="avatar" class="user-avatar">
          <span class="user-nickname">{{ nickName }}</span>
          <i class="el-icon-arrow-down user-arrow"></i>
        </div>
        <template #dropdown><el-dropdown-menu>
          <router-link to="/user/profile">
            <el-dropdown-item icon="el-icon-user">个人中心</el-dropdown-item>
          </router-link>
          <el-dropdown-item icon="el-icon-setting" @click="setLayout" v-if="setting">
            布局设置
          </el-dropdown-item>
          <el-dropdown-item icon="el-icon-lock" @click="lockScreen">
            锁定屏幕
          </el-dropdown-item>
          <el-dropdown-item divided icon="el-icon-switch-button" @click="logout">
            退出登录
          </el-dropdown-item>
        </el-dropdown-menu></template>
      </el-dropdown>
    </div>
  </div>
</template>

<script>
import { mapGetters } from '@/stores/compat'
import { portalUrl } from '@/utils/appUrls'
import Breadcrumb from '@/components/Breadcrumb/index.vue'
import TopNav from './TopNav/index.vue'
import TopBar from './TopBar/index.vue'
import Logo from './Sidebar/Logo.vue'
import Hamburger from '@/components/Hamburger/index.vue'
import Screenfull from '@/components/Screenfull/index.vue'
import HeaderNotice from './HeaderNotice/index.vue'

export default {
  components: {
    Breadcrumb,
    Logo,
    TopNav,
    TopBar,
    Hamburger,
    Screenfull,
    HeaderNotice
  },
  data() {
    return {
      globalQuery: ''
    }
  },
  computed: {
    ...mapGetters([
      'sidebar',
      'avatar',
      'device',
      'nickName'
    ]),
    setting: {
      get() {
        return this.$store.state.settings.showSettings
      }
    },
    navType: {
      get() {
        return this.$store.state.settings.navType
      }
    },
    showLogo: {
      get() {
        return this.$store.state.settings.sidebarLogo
      }
    },
    portalHomeUrl() {
      return portalUrl('/blog/home')
    }
  },
  methods: {
    submitGlobalSearch() {
      const keyword = this.globalQuery.trim()
      if (!keyword) {
        this.$router.push('/blog_manage/article').catch(() => {})
        return
      }
      const target = this.$route.path.includes('/comment')
        ? { path: '/blog_manage/comment', query: { keyword } }
        : { path: '/blog_manage/article', query: { keyword } }
      this.$router.push(target).catch(() => {})
    },
    toggleSideBar() {
      this.$store.dispatch('app/toggleSideBar')
    },
    setLayout(event) {
      this.$emit('setLayout')
    },
    lockScreen() {
      const currentPath = this.$route.fullPath
      this.$store.dispatch('lock/lockScreen', currentPath).then(() => {
        this.$router.push('/lock')
      })
    },
    logout() {
      this.$confirm('确定注销并退出系统吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.$store.dispatch('LogOut').then(() => {
          this.$router.replace('/login').catch(() => {})
        })
      }).catch(() => {})
    }
  }
}
</script>

<style lang="scss" scoped>
.navbar.nav3 {
  .hamburger-container {
    display: none !important;
  }
}

.navbar {
  height: 60px;
  overflow: hidden;
  position: relative;
  background: rgba(255, 255, 255, .96);
  border-bottom: 1px solid #e6ece8;
  box-shadow: 0 2px 10px rgba(26, 60, 50, .04);
  display: flex;
  align-items: center;
  padding: 0 22px 0 10px;
  box-sizing: border-box;
  backdrop-filter: blur(12px);

  .hamburger-container {
    line-height: 58px;
    height: 100%;
    cursor: pointer;
    transition: background .3s;
    -webkit-tap-highlight-color:transparent;
    display: flex;
    align-items: center;
    flex-shrink: 0;
    margin-right: 10px;
    border-radius: 7px;

    &:hover {
      background: rgba(0, 0, 0, .025)
    }
  }

  .breadcrumb-container {
    flex-shrink: 0;
  }

  :deep(.el-breadcrumb) {
    font-size: 13px;

    .el-breadcrumb__inner,
    .el-breadcrumb__inner a {
      color: #7b8b85;
      font-weight: 400;
    }

    .el-breadcrumb__item:last-child .el-breadcrumb__inner {
      color: #243d35;
      font-weight: 600;
    }
  }

  .workspace-search {
    display: flex;
    align-items: center;
    width: min(360px, 30vw);
    height: 36px;
    margin-left: auto;
    padding: 0 10px 0 12px;
    border: 1px solid #dfe7e3;
    border-radius: 8px;
    background: #f7f9f7;
    color: #82928c;
    transition: border-color .16s ease, box-shadow .16s ease, background .16s ease;

    &:focus-within {
      border-color: #8aae9f;
      background: #fff;
      box-shadow: 0 0 0 3px rgba(47, 111, 94, .08);
    }

    i {
      flex-shrink: 0;
      font-size: 14px;
    }

    input {
      flex: 1;
      min-width: 0;
      height: 100%;
      padding: 0 9px;
      border: 0;
      outline: 0;
      background: transparent;
      color: #2b433b;
      font-size: 12px;

      &::placeholder {
        color: #9aa8a3;
      }
    }

    kbd {
      flex-shrink: 0;
      padding: 2px 5px;
      border: 1px solid #d8e1dd;
      border-radius: 4px;
      background: #fff;
      color: #8b9994;
      font-family: inherit;
      font-size: 9px;
    }
  }

  .topmenu-container {
    position: absolute;
    left: 50px;
  }

  .topbar-container {
    flex: 1;
    min-width: 0;
    display: flex;
    align-items: center;
    overflow: hidden;
    margin-left: 8px;
  }

  .right-menu {
    height: 100%;
    line-height: 60px;
    display: flex;
    align-items: center;
    margin-left: auto;

    &:focus {
      outline: none;
    }

    .right-menu-item {
      display: inline-block;
      padding: 0 8px;
      height: 100%;
      font-size: 17px;
      color: #53675f;
      vertical-align: middle;
      border-radius: 7px;

      &.hover-effect {
        cursor: pointer;
        transition: background .3s;

        &:hover {
          background: rgba(0, 0, 0, .025)
        }
      }
    }

    .topbar-site-link {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      height: 34px;
      margin-right: 10px;
      padding: 0 11px;
      border: 1px solid #dfe7e3;
      border-radius: 7px;
      color: #50675f;
      font-size: 12px;
      transition: color .16s ease, border-color .16s ease, background .16s ease;

      &:hover {
        border-color: #b9cdc5;
        background: #f5f8f6;
        color: #245b4b;
      }
    }

    .avatar-container {
      margin-right: 0px;
      padding-right: 0px;

      .avatar-wrapper {
        margin-top: 0;
        right: 4px;
        position: relative;
        display: flex;
        align-items: center;
        gap: 8px;

        .user-avatar {
          cursor: pointer;
          width: 32px;
          height: 32px;
          border-radius: 50%;
        }

        .user-nickname{
          font-size: 12px;
          font-weight: 600;
          color: #31473f;
        }

        .user-arrow {
          color: #8c9b95;
          font-size: 10px;
        }
      }
    }
  }
}

@media (max-width: 1100px) {
  .workspace-search {
    width: 220px !important;
  }
}

@media (max-width: 768px) {
  .navbar {
    height: 54px;
    padding-right: 10px;
  }
}
</style>
