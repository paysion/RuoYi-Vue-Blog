<template>
  <div class="gongkao-page">
    <!-- ==================== Hero 封面 ==================== -->
    <section class="hero-section" :style="{ backgroundImage: `url(${heroBg})` }">
      <div class="hero-overlay"></div>
      <div class="hero-content">
        <h1 class="hero-title">{{ pageTitle }}</h1>
        <p class="hero-subtitle">{{ pageDesc || '模块化学习' }}</p>
      </div>
    </section>

    <!-- 波浪分割线 -->
    <div class="wave-divider">
      <svg viewBox="0 0 1440 100" preserveAspectRatio="none">
        <path d="M0,40 C240,100 480,0 720,40 C960,80 1200,0 1440,40 L1440,100 L0,100 Z" fill="#F5F5F7" />
      </svg>
    </div>

    <!-- ==================== 主体：侧边栏 + 内容 ==================== -->
    <main class="main-content-area">
      <div class="content-wrapper">
        <category-sidebar
          :modules="modules"
          :active-key="treeData"
          @select="treeData = $event"
        />

        <div class="content-area">
          <div v-if="currentModule" class="module-header">
            <h2 class="module-title">{{ currentModule.name }}</h2>
            <p class="module-desc">{{ currentModule.description }}</p>
          </div>

          <div v-if="currentModule" class="section-list">
            <div
              v-for="(section, idx) in currentModule.sections"
              :key="idx"
              class="section-card"
              @click="selectSection(idx)"
            >
              <div class="section-index">{{ idx + 1 }}</div>
              <div class="section-body">
                <h4 class="section-title">{{ section.title }}</h4>
                <p class="section-summary">{{ section.summary }}</p>
                <div class="section-meta">
                  <span><i class="el-icon-time"></i> {{ section.readTime }}</span>
                  <span><i class="el-icon-document"></i> {{ section.wordCount }} 字</span>
                </div>
              </div>
              <i class="el-icon-arrow-right section-arrow"></i>
            </div>
          </div>

          <transition name="slide-fade">
            <div v-if="selectedSection" class="section-detail">
              <div class="section-detail-header">
                <div class="section-detail-index">{{ selectedIndex + 1 }}</div>
                <div>
                  <h3 class="section-detail-title">{{ selectedSection.title }}</h3>
                  <div class="section-detail-meta">
                    <span><i class="el-icon-time"></i> {{ selectedSection.readTime }}</span>
                    <span><i class="el-icon-document"></i> {{ selectedSection.wordCount }} 字</span>
                  </div>
                </div>
              </div>
              <div class="section-content markdown-body" v-html="selectedSection.content"></div>
              <div class="section-footer">
                <el-button size="small" icon="el-icon-arrow-left" :disabled="selectedIndex === 0"
                  @click="selectSection(selectedIndex - 1)">上一节</el-button>
                <el-button size="small" icon="el-icon-back" @click="selectedSection = null">返回列表</el-button>
                <el-button size="small" :disabled="selectedIndex === currentModule.sections.length - 1"
                  @click="selectSection(selectedIndex + 1)">下一节 <i class="el-icon-arrow-right"></i></el-button>
              </div>
            </div>
          </transition>
        </div>
      </div>
    </main>
  </div>
</template>

<script>
import heroBg from '@/assets/images/bg-2.png'
import { getCategoryTreeByCode } from '@/api/blog_article/category'
import CategorySidebar from '../components/CategorySidebar'

export default {
  name: 'GongKao',
  components: { CategorySidebar },
  data() {
    return {
      heroBg,
      pageTitle: '模块学习',
      pageDesc: '',
      modules: [],
      treeData: '',
      selectedSection: null,
      selectedIndex: 0
    }
  },
  created() {
    const type = this.$route.params.type
    if (type) {
      this.getCategoryTree(type)
    }
  },
  watch: {
    '$route.params.type': {
      handler(type) { if (type) this.fetchData(type) }
    }
  },
  computed: {
    currentModule() {
      return this.modules.find(m => m.key === this.treeData) || this.modules[0]
    }
  },
  methods: {
    ICONS: ['📊', '🧩', '🔢', '📖', '💡', '✍️', '🎯', '🔥', '📝', '🎓', '📋', '🔍'],

    async getCategoryTree(code) {
      try {
        const res = await getCategoryTreeByCode(code)
        if (!res.data) return
        const root = res.data
        this.pageTitle = root.name || '模块学习'
        this.pageDesc = root.description || ''
        this.modules = (root.children || []).map((m, i) => ({
          key: m.code || m.name,
          icon: this.ICONS[i % this.ICONS.length],
          name: m.name,
          description: m.description || '',
          sections: (m.children || []).map(s => ({
            title: s.name,
            summary: s.description || '',
            readTime: '—',
            wordCount: s.articleCount ? `${s.articleCount}篇` : '—',
            content: s.description
              ? `<h2>${s.name}</h2><p>${s.description}</p>`
              : `<h2>${s.name}</h2><p>内容整理中……</p>`
          }))
        }))
        if (this.modules.length > 0) {
          this.treeData = this.modules[0].key
        }
      } catch (e) {
        console.error('获取分类数据失败:', e)
      }
    },
    selectSection(idx) {
      this.selectedIndex = idx
      this.selectedSection = this.currentModule.sections[idx]
    }
  }
}
</script>

<style lang="scss" scoped>
$bg-light: #F5F5F7; $accent-blue: #3B82F6; $accent-orange: #FF6B4A;
$accent-purple: #8B5CF6; $accent-red: #E64545;
$text-white: #FFFFFF; $text-gray: #9CA3AF; $radius: 14px;

.gongkao-page { font-family: 'Microsoft YaHei','PingFang SC',sans-serif; }

.hero-section { position: relative; width: 100%; height: 500px; display: flex; align-items: center; justify-content: center; overflow: hidden; background-size: cover; background-position: center;
  .hero-overlay { position: absolute; inset: 0; background: linear-gradient(to bottom,rgba(0,0,0,0.45) 0%,rgba(0,0,0,0.3) 35%,rgba(0,0,0,0.6) 100%); z-index: 1; }
  .hero-content { position: relative; z-index: 2; text-align: center; padding: 0 24px; }
  .hero-title { font-size: 48px; font-weight: 800; color: $text-white; margin: 0 0 12px; letter-spacing: 8px; font-family: 'STKaiti','KaiTi',serif; text-shadow: 0 4px 24px rgba(0,0,0,0.5); }
  .hero-subtitle { font-size: 16px; color: rgba(255,255,255,0.8); letter-spacing: 4px; font-family: 'STKaiti','KaiTi',serif; margin: 0; }
}

.wave-divider { width: 100%; height: 50px; margin-top: -1px; position: relative; z-index: 3; svg { width: 100%; height: 100%; } }

.main-content-area { background: $bg-light; padding: 0 24px 60px; min-height: 60vh;
  .content-wrapper { max-width: 1200px; margin: 0 auto; display: flex; gap: 28px; padding-top: 24px; }
}

// ==================== 侧边栏穿透 ====================
::v-deep .category-sidebar {
  width: 260px; flex-shrink: 0;
  .sidebar-inner { position: sticky; top: 88px; background: #fff; border-radius: $radius; box-shadow: 0 2px 12px rgba(0,0,0,0.06); overflow: hidden; }
  .sidebar-title { padding: 18px 20px; font-size: 15px; font-weight: 700; color: #1e293b; border-bottom: 1px solid #f1f5f9; display: flex; align-items: center; gap: 8px;
    i { color: $accent-blue; font-size: 18px; }
  }
}

::v-deep .module-nav { list-style: none; padding: 8px; margin: 0; }
::v-deep .module-item { display: flex; align-items: center; gap: 12px; padding: 12px 14px; border-radius: 8px; cursor: pointer; transition: all 0.2s ease; margin-bottom: 2px;
  &:hover { background: #f8fafc; }
  &.active { background: #eff6ff; border-left: 3px solid $accent-blue;
    .module-name { color: $accent-blue; font-weight: 600; }
    .module-icon { transform: scale(1.15); }
  }
  .module-icon { font-size: 22px; transition: transform 0.2s; flex-shrink: 0; }
  .module-info { flex: 1; min-width: 0;
    .module-name { display: block; font-size: 14px; color: #334155; transition: color 0.2s; }
    .module-count { font-size: 11px; color: $text-gray; }
  }
}

// ==================== 右侧内容 ====================
.content-area { flex: 1; min-width: 0; }

.module-header { background: #fff; border-radius: $radius; padding: 24px 28px; margin-bottom: 20px; box-shadow: 0 2px 12px rgba(0,0,0,0.06);
  .module-title { font-size: 22px; font-weight: 700; color: #1e293b; margin: 0 0 8px; }
  .module-desc { font-size: 14px; color: #64748b; margin: 0; line-height: 1.6; }
}

.section-list { display: flex; flex-direction: column; gap: 12px; }
.section-card { display: flex; align-items: center; gap: 16px; background: #fff; border-radius: $radius; padding: 20px 24px; box-shadow: 0 2px 8px rgba(0,0,0,0.05); cursor: pointer; transition: all 0.25s ease;
  &:hover { transform: translateX(4px); box-shadow: 0 4px 16px rgba(0,0,0,0.1); .section-arrow { opacity: 1; transform: translateX(0); } }
  .section-index { width: 36px; height: 36px; border-radius: 10px; background: linear-gradient(135deg,$accent-blue,$accent-purple); color: #fff; display: flex; align-items: center; justify-content: center; font-size: 14px; font-weight: 700; flex-shrink: 0; }
  .section-body { flex: 1; min-width: 0;
    .section-title { font-size: 16px; font-weight: 600; color: #1e293b; margin: 0 0 6px; }
    .section-summary { font-size: 13px; color: #64748b; margin: 0 0 8px; line-height: 1.5; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
    .section-meta { display: flex; gap: 16px; font-size: 12px; color: $text-gray;
      i { margin-right: 3px; font-size: 12px; color: #a0aec0; }
    }
  }
  .section-arrow { color: $text-gray; font-size: 16px; opacity: 0.5; transform: translateX(-6px); transition: all 0.25s; flex-shrink: 0; }
}

.section-detail { background: #fff; border-radius: $radius; box-shadow: 0 2px 16px rgba(0,0,0,0.06); overflow: hidden;
  .section-detail-header { display: flex; align-items: center; gap: 16px; padding: 28px 32px 0;
    .section-detail-index { width: 44px; height: 44px; border-radius: 12px; background: linear-gradient(135deg,$accent-orange,$accent-red); color: #fff; display: flex; align-items: center; justify-content: center; font-size: 18px; font-weight: 700; flex-shrink: 0; }
    .section-detail-title { font-size: 20px; font-weight: 700; color: #1e293b; margin: 0 0 6px; }
    .section-detail-meta { display: flex; gap: 16px; font-size: 12px; color: $text-gray; i { margin-right: 3px; } }
  }
}

.section-content { padding: 28px 32px; font-size: 15px; line-height: 1.85; color: #374151;
  ::v-deep h2 { font-size: 1.35em; font-weight: 700; color: #111827; border-left: 4px solid $accent-blue; padding: 4px 0 4px 14px; margin: 28px 0 14px; }
  ::v-deep h3 { font-size: 1.1em; font-weight: 600; color: #1f2937; margin: 20px 0 10px; }
  ::v-deep p { margin: 0 0 14px; }
  ::v-deep ul, ::v-deep ol { padding-left: 20px; margin: 0 0 14px; li { margin-bottom: 6px; } }
  ::v-deep b { color: $accent-orange; }
}

.section-footer { display: flex; justify-content: space-between; padding: 20px 32px 28px; border-top: 1px solid #f1f5f9; }

@media (max-width: 768px) {
  .hero-section { height: 320px; .hero-title { font-size: 32px; letter-spacing: 4px; } }
  .main-content-area { padding: 0 12px 40px;
    .content-wrapper { flex-direction: column; ::v-deep .category-sidebar { width: 100%; } }
  }
}
</style>
