// 普通 AI 对话
export function chat(message) {
  return fetch(
    `/api/ai/chat?message=${encodeURIComponent(message)}`
  )
}

// SSE 流式 AI 对话
export function chatStream(conversationId, message) {
  const params = new URLSearchParams({
    conversationId: String(conversationId),
    message
  })

  return fetch(`/api/ai/chat/stream?${params.toString()}`)
}