<template>
  <div class="article-page-entry">
    <article-workspace :status="status" />
    <div class="app-container" v-if="false">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="文章标题" prop="title">
        <el-input
          v-model="queryParams.title"
          placeholder="请输入文章标题"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="分类" prop="category">
        <el-select
          v-model="queryParams.categoryId"
          filterable
          placeholder="请选择分类"
          clearable
          @keyup.enter.native="handleQuery"
          style="width: 100%">
          <el-option
            v-for="category in categoryList"
            :key="category.id"
            :label="category.name"
            :value="category.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="作者ID" prop="userId">
        <el-input
          v-model="queryParams.userId"
          placeholder="请输入作者ID"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="openEditorWindow(null, status)"
          v-hasPermi="['blog_article:article:add']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="el-icon-edit"
          size="mini"
          :disabled="single"
          @click="openEditorWindow(ids[0])"
          v-hasPermi="['blog_article:article:edit']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['blog_article:article:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['blog_article:article:export']"
        >导出</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="info"
          plain
          icon="el-icon-upload2"
          size="mini"
          @click="$router.push('/tool/migrate')"
        >迁移</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="articleList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="50" align="center" />
      <el-table-column label="编号" align="center" prop="id" width="75" />
      <!-- 封面功能暂停：管理表格不再展示封面列 -->
      <!-- <el-table-column label="封面" align="center" width="75">
        <template slot-scope="scope">
          <el-popover placement="right" title="封面大图" trigger="hover" v-if="scope.row.cover">
            <img :src="scope.row.cover" style="max-width: 300px; max-height: 200px;" />
            <img slot="reference" :src="scope.row.cover" style="width: 40px; height: 40px; object-fit: cover; border-radius: 4px; cursor: pointer;" />
          </el-popover>
          <span v-else>-</span>
        </template>
      </el-table-column> -->
      <el-table-column label="文章标题" align="center" min-width="120" show-overflow-tooltip>
        <template slot-scope="scope">
          <span class="title-cell">{{ scope.row.title }}</span>
        </template>
      </el-table-column>
      <el-table-column label="文章摘要" align="center" min-width="120" show-overflow-tooltip>
        <template slot-scope="scope">
          <span class="summary-cell">{{ scope.row.summary }}</span>
        </template>
      </el-table-column>
      <el-table-column label="分类" align="center" width="100">
        <template slot-scope="scope">
          <span class="category-tag" v-if="scope.row.categoryId">
            {{ getCategoryName(scope.row.categoryId) }}
          </span>
          <span v-else class="text-muted">-</span>
        </template>
      </el-table-column>
      <el-table-column label="标签" align="center" min-width="100">
        <template slot-scope="scope">
          <div class="tag-list" v-if="scope.row.tags && scope.row.tags.length > 0">
            <span
              v-for="tag in scope.row.tags"
              :key="tag.id"
              class="tag-pill"
              :style="tagStyle(tag.name)"
            >{{ tag.name }}</span>
          </div>
          <span v-else class="text-muted">-</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" width="100">
        <template slot-scope="scope">
          <span class="status-dot" :class="scope.row.status === '0' ? 'published' : 'draft'">
            {{ scope.row.status === '0' ? '已发布' : '草稿' }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="浏览" align="center" width="80" sortable prop="viewCount">
        <template slot-scope="scope">
          <span class="stat-num">{{ scope.row.viewCount || 0 }}</span>
        </template>
      </el-table-column>
      <el-table-column label="点赞" align="center" width="80" sortable prop="likeCount">
        <template slot-scope="scope">
          <span class="stat-num">{{ scope.row.likeCount || 0 }}</span>
        </template>
      </el-table-column>
      <el-table-column label="评论" align="center" width="80" sortable prop="commentCount">
        <template slot-scope="scope">
          <span class="stat-num">{{ scope.row.commentCount || 0 }}</span>
        </template>
      </el-table-column>
      <el-table-column label="作者" align="center" width="100">
        <template slot-scope="scope">
          <el-tooltip :content="`作者: ${scope.row.authorName}`" placement="top">
            <span class="author-cell">{{ scope.row.authorName }}</span>
          </el-tooltip>
        </template>
      </el-table-column>

      <el-table-column label="创建时间" align="center" width="155" sortable prop="createTime">
        <template slot-scope="scope">
          <span class="time-cell">{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="160" fixed="right">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="openEditorWindow(scope.row.id)" v-hasPermi="['blog_article:article:edit']">编辑</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['blog_article:article:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total>0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />

    </div>
  </div>
</template>

<script>
import { listManageArticle, delArticle } from "@/api/blog_article/article"
import { listCategory } from "@/api/blog_article/category"
import {parseTime} from "../../../utils/ruoyi";
import ArticleWorkspace from './ArticleWorkspace.vue'

export default {
  name: "Article",
  components: { ArticleWorkspace },
  // 文章管理默认展示全部；草稿箱薄包装 draft.vue 传 '1'
  props: {
    status: { type: String, default: '' }
  },
  data() {
    return {
      loading: true,
      ids: [],
      single: true,
      multiple: true,
      showSearch: true,
      total: 0,
      articleList: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        title: null,
        category: null,
        userId: null,
        status: ''
      },
      // 分类列表（筛选与表格回显共用）
      categoryList: []
    }
  },
  created() {
    // 新工作台在子组件中独立加载数据，旧代码生成模板不参与渲染。
  },
  mounted() {
    // 刷新通知由 ArticleWorkspace 处理。
  },
  beforeDestroy() {
    window.removeEventListener('message', this.onChildMessage)
  },
  methods: {
    parseTime,

    // 获取文章列表（按 queryParams.status 过滤，走鉴权接口）
    getList() {
      this.loading = true
      listManageArticle(this.queryParams).then(response => {
        this.articleList = response.rows
        this.total = response.total
        this.loading = false
      })
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.resetForm("queryForm")
      this.handleQuery()
    },
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.id)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    // 打开独立编辑窗口（无 id 即新增）；statusIntent 让「新增」默认落到当前列表的状态（草稿箱里新增即草稿）
    openEditorWindow(id, statusIntent) {
      const url = id
        ? '/blog-manage/articles/' + id + '/edit'
        : '/blog-manage/articles/create' + (statusIntent === '1' ? '?status=1' : '')
      window.open(url, '_blank')
    },

    // 独立编辑窗口保存后的刷新通知（只接受本域消息）
    onChildMessage(e) {
      if (e.origin !== window.location.origin) return
      if (e.data && e.data.type === 'blog-article-saved') {
        this.getList()
      }
    },

    // 删除文章
    handleDelete(row) {
      const ids = row.id || this.ids.join(',')
      this.$modal.confirm('是否确认删除博客文章编号为"' + ids + '"的数据项？').then(() => {
        return delArticle(ids)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    // 分类名字回显
    getCategoryName(id) {
      const c = this.categoryList.find(c => c.id === id)
      return c ? c.name : '-'
    },
    // 获取分类列表
    getCategoryList() {
      listCategory().then(response => {
        const tree = response.data || []
        const flat = []
        function flatten(nodes) {
          (nodes || []).forEach(n => {
            flat.push(n)
            if (n.children) flatten(n.children)
          })
        }
        flatten(tree)
        this.categoryList = flat
      })
    },

    tagStyle(name) {
      const colors = [
        { bg: '#eef2ff', text: '#4f46e5', border: '#c7d2fe' },
        { bg: '#fdf2f8', text: '#be185d', border: '#f9a8d4' },
        { bg: '#ecfdf5', text: '#047857', border: '#a7f3d0' },
        { bg: '#fff7ed', text: '#c2410c', border: '#fed7aa' },
        { bg: '#f0f9ff', text: '#0369a1', border: '#bae6fd' },
        { bg: '#fefce8', text: '#a16207', border: '#fde68a' },
        { bg: '#f5f3ff', text: '#6d28d9', border: '#ddd6fe' },
      ]
      const palette = colors[(name || '').charCodeAt(0) % colors.length]
      return {
        backgroundColor: palette.bg,
        color: palette.text,
        borderColor: palette.border
      }
    },
    handleExport() {
      this.download('blog/article/export', {
        ...this.queryParams
      }, `article_${new Date().getTime()}.xlsx`)
    }
  }
}
</script>

<style lang="scss" scoped>
// ==================== 标签胶囊 ====================
.tag-list {
  display: flex; flex-wrap: wrap; gap: 6px; justify-content: center;
}

.tag-pill {
  display: inline-block; padding: 2px 10px; border-radius: 12px;
  font-size: 12px; font-weight: 500; line-height: 1.6;
  border: 1px solid; cursor: default;
  transition: all 0.2s ease;
  white-space: nowrap;

  &:hover {
    transform: translateY(-1px);
    box-shadow: 0 2px 8px rgba(0,0,0,0.1);
  }
}

// ==================== 单元格文字样式 ====================
.title-cell { font-weight: 500; color: #1e293b; }
.summary-cell { font-size: 12px; color: #64748b; }

.category-tag {
  display: inline-block; padding: 1px 10px; border-radius: 10px;
  font-size: 12px; background: #eff6ff; color: #3b82f6; font-weight: 500;
  border: 1px solid #bfdbfe;
}

.stat-num { font-weight: 600; color: #334155; }
.author-cell { font-size: 13px; color: #475569; }
.time-cell { font-size: 12px; color: #64748b; font-family: 'JetBrains Mono', 'Consolas', monospace; }

// ==================== 状态徽标 ====================
.status-dot {
  display: inline-block; padding: 3px 14px; border-radius: 12px;
  font-size: 12px; font-weight: 500;

  &.published {
    background: #ecfdf5; color: #047857; border: 1px solid #a7f3d0;
  }
  &.draft {
    background: #fef3c7; color: #92400e; border: 1px solid #fde68a;
  }
}

.text-muted { color: #9ca3af; }

// ==================== 表格美化 ====================
::v-deep .el-table {
  border-radius: 8px; overflow: hidden;
  box-shadow: 0 1px 4px rgba(0,0,0,0.06);

  th.el-table__cell {
    background: #f8fafc; color: #475569; font-weight: 600; font-size: 13px;
    border-bottom: 2px solid #e2e8f0;
  }

  .el-table__body tr {
    transition: all 0.2s ease;
    td.el-table__cell { border-bottom-color: #f1f5f9; }
    &:hover > td.el-table__cell { background: #f8fafc; }
  }

  .el-table__row--striped td.el-table__cell { background: #fafbfc; }

  // 排序图标微调
  .caret-wrapper { height: 20px; }
  .sort-caret.ascending { top: -2px; }
  .sort-caret.descending { bottom: -4px; }
}

// ==================== 封面缩略图增强 ====================
::v-deep .el-table .el-popover__reference {
  border-radius: 6px; box-shadow: 0 1px 4px rgba(0,0,0,0.12);
  transition: transform 0.2s;
  &:hover { transform: scale(1.15); }
}
</style>
