<script setup>
import { ref, reactive, nextTick, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

import { chatStream } from '../api/ai'
import { getChunkById } from '../api/document'
import {
  createConversation,
  getConversationMessages
} from '../api/conversation'

import ChatMessage from '../components/ChatMessage.vue'

const route = useRoute()
const router = useRouter()

const inputMessage = ref('')
const loading = ref(false)
const historyLoading = ref(false)
const messages = ref([])
const chatContainer = ref(null)

// 是否允许自动滚动
const autoScrollEnabled = ref(true)

// 判断用户是否已经滚动到底部附近
const isNearBottom = () => {
  const container = chatContainer.value

  if (!container) return true

  const distance =
    container.scrollHeight -
    container.scrollTop -
    container.clientHeight

  return distance < 100
}

// 用户手动滚动时，判断是否需要暂停自动滚动
const handleScroll = () => {
  autoScrollEnabled.value = isNearBottom()
}

// 滚动到底部
const scrollToBottom = async (force = false) => {
  await nextTick()

  const container = chatContainer.value

  if (!container) return

  // 如果用户主动向上阅读，不再强制拉到底部
  if (!force && !autoScrollEnabled.value) {
    return
  }

  container.scrollTop = container.scrollHeight
}

// 从 URL 获取当前对话 ID
const getCurrentConversationId = () => {
  const id = route.query.conversationId
  return id ? Number(id) : null
}

// 监听对话 ID 变化
watch(
  () => route.query.conversationId,
  async (id) => {
    if (!id) {
      messages.value = []
      inputMessage.value = ''
      autoScrollEnabled.value = true
      return
    }

    if (loading.value) return

    historyLoading.value = true
    messages.value = []
    inputMessage.value = ''
    autoScrollEnabled.value = true

    try {
      const response = await getConversationMessages(id)

      if (!response.ok) {
        throw new Error(`请求失败：${response.status}`)
      }

      const data = await response.json()

      if (String(route.query.conversationId) !== String(id)) {
        return
      }

      messages.value = data.map(item => ({
        role: item.role,
        content: item.content,
        sources: []
      }))

      await scrollToBottom(true)

    } catch (error) {
      console.error('加载聊天记录失败：', error)
      ElMessage.error('加载聊天记录失败：' + error.message)

    } finally {
      historyLoading.value = false
    }
  },
  { immediate: true }
)

// 点击来源，展开或收起原文
const toggleSource = async (source) => {
  if (source.expanded) {
    source.expanded = false
    return
  }

  if (source.content) {
    source.expanded = true
    await scrollToBottom()
    return
  }

  if (source.fetching) return

  source.fetching = true
  source.error = ''

  try {
    const response = await getChunkById(source.chunkId)

    if (!response.ok) {
      throw new Error(`请求失败，HTTP 状态码：${response.status}`)
    }

    const chunk = await response.json()

    source.content = chunk.content
    source.expanded = true

  } catch (error) {
    console.error('获取文本块失败：', error)
    source.error = error.message

  } finally {
    source.fetching = false
    await scrollToBottom()
  }
}

// 发送消息
const sendMessage = async () => {
  const question = inputMessage.value.trim()

  if (!question || loading.value || historyLoading.value) return

  loading.value = true

  let assistantMessage = null
  let conversationId = getCurrentConversationId()

  try {
    // 如果没有当前对话，先创建
    if (!conversationId) {
      const createResponse = await createConversation()

      if (!createResponse.ok) {
        throw new Error('创建对话失败')
      }

      const conversation = await createResponse.json()

      conversationId = conversation.id

      await router.replace({
        path: '/chat',
        query: {
          conversationId
        }
      })
    }

    // 新消息开始时，恢复自动滚动
    autoScrollEnabled.value = true

    // 添加用户消息
    messages.value.push({
      role: 'user',
      content: question
    })

    inputMessage.value = ''

    // 创建 AI 消息占位对象
    assistantMessage = reactive({
      role: 'assistant',
      content: '',
      sources: []
    })

    messages.value.push(assistantMessage)

    await scrollToBottom(true)

    // 请求后端 SSE 接口
    const response = await chatStream(
      conversationId,
      question
    )

    if (!response.ok) {
      throw new Error(`请求失败：${response.status}`)
    }

    if (!response.body) {
      throw new Error('服务器没有返回流式响应')
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')

    let buffer = ''

    // 处理单个 SSE 事件
    const processEvent = async (event) => {
      const lines = event.split(/\r?\n/)

      const eventLine = lines.find(line =>
        line.startsWith('event:')
      )

      const eventType = eventLine
        ? eventLine.slice(6).trim()
        : 'message'

      const data = lines
        .filter(line => line.startsWith('data:'))
        .map(line => line.slice(5).replace(/^ /, ''))
        .join('\n')

      if (!data) return

      // 知识库来源事件
      if (eventType === 'sources') {
        try {
          const sources = JSON.parse(data)

          assistantMessage.sources = sources.map(source => ({
            ...source,
            expanded: false,
            fetching: false,
            content: '',
            error: ''
          }))

        } catch (error) {
          console.error('来源信息解析失败：', error)
        }

        await scrollToBottom()
        return
      }

      // 普通 AI 回答事件
      assistantMessage.content += data

      await scrollToBottom()
    }

    // 持续读取 SSE 数据
    while (true) {
      const { value, done } = await reader.read()

      if (done) break

      buffer += decoder.decode(value, { stream: true })

      const events = buffer.split(/\r?\n\r?\n/)

      buffer = events.pop()

      for (const event of events) {
        await processEvent(event)
      }
    }

    buffer += decoder.decode()

    if (buffer.trim()) {
      await processEvent(buffer)
    }

    if (!assistantMessage.content) {
      assistantMessage.content = 'AI 暂时没有返回内容，请重试。'
    }

  } catch (error) {
    console.error('AI 对话请求失败：', error)

    if (assistantMessage) {
      assistantMessage.content = '请求失败：' + error.message
    } else {
      ElMessage.error('请求失败：' + error.message)
    }

  } finally {
    loading.value = false

    // 仅当用户仍处于底部附近时，才自动滚动
    await scrollToBottom()

    // 通知左侧导航栏刷新历史对话列表
    if (conversationId) {
      window.dispatchEvent(
        new Event('conversation-updated')
      )
    }
  }
}
</script>

<template>
  <div class="chat-page">

    <!-- 顶部导航 -->
    <header class="topbar">
      <div class="topbar-title">
        AI 知识问答
      </div>

      <div class="topbar-right">
        <span class="status">● AI 服务已连接</span>
      </div>
    </header>

    <!-- 聊天内容 -->
    <div
      class="chat-container"
      ref="chatContainer"
      @scroll="handleScroll"
    >

      <!-- 欢迎页面 -->
      <div
        v-if="messages.length === 0"
        class="welcome"
      >
        <h1>KnowledgeFlow AI</h1>

        <p>你的个人知识库 AI 助手</p>

        <p class="welcome-tip">
          试着问我一个问题。
        </p>
      </div>

      <!-- 聊天消息 -->
      <div
        v-for="(item, index) in messages"
        :key="index"
        class="message-wrapper"
      >

        <ChatMessage
          :role="item.role"
          :content="item.content"
        />

        <!-- 知识库来源 -->
        <div
          v-if="
            item.role === 'assistant' &&
            item.sources &&
            item.sources.length > 0
          "
          class="sources-box"
        >
          <div class="sources-title">
            📚 知识库来源
          </div>

          <div
            v-for="source in item.sources"
            :key="source.chunkId"
            class="source-item"
          >

            <!-- 来源文件名 -->
            <div
              class="source-file"
              @click="toggleSource(source)"
            >
              <span>
                {{ source.expanded ? '▼' : '▶' }}
              </span>

              <span>{{ source.fileName }}</span>

              <span
                v-if="source.fetching"
                class="source-loading"
              >
                正在加载...
              </span>

              <span
                v-else
                class="source-action"
              >
                {{ source.expanded ? '收起原文' : '查看原文' }}
              </span>
            </div>

            <!-- 来源详细信息 -->
            <div class="source-detail">
              文档 ID：{{ source.documentId }}
              · 文本块 ID：{{ source.chunkId }}
              · 分块序号：{{ source.chunkIndex }}
            </div>

            <!-- 原文内容 -->
            <div
              v-if="source.expanded"
              class="source-content"
            >
              {{ source.content }}
            </div>

            <!-- 错误提示 -->
            <div
              v-if="source.error"
              class="source-error"
            >
              原文加载失败：{{ source.error }}
            </div>

          </div>
        </div>

      </div>

      <!-- 加载提示 -->
      <div
        v-if="historyLoading"
        class="loading-tip"
      >
        正在加载聊天记录...
      </div>

      <div
        v-else-if="loading && messages.length > 0"
        class="loading-tip"
      >
        AI 正在思考...
      </div>

    </div>

    <!-- 输入区域 -->
    <div class="input-area">

      <div class="input-box">

        <el-input
          v-model="inputMessage"
          type="textarea"
          :rows="3"
          resize="none"
          placeholder="向 KnowledgeFlow AI 提问..."
          :disabled="historyLoading"
          @keydown.enter.exact.prevent="sendMessage"
        />

        <div class="input-bottom">

          <span>AI 生成内容仅供参考</span>

          <el-button
            type="primary"
            :loading="loading"
            :disabled="!inputMessage.trim() || historyLoading"
            @click="sendMessage"
          >
            发送
          </el-button>

        </div>

      </div>

    </div>

  </div>
</template>

<style scoped>
.chat-page {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #f7f8fa;
}

.topbar {
  height: 64px;
  flex-shrink: 0;
  padding: 0 32px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: white;
  border-bottom: 1px solid #ebeef5;
}

.topbar-title {
  font-weight: 600;
  font-size: 16px;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

.status {
  color: #67c23a;
  font-size: 13px;
}

.chat-container {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 36px max(30px, calc((100% - 850px) / 2));
}

.message-wrapper {
  margin-bottom: 20px;
}

.sources-box {
  margin: 8px 0 0 48px;
  padding: 12px 16px;
  background: #ffffff;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  max-width: 650px;
}

.sources-title {
  font-size: 13px;
  font-weight: 600;
  color: #606266;
  margin-bottom: 10px;
}

.source-item {
  padding: 8px 0;
  border-top: 1px solid #f0f0f0;
}

.source-file {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  font-size: 13px;
  color: #409eff;
  font-weight: 500;
}

.source-file:hover {
  color: #337ecc;
}

.source-loading,
.source-action {
  font-size: 12px;
  color: #909399;
  font-weight: normal;
}

.source-detail {
  margin-top: 5px;
  font-size: 12px;
  color: #909399;
}

.source-content {
  margin-top: 12px;
  padding: 14px;
  background: #f5f7fa;
  border-radius: 6px;
  color: #606266;
  font-size: 13px;
  line-height: 1.8;
  white-space: pre-wrap;
  word-break: break-word;
}

.source-error {
  margin-top: 8px;
  color: #f56c6c;
  font-size: 12px;
}

.welcome {
  text-align: center;
  margin-top: 150px;
}

.welcome h1 {
  font-size: 32px;
}

.welcome p {
  color: #909399;
}

.welcome-tip {
  margin-top: 30px;
  font-size: 14px;
}

.input-area {
  padding: 20px 30px 28px;
  background: #f7f8fa;
}

.input-box {
  max-width: 850px;
  margin: 0 auto;
  padding: 14px;
  background: white;
  border: 1px solid #dcdfe6;
  border-radius: 12px;
  box-shadow: 0 3px 12px rgba(0, 0, 0, 0.04);
}

.input-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 10px;
  color: #a0a5ae;
  font-size: 12px;
}

.loading-tip {
  color: #909399;
  font-size: 14px;
  padding: 10px;
}
</style>