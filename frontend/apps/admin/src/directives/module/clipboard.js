import Clipboard from 'clipboard'

export default {
  beforeMount(el, binding) {
    switch (binding.arg) {
      case 'success':
        el._vClipboardSuccess = binding.value
        break
      case 'error':
        el._vClipboardError = binding.value
        break
      default: {
        const clipboard = new Clipboard(el, {
          text: () => binding.value,
          action: () => binding.arg === 'cut' ? 'cut' : 'copy'
        })
        clipboard.on('success', event => el._vClipboardSuccess?.(event))
        clipboard.on('error', event => el._vClipboardError?.(event))
        el._vClipboard = clipboard
      }
    }
  },
  updated(el, binding) {
    if (binding.arg === 'success') {
      el._vClipboardSuccess = binding.value
    } else if (binding.arg === 'error') {
      el._vClipboardError = binding.value
    } else if (el._vClipboard) {
      el._vClipboard.text = () => binding.value
      el._vClipboard.action = () => binding.arg === 'cut' ? 'cut' : 'copy'
    }
  },
  unmounted(el, binding) {
    if (binding.arg === 'success') {
      delete el._vClipboardSuccess
    } else if (binding.arg === 'error') {
      delete el._vClipboardError
    } else if (el._vClipboard) {
      el._vClipboard.destroy()
      delete el._vClipboard
    }
  }
}
