import request from '@shared/http/request'

export function getUnreadNotificationCount() {
  return request({
    url: '/blog/notification/unread-count',
    method: 'get'
  })
}

export function listNotifications(query = {}) {
  return request({
    url: '/blog/notification/list',
    method: 'get',
    params: query
  })
}

export function markNotificationRead(id) {
  return request({
    url: '/blog/notification/read/' + id,
    method: 'put'
  })
}

export function markAllNotificationsRead() {
  return request({
    url: '/blog/notification/read-all',
    method: 'put'
  })
}
