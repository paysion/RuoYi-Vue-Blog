const MAX_IMAGE_SIZE = 8 * 1024 * 1024
const COMPRESS_THRESHOLD = 1.5 * 1024 * 1024
const MAX_IMAGE_DIMENSION = 1920
const COMPRESS_QUALITY = 0.84

export const MAX_ARTICLE_IMAGE_SIZE = MAX_IMAGE_SIZE

const supportedImageTypes = [
  'image/jpeg',
  'image/png',
  'image/gif',
  'image/webp',
  'image/bmp',
  'image/x-ms-bmp'
]

export function isSupportedArticleImage(file) {
  return Boolean(file && supportedImageTypes.includes(file.type))
}

function loadImage(file) {
  return new Promise((resolve, reject) => {
    const objectUrl = URL.createObjectURL(file)
    const image = new Image()
    image.onload = () => {
      URL.revokeObjectURL(objectUrl)
      resolve(image)
    }
    image.onerror = () => {
      URL.revokeObjectURL(objectUrl)
      reject(new Error('图片读取失败'))
    }
    image.src = objectUrl
  })
}

function canvasToBlob(canvas, type, quality) {
  return new Promise((resolve, reject) => {
    canvas.toBlob(blob => {
      if (blob) {
        resolve(blob)
      } else {
        reject(new Error('图片压缩失败'))
      }
    }, type, quality)
  })
}

function extensionForMime(mime) {
  return {
    'image/jpeg': 'jpg',
    'image/png': 'png',
    'image/webp': 'webp'
  }[mime] || 'jpg'
}

function renameImageFile(name, mime) {
  const baseName = (name || 'image').replace(/\.[^.]+$/, '') || 'image'
  return `${baseName}.${extensionForMime(mime)}`
}

export async function prepareArticleImage(file) {
  if (file.type === 'image/gif' || !file.type.startsWith('image/') || file.size <= COMPRESS_THRESHOLD) {
    return file
  }

  try {
    const image = await loadImage(file)
    const width = image.naturalWidth || image.width
    const height = image.naturalHeight || image.height
    const scale = Math.min(1, MAX_IMAGE_DIMENSION / width, MAX_IMAGE_DIMENSION / height)
    if (!Number.isFinite(scale) || scale <= 0) {
      return file
    }

    const canvas = document.createElement('canvas')
    canvas.width = Math.max(1, Math.round(width * scale))
    canvas.height = Math.max(1, Math.round(height * scale))
    const context = canvas.getContext('2d')
    if (!context) {
      return file
    }
    context.drawImage(image, 0, 0, canvas.width, canvas.height)

    const outputType = file.type === 'image/png' ? 'image/webp' : 'image/jpeg'
    const blob = await canvasToBlob(canvas, outputType, COMPRESS_QUALITY)
    if (blob.size >= file.size) {
      return file
    }

    return new File([blob], renameImageFile(file.name, blob.type), {
      type: blob.type,
      lastModified: Date.now()
    })
  } catch (e) {
    return file
  }
}
