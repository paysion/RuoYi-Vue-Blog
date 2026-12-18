<template>
  <nav v-if="variant === 'rail'" class="toc toc-rail" aria-label="本页目录">
    <div class="toc-rail-head">
      <div>
        <div class="toc-eyebrow">ON THIS PAGE</div>
        <div class="toc-rail-title">本文目录</div>
      </div>
      <span class="toc-percent">{{ progress }}%</span>
    </div>
    <div class="toc-rail-progress" aria-hidden="true">
      <span :style="{ height: progress + '%' }"></span>
    </div>
    <ol class="toc-list">
      <li v-for="item in headings" :key="item.id">
        <button
          type="button"
          class="toc-link"
          :class="{ active: item.id === activeId, nested: item.level > minLevel }"
          :style="{ paddingLeft: 12 + (item.level - minLevel) * 15 + 'px' }"
          @click="$emit('navigate', item)">
          <span class="toc-dot" aria-hidden="true"></span>
          <span class="toc-link-text">{{ item.text }}</span>
        </button>
      </li>
    </ol>
  </nav>

  <div v-else class="toc-drawer">
    <button
      type="button"
      class="toc-fab"
      :class="{ active: open }"
      :aria-expanded="String(open)"
      aria-controls="article-toc-drawer"
      @click="open = !open">
      <i class="el-icon-notebook-2" aria-hidden="true"></i>
      <span>本页目录</span>
      <span class="toc-fab-count">{{ String(headings.length).padStart(2, '0') }}</span>
    </button>
    <transition name="toc-pop">
      <aside v-if="open" id="article-toc-drawer" class="toc-popover">
        <div class="toc-popover-head">
          <div>
            <div class="toc-eyebrow">READING MAP</div>
            <strong>本文目录</strong>
          </div>
          <button type="button" class="toc-close" aria-label="关闭目录" @click="open = false">
            <i class="el-icon-close"></i>
          </button>
        </div>
        <div class="toc-popover-progress" aria-hidden="true">
          <span :style="{ width: progress + '%' }"></span>
        </div>
        <ol class="toc-popover-list">
          <li
            v-for="item in headings"
            :key="item.id"
            :class="{ active: item.id === activeId, nested: item.level > minLevel }">
            <button type="button" @click="navigate(item)">
              <span class="toc-popover-mark" aria-hidden="true"></span>
              <span>{{ item.text }}</span>
            </button>
          </li>
        </ol>
        <div class="toc-popover-foot">已阅读 {{ progress }}%</div>
      </aside>
    </transition>
  </div>
</template>

<script>
export default {
  name: 'ArticleTableOfContents',
  props: {
    variant: {
      type: String,
      default: 'rail'
    },
    headings: {
      type: Array,
      default: () => []
    },
    activeId: {
      type: String,
      default: ''
    },
    progress: {
      type: Number,
      default: 0
    }
  },
  data() {
    return {
      open: false
    }
  },
  computed: {
    minLevel() {
      if (!this.headings.length) return 2
      return Math.min(...this.headings.map(item => item.level))
    }
  },
  methods: {
    navigate(item) {
      this.$emit('navigate', item)
      this.open = false
    }
  }
}
</script>

<style lang="scss" scoped>
.toc {
  color: #5f6864;
  font-family: $blog-font-wenkai;
}

.toc-eyebrow {
  color: #9a9f9c;
  font-family: $blog-font-mono;
  font-size: 9px;
  font-weight: 600;
  letter-spacing: 0.13em;
}

.toc-rail {
  padding-top: 6px;
}

.toc-rail-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  padding: 0 4px 12px 12px;
}

.toc-rail-title {
  margin-top: 5px;
  color: #343b38;
  font-size: 15px;
  font-weight: 600;
}

.toc-percent {
  color: $gk-accent-blue;
  font-family: $blog-font-mono;
  font-size: 11px;
}

.toc-rail-progress {
  position: absolute;
  top: 59px;
  bottom: 8px;
  left: 1px;
  width: 2px;
  overflow: hidden;
  border-radius: 999px;
  background: rgba(74, 124, 116, 0.10);

  span {
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    border-radius: inherit;
    background: rgba(74, 124, 116, 0.48);
    transition: height 0.16s ease;
  }
}

.toc-list,
.toc-popover-list {
  padding: 0;
  margin: 0;
  list-style: none;
}

.toc-list {
  position: relative;
}

.toc-link {
  position: relative;
  display: flex;
  width: 100%;
  align-items: center;
  gap: 9px;
  padding: 7px 8px 7px 12px;
  border: 0;
  color: #7c8581;
  background: transparent;
  font: inherit;
  font-size: 13px;
  line-height: 1.55;
  text-align: left;
  cursor: pointer;
  transition: color 0.18s ease, font-weight 0.18s ease;

  &:hover {
    color: #39433f;
  }

  &.nested {
    font-size: 12.5px;
  }

  &.active {
    color: $gk-accent-blue;
    font-weight: 600;
  }
}

.toc-dot {
  flex: none;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: rgba(74, 124, 116, 0.25);
  transition: transform 0.18s ease, background 0.18s ease;

  .toc-link.active & {
    transform: scale(1.4);
    background: $gk-accent-blue;
    box-shadow: 0 0 0 4px rgba(74, 124, 116, 0.09);
  }
}

.toc-link-text {
  min-width: 0;
}

.toc-drawer {
  font-family: $blog-font-wenkai;
}

.toc-fab {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 42px;
  padding: 0 13px 0 14px;
  border: 1px solid rgba(74, 124, 116, 0.20);
  border-radius: 999px;
  color: #4c5752;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 0 8px 30px rgba(38, 54, 48, 0.12);
  font: inherit;
  font-size: 13px;
  cursor: pointer;
  backdrop-filter: blur(14px);
  transition: border-color 0.2s ease, color 0.2s ease, transform 0.2s ease;

  &:hover,
  &.active {
    border-color: rgba(74, 124, 116, 0.42);
    color: $gk-accent-blue;
    transform: translateY(-1px);
  }

  i {
    font-size: 15px;
  }
}

.toc-fab-count {
  display: inline-flex;
  min-width: 23px;
  height: 23px;
  align-items: center;
  justify-content: center;
  border-radius: 999px;
  color: $gk-accent-blue;
  background: rgba(74, 124, 116, 0.08);
  font-family: $blog-font-mono;
  font-size: 9px;
}

.toc-popover {
  position: absolute;
  right: 0;
  bottom: 54px;
  width: 280px;
  padding: 18px;
  border: 1px solid rgba(0, 0, 0, 0.07);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 20px 60px rgba(34, 46, 41, 0.17);
  backdrop-filter: blur(18px);
}

.toc-popover-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;

  strong {
    display: block;
    margin-top: 4px;
    color: #343b38;
    font-size: 15px;
    font-weight: 600;
  }
}

.toc-close {
  display: inline-flex;
  width: 26px;
  height: 26px;
  align-items: center;
  justify-content: center;
  border: 0;
  border-radius: 7px;
  color: #929996;
  background: transparent;
  cursor: pointer;

  &:hover {
    color: #3d4843;
    background: rgba(74, 124, 116, 0.07);
  }
}

.toc-popover-progress {
  height: 2px;
  margin: 14px 0 12px;
  overflow: hidden;
  border-radius: 999px;
  background: rgba(74, 124, 116, 0.09);

  span {
    display: block;
    height: 100%;
    border-radius: inherit;
    background: $gk-accent-blue;
    transition: width 0.16s ease;
  }
}

.toc-popover-list {
  button {
    display: flex;
    width: 100%;
    align-items: flex-start;
    gap: 10px;
    padding: 7px 4px;
    border: 0;
    color: #737c78;
    background: transparent;
    font: inherit;
    font-size: 13px;
    line-height: 1.5;
    text-align: left;
    cursor: pointer;

    &:hover {
      color: #37413d;
    }
  }

  li.nested button {
    padding-left: 22px;
    font-size: 12.5px;
  }

  li.active button {
    color: $gk-accent-blue;
    font-weight: 600;
  }
}

.toc-popover-mark {
  flex: none;
  width: 4px;
  height: 4px;
  margin-top: 8px;
  border-radius: 50%;
  background: #c3c8c5;

  li.active & {
    background: $gk-accent-blue;
    box-shadow: 0 0 0 4px rgba(74, 124, 116, 0.08);
  }
}

.toc-popover-foot {
  margin-top: 12px;
  padding-top: 11px;
  border-top: 1px solid rgba(74, 124, 116, 0.10);
  color: #9ba19e;
  font-family: $blog-font-mono;
  font-size: 9px;
  letter-spacing: 0.06em;
  text-align: right;
}

.toc-pop-enter-active,
.toc-pop-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
  transform-origin: right bottom;
}

.toc-pop-enter,
.toc-pop-leave-to {
  opacity: 0;
  transform: translateY(8px) scale(0.97);
}
</style>
