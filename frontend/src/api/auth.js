import { request, setToken, removeToken } from './request'

// 用户注册
export async function register(data) {
  const response = await request('/api/auth/register', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify(data)
  })

  const result = await response.json()

  if (!response.ok) {
    throw new Error(result.message || '注册失败')
  }

  return result
}

// 用户登录
export async function login(data) {
  const response = await request('/api/auth/login', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify(data)
  })

  const result = await response.json()

  if (!response.ok) {
    throw new Error(result.message || '登录失败')
  }

  // 登录成功，保存 JWT
  setToken(result.data.token)

  // 保存用户基本信息
  localStorage.setItem(
    'knowledgeflow_user',
    JSON.stringify(result.data.user)
  )

  return result.data
}

// 获取当前登录用户
export async function getCurrentUser() {
  const response = await request('/api/auth/me')

  const result = await response.json()

  if (!response.ok) {
    throw new Error(result.message || '获取用户信息失败')
  }

  localStorage.setItem(
    'knowledgeflow_user',
    JSON.stringify(result.data)
  )

  return result.data
}

// 退出登录
export function logout() {
  removeToken()
  localStorage.removeItem('knowledgeflow_user')
}