import type { App } from 'vue'
import SvgIcon from '@/components/SvgIcon/index.vue'

const rawIcons = import.meta.glob('../assets/icons/svg/*.svg', {
  eager: true,
  query: '?raw',
  import: 'default'
}) as Record<string, string>

function extractViewBox(raw: string) {
  const match = raw.match(/<svg[^>]*\bviewBox=["']([^"']+)["']/i)
  return match ? match[1] : '0 0 1024 1024'
}

function mountSprite() {
  if (typeof document === 'undefined' || document.getElementById('__svg_icon_sprite__')) return
  const sprite = document.createElementNS('http://www.w3.org/2000/svg', 'svg')
  sprite.id = '__svg_icon_sprite__'
  sprite.setAttribute('aria-hidden', 'true')
  sprite.setAttribute('style', 'position:absolute;width:0;height:0;overflow:hidden')

  Object.entries(rawIcons).forEach(([filePath, raw]) => {
    const name = filePath.split('/').pop()?.replace(/\.svg$/, '') || ''
    if (!name) return
    const symbol = document.createElementNS('http://www.w3.org/2000/svg', 'symbol')
    symbol.id = `icon-${name}`
    symbol.setAttribute('viewBox', extractViewBox(raw))
    symbol.innerHTML = raw.replace(/<svg\b[^>]*>/i, '').replace(/<\/svg>\s*$/i, '')
    sprite.appendChild(symbol)
  })

  document.body.insertBefore(sprite, document.body.firstChild)
}

export function installSvgIcons(app: App) {
  app.component('SvgIcon', SvgIcon)
  app.component('svg-icon', SvgIcon)
  mountSprite()
}
