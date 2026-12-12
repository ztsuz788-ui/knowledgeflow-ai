// 统一请求工具

const TOKEN_KEY = 'knowledgeflow_token'

// 获取 JWT
export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

// 保存 JWT
export function setToken(token) {
  localStorage.setItem(TOKEN_KEY, token)
}

// 清除 JWT
export function removeToken() {
  localStorage.removeItem(TOKEN_KEY)
}

// 统一请求
export function request(url, options = {}) {
  const token = getToken()

  const headers = new Headers(options.headers || {})

  // 如果已经登录，自动携带 JWT
  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }

  return fetch(url, {
    ...options,
    headers
  })
}