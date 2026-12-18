import request from '@shared/http/request'

// 根据当前文章生成摘要
export function generateArticleSummary(data) {
  return request({
    url: '/blog/ai/summary',
    method: 'post',
    data,
    timeout: 70000,
    headers: { repeatSubmit: false }
  })
}

// 基于当前文章和对话历史进行 AI 问答
export function chatWithArticleAi(data) {
  return request({
    url: '/blog/ai/chat',
    method: 'post',
    data,
    timeout: 70000,
    headers: { repeatSubmit: false }
  })
}

// 基于图片和当前文章进行 AI 问答
export function chatWithArticleImage(data) {
  return request({
    url: '/blog/ai/chat-image',
    method: 'post',
    data,
    timeout: 120000,
    headers: {
      'Content-Type': 'multipart/form-data',
      repeatSubmit: false
    }
  })
}
