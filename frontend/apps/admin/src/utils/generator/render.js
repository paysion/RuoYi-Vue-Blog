import { h, resolveDynamicComponent } from 'vue'
import { ElButton, ElCheckbox, ElCheckboxButton, ElOption, ElRadio, ElRadioButton } from 'element-plus'

function updateValue(self, val) {
  self.$emit('input', val)
  self.$emit('update:modelValue', val)
}

function renderElInputSlots(conf) {
  const slots = {}
  if (conf.prepend) slots.prepend = () => String(conf.prepend)
  if (conf.append) slots.append = () => String(conf.append)
  return slots
}

function renderChildren(conf) {
  const children = []
  if (conf.tag === 'el-select' && Array.isArray(conf.options)) {
    for (const item of conf.options) {
      children.push(h(ElOption, {
        key: String(item.value),
        label: item.label,
        value: item.value,
        disabled: item.disabled
      }))
    }
  } else if (conf.tag === 'el-radio-group' && Array.isArray(conf.options)) {
    for (const item of conf.options) {
      const component = conf.optionType === 'button' ? ElRadioButton : ElRadio
      children.push(h(component, {
        key: String(item.value),
        value: item.value,
        border: conf.border
      }, { default: () => item.label }))
    }
  } else if (conf.tag === 'el-checkbox-group' && Array.isArray(conf.options)) {
    for (const item of conf.options) {
      const component = conf.optionType === 'button' ? ElCheckboxButton : ElCheckbox
      children.push(h(component, {
        key: String(item.value),
        value: item.value,
        border: conf.border
      }, { default: () => item.label }))
    }
  } else if (conf.tag === 'el-upload') {
    if (conf['list-type'] === 'picture-card') {
      children.push(h('i', { class: 'el-icon-plus' }))
    } else {
      children.push(h(ElButton, { size: 'small', type: 'primary', icon: 'el-icon-upload' }, { default: () => conf.buttonText }))
    }
  } else if (conf.tag === 'el-button' && conf.buttonText) {
    children.push(conf.buttonText)
  }
  return children
}

const metadataKeys = new Set([
  'tag', 'tagIcon', 'layout', 'componentName', 'formId', 'renderKey', 'changeTag',
  'document', 'regList', 'vModel', 'defaultValue', 'label', 'required', 'labelWidth',
  'span', 'options', 'optionType', 'buttonText', 'showTip', 'fileSize', 'sizeUnit',
  'accept', 'props', 'justify', 'align', 'gutter', 'children', 'type'
])

export default {
  name: 'GeneratedComponent',
  props: ['conf'],
  render() {
    const conf = this.conf || {}
    const tag = resolveDynamicComponent(conf.tag)
    const props = {}

    for (const key of Object.keys(conf)) {
      if (metadataKeys.has(key)) continue
      props[key] = conf[key]
    }
    if (conf.vModel !== undefined) {
      props.value = conf.defaultValue
      props.modelValue = conf.defaultValue
    }
    if (conf.type && (conf.tag === 'el-input' || conf.tag === 'el-button')) props.type = conf.type
    if (conf.required !== undefined && conf.tag === 'el-form-item') props.required = conf.required

    if (conf.vModel !== undefined) {
      const listener = val => updateValue(this, val)
      props.onInput = listener
      props['onUpdate:modelValue'] = listener
    }

    const slots = conf.tag === 'el-input'
      ? renderElInputSlots(conf)
      : conf.tag === 'el-upload' && conf.showTip
        ? { tip: () => h('div', { class: 'el-upload__tip' }, `只能上传不超过 ${conf.fileSize}${conf.sizeUnit} 的${conf.accept}文件`) }
        : undefined
    const children = renderChildren(conf)
    const normalizedSlots = slots || (children.length ? { default: () => children } : undefined)

    return h(tag, props, normalizedSlots)
  }
}
