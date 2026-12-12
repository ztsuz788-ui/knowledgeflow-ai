import { request } from './request'

const BASE_URL = '/api/conversations'

// 创建新对话
export function createConversation(title = '新建对话') {
  return request(
    `${BASE_URL}?title=${encodeURIComponent(title)}`,
    {
      method: 'POST'
    }
  )
}

// 获取对话列表
export function getConversationList() {
  return request(BASE_URL)
}

// 获取指定对话
export function getConversation(id) {
  return request(`${BASE_URL}/${id}`)
}

// 获取对话消息
export function getConversationMessages(id) {
  return request(`${BASE_URL}/${id}/messages`)
}

// 删除空对话
export function deleteEmptyConversation(id) {
  return request(`${BASE_URL}/${id}`, {
    method: 'DELETE'
  })
}