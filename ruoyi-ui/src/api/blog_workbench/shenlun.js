import request from '@/utils/request'

// 触发申论真题爬取（后台异步执行；整卷入库「往年真题」blog_shenlun_paper）
export function triggerShenlunCrawl(params) {
  return request({
    url: '/blog/workbench/shenlun/spider/crawl',
    method: 'post',
    params: params
  })
}
