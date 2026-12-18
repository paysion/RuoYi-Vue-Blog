import request from '@shared/http/request'

// 获取 AI 写作助手配置（API Key 已脱敏）
export function getAiConfig() {
  return request({
    url: '/blog/ai/config',
    method: 'get'
  })
}

// 保存 AI 写作助手配置
export function updateAiConfig(data) {
  return request({
    url: '/blog/ai/config',
    method: 'put',
    data
  })
}
