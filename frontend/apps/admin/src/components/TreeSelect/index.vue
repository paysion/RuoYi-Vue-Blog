<template>
  <el-tree-select
    :model-value="modelValue"
    :data="treeData"
    :props="treeProps"
    node-key="value"
    :placeholder="placeholder"
    :clearable="clearable"
    :disabled="disabled"
    :filterable="filterable"
    :default-expand-all="defaultExpandAll"
    :render-after-expand="false"
    :teleported="appendToBody"
    :check-strictly="true"
    :style="{ width: '100%' }"
    @update:model-value="handleUpdate"
    @change="$emit('change', $event)"
  />
</template>

<script>
export default {
  name: 'TreeSelect',
  emits: ['update:modelValue', 'change'],
  props: {
    modelValue: {
      type: [String, Number, Object],
      default: undefined
    },
    options: {
      type: Array,
      default: () => []
    },
    normalizer: {
      type: Function,
      default: null
    },
    placeholder: {
      type: String,
      default: '请选择'
    },
    showCount: {
      type: Boolean,
      default: false
    },
    appendToBody: {
      type: Boolean,
      default: true
    },
    clearable: {
      type: Boolean,
      default: true
    },
    disabled: {
      type: Boolean,
      default: false
    },
    filterable: {
      type: Boolean,
      default: true
    },
    defaultExpandAll: {
      type: Boolean,
      default: false
    }
  },
  data() {
    return {
      treeProps: {
        value: 'value',
        label: 'label',
        children: 'children',
        disabled: 'disabled'
      }
    }
  },
  computed: {
    treeData() {
      return this.normalizeNodes(this.options)
    }
  },
  methods: {
    normalizeNodes(nodes) {
      if (!Array.isArray(nodes)) return []
      return nodes
        .map(node => this.normalizeNode(node))
        .filter(Boolean)
    },
    normalizeNode(rawNode) {
      if (!rawNode || typeof rawNode !== 'object') return null

      const normalized = this.normalizer
        ? this.normalizer({ ...rawNode })
        : {
            id: rawNode.id ?? rawNode.value ?? rawNode.deptId ?? rawNode.menuId,
            label: rawNode.label ?? rawNode.name ?? rawNode.deptName ?? rawNode.menuName,
            children: rawNode.children,
            disabled: rawNode.disabled
          }

      if (!normalized || normalized.id === undefined || normalized.id === null) return null

      const children = this.normalizeNodes(normalized.children || rawNode.children || [])
      const result = {
        value: normalized.id,
        label: normalized.label ?? String(normalized.id),
        disabled: Boolean(normalized.disabled ?? rawNode.disabled)
      }
      if (children.length) {
        result.children = children
      }
      return result
    },
    handleUpdate(value) {
      this.$emit('update:modelValue', value)
    }
  }
}
</script>