<script setup>
import { ref, onMounted } from 'vue'

const venues = ref([])
const loading = ref(true)
const error = ref('')

onMounted(async () => {
  try {
    const res = await fetch('/api/venues')
    venues.value = await res.json()
  } catch (e) {
    error.value = '加载失败：' + e.message
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="page">
    <header class="hero">
      <h1>智汇空间</h1>
      <p>校园场馆预约与空间管理平台</p>
    </header>

    <main class="grid">
      <div v-if="loading" class="tip">加载中...</div>
      <div v-else-if="error" class="tip error">{{ error }}</div>
      <div v-else-if="venues.length === 0" class="tip">暂无场馆</div>

      <article v-for="v in venues" :key="v.id" class="card">
        <div class="card-top">
          <span class="type">{{ v.type }}</span>
          <span class="cap">可容纳 {{ v.capacity }} 人</span>
        </div>
        <h2>{{ v.name }}</h2>
        <p class="loc">📍 {{ v.location }}</p>
        <p class="desc">{{ v.description }}</p>
        <div class="time">🕐 {{ v.openTime }} - {{ v.closeTime }}</div>
      </article>
    </main>
  </div>
</template>

<style>
* { box-sizing: border-box; margin: 0; padding: 0; }
body {
  font-family: 'Microsoft YaHei', 'PingFang SC', sans-serif;
  background: #f4f6f9;
  color: #2c3e50;
}
.page { max-width: 1100px; margin: 0 auto; padding: 0 20px 60px; }
.hero {
  text-align: center;
  padding: 48px 0 32px;
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
  margin: 0 -20px 32px;
  color: #fff;
}
.hero h1 { font-size: 38px; letter-spacing: 2px; }
.hero p { margin-top: 8px; opacity: .9; font-size: 15px; }
.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 22px;
}
.tip { grid-column: 1 / -1; text-align: center; padding: 60px 0; color: #888; }
.tip.error { color: #e74c3c; }
.card {
  background: #fff;
  border-radius: 14px;
  padding: 22px;
  box-shadow: 0 4px 18px rgba(0, 0, 0, .06);
  transition: transform .18s ease, box-shadow .18s ease;
}
.card:hover {
  transform: translateY(-4px);
  box-shadow: 0 10px 28px rgba(79, 172, 254, .18);
}
.card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
.type {
  background: #e8f4ff;
  color: #2b8ff5;
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 8px;
}
.cap { font-size: 12px; color: #999; }
.card h2 { font-size: 20px; margin-bottom: 8px; }
.loc { font-size: 14px; color: #666; margin-bottom: 8px; }
.desc { font-size: 13px; color: #888; line-height: 1.6; margin-bottom: 12px; }
.time { font-size: 13px; color: #2b8ff5; }
</style>