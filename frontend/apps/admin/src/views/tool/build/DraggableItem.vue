<script>
import { h, resolveComponent } from 'vue'
import draggable from 'vuedraggable'
import GeneratedComponent from '@/utils/generator/render.js'

const componentRender = GeneratedComponent

function itemBtns(vm, element, index, parent) {
  return [
    h('span', {
      class: 'drawing-item-copy',
      title: '复制',
      onClick: event => {
        vm.$emit('copy-item', element, parent)
        event.stopPropagation()
      }
    }, [h('i', { class: 'el-icon-copy-document' })]),
    h('span', {
      class: 'drawing-item-delete',
      title: '删除',
      onClick: event => {
        vm.$emit('delete-item', index, parent)
        event.stopPropagation()
      }
    }, [h('i', { class: 'el-icon-delete' })])
  ]
}

const layouts = {
  colFormItem(vm, element, index, parent) {
    const ElCol = resolveComponent('el-col')
    const ElFormItem = resolveComponent('el-form-item')
    let className = vm.activeId === element.formId ? 'drawing-item active-from-item' : 'drawing-item'
    if (vm.formConf.unFocusedComponentBorder) className += ' unfocus-bordered'
    return h(ElCol, {
      span: element.span,
      class: className,
      onClick: event => {
        vm.$emit('active-item', element)
        event.stopPropagation()
      }
    }, {
      default: () => [
        h(ElFormItem, {
          labelWidth: element.labelWidth ? `${element.labelWidth}px` : null,
          label: element.label,
          required: element.required
        }, {
          default: () => [
            h(componentRender, {
              key: element.renderKey,
              conf: element,
              onInput: event => {
                element.defaultValue = event
              }
            })
          ]
        }),
        ...itemBtns(vm, element, index, parent)
      ]
    })
  },
  rowFormItem(vm, element, index, parent) {
    const ElCol = resolveComponent('el-col')
    const ElRow = resolveComponent('el-row')
    const className = vm.activeId === element.formId ? 'drawing-row-item active-from-item' : 'drawing-row-item'
    const rowProps = {
      gutter: element.gutter,
      class: className,
      onClick: event => {
        vm.$emit('active-item', element)
        event.stopPropagation()
      }
    }
    if (element.type === 'flex') {
      Object.assign(rowProps, { type: element.type, justify: element.justify, align: element.align })
    }
    return h(ElCol, { span: element.span }, {
      default: () => [
        h(ElRow, rowProps, {
          default: () => [
            h('span', { class: 'component-name' }, element.componentName),
            h(draggable, {
              list: element.children,
              itemKey: 'renderKey',
              animation: 340,
              group: 'componentsGroup',
              class: 'drag-wrapper'
            }, {
              item: ({ element: child, index: childIndex }) => [
                renderChild(vm, child, childIndex, element.children)
              ]
            }),
            ...itemBtns(vm, element, index, parent)
          ]
        })
      ]
    })
  }
}

function renderChild(vm, element, index, parent) {
  const layout = layouts[element.layout]
  if (layout) return layout.call(vm, vm, element, index, parent)
  return layoutIsNotFound(element)
}

function layoutIsNotFound(element) {
  throw new Error(`没有与${element?.layout}匹配的layout`)
}

export default {
  name: 'DraggableItem',
  components: { draggable },
  props: ['element', 'index', 'drawingList', 'activeId', 'formConf'],
  render() {
    const layout = layouts[this.element.layout]
    if (layout) return layout.call(this, this, this.element, this.index, this.drawingList)
    return layoutIsNotFound(this.element)
  }
}
</script>
