<template>
  <span class="count-to">{{ displayValue }}</span>
</template>

<script>
export default {
  name: 'CountTo',
  props: {
    startVal: {
      type: Number,
      default: 0
    },
    endVal: {
      type: Number,
      default: 0
    },
    duration: {
      type: Number,
      default: 2000
    },
    decimals: {
      type: Number,
      default: 0
    },
    separator: {
      type: String,
      default: ','
    },
    prefix: {
      type: String,
      default: ''
    },
    suffix: {
      type: String,
      default: ''
    }
  },
  data() {
    return {
      displayValue: this.formatNumber(this.startVal),
      frameId: null,
      startedAt: 0,
      fromValue: this.startVal
    }
  },
  watch: {
    endVal() {
      this.restart()
    },
    startVal() {
      this.restart()
    }
  },
  mounted() {
    this.restart()
  },
  beforeUnmount() {
    this.stop()
  },
  methods: {
    restart() {
      this.stop()
      this.fromValue = this.startVal
      this.startedAt = 0
      this.frameId = window.requestAnimationFrame(this.step)
    },
    stop() {
      if (this.frameId !== null) {
        window.cancelAnimationFrame(this.frameId)
        this.frameId = null
      }
    },
    step(timestamp) {
      if (!this.startedAt) this.startedAt = timestamp
      const progress = this.duration > 0
        ? Math.min((timestamp - this.startedAt) / this.duration, 1)
        : 1
      const eased = 1 - Math.pow(1 - progress, 3)
      const value = this.fromValue + (this.endVal - this.fromValue) * eased
      this.displayValue = this.formatNumber(value)
      if (progress < 1) {
        this.frameId = window.requestAnimationFrame(this.step)
      } else {
        this.frameId = null
      }
    },
    formatNumber(value) {
      const fixed = Number(value || 0).toFixed(Math.max(0, this.decimals))
      const [integerPart, decimalPart] = fixed.split('.')
      const grouped = integerPart.replace(/\B(?=(\d{3})+(?!\d))/g, this.separator)
      return `${this.prefix}${grouped}${decimalPart ? `.${decimalPart}` : ''}${this.suffix}`
    }
  }
}
</script>