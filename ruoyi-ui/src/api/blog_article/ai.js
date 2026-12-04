import request from '@/utils/request'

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
