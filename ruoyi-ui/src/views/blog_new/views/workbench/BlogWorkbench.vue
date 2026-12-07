<template>
  <div class="blog-workbench">
    <aside class="bw-sidebar">
      <button type="button" class="bw-brand" @click="goWorkbenchHome">
        <span class="brand-mark"><svg-icon icon-class="ph-cloud" /></span>
        <span class="brand-copy">
          <b>阿胜の博客</b>
          <small>博客文章工作台</small>
        </span>
      </button>

      <nav class="bw-nav" aria-label="博客文章工作台">
        <template v-for="item in menu">
          <div v-if="item.group" :key="item.key" class="bw-group">{{ item.name }}</div>
          <template v-else>
            <button
              :key="item.key"
              type="button"
              class="bw-nav-item"
              :class="{ active: $route.name === item.route }"
              @click="go(item)"
            >
              <svg-icon :icon-class="item.icon" class="nav-icon" />
              <span>{{ item.name }}</span>
            </button>
            <div
              v-if="item.key === 'articles' && $route.name === 'BlogWorkbenchArticles'"
              :key="item.key + '-folders'"
              class="bw-folder-tree"
            >
              <div class="folder-tree-head">
                <span>文件夹</span>
                <button type="button" title="新建文件夹" @click="openFolderDialog()">
                  <i class="el-icon-plus"></i>
                </button>
              </div>
              <button
                type="button"
                class="folder-tree-item smart"
                :class="{ active: selectedFolderId == null, 'drop-target': dropTarget === 'root' }"
                @click="selectFolder(null)"
                @dragover="onRootFolderDragOver"
                @dragleave="onDropTargetLeave($event, 'root')"
                @drop="onRootFolderDrop"
              >
                <i class="el-icon-files"></i>
                <span>全部文章</span>
                <b>{{ allCount }}</b>
              </button>
              <button
                type="button"
                class="folder-tree-item smart"
                :class="{ active: String(selectedFolderId) === '0', 'drop-target': dropTarget === 'unfiled' }"
                @click="selectFolder(0)"
                @dragover="onUnfiledDragOver"
                @dragleave="onDropTargetLeave($event, 'unfiled')"
                @drop="onUnfiledDrop"
              >
                <i class="el-icon-folder-opened"></i>
                <span>未归档</span>
                <b>{{ unfiledCount }}</b>
              </button>
              <div v-if="folderRows.length" class="folder-tree-list">
                <div
                  v-for="folder in folderRows"
                  :key="folder.id"
                  class="folder-tree-row"
                  :class="{
                    active: String(selectedFolderId) === String(folder.id),
                    'drop-target': dropTarget === 'folder-' + folder.id,
                    'drag-source': String(draggingFolderId) === String(folder.id)
                  }"
                  draggable="true"
                  @dragstart="onFolderDragStart($event, folder)"
                  @dragend="clearDragState"
                  @dragover="onFolderDragOver($event, folder)"
                  @dragleave="onDropTargetLeave($event, 'folder-' + folder.id)"
                  @drop="onFolderDrop($event, folder)"
                >
                  <button
                    type="button"
                    class="folder-tree-item"
                    :style="{ paddingLeft: (8 + folder.depth * 14) + 'px' }"
                    :title="folderPathText(folder)"
                    @click="selectFolder(folder.id)"
                  >
                    <i :class="folderIconClass(folder)" :style="{ color: folderColor(folder) }"></i>
                    <span>{{ folder.name }}</span>
                    <b>{{ folder.articleCount || 0 }}</b>
                  </button>
                  <el-dropdown
                    class="folder-tree-more"
                    trigger="click"
                    @command="handleFolderCommand($event, folder)"
                  >
                    <button type="button" title="文件夹操作" @click.stop>
                      <i class="el-icon-more"></i>
                    </button>
                    <el-dropdown-menu slot="dropdown">
                      <el-dropdown-item command="edit">编辑文件夹</el-dropdown-item>
                      <el-dropdown-item command="child">新建子文件夹</el-dropdown-item>
                      <el-dropdown-item command="delete" divided>删除文件夹</el-dropdown-item>
                    </el-dropdown-menu>
                  </el-dropdown>
                </div>
              </div>
              <div v-else class="folder-tree-empty">
                还没有文件夹
              </div>
            </div>
          </template>
        </template>
      </nav>

      <div class="bw-sidebar-footer">
        <button type="button" class="bw-home-link" @click="goBlogHome">
          <i class="el-icon-back"></i>
          返回博客首页
        </button>
      </div>
    </aside>

    <main class="bw-content">
      <router-view
        :folders="folders"
        :folder-rows="folderRows"
        :all-count="allCount"
        :unfiled-count="unfiledCount"
        :refresh-token="refreshToken"
        @refresh-folders="loadFolders"
      />
    </main>

    <el-dialog
      :title="folderDialog.mode === 'edit' ? '编辑文件夹' : '新建文件夹'"
      :visible.sync="folderDialog.visible"
      width="430px"
      append-to-body
      @closed="resetFolderDialog"
    >
      <el-form label-width="88px" class="folder-dialog-form">
        <el-form-item label="文件夹名称">
          <el-input
            v-model="folderDialog.form.name"
            maxlength="50"
            show-word-limit
            placeholder="例如：资料分析"
            @keyup.enter.native="submitFolder"
          />
        </el-form-item>
        <el-form-item label="上级文件夹">
          <el-select v-model="folderDialog.form.parentId" class="full-select" filterable>
            <el-option label="根目录" :value="0" />
            <el-option
              v-for="folder in folderParentOptions"
              :key="folder.id"
              :label="folder.label"
              :value="folder.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="folderDialog.form.sortOrder" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="图标">
          <div class="folder-icon-picker">
            <button
              v-for="option in folderIconOptions"
              :key="option.value"
              type="button"
              :class="{ selected: folderDialog.form.icon === option.value }"
              :title="option.label"
              @click="folderDialog.form.icon = option.value"
            >
              <i :class="option.value"></i>
            </button>
          </div>
        </el-form-item>
        <el-form-item label="颜色">
          <div class="folder-color-picker">
            <button
              v-for="option in folderColorOptions"
              :key="option.value"
              type="button"
              :class="{ selected: folderDialog.form.color === option.value }"
              :style="{ backgroundColor: option.value }"
              :title="option.label"
              @click="folderDialog.form.color = option.value"
            ></button>
          </div>
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button size="small" @click="folderDialog.visible = false">取消</el-button>
        <el-button size="small" type="primary" :loading="folderDialog.saving" @click="submitFolder">
          保存
        </el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import {
  addArticleFolder,
  deleteArticleFolder,
  getArticleFolderTree,
  moveArticles,
  updateArticleFolder
} from '@/views/blog/api/article'
import {
  ARTICLE_FOLDER_COLORS,
  ARTICLE_FOLDER_ICONS,
  flattenArticleFolders,
  folderColor,
  folderIconClass,
  folderPathText
} from '@/views/blog_new/utils/articleFolder'

const ARTICLE_DRAG_TYPE = 'application/x-blog-article-ids'
const ARTICLE_FOLDER_DRAG_TYPE = 'application/x-blog-article-source-folder'
const FOLDER_DRAG_TYPE = 'application/x-blog-folder-id'

export default {
  name: 'BlogWorkbench',
  data() {
    return {
      menu: [
        { key: 'overview', route: 'BlogWorkbenchOverview', name: '总览', icon: 'ph-squares-four' },
        { key: 'g-content', group: true, name: '内容' },
        { key: 'articles', route: 'BlogWorkbenchArticles', name: '文章库', icon: 'ph-files' },
        { key: 'drafts', route: 'BlogWorkbenchDrafts', name: '草稿箱', icon: 'ph-note-pencil' },
        { key: 'g-structure', group: true, name: '结构' },
        { key: 'taxonomy', route: 'BlogWorkbenchTaxonomy', name: '内容结构', icon: 'ph-article' }
      ],
      folders: [],
      allCount: 0,
      unfiledCount: 0,
      draggingFolderId: null,
      dropTarget: '',
      refreshToken: 0,
      folderIconOptions: ARTICLE_FOLDER_ICONS,
      folderColorOptions: ARTICLE_FOLDER_COLORS,
      folderDialog: {
        visible: false,
        mode: 'create',
        saving: false,
        form: {
          id: null,
          name: '',
          parentId: 0,
          sortOrder: 0,
          icon: 'el-icon-folder',
          color: '#4a7c74'
        }
      }
    }
  },
  computed: {
    loggedIn() {
      return !!this.$store.state.user.token
    },
    folderRows() {
      return flattenArticleFolders(this.folders)
    },
    selectedFolderId() {
      const value = this.$route.query.folderId
      return value === undefined || value === '' ? null : Number(value)
    },
    folderParentOptions() {
      const editingId = this.folderDialog.mode === 'edit' ? this.folderDialog.form.id : null
      if (!editingId) return this.folderRows
      return this.folderRows.filter(folder => {
        return String(folder.id) !== String(editingId)
          && !folder.path.some(item => String(item.id) === String(editingId))
      })
    }
  },
  watch: {
    loggedIn(val) {
      if (!val) {
        this.$router.replace('/blog/home').catch(() => {})
      } else {
        this.loadFolders()
      }
    }
  },
  created() {
    if (!this.$store.state.user.token) {
      this.$store.dispatch('blogLogin/open', { fallbackOnClose: '/blog/home' })
    } else {
      this.loadFolders()
    }
  },
  methods: {
    folderPathText,
    folderIconClass,
    folderColor,
    go(item) {
      if (this.$route.name === item.route) {
        if (item.route === 'BlogWorkbenchArticles' && this.$route.query.folderId) {
          this.selectFolder(null)
        }
        return
      }
      this.$router.push({ name: item.route }).catch(() => {})
    },
    goWorkbenchHome() {
      this.$router.push({ name: 'WorkbenchHome' })
    },
    goBlogHome() {
      this.$router.push('/blog/home')
    },
    async loadFolders() {
      if (!this.loggedIn) return
      try {
        const res = await getArticleFolderTree()
        const data = res.data || {}
        this.folders = data.folders || []
        this.allCount = Number(data.allCount || 0)
        this.unfiledCount = Number(data.unfiledCount || 0)
        if (this.selectedFolderId != null
          && this.selectedFolderId > 0
          && !this.folderRows.some(folder => String(folder.id) === String(this.selectedFolderId))) {
          this.selectFolder(null)
        }
      } catch (e) {
        this.folders = []
      }
    },
    selectFolder(folderId) {
      const query = { ...this.$route.query }
      if (folderId == null) {
        delete query.folderId
      } else {
        query.folderId = String(folderId)
      }
      this.$router.push({
        name: 'BlogWorkbenchArticles',
        query
      }).catch(() => {})
    },
    openFolderDialog(folder = null, parentId = 0) {
      if (folder) {
        this.folderDialog.mode = 'edit'
        this.folderDialog.form = {
          id: folder.id,
          name: folder.name,
          parentId: folder.parentId == null ? 0 : folder.parentId,
          sortOrder: folder.sortOrder == null ? 0 : folder.sortOrder,
          icon: folderIconClass(folder),
          color: folderColor(folder)
        }
      } else {
        this.folderDialog.mode = 'create'
        this.folderDialog.form = {
          id: null,
          name: '',
          parentId: parentId || 0,
          sortOrder: 0,
          icon: 'el-icon-folder',
          color: '#4a7c74'
        }
      }
      this.folderDialog.visible = true
    },
    handleFolderCommand(command, folder) {
      if (command === 'edit') {
        this.openFolderDialog(folder)
      } else if (command === 'child') {
        this.openFolderDialog(null, folder.id)
      } else if (command === 'delete') {
        this.removeFolder(folder)
      }
    },
    async submitFolder() {
      const name = (this.folderDialog.form.name || '').trim()
      if (!name) {
        this.$modal.msgWarning('请填写文件夹名称')
        return
      }
      this.folderDialog.saving = true
      try {
        const payload = {
          ...this.folderDialog.form,
          name
        }
        const res = this.folderDialog.mode === 'edit'
          ? await updateArticleFolder(payload)
          : await addArticleFolder(payload)
        if (res.code === 200) {
          const message = this.folderDialog.mode === 'edit' ? '文件夹已更新' : '文件夹已创建'
          this.folderDialog.visible = false
          this.$modal.msgSuccess(message)
          await this.loadFolders()
        }
      } finally {
        this.folderDialog.saving = false
      }
    },
    removeFolder(folder) {
      this.$modal.confirm(
        `删除“${folder.name}”及其子文件夹后，里面的文章会移到“未归档”，文章不会删除。确定继续吗？`
      ).then(async () => {
        const res = await deleteArticleFolder(folder.id)
        if (res.code === 200) {
          this.$modal.msgSuccess('文件夹已删除，文章已移到未归档')
          if (this.selectedFolderId != null) {
            this.selectFolder(null)
          }
          await this.loadFolders()
        }
      }).catch(() => {})
    },
    resetFolderDialog() {
      this.folderDialog.saving = false
    },
    hasDragType(event, type) {
      if (!event.dataTransfer) return false
      return Array.from(event.dataTransfer.types || []).includes(type)
    },
    isInvalidFolderTarget(folder) {
      if (this.draggingFolderId == null || !folder || !folder.path) return false
      return folder.path.some(item => String(item.id) === String(this.draggingFolderId))
    },
    onFolderDragStart(event, folder) {
      if (!event.dataTransfer || !folder) return
      this.draggingFolderId = folder.id
      event.dataTransfer.effectAllowed = 'move'
      event.dataTransfer.setData(FOLDER_DRAG_TYPE, String(folder.id))
      event.dataTransfer.setData('text/plain', 'folder:' + folder.id)
    },
    onRootFolderDragOver(event) {
      if (!this.hasDragType(event, FOLDER_DRAG_TYPE)) return
      event.preventDefault()
      event.dataTransfer.dropEffect = 'move'
      this.dropTarget = 'root'
    },
    onUnfiledDragOver(event) {
      if (!this.hasDragType(event, ARTICLE_DRAG_TYPE)) return
      event.preventDefault()
      event.dataTransfer.dropEffect = 'move'
      this.dropTarget = 'unfiled'
    },
    onFolderDragOver(event, folder) {
      const articleDrag = this.hasDragType(event, ARTICLE_DRAG_TYPE)
      const folderDrag = this.hasDragType(event, FOLDER_DRAG_TYPE)
      if (!articleDrag && !folderDrag) return
      if (folderDrag && this.isInvalidFolderTarget(folder)) return
      event.preventDefault()
      event.dataTransfer.dropEffect = 'move'
      this.dropTarget = 'folder-' + folder.id
    },
    onDropTargetLeave(event, target) {
      if (event.currentTarget && event.currentTarget.contains(event.relatedTarget)) return
      if (this.dropTarget === target) {
        this.dropTarget = ''
      }
    },
    clearDragState() {
      this.draggingFolderId = null
      this.dropTarget = ''
    },
    async onRootFolderDrop(event) {
      if (!this.hasDragType(event, FOLDER_DRAG_TYPE)) return
      event.preventDefault()
      const folderId = Number(event.dataTransfer.getData(FOLDER_DRAG_TYPE))
      this.clearDragState()
      if (folderId) {
        await this.moveFolderTo(folderId, 0)
      }
    },
    async onUnfiledDrop(event) {
      if (!this.hasDragType(event, ARTICLE_DRAG_TYPE)) return
      event.preventDefault()
      const articleIds = this.readArticleIds(event)
      const sourceFolderId = this.readArticleSourceFolder(event)
      this.clearDragState()
      if (articleIds.length && sourceFolderId !== 0) {
        await this.moveDraggedArticles(articleIds, 0)
      }
    },
    async onFolderDrop(event, folder) {
      event.preventDefault()
      const articleDrag = this.hasDragType(event, ARTICLE_DRAG_TYPE)
      const folderDrag = this.hasDragType(event, FOLDER_DRAG_TYPE)
      if (!articleDrag && !folderDrag) return

      let articleIds = []
      let sourceFolderId = null
      let folderId = null
      const invalidFolderTarget = folderDrag && this.isInvalidFolderTarget(folder)
      if (articleDrag) {
        articleIds = this.readArticleIds(event)
        sourceFolderId = this.readArticleSourceFolder(event)
      } else {
        folderId = Number(event.dataTransfer.getData(FOLDER_DRAG_TYPE))
      }
      this.clearDragState()

      if (articleIds.length && String(sourceFolderId) !== String(folder.id)) {
        await this.moveDraggedArticles(articleIds, folder.id)
      } else if (folderId && String(folderId) !== String(folder.id) && !invalidFolderTarget) {
        await this.moveFolderTo(folderId, folder.id)
      }
    },
    readArticleIds(event) {
      const raw = event.dataTransfer.getData(ARTICLE_DRAG_TYPE)
      return raw.split(',').map(id => Number(id)).filter(id => id > 0)
    },
    readArticleSourceFolder(event) {
      const raw = event.dataTransfer.getData(ARTICLE_FOLDER_DRAG_TYPE)
      if (raw === '' || raw == null) return null
      return Number(raw)
    },
    async moveFolderTo(folderId, parentId) {
      const folder = this.folderRows.find(item => String(item.id) === String(folderId))
      if (!folder || String(folder.parentId) === String(parentId)) return
      try {
        const res = await updateArticleFolder({
          id: folder.id,
          name: folder.name,
          parentId,
          sortOrder: folder.sortOrder == null ? 0 : folder.sortOrder,
          icon: folderIconClass(folder),
          color: folderColor(folder)
        })
        if (res.code === 200) {
          this.$modal.msgSuccess('文件夹已移动')
          await this.loadFolders()
        }
      } catch (error) {
        this.$modal.msgError('文件夹移动失败，请检查目标层级')
      }
    },
    async moveDraggedArticles(ids, folderId) {
      try {
        const res = await moveArticles({ ids, folderId })
        if (res.code === 200) {
          this.$modal.msgSuccess(res.msg || '文章已移动')
          await this.loadFolders()
          this.refreshToken += 1
        }
      } catch (error) {
        this.$modal.msgError('文章移动失败')
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.blog-workbench {
  display: flex;
  height: 100vh;
  overflow: hidden;
  color: $gk-text-main;
  font-family: $blog-font-body;
  background-color: #e8eee8;
  background-image:
    radial-gradient(1000px 540px at 5% -10%, rgba(200, 216, 208, 0.58), transparent 62%),
    radial-gradient(900px 520px at 100% 0%, rgba(200, 121, 75, 0.12), transparent 58%),
    linear-gradient(160deg, #e8eee8, #dce4de);

  ::v-deep aside {
    margin: 0;
    padding: 0;
    border-radius: 0;
    background: transparent;
    font-family: inherit;
  }
}

.bw-sidebar {
  width: 218px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  height: 100%;
  border-right: 1px solid $gk-glass-border;
  background: rgba(246, 244, 236, 0.94);
  box-shadow: 2px 0 24px rgba(60, 80, 72, 0.1);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  z-index: 2;
}

.bw-brand {
  display: flex;
  align-items: center;
  gap: 11px;
  width: 100%;
  padding: 20px 18px;
  border: 0;
  border-bottom: 1px solid $gk-glass-border;
  background: transparent;
  color: $gk-text-main;
  font-family: inherit;
  text-align: left;
  cursor: pointer;
}

.brand-mark {
  display: grid;
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  place-items: center;
  border: 1px solid rgba(74, 124, 116, 0.2);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.48);
  color: $gk-accent-blue;
  font-size: 19px;
}

.brand-copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 4px;

  b {
    overflow: hidden;
    font-family: $blog-font-kaiti;
    font-size: 16px;
    letter-spacing: 1px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  small {
    color: $gk-text-soft;
    font-size: 10px;
    letter-spacing: 2px;
    white-space: nowrap;
  }
}

.bw-nav {
  flex: 1;
  overflow-y: auto;
  padding: 10px;
}

.bw-group {
  padding: 15px 13px 6px;
  color: #5a6560;
  font-size: 11px;
  letter-spacing: 2px;
}

.bw-nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-height: 42px;
  margin-bottom: 3px;
  padding: 0 13px;
  border: 1px solid transparent;
  border-left: 3px solid transparent;
  border-radius: 8px;
  background: transparent;
  color: $gk-text-main;
  font-family: inherit;
  font-size: 14px;
  text-align: left;
  cursor: pointer;
  transition: background 0.16s ease, color 0.16s ease, border-color 0.16s ease;

  .nav-icon {
    width: 16px;
    height: 16px;
  }

  &:hover {
    background: rgba(74, 124, 116, 0.09);
  }

  &.active {
    border-left-color: $gk-accent-blue;
    background: rgba(74, 124, 116, 0.13);
    color: $gk-accent-blue;
    font-weight: 600;
  }
}

.bw-folder-tree {
  margin: 0 0 8px 13px;
  padding-left: 7px;
  border-left: 1px solid rgba(74, 124, 116, 0.15);
}

.folder-tree-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 27px;
  padding: 1px 3px 2px 7px;
  color: $gk-text-soft;
  font-size: 10px;
  letter-spacing: 1px;

  button {
    display: grid;
    width: 24px;
    height: 24px;
    place-items: center;
    padding: 0;
    border: 0;
    border-radius: 6px;
    background: transparent;
    color: $gk-text-soft;
    cursor: pointer;

    &:hover {
      background: rgba(74, 124, 116, 0.1);
      color: $gk-accent-blue;
    }
  }
}

.folder-tree-row {
  position: relative;
  display: flex;
  align-items: center;
  border-radius: 7px;

  &:hover,
  &.active {
    background: rgba(74, 124, 116, 0.09);
  }

  &.active .folder-tree-item {
    color: $gk-accent-blue;
    font-weight: 600;
  }

  &:hover .folder-tree-more {
    opacity: 1;
  }

  &.drag-source {
    opacity: 0.42;
  }

  &.drop-target {
    background: rgba(74, 124, 116, 0.16);
    box-shadow: inset 0 0 0 1px rgba(74, 124, 116, 0.42);
  }
}

.folder-tree-item {
  display: flex;
  align-items: center;
  gap: 7px;
  width: 100%;
  min-width: 0;
  min-height: 32px;
  padding: 0 34px 0 8px;
  border: 0;
  border-radius: 7px;
  background: transparent;
  color: $gk-text-main;
  font-family: inherit;
  font-size: 12px;
  text-align: left;
  cursor: pointer;

  i {
    flex-shrink: 0;
    color: $gk-accent-blue;
    font-size: 13px;
  }

  span {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  b {
    flex-shrink: 0;
    color: $gk-text-soft;
    font-family: $blog-font-mono;
    font-size: 10px;
    font-weight: 500;
  }

  &.smart {
    padding-right: 8px;

    &.drop-target {
      background: rgba(74, 124, 116, 0.16);
      box-shadow: inset 0 0 0 1px rgba(74, 124, 116, 0.42);
    }
  }
}

.folder-tree-more {
  position: absolute;
  right: 2px;
  opacity: 0;
  transition: opacity 0.15s ease;

  button {
    display: grid;
    width: 27px;
    height: 27px;
    place-items: center;
    padding: 0;
    border: 0;
    border-radius: 6px;
    background: transparent;
    color: $gk-text-soft;
    cursor: pointer;
  }
}

.folder-tree-list {
  display: grid;
  gap: 1px;
  margin-top: 4px;
  padding-top: 4px;
  border-top: 1px dashed rgba(74, 124, 116, 0.13);
}

.folder-tree-empty {
  padding: 8px 8px 10px;
  color: $gk-text-soft;
  font-size: 11px;
}

.folder-dialog-form {
  padding-right: 10px;
}

.folder-icon-picker,
.folder-color-picker {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;

  button {
    cursor: pointer;
  }
}

.folder-icon-picker button {
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  padding: 0;
  border: 1px solid rgba(74, 124, 116, 0.16);
  border-radius: 7px;
  background: rgba(255, 255, 255, 0.38);
  color: $gk-text-soft;
  font-size: 16px;

  &:hover,
  &.selected {
    border-color: rgba(74, 124, 116, 0.44);
    background: rgba(74, 124, 116, 0.11);
    color: $gk-accent-blue;
  }
}

.folder-color-picker button {
  width: 24px;
  height: 24px;
  padding: 0;
  border: 2px solid rgba(255, 255, 255, 0.86);
  border-radius: 50%;
  box-shadow: 0 0 0 1px rgba(64, 78, 72, 0.16);

  &.selected {
    box-shadow: 0 0 0 2px $gk-text-main;
  }
}

.full-select {
  width: 100%;
}

.bw-sidebar-footer {
  padding: 12px;
  border-top: 1px solid $gk-glass-border;
}

.bw-home-link {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  width: 100%;
  min-height: 36px;
  border: 1px solid rgba(74, 124, 116, 0.18);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.36);
  color: $gk-text-soft;
  font-family: inherit;
  font-size: 13px;
  cursor: pointer;

  &:hover {
    color: $gk-accent-blue;
    background: rgba(255, 255, 255, 0.66);
  }
}

.bw-content {
  flex: 1;
  min-width: 0;
  overflow-y: auto;
  padding: 28px;
}

@media (max-width: 900px) {
  .blog-workbench {
    flex-direction: column;
  }

  .bw-sidebar {
    width: 100%;
    height: auto;
    flex-direction: row;
    align-items: center;
    overflow-x: auto;
    border-right: 0;
    border-bottom: 1px solid $gk-glass-border;
  }

  .bw-brand {
    width: auto;
    flex-shrink: 0;
    padding: 10px 13px;
    border-right: 1px solid $gk-glass-border;
    border-bottom: 0;
  }

  .brand-mark {
    width: 30px;
    height: 30px;
  }

  .brand-copy small {
    display: none;
  }

  .bw-nav {
    display: flex;
    flex: 1;
    overflow-x: auto;
    overflow-y: hidden;
    padding: 6px;
  }

  .bw-group,
  .bw-sidebar-footer,
  .bw-folder-tree {
    display: none;
  }

  .bw-nav-item {
    width: auto;
    min-height: 38px;
    flex-shrink: 0;
    margin: 0 2px;
    padding: 0 12px;
    border-left-width: 0;
    border-bottom: 2px solid transparent;

    &.active {
      border-bottom-color: $gk-accent-blue;
    }
  }

  .bw-content {
    padding: 14px;
  }
}

@media (max-width: 560px) {
  .brand-copy {
    display: none;
  }

  .bw-content {
    padding: 10px;
  }
}
</style>
