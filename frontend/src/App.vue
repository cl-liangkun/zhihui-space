<script setup>
import { ref, onMounted, watch } from 'vue'

const token = ref(localStorage.getItem('zhihui_token'))
const user = ref(JSON.parse(localStorage.getItem('zhihui_user') || 'null'))
const venues = ref([])
const loading = ref(true)
const error = ref('')

const showAuth = ref(false)
const isRegister = ref(false)
const form = ref({ username: '', password: '', nickname: '' })
const authMsg = ref('')

const bookingVenue = ref(null)
const bookingDate = ref(new Date().toISOString().slice(0, 10))
const calendar = ref([])
const selectedSlot = ref(null)
const bookingMsg = ref('')

const showMy = ref(false)
const myList = ref([])
const myMsg = ref('')

const showAdmin = ref(false)
const adminList = ref([])
const adminMsg = ref('')

function authHeaders() {
  return { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + token.value }
}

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
      return
    }
    localStorage.setItem('zhihui_token', data.token)
    localStorage.setItem('zhihui_user', JSON.stringify(data.user))
    token.value = data.token
    user.value = data.user
    showAuth.value = false
    form.value = { username: '', password: '', nickname: '' }
  } catch (e) {
    authMsg.value = '请求失败：' + e.message
  }
}

function logout() {
  localStorage.removeItem('zhihui_token')
  localStorage.removeItem('zhihui_user')
  token.value = null
  user.value = null
}

function openBooking(v) {
  if (!token.value) {
    openAuth(false)
    return
  }
  bookingVenue.value = v
  bookingDate.value = new Date().toISOString().slice(0, 10)
  selectedSlot.value = null
  bookingMsg.value = ''
  loadCalendar()
}

async function loadCalendar() {
  if (!bookingVenue.value) return
  try {
    const res = await fetch('/api/venues/' + bookingVenue.value.id + '/calendar?date=' + bookingDate.value)
    calendar.value = await res.json()
    selectedSlot.value = null
  } catch (e) {
    bookingMsg.value = '加载时段失败'
  }
}

watch(bookingDate, loadCalendar)

async function submitBooking() {
  if (!selectedSlot.value) {
    bookingMsg.value = '请先选一个时段'
    return
  }
  try {
    const res = await fetch('/api/reservations', {
      method: 'POST',
      headers: authHeaders(),
      body: JSON.stringify({
        venueId: String(bookingVenue.value.id),
        date: bookingDate.value,
        slotId: String(selectedSlot.value)
      })
    })
    const data = await res.json()
    bookingMsg.value = data.message
    if (data.code === 200) {
      selectedSlot.value = null
      loadCalendar()
    }
  } catch (e) {
    bookingMsg.value = '预约失败：' + e.message
  }
}

async function openMy() {
  showMy.value = true
  myMsg.value = ''
  try {
    const res = await fetch('/api/reservations/my', { headers: authHeaders() })
    const data = await res.json()
    myList.value = Array.isArray(data) ? data : []
  } catch (e) {
    myMsg.value = '加载失败'
  }
}

async function cancelRes(id) {
  try {
    const res = await fetch('/api/reservations/' + id + '/cancel', { method: 'PUT', headers: authHeaders() })
    const data = await res.json()
    myMsg.value = data.message
    if (data.code === 200) openMy()
  } catch (e) {
    myMsg.value = '取消失败'
  }
}

async function openAdmin() {
  showAdmin.value = true
  adminMsg.value = ''
  try {
    const res = await fetch('/api/admin/reservations', { headers: authHeaders() })
    const data = await res.json()
    adminList.value = Array.isArray(data) ? data : []
    if (!Array.isArray(data)) adminMsg.value = data.message || '无权限'
  } catch (e) {
    adminMsg.value = '加载失败'
  }
}

async function audit(id, status) {
  try {
    const res = await fetch('/api/admin/reservations/' + id + '/audit', {
      method: 'PUT',
      headers: authHeaders(),
      body: JSON.stringify({ status })
    })
    const data = await res.json()
    adminMsg.value = data.message
    if (data.code === 200) openAdmin()
  } catch (e) {
    adminMsg.value = '审批失败'
  }
}

const statusText = s => ({ PENDING: '待审核', APPROVED: '已通过', REJECTED: '已拒绝', CANCELED: '已取消', CHECKED: '已签到' }[s] || s)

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
            <button v-if="user.role === 'ADMIN'" class="btn admin" @click="openAdmin">管理后台</button>
            <button class="btn ghost" @click="openMy">我的预约</button>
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

      <article v-for="v in venues" :key="v.id" class="card" @click="openBooking(v)">
        <div class="card-top">
          <span class="type">{{ v.type }}</span>
          <span class="cap">可容纳 {{ v.capacity }} 人</span>
        </div>
        <h2>{{ v.name }}</h2>
        <p class="loc">📍 {{ v.location }}</p>
        <p class="desc">{{ v.description }}</p>
        <div class="time">🕐 {{ v.openTime }} - {{ v.closeTime }}</div>
        <div class="book-tip">点击预约 →</div>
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

    <div v-if="bookingVenue" class="mask" @click.self="bookingVenue = null">
      <div class="dialog wide">
        <h2>{{ bookingVenue.name }} · 预约</h2>
        <p class="label">选择日期</p>
        <input v-model="bookingDate" class="ipt" type="date" />
        <p class="label">选择时段（灰色为已被约）</p>
        <div class="slots">
          <button
            v-for="s in calendar"
            :key="s.slotId"
            class="slot"
            :class="{ booked: s.booked, active: selectedSlot === s.slotId }"
            :disabled="s.booked"
            @click="selectedSlot = s.slotId"
          >
            {{ s.name }}
            <small v-if="s.booked">已约</small>
          </button>
        </div>
        <p v-if="bookingMsg" class="msg">{{ bookingMsg }}</p>
        <div class="dialog-actions">
          <button class="btn ghost2" @click="bookingVenue = null">关闭</button>
          <button class="btn full2" @click="submitBooking">确认预约</button>
        </div>
      </div>
    </div>

    <div v-if="showMy" class="mask" @click.self="showMy = false">
      <div class="dialog wide">
        <h2>我的预约</h2>
        <p v-if="myMsg" class="msg">{{ myMsg }}</p>
        <p v-if="myList.length === 0" class="tip">还没有预约</p>
        <ul class="mylist">
          <li v-for="r in myList" :key="r.id">
            <span class="mi">{{ r.venueName }}</span>
            <span class="mi">{{ r.reserveDate }} {{ r.slotName }}</span>
            <span class="badge">{{ statusText(r.status) }}</span>
            <button
              v-if="r.status === 'PENDING' || r.status === 'APPROVED'"
              class="link"
              @click="cancelRes(r.id)"
            >取消</button>
          </li>
        </ul>
        <div class="dialog-actions">
          <button class="btn ghost2" @click="showMy = false">关闭</button>
        </div>
      </div>
    </div>

    <div v-if="showAdmin" class="mask" @click.self="showAdmin = false">
      <div class="dialog wide">
        <h2>管理后台 · 预约审批</h2>
        <p v-if="adminMsg" class="msg ok-msg">{{ adminMsg }}</p>
        <p v-if="adminList.length === 0" class="tip">暂无预约</p>
        <ul class="mylist">
          <li v-for="r in adminList" :key="r.id">
            <span class="mi strong">{{ r.userName }}</span>
            <span class="mi">{{ r.venueName }}</span>
            <span class="mi">{{ r.reserveDate }} {{ r.slotName }}</span>
            <span class="badge">{{ statusText(r.status) }}</span>
            <template v-if="r.status === 'PENDING'">
              <button class="link ok" @click="audit(r.id, 'APPROVED')">通过</button>
              <button class="link" @click="audit(r.id, 'REJECTED')">拒绝</button>
            </template>
          </li>
        </ul>
        <div class="dialog-actions">
          <button class="btn ghost2" @click="showAdmin = false">关闭</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style>
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: 'Microsoft YaHei', 'PingFang SC', sans-serif; background: #f4f6f9; color: #2c3e50; }
.page { max-width: 1100px; margin: 0 auto; padding: 0 20px 60px; }

.hero { background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%); margin: 0 -20px 32px; padding: 18px 20px 40px; color: #fff; border-radius: 0 0 20px 20px; }
.topbar { display: flex; justify-content: space-between; align-items: center; }
.logo { font-size: 20px; font-weight: 700; letter-spacing: 1px; }
.auth-area { display: flex; align-items: center; gap: 10px; }
.hello { font-size: 14px; opacity: .95; }
.hero h1 { text-align: center; font-size: 34px; letter-spacing: 2px; margin-top: 24px; }
.hero p { text-align: center; margin-top: 8px; opacity: .9; font-size: 15px; }

.btn { border: none; cursor: pointer; border-radius: 8px; padding: 8px 16px; font-size: 14px; background: #fff; color: #2b8ff5; font-weight: 600; transition: opacity .15s; }
.btn:hover { opacity: .85; }
.btn.ghost { background: rgba(255,255,255,.22); color: #fff; }
.btn.admin { background: #fff5e0; color: #d68b00; }
.btn.full { width: 100%; margin-top: 8px; background: #2b8ff5; color: #fff; padding: 11px; }
.btn.full2 { background: #2b8ff5; color: #fff; padding: 10px 26px; }
.btn.ghost2 { background: #eef2f7; color: #555; padding: 10px 22px; }

.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 22px; }
.tip { grid-column: 1 / -1; text-align: center; padding: 40px 0; color: #888; }
.tip.error { color: #e74c3c; }
.card { background: #fff; border-radius: 14px; padding: 22px; box-shadow: 0 4px 18px rgba(0,0,0,.06); transition: transform .18s, box-shadow .18s; cursor: pointer; position: relative; }
.card:hover { transform: translateY(-4px); box-shadow: 0 10px 28px rgba(79,172,254,.18); }
.card-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.type { background: #e8f4ff; color: #2b8ff5; font-size: 12px; padding: 3px 10px; border-radius: 8px; }
.cap { font-size: 12px; color: #999; }
.card h2 { font-size: 20px; margin-bottom: 8px; }
.loc { font-size: 14px; color: #666; margin-bottom: 8px; }
.desc { font-size: 13px; color: #888; line-height: 1.6; margin-bottom: 12px; }
.time { font-size: 13px; color: #2b8ff5; }
.book-tip { font-size: 12px; color: #2b8ff5; margin-top: 12px; text-align: right; opacity: 0; transition: opacity .18s; }
.card:hover .book-tip { opacity: 1; }

.mask { position: fixed; inset: 0; background: rgba(0,0,0,.45); display: flex; align-items: center; justify-content: center; z-index: 100; }
.dialog { background: #fff; border-radius: 16px; padding: 26px; width: 340px; box-shadow: 0 20px 60px rgba(0,0,0,.25); }
.dialog.wide { width: 500px; max-height: 84vh; overflow: auto; }
.dialog h2 { text-align: center; margin-bottom: 16px; }
.label { font-size: 13px; color: #888; margin: 14px 0 8px; }
.ipt { width: 100%; padding: 11px 14px; margin-bottom: 10px; border: 1px solid #dfe4ea; border-radius: 8px; font-size: 14px; outline: none; }
.ipt:focus { border-color: #2b8ff5; }
.msg { color: #e74c3c; font-size: 13px; margin: 8px 0; text-align: center; }
.ok-msg { color: #27ae60; }
.switch { text-align: center; color: #2b8ff5; font-size: 13px; margin-top: 14px; cursor: pointer; }

.slots { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-bottom: 6px; }
.slot { padding: 12px 8px; border: 1px solid #dfe4ea; background: #f8fafc; border-radius: 10px; font-size: 14px; color: #444; cursor: pointer; transition: all .15s; }
.slot small { display: block; color: #e74c3c; font-size: 11px; margin-top: 2px; }
.slot.active { border-color: #2b8ff5; background: #e8f4ff; color: #2b8ff5; font-weight: 600; }
.slot.booked { background: #f0f0f0; color: #aaa; cursor: not-allowed; border-style: dashed; }
.dialog-actions { display: flex; justify-content: flex-end; gap: 12px; margin-top: 16px; }

.mylist { list-style: none; margin-top: 8px; }
.mylist li { display: flex; align-items: center; gap: 10px; padding: 12px 0; border-bottom: 1px solid #f0f3f7; font-size: 14px; flex-wrap: wrap; }
.mi { color: #555; }
.mi.strong { font-weight: 600; color: #2c3e50; }
.badge { background: #e8f4ff; color: #2b8ff5; padding: 2px 10px; border-radius: 6px; font-size: 12px; }
.link { background: none; border: none; color: #e74c3c; cursor: pointer; font-size: 13px; }
.link.ok { color: #27ae60; }
</style>