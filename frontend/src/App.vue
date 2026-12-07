<script setup>
import { ref, onMounted } from 'vue'

const user = ref(JSON.parse(localStorage.getItem('zhihui_user') || 'null'))
const venues = ref([])
const loading = ref(true)
const error = ref('')

const showAuth = ref(false)
const isRegister = ref(false)
const form = ref({ username: '', password: '', nickname: '' })
const authMsg = ref('')

async function loadVenues() {
  loading.value = true
  error.value = ''
  try {
    const res = await fetch('/api/venues')
    venues.value = await res.json()
  } catch (e) {
    error.value = '加载失败：' + e.message
  } finally {
    loading.value = false
  }
}

function openAuth(register) {
  showAuth.value = true
  isRegister.value = register
  authMsg.value = ''
}

async function submitAuth() {
  authMsg.value = ''
  if (!form.value.username || !form.value.password) {
    authMsg.value = '用户名和密码不能为空'
    return
  }
  const url = isRegister.value ? '/api/auth/register' : '/api/auth/login'
  try {
    const res = await fetch(url, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(form.value)
    })
    const data = await res.json()
    if (data.code !== 200) {
      authMsg.value = data.message
      return
    }
    if (isRegister.value) {
      authMsg.value = '注册成功，请登录'
      isRegister.value = false
    } else {
      localStorage.setItem('zhihui_token', data.token)
      localStorage.setItem('zhihui_user', JSON.stringify(data.user))
      user.value = data.user
      showAuth.value = false
      form.value = { username: '', password: '', nickname: '' }
    }
  } catch (e) {
    authMsg.value = '请求失败：' + e.message
  }
}

function logout() {
  localStorage.removeItem('zhihui_token')
  localStorage.removeItem('zhihui_user')
  user.value = null
}

onMounted(loadVenues)
</script>

<template>
  <div class="page">
    <header class="hero">
      <div class="topbar">
        <span class="logo">智汇空间</span>
        <div class="auth-area">
          <template v-if="user">
            <span class="hello">你好，{{ user.nickname || user.username }}</span>
            <button class="btn ghost" @click="logout">退出</button>
          </template>
          <template v-else>
            <button class="btn" @click="openAuth(false)">登录</button>
            <button class="btn ghost" @click="openAuth(true)">注册</button>
          </template>
        </div>
      </div>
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

    <div v-if="showAuth" class="mask" @click.self="showAuth = false">
      <div class="dialog">
        <h2>{{ isRegister ? '注册' : '登录' }}</h2>
        <input v-model="form.username" class="ipt" placeholder="用户名" />
        <input v-model="form.password" class="ipt" type="password" placeholder="密码" />
        <input v-if="isRegister" v-model="form.nickname" class="ipt" placeholder="昵称（可选）" />
        <p v-if="authMsg" class="msg">{{ authMsg }}</p>
        <button class="btn full" @click="submitAuth">{{ isRegister ? '注册' : '登录' }}</button>
        <p class="switch" @click="isRegister = !isRegister">
          {{ isRegister ? '已有账号？去登录' : '没有账号？去注册' }}
        </p>
      </div>
    </div>
  </div>
</template>

<style>
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: 'Microsoft YaHei', 'PingFang SC', sans-serif; background: #f4f6f9; color: #2c3e50; }
.page { max-width: 1100px; margin: 0 auto; padding: 0 20px 60px; }

.hero {
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
  margin: 0 -20px 32px;
  padding: 18px 20px 40px;
  color: #fff;
  border-radius: 0 0 20px 20px;
}
.topbar { display: flex; justify-content: space-between; align-items: center; }
.logo { font-size: 20px; font-weight: 700; letter-spacing: 1px; }
.auth-area { display: flex; align-items: center; gap: 10px; }
.hello { font-size: 14px; opacity: .95; }
.hero h1 { text-align: center; font-size: 34px; letter-spacing: 2px; margin-top: 24px; }
.hero p { text-align: center; margin-top: 8px; opacity: .9; font-size: 15px; }

.btn {
  border: none; cursor: pointer; border-radius: 8px;
  padding: 8px 16px; font-size: 14px;
  background: #fff; color: #2b8ff5; font-weight: 600;
  transition: opacity .15s;
}
.btn:hover { opacity: .85; }
.btn.ghost { background: rgba(255,255,255,.22); color: #fff; }
.btn.full { width: 100%; margin-top: 8px; background: #2b8ff5; color: #fff; padding: 11px; }

.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 22px; }
.tip { grid-column: 1 / -1; text-align: center; padding: 60px 0; color: #888; }
.tip.error { color: #e74c3c; }
.card { background: #fff; border-radius: 14px; padding: 22px; box-shadow: 0 4px 18px rgba(0,0,0,.06); transition: transform .18s, box-shadow .18s; }
.card:hover { transform: translateY(-4px); box-shadow: 0 10px 28px rgba(79,172,254,.18); }
.card-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.type { background: #e8f4ff; color: #2b8ff5; font-size: 12px; padding: 3px 10px; border-radius: 8px; }
.cap { font-size: 12px; color: #999; }
.card h2 { font-size: 20px; margin-bottom: 8px; }
.loc { font-size: 14px; color: #666; margin-bottom: 8px; }
.desc { font-size: 13px; color: #888; line-height: 1.6; margin-bottom: 12px; }
.time { font-size: 13px; color: #2b8ff5; }

.mask { position: fixed; inset: 0; background: rgba(0,0,0,.45); display: flex; align-items: center; justify-content: center; z-index: 100; }
.dialog { background: #fff; border-radius: 16px; padding: 28px; width: 340px; box-shadow: 0 20px 60px rgba(0,0,0,.25); }
.dialog h2 { text-align: center; margin-bottom: 18px; color: #2c3e50; }
.ipt { width: 100%; padding: 11px 14px; margin-bottom: 12px; border: 1px solid #dfe4ea; border-radius: 8px; font-size: 14px; outline: none; }
.ipt:focus { border-color: #2b8ff5; }
.msg { color: #e74c3c; font-size: 13px; margin-bottom: 10px; text-align: center; }
.switch { text-align: center; color: #2b8ff5; font-size: 13px; margin-top: 14px; cursor: pointer; }
</style>