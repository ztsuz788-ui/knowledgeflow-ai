import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from '../api/request'
import { logout, getCurrentUser } from '../api/auth'

const routes = [
  {
    path: '/',
    redirect: '/chat'
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/LoginView.vue')
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('../views/RegisterView.vue')
  },
  {
    path: '/chat',
    name: 'Chat',
    component: () => import('../views/ChatView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/documents',
    name: 'Documents',
    component: () => import('../views/DocumentView.vue'),
    meta: { requiresAuth: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to) => {
  const token = getToken()

  if (to.meta.requiresAuth) {
    if (!token) {
      return {
        path: '/login',
        query: { redirect: to.fullPath }
      }
    }

    try {
      await getCurrentUser()
      return true
    } catch (error) {
      logout()

      return {
        path: '/login',
        query: { redirect: to.fullPath }
      }
    }
  }

  if (to.path === '/login' || to.path === '/register') {
    if (token) {
      try {
        await getCurrentUser()
        return '/chat'
      } catch (error) {
        logout()
      }
    }
  }

  return true
})

export default router