// 正文标记工具：字符偏移计算 + 标记包裹

// 计算 DOM Range 在容器纯文本中的 [start, end) 偏移
export function getSelectionOffsets(container, range) {
  const pre = document.createRange()
  pre.selectNodeContents(container)
  pre.setEnd(range.startContainer, range.startOffset)
  const start = pre.toString().length
  pre.selectNodeContents(container)
  pre.setEnd(range.endContainer, range.endOffset)
  const end = pre.toString().length
  if (start === end) return null
  return { start, end, text: container.textContent.slice(start, end) }
}

// 把标记列表按偏移包裹成 span
export function applyMarkers(container, markers) {
  if (!markers || !markers.length) return
  // 从后往前包裹，避免前面插入节点后偏移漂移
  const sorted = [...markers].sort((a, b) => b.startOffset - a.startOffset)
  for (const m of sorted) {
    wrapRange(container, m.startOffset, m.endOffset, markerClassName(m.markType))
  }
}

function markerClassName(markType) {
  if (markType === 'bold') return 'marker-bold'
  if (markType === 'underline') return 'marker-underline'
  if (markType === 'wavy') return 'marker-wavy'
  return markType // highlight-point / highlight-issue / ... 直接作为类名
}

// 把 [start, end) 偏移包成一个 span
function wrapRange(container, start, end, className) {
  const s = locateOffset(container, start)
  const e = locateOffset(container, end)
  if (!s || !e) return
  const range = document.createRange()
  range.setStart(s.node, s.offset)
  range.setEnd(e.node, e.offset)
  const span = document.createElement('span')
  span.className = className
  try {
    range.surroundContents(span)
  } catch (err) {
    // 跨段落选区不支持 surround，跳过（正文为扁平 <p>，正常不会触发）
    console.warn('标记包裹失败（跨段落选区不支持）', err)
  }
}

// 定位全局字符偏移到文本节点
function locateOffset(container, globalOffset) {
  const walker = document.createTreeWalker(container, NodeFilter.SHOW_TEXT)
  let node
  let offset = 0
  while ((node = walker.nextNode())) {
    const len = node.nodeValue.length
    if (globalOffset <= offset + len) {
      return { node, offset: globalOffset - offset }
    }
    offset += len
  }
  return null
}
