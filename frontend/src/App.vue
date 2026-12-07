<script setup>
import { ref, onMounted } from 'vue'

const msg = ref('正在连接后端...')

onMounted(async () => {
  try {
    const res = await fetch('/api/hello')
    const data = await res.json()
    msg.value = data.message
  } catch (e) {
    msg.value = '后端未连接（请先启动 Spring Boot）'
  }
})
</script>

<template>
  <div style="font-family: sans-serif; text-align: center; margin-top: 80px;">
    <h1>智汇空间</h1>
    <p>Spring Boot 3 + Vue 3 前后端分离</p>
    <p style="color: #409eff; font-size: 18px;">{{ msg }}</p>
  </div>
</template>