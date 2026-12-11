<script setup>
defineProps({
  role: {
    type: String,
    required: true
  },
  content: {
    type: String,
    default: ''
  }
})
</script>

<template>
  <div class="message-row" :class="role">
    <div class="avatar">
      {{ role === 'user' ? '我' : 'AI' }}
    </div>

    <div class="message-content">
      {{ content }}
    </div>
  </div>
</template>