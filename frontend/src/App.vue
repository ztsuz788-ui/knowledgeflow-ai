<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

import {
  createConversation,
  getConversationList,
  deleteEmptyConversation
} from './api/conversation'

const route = useRoute()
const router = useRouter()

// 历史对话列表
const conversations = ref([])

// AI 知识问答菜单是否展开
const chatExpanded = ref(true)

// 移动端导航抽屉
const mobileMenuOpen = ref(false)

// 当前是否处于 AI 问答页面
const isChatPage = computed(() => route.path === '/chat')

// 当前选中的对话 ID
const currentConversationId = computed(() => {
  return route.query.conversationId
    ? Number(route.query.conversationId)
    : null
})

// 关闭移动端菜单
const closeMobileMenu = () => {
  mobileMenuOpen.value = false
}

// 获取历史对话
const loadConversationList = async () => {
  try {
    const response = await getConversationList()

    if (!response.ok) {
      throw new Error(`请求失败：${response.status}`)
    }

    conversations.value = await response.json()

  } catch (error) {
    console.error('获取历史对话失败：', error)
  }
}

// 收到消息更新通知后刷新历史对话列表
const handleConversationUpdated = () => {
  loadConversationList()
}

// 清理当前空对话
const cleanupCurrentConversation = async () => {
  const conversationId = currentConversationId.value

  if (!conversationId) {
    return
  }

  try {
    const response = await deleteEmptyConversation(conversationId)

    if (!response.ok) {
      throw new Error(`删除请求失败：${response.status}`)
    }

    const deleted = await response.json()

    if (deleted) {
      console.log('空对话已自动删除：', conversationId)
      await loadConversationList()
    }

  } catch (error) {
    console.error('清理空对话失败：', error)
  }
}

// 点击 AI 知识问答
const toggleChatMenu = async () => {
  chatExpanded.value = !chatExpanded.value

  if (!isChatPage.value) {
    await router.push('/chat')
  }
}

// 新建对话
const handleCreateConversation = async () => {
  try {
    await cleanupCurrentConversation()

    const response = await createConversation()

    if (!response.ok) {
      throw new Error(`请求失败：${response.status}`)
    }

    const conversation = await response.json()

    await loadConversationList()

    chatExpanded.value = true

    await router.push({
      path: '/chat',
      query: {
        conversationId: conversation.id
      }
    })

    closeMobileMenu()

  } catch (error) {
    console.error('创建对话失败：', error)
    ElMessage.error('创建对话失败：' + error.message)
  }
}

// 点击历史对话
const handleSelectConversation = async (id) => {
  if (currentConversationId.value === id) {
    closeMobileMenu()
    return
  }

  await cleanupCurrentConversation()

  await router.push({
    path: '/chat',
    query: {
      conversationId: id
    }
  })

  closeMobileMenu()
}

// 点击文档管理
const handleDocumentsClick = async () => {
  await cleanupCurrentConversation()

  await router.push('/documents')

  closeMobileMenu()
}

// 页面初始化
onMounted(async () => {
  await loadConversationList()

  window.addEventListener(
    'conversation-updated',
    handleConversationUpdated
  )
})

// 组件卸载时移除监听器
onUnmounted(() => {
  window.removeEventListener(
    'conversation-updated',
    handleConversationUpdated
  )
})
</script>

<template>
  <div class="kf-layout">

    <!-- 移动端顶部导航 -->
    <header class="mobile-header">
      <button
        class="mobile-menu-button"
        @click="mobileMenuOpen = !mobileMenuOpen"
        aria-label="打开导航菜单"
      >
        ☰
      </button>

      <span class="mobile-header-title">
        KnowledgeFlow AI
      </span>

      <span class="mobile-header-placeholder"></span>
    </header>

    <!-- 移动端遮罩 -->
    <div
      v-if="mobileMenuOpen"
      class="mobile-mask"
      @click="closeMobileMenu"
    ></div>

    <!-- 左侧统一导航 -->
    <aside
      class="kf-sidebar"
      :class="{ 'mobile-open': mobileMenuOpen }"
    >

      <!-- Logo -->
      <div class="kf-logo">
        <div class="logo-icon">K</div>
        <span>KnowledgeFlow AI</span>

        <button
          class="mobile-close-button"
          @click="closeMobileMenu"
          aria-label="关闭导航菜单"
        >
          ×
        </button>
      </div>

      <div class="kf-nav-label">
        个人知识库
      </div>

      <nav class="kf-nav">

        <!-- 文档管理 -->
        <div
          class="kf-nav-item"
          :class="{ active: route.path === '/documents' }"
          @click="handleDocumentsClick"
        >
          <span class="nav-icon">📚</span>
          <span>文档管理</span>
        </div>

        <!-- AI 知识问答 -->
        <div
          class="kf-nav-item chat-nav-item"
          :class="{ active: isChatPage }"
          @click="toggleChatMenu"
        >
          <span class="nav-icon">💬</span>

          <span class="nav-text">
            AI 知识问答
          </span>

          <span class="expand-icon">
            {{ chatExpanded ? '▼' : '▶' }}
          </span>
        </div>

        <!-- 历史对话 -->
        <div
          v-if="isChatPage && chatExpanded"
          class="conversation-section"
        >

          <!-- 新建对话 -->
          <div
            class="new-conversation"
            @click="handleCreateConversation"
          >
            <span>＋</span>
            <span>新建对话</span>
          </div>

          <!-- 历史记录 -->
          <div
            v-for="conversation in conversations"
            :key="conversation.id"
            class="conversation-item"
            :class="{
              selected:
                currentConversationId === conversation.id
            }"
            @click="handleSelectConversation(conversation.id)"
          >
            <span class="conversation-icon">💬</span>

            <span class="conversation-title">
              {{ conversation.title }}
            </span>
          </div>

          <div
            v-if="conversations.length === 0"
            class="conversation-empty"
          >
            暂无历史对话
          </div>

        </div>

      </nav>

      <!-- 底部 -->
      <div class="kf-sidebar-footer">
        KnowledgeFlow AI v1.0
      </div>

    </aside>

    <!-- 右侧页面区域 -->
    <main class="kf-main">
      <router-view />
    </main>

  </div>
</template>

<style>
* {
  box-sizing: border-box;
}

html,
body,
#app {
  width: 100%;
  height: 100%;
  margin: 0;
  overflow: hidden;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
  color: #303133;
}

button {
  font-family: inherit;
}

.kf-layout {
  display: flex;
  width: 100%;
  height: 100vh;
  height: 100dvh;
  overflow: hidden;
  background: #f7f8fa;
}

/* 移动端顶部导航：默认隐藏 */
.mobile-header {
  display: none;
}

/* 移动端遮罩：默认隐藏 */
.mobile-mask {
  display: none;
}

/* 左侧导航 */
.kf-sidebar {
  width: 240px;
  min-width: 240px;
  height: 100%;
  background: #20232b;
  color: white;
  padding: 24px 16px;
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  overflow-y: auto;
}

.kf-logo {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 19px;
  font-weight: bold;
  margin-bottom: 45px;
  padding: 4px 8px;
}

.logo-icon {
  width: 32px;
  height: 32px;
  flex-shrink: 0;
  border-radius: 8px;
  background: #409eff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
}

.mobile-close-button {
  display: none;
}

.kf-nav-label {
  color: #9298a5;
  font-size: 13px;
  margin-bottom: 14px;
  padding-left: 4px;
}

.kf-nav {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.kf-nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 13px 12px;
  border-radius: 8px;
  color: #c4c8d0;
  text-decoration: none;
  font-size: 15px;
  transition: background 0.2s;
  cursor: pointer;
}

.kf-nav-item:hover {
  background: #343946;
  color: white;
}

.kf-nav-item.active {
  background: #343946;
  color: white;
}

.nav-icon {
  font-size: 18px;
}

.nav-text {
  flex: 1;
}

.expand-icon {
  font-size: 10px;
  color: #9298a5;
}

/* 历史对话区域 */
.conversation-section {
  padding: 4px 0 0 12px;
}

.new-conversation {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  margin-bottom: 6px;
  border-radius: 6px;
  color: #a9c8ee;
  font-size: 13px;
  cursor: pointer;
}

.new-conversation:hover {
  background: #343946;
  color: white;
}

.conversation-item {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 10px 12px;
  margin-bottom: 4px;
  border-radius: 6px;
  color: #aeb4c0;
  font-size: 13px;
  cursor: pointer;
  transition: background 0.2s;
}

.conversation-item:hover,
.conversation-item.selected {
  background: #343946;
  color: white;
}

.conversation-icon {
  font-size: 12px;
}

.conversation-title {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.conversation-empty {
  padding: 12px;
  color: #858b99;
  font-size: 12px;
}

/* 底部 */
.kf-sidebar-footer {
  margin-top: auto;
  color: #858b99;
  font-size: 12px;
  padding: 8px;
}

/* 右侧内容 */
.kf-main {
  flex: 1;
  min-width: 0;
  height: 100%;
  overflow: hidden;
}

/* ==============================
   移动端适配
   ============================== */

@media screen and (max-width: 768px) {

  .kf-layout {
    flex-direction: column;
  }

  /* 顶部导航 */
  .mobile-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 52px;
    min-height: 52px;
    padding: 0 14px;
    background: white;
    border-bottom: 1px solid #ebeef5;
    z-index: 20;
  }

  .mobile-menu-button {
    width: 36px;
    height: 36px;
    border: none;
    background: transparent;
    font-size: 23px;
    color: #303133;
    cursor: pointer;
  }

  .mobile-header-title {
    font-size: 16px;
    font-weight: 600;
  }

  .mobile-header-placeholder {
    width: 36px;
  }

  /* 侧边栏改为抽屉 */
  .kf-sidebar {
    position: fixed;
    top: 0;
    left: 0;
    bottom: 0;
    z-index: 1001;

    width: 280px;
    min-width: 280px;
    max-width: 85vw;
    height: 100dvh;

    padding: 24px 16px;

    transform: translateX(-100%);
    transition: transform 0.25s ease;
    box-shadow: none;
  }

  .kf-sidebar.mobile-open {
    transform: translateX(0);
    box-shadow: 4px 0 20px rgba(0, 0, 0, 0.2);
  }

  /* 遮罩 */
  .mobile-mask {
    display: block;
    position: fixed;
    inset: 0;
    z-index: 1000;
    background: rgba(0, 0, 0, 0.45);
  }

  /* 关闭按钮 */
  .mobile-close-button {
    display: block;
    margin-left: auto;
    border: none;
    background: transparent;
    color: #c4c8d0;
    font-size: 27px;
    cursor: pointer;
  }

  .kf-logo {
    margin-bottom: 35px;
  }

  /* 主内容占满剩余空间 */
  .kf-main {
    width: 100%;
    flex: 1;
    min-width: 0;
    min-height: 0;
    height: auto;
  }
}
</style>