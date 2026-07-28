<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="分类名称" prop="name">
        <el-input v-model="queryParams.name" placeholder="请输入分类名称" clearable @keyup.enter.native="handleQuery" />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="分类状态" clearable>
          <el-option label="正常" value="0" />
          <el-option label="停用" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd"
          v-hasPermi="['blog_article:category:add']">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="info" plain icon="el-icon-sort" size="mini" @click="toggleExpandAll">展开/折叠</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport"
          v-hasPermi="['blog_article:category:export']">导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table
      v-if="refreshTable"
      v-loading="loading"
      :data="categoryList"
      row-key="id"
      :default-expand-all="isExpandAll"
      :tree-props="{ children: 'children' }"
    >
      <el-table-column prop="name" label="分类名称" width="260">
        <template slot-scope="scope">
          <span>
            <i v-if="scope.row.children && scope.row.children.length" class="el-icon-folder-opened" style="color: #3B82F6; margin-right: 6px" />
            <i v-else class="el-icon-document" style="color: #9CA3AF; margin-right: 6px" />
            {{ scope.row.name }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="code" label="分类标识" width="160" />
      <el-table-column prop="sort" label="排序" width="200">
        <template slot-scope="scope">
          <el-input-number v-model="scope.row.sort" controls-position="right" :min="0" size="mini"
            style="width: 88px" @change="updateCategory(scope.row)" />
        </template>
      </el-table-column>
      <el-table-column prop="articleCount" label="文章数" width="100" align="center" />
      <el-table-column prop="status" label="状态" width="100" align="center">
        <template slot-scope="scope">
          <span class="status-dot" :class="scope.row.status === '0' ? 'normal' : 'disabled'">
            {{ scope.row.status === '0' ? '正常' : '停用' }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" width="200">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)"
            v-hasPermi="['blog_article:category:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-plus" @click="handleAdd(scope.row)"
            v-hasPermi="['blog_article:category:add']">新增子级</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)"
            v-hasPermi="['blog_article:category:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 添加或修改对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="550px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="24">
            <el-form-item label="上级分类" prop="parentId">
              <treeselect v-model="form.parentId" :options="categoryTree" :normalizer="normalizer" placeholder="请选择上级分类（留空为根节点）" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="分类名称" prop="name">
              <el-input v-model="form.name" placeholder="请输入分类名称" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="分类标识" prop="code">
              <el-input v-model="form.code" placeholder="请输入分类标识（英文）" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="分类描述" prop="description">
              <el-input v-model="form.description" type="textarea" :rows="2" placeholder="请输入分类描述" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="显示排序" prop="sort">
              <el-input-number v-model="form.sort" controls-position="right" :min="0" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio label="0">正常</el-radio>
                <el-radio label="1">停用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import {
  listCategory,
  getCategory,
  addCategory,
  updateCategory,
  delCategory,
  treeSelect
} from "@/api/blog_article/category"
import { parseTime } from "../../../utils/ruoyi"
import Treeselect from "@riophae/vue-treeselect"
import "@riophae/vue-treeselect/dist/vue-treeselect.css"

export default {
  name: "Category",
  components: { Treeselect },
  data() {
    return {
      loading: true,
      showSearch: true,
      categoryList: [],
      categoryTree: [],
      title: "",
      open: false,
      isExpandAll: false,
      refreshTable: true,
      queryParams: {
        name: null,
        status: null,
      },
      form: {},
      rules: {
        name: [{ required: true, message: "分类名称不能为空", trigger: "blur" }],
        code: [{ required: true, message: "分类标识不能为空", trigger: "blur" }],
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    parseTime,
    // 获取分类列表
    getList() {
      this.loading = true
      const query = this.queryParams.name || this.queryParams.status ? this.queryParams : {}
      listCategory(query).then(response => {
        this.categoryList = response.data
        this.loading = false
      })
    },

    // 获取分类树结构
    getTree() {
      treeSelect().then(response => {
        this.categoryTree = response.data
      })
    },
    cancel() {
      this.open = false
      this.reset()
    },
    reset() {
      this.form = {
        id: null,
        parentId: null,
        name: null,
        code: null,
        description: null,
        sort: 0,
        status: "0"
      }
      this.resetForm("form")
    },
    handleQuery() {
      this.getList()
    },
    resetQuery() {
      this.queryParams.name = null
      this.queryParams.status = null
      this.resetForm("queryForm")
      this.handleQuery()
    },
    normalizer(node) {
      return {
        id: node.id,
        label: node.name,
        children: node.children
      }
    },
    toggleExpandAll() {
      this.refreshTable = false
      this.isExpandAll = !this.isExpandAll
      this.$nextTick(() => { this.refreshTable = true })
    },

    // 添加分类
    handleAdd(row) {
      this.reset()
      if (row && row.id != null) {
        this.form.parentId = row.id
      }
      this.open = true
      this.title = "添加博客分类"
      this.getTree()
    },
    handleUpdate(row) {
      this.reset()
      this.getTree()
      getCategory(row.id).then(response => {
        const data = response.data
        this.form = data
        // treeselect 需要 null 而非 0 表示根节点
        if (data.parentId === 0) this.form.parentId = null
        this.open = true
        this.title = "修改博客分类"
      })
    },
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.parentId == null || this.form.parentId === '') {
            this.form.parentId = 0
          }
          if (this.form.id != null) {
            updateCategory(this.form).then(response => {
              this.$modal.msgSuccess("修改成功")
              this.open = false
              this.getList()
            })
          } else {
            addCategory(this.form).then(response => {
              this.$modal.msgSuccess("新增成功")
              this.open = false
              this.getList()
            })
          }
        }
      })
    },
    handleDelete(row) {
      this.$modal.confirm('是否确认删除分类"' + row.name + '"？删除后子分类也将删除。').then(() => {
        return delCategory(row.id)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    handleExport() {
      this.download('blog_article/category/export', {}, `category_${new Date().getTime()}.xlsx`)
    }
  }
}
</script>

<style lang="scss" scoped>
.status-dot {
  display: inline-block; padding: 3px 12px; border-radius: 12px;
  font-size: 12px; font-weight: 500;
  &.normal { background: #ecfdf5; color: #047857; border: 1px solid #a7f3d0; }
  &.disabled { background: #fef3c7; color: #92400e; border: 1px solid #fde68a; }
}

::v-deep .vue-treeselect__control {
  height: 32px; border-radius: 4px; border-color: #dcdfe6;
}
::v-deep .vue-treeselect__placeholder { font-size: 13px; color: #c0c4cc; }
::v-deep .vue-treeselect__single-value { font-size: 13px; }
</style>
