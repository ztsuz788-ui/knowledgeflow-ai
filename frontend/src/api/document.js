const BASE_URL = '/api/documents'

// 获取文档列表
export function getDocumentList() {
  return fetch(BASE_URL)
}

// 上传文档
export function uploadDocument(file) {
  const formData = new FormData()
  formData.append('file', file)

  return fetch(`${BASE_URL}/upload`, {
    method: 'POST',
    body: formData
  })
}

// 解析文档
export function parseDocument(id) {
  return fetch(`${BASE_URL}/${id}/parse`, {
    method: 'POST'
  })
}

// 文档分块
export function chunkDocument(id) {
  return fetch(`${BASE_URL}/${id}/chunk`, {
    method: 'POST'
  })
}

// 文档向量化
export function embedDocument(id) {
  return fetch(`${BASE_URL}/${id}/embed`, {
    method: 'POST'
  })
}

// 根据文本块 ID 获取原始内容
export function getChunkById(chunkId) {
  return fetch(`${BASE_URL}/chunks/${chunkId}`)
}