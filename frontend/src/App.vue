<script setup>
import { ref, onMounted, watch } from 'vue'
import QRCode from 'qrcode'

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
const purpose = ref('')
const attendees = ref(0)
const projectName = ref('')

const showMy = ref(false)
const myList = ref([])
const myMsg = ref('')

const showAdmin = ref(false)
const adminTab = ref('reserve')
const adminList = ref([])
const adminMsg = ref('')
const adminVenues = ref([])
const adminUsers = ref([])
const adminDevices = ref([])
const adminApplies = ref([])
const venueForm = ref({ name: '', type: '教室', level: 1, location: '', capacity: 0, description: '' })
const deviceForm = ref({ name: '', code: '', type: '电脑', quantity: 0, description: '' })

const qrRes = ref(null)
const qrImg = ref('')

const devices = ref([])
const showDevices = ref(false)
const applyDevice = ref(null)
const applyQty = ref(1)
const applyReason = ref('')
const applyMsg = ref('')
const showMyApply = ref(false)
const myApplies = ref([])
const myApplyMsg = ref('')
const activities = ref([])
const deviceCount = ref(0)
const notices = ref([])
const adminNoticeForm = ref({ title: '', content: '' })
const adminActForm = ref({ title: '', content: '', location: '', startTime: '' })
const stats = ref(null)
const adminRepairs = ref([])
const showNotif = ref(false)
const notifications = ref([])
const unread = ref(0)

function authHeaders() {
  return { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + token.value }
}

async function loadVenues() {
  loading.value = true; error.value = ''
  try { const res = await fetch('/api/venues'); venues.value = await res.json() }
  catch (e) { error.value = '加载失败：' + e.message }
  finally { loading.value = false }
}

function openAuth(register) { showAuth.value = true; isRegister.value = register; authMsg.value = '' }

async function submitAuth() {
  authMsg.value = ''
  if (!form.value.username || !form.value.password) { authMsg.value = '用户名和密码不能为空'; return }
  const url = isRegister.value ? '/api/auth/register' : '/api/auth/login'
  try {
    const res = await fetch(url, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(form.value) })
    const data = await res.json()
    if (data.code !== 200) { authMsg.value = data.message; return }
    if (isRegister.value) { authMsg.value = '注册成功，请登录'; isRegister.value = false; return }
    localStorage.setItem('zhihui_token', data.token)
    localStorage.setItem('zhihui_user', JSON.stringify(data.user))
    token.value = data.token; user.value = data.user
    loadUnread()
    showAuth.value = false; form.value = { username: '', password: '', nickname: '' }
  } catch (e) { authMsg.value = '请求失败：' + e.message }
}

function logout() {
  localStorage.removeItem('zhihui_token'); localStorage.removeItem('zhihui_user')
  token.value = null; user.value = null
}

function openBooking(v) {
  if (!token.value) { openAuth(false); return }
  bookingVenue.value = v
  bookingDate.value = new Date().toISOString().slice(0, 10)
  selectedSlot.value = null; bookingMsg.value = ''
  purpose.value = ''; attendees.value = 0; projectName.value = ''
  loadCalendar()
}

async function loadCalendar() {
  if (!bookingVenue.value) return
  try {
    const res = await fetch('/api/venues/' + bookingVenue.value.id + '/calendar?date=' + bookingDate.value)
    calendar.value = await res.json(); selectedSlot.value = null
  } catch (e) { bookingMsg.value = '加载时段失败' }
}
watch(bookingDate, loadCalendar)

async function submitBooking() {
  if (!selectedSlot.value) { bookingMsg.value = '请先选一个时段'; return }
  try {
    const res = await fetch('/api/reservations', {
      method: 'POST', headers: authHeaders(),
      body: JSON.stringify({ venueId: String(bookingVenue.value.id), date: bookingDate.value, slotId: String(selectedSlot.value), purpose: purpose.value, attendees: String(attendees.value), projectName: projectName.value })
    })
    const data = await res.json(); bookingMsg.value = data.message
    if (data.code === 200) { selectedSlot.value = null; loadCalendar() }
  } catch (e) { bookingMsg.value = '预约失败：' + e.message }
}

async function openMy() {
  showMy.value = true; myMsg.value = ''
  try {
    const res = await fetch('/api/reservations/my', { headers: authHeaders() })
    const data = await res.json(); myList.value = Array.isArray(data) ? data : []
  } catch (e) { myMsg.value = '加载失败' }
}
async function cancelRes(id) {
  try {
    const res = await fetch('/api/reservations/' + id + '/cancel', { method: 'PUT', headers: authHeaders() })
    const data = await res.json(); myMsg.value = data.message
    if (data.code === 200) openMy()
  } catch (e) { myMsg.value = '取消失败' }
}
async function openQr(r) {
  qrRes.value = r; myMsg.value = ''
  try { qrImg.value = await QRCode.toDataURL('ZHIHUI-CHECKIN:' + (r.qrToken || r.id), { width: 220, margin: 1 }) }
  catch (e) { qrImg.value = '' }
}
async function doCheckin() {
  if (!qrRes.value) return
  try {
    const res = await fetch('/api/reservations/' + qrRes.value.id + '/checkin', { method: 'POST', headers: authHeaders() })
    const data = await res.json(); qrRes.value = null; myMsg.value = data.message; openMy()
  } catch (e) { myMsg.value = '签到失败' }
}

// ===== 设备库 / 申领 =====
async function openDevices() {
  showDevices.value = true; applyMsg.value = ''
  try { const res = await fetch('/api/devices'); devices.value = await res.json() }
  catch (e) { applyMsg.value = '加载设备失败' }
}
function reportDevice(id) {
  if (!token.value) { openAuth(false); return }
  const reason = window.prompt('请描述设备问题：', '') || ''
  fetch('/api/device-repairs', { method: 'POST', headers: authHeaders(), body: JSON.stringify({ deviceId: String(id), reason }) })
    .then(r => r.json()).then(d => alert(d.message || '已提交报修')).catch(() => alert('报修失败'))
}
function openApply(d) {
  if (!token.value) { openAuth(false); return }
  applyDevice.value = d; applyQty.value = 1; applyReason.value = ''; applyMsg.value = ''
}
async function submitApply() {
  try {
    const res = await fetch('/api/device-applies', {
      method: 'POST', headers: authHeaders(),
      body: JSON.stringify({ deviceId: String(applyDevice.value.id), quantity: String(applyQty.value), reason: applyReason.value })
    })
    const data = await res.json(); applyMsg.value = data.message
    if (data.code === 200) { applyDevice.value = null; openDevices() }
  } catch (e) { applyMsg.value = '申领失败' }
}
async function openMyApply() {
  showMyApply.value = true; myApplyMsg.value = ''
  try {
    const res = await fetch('/api/device-applies/my', { headers: authHeaders() })
    const data = await res.json(); myApplies.value = Array.isArray(data) ? data : []
  } catch (e) { myApplyMsg.value = '加载失败' }
}
async function returnApply(id) {
  const note = window.prompt('归还说明（损耗/报修，可留空）：', '') || ''
  try {
    const res = await fetch('/api/device-applies/' + id + '/return', { method: 'PUT', headers: authHeaders(), body: JSON.stringify({ damageNote: note }) })
    const data = await res.json(); myApplyMsg.value = data.message
    if (data.code === 200) openMyApply()
  } catch (e) { myApplyMsg.value = '归还失败' }
}

// ===== 管理后台 =====
async function openAdmin() { showAdmin.value = true; adminTab.value = 'reserve'; adminMsg.value = ''; loadAdminReserve() }
async function switchAdminTab(tab) {
  adminTab.value = tab; adminMsg.value = ''
  if (tab === 'reserve') loadAdminReserve()
  else if (tab === 'venue') loadAdminVenues()
  else if (tab === 'device') loadAdminDevices()
  else if (tab === 'apply') loadAdminApplies()
  else if (tab === 'user') loadAdminUsers()
  else if (tab === 'content') loadPublicContent()
  else if (tab === 'stats') loadStats()
  else if (tab === 'repairs') loadAdminRepairs()
}
async function loadAdminReserve() {
  try { const res = await fetch('/api/admin/reservations', { headers: authHeaders() }); const data = await res.json(); adminList.value = Array.isArray(data) ? data : []; if (!Array.isArray(data)) adminMsg.value = data.message || '无权限' }
  catch (e) { adminMsg.value = '加载失败' }
}
async function audit(id, status, reason) {
  try { const res = await fetch('/api/admin/reservations/' + id + '/audit', { method: 'PUT', headers: authHeaders(), body: JSON.stringify({ status, reason }) }); const data = await res.json(); adminMsg.value = data.message; if (data.code === 200) loadAdminReserve() }
  catch (e) { adminMsg.value = '审批失败' }
}
async function doReject(id) {
  const reason = window.prompt('请填写驳回理由：', '') || ''
  audit(id, 'REJECTED', reason)
}
async function loadAdminVenues() {
  try { const res = await fetch('/api/admin/venues', { headers: authHeaders() }); adminVenues.value = await res.json() } catch (e) { adminMsg.value = '加载失败' }
}
async function addVenue() {
  if (!venueForm.value.name || !venueForm.value.location) { adminMsg.value = '名称/位置不能为空'; return }
  try { const res = await fetch('/api/admin/venues', { method: 'POST', headers: authHeaders(), body: JSON.stringify(venueForm.value) }); const data = await res.json(); adminMsg.value = data.message; if (data.code === 200) { venueForm.value = { name: '', type: '教室', level: 1, location: '', capacity: 0, description: '' }; loadAdminVenues() } }
  catch (e) { adminMsg.value = '新增失败' }
}
async function deleteVenue(id) {
  try { const res = await fetch('/api/admin/venues/' + id, { method: 'DELETE', headers: authHeaders() }); const data = await res.json(); adminMsg.value = data.message; if (data.code === 200) loadAdminVenues() } catch (e) { adminMsg.value = '删除失败' }
}
async function loadAdminDevices() {
  try { const res = await fetch('/api/admin/devices', { headers: authHeaders() }); adminDevices.value = await res.json() } catch (e) { adminMsg.value = '加载失败' }
}
async function addDevice() {
  if (!deviceForm.value.name) { adminMsg.value = '设备名称不能为空'; return }
  try { const res = await fetch('/api/admin/devices', { method: 'POST', headers: authHeaders(), body: JSON.stringify(deviceForm.value) }); const data = await res.json(); adminMsg.value = data.message; if (data.code === 200) { deviceForm.value = { name: '', code: '', type: '电脑', quantity: 0, description: '' }; loadAdminDevices() } }
  catch (e) { adminMsg.value = '新增失败' }
}
async function deleteDevice(id) {
  try { const res = await fetch('/api/admin/devices/' + id, { method: 'DELETE', headers: authHeaders() }); const data = await res.json(); adminMsg.value = data.message; if (data.code === 200) loadAdminDevices() } catch (e) { adminMsg.value = '删除失败' }
}
async function loadAdminApplies() {
  try { const res = await fetch('/api/admin/device-applies', { headers: authHeaders() }); adminApplies.value = await res.json() } catch (e) { adminMsg.value = '加载失败' }
}
async function auditApply(id, status) {
  try { const res = await fetch('/api/admin/device-applies/' + id + '/audit', { method: 'PUT', headers: authHeaders(), body: JSON.stringify({ status }) }); const data = await res.json(); adminMsg.value = data.message; if (data.code === 200) loadAdminApplies() }
  catch (e) { adminMsg.value = '审批失败' }
}
async function loadAdminUsers() {
  try { const res = await fetch('/api/admin/users', { headers: authHeaders() }); adminUsers.value = await res.json() } catch (e) { adminMsg.value = '加载失败' }
}
async function toggleUser(id, status) {
  const next = status === 1 ? 0 : 1
  try { const res = await fetch('/api/admin/users/' + id + '/status', { method: 'PUT', headers: authHeaders(), body: JSON.stringify({ status: String(next) }) }); const data = await res.json(); adminMsg.value = data.message; if (data.code === 200) loadAdminUsers() }
  catch (e) { adminMsg.value = '操作失败' }
}

async function loadAdminRepairs() {
  try { const res = await fetch('/api/admin/device-repairs', { headers: authHeaders() }); adminRepairs.value = await res.json() } catch (e) { adminMsg.value = '加载失败' }
}
async function fixRepair(id) {
  try { const res = await fetch('/api/admin/device-repairs/' + id + '/fix', { method: 'PUT', headers: authHeaders() }); const d = await res.json(); adminMsg.value = d.message; if (d.code === 200) loadAdminRepairs() } catch (e) { adminMsg.value = '操作失败' }
}
async function loadStats() {
  try {
    const res = await fetch('/api/admin/stats', { headers: authHeaders() })
    const d = await res.json()
    if (d && d.totals) { stats.value = d } else { stats.value = null; adminMsg.value = d.message || '无权限' }
  } catch (e) { adminMsg.value = '加载失败' }
}
async function exportStats() {
  try {
    const res = await fetch('/api/admin/stats/export', { headers: authHeaders() })
    const blob = await res.blob()
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = '统计报表.csv'
    a.click()
    URL.revokeObjectURL(url)
  } catch (e) { adminMsg.value = '导出失败' }
}
function barWidth(count, arr) {
  const max = Math.max(1, ...arr.map(x => x.count))
  return Math.round((count / max) * 100) + '%'
}
async function loadUnread() {
  if (!token.value) { unread.value = 0; return }
  try { const r = await fetch('/api/notifications/unread-count', { headers: authHeaders() }); const d = await r.json(); unread.value = d.count || 0 } catch (e) {}
}
async function openNotif() {
  showNotif.value = true
  try {
    const r = await fetch('/api/notifications/my', { headers: authHeaders() })
    notifications.value = await r.json()
    for (const n of notifications.value) { if (n.isRead === 0) fetch('/api/notifications/' + n.id + '/read', { method: 'PUT', headers: authHeaders() }) }
    unread.value = 0
  } catch (e) {}
}
async function loadPublicContent() {
  try { const a = await fetch('/api/activities'); activities.value = await a.json() } catch (e) {}
  try { const n = await fetch('/api/notices'); notices.value = await n.json() } catch (e) {}
  try { const dv = await fetch('/api/devices'); const arr = await dv.json(); deviceCount.value = Array.isArray(arr) ? arr.length : 0 } catch (e) {}
}
async function signupActivity(id) {
  if (!token.value) { openAuth(false); return }
  try {
    const res = await fetch('/api/activities/' + id + '/signup', { method: 'POST', headers: authHeaders() })
    const d = await res.json()
    alert(d.message || (d.code === 200 ? '报名成功' : '报名失败'))
  } catch (e) { alert('报名失败') }
}
async function createNotice() {
  if (!adminNoticeForm.value.title) { adminMsg.value = '公告标题不能为空'; return }
  try { const res = await fetch('/api/notices', { method: 'POST', headers: authHeaders(), body: JSON.stringify(adminNoticeForm.value) }); const d = await res.json(); adminMsg.value = d.message; if (d.code === 200) { adminNoticeForm.value = { title: '', content: '' }; loadPublicContent() } } catch (e) { adminMsg.value = '发布失败' }
}
async function deleteNotice(id) {
  try { const res = await fetch('/api/notices/' + id, { method: 'DELETE', headers: authHeaders() }); const d = await res.json(); adminMsg.value = d.message; if (d.code === 200) loadPublicContent() } catch (e) {}
}
async function createActivity() {
  if (!adminActForm.value.title) { adminMsg.value = '活动标题不能为空'; return }
  try { const res = await fetch('/api/activities', { method: 'POST', headers: authHeaders(), body: JSON.stringify(adminActForm.value) }); const d = await res.json(); adminMsg.value = d.message; if (d.code === 200) { adminActForm.value = { title: '', content: '', location: '', startTime: '' }; loadPublicContent() } } catch (e) { adminMsg.value = '发布失败' }
}
async function deleteActivity(id) {
  try { const res = await fetch('/api/activities/' + id, { method: 'DELETE', headers: authHeaders() }); const d = await res.json(); adminMsg.value = d.message; if (d.code === 200) loadPublicContent() } catch (e) {}
}

const statusText = s => ({ PENDING: '待审核', APPROVED: '已通过', REJECTED: '已拒绝', CANCELED: '已取消', CHECKED: '已签到', RETURNED: '已归还' }[s] || s)
const levelText = l => ({ 1: '普通', 2: '重要', 3: '核心' }[l] || '普通')
const typeEmoji = t => ({ 教室: '🏫', 报告厅: '🎤', 体育馆: '🏀', 实验室: '🔬', 体育场: '🏃' }[t] || '🏛')

onMounted(() => { loadVenues(); loadPublicContent(); loadUnread() })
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
            <button class="btn ghost" @click="openDevices">设备库</button>
            <button class="btn ghost" @click="openMyApply">我的申领</button>
            <button class="btn ghost" @click="openNotif">🔔<span v-if="unread > 0" style="background:#e74c3c;color:#fff;border-radius:10px;font-size:11px;padding:1px 6px;margin-left:2px;">{{ unread }}</span></button>
            <button class="btn ghost" @click="logout">退出</button>
          </template>
          <template v-else>
            <button class="btn ghost" @click="openDevices">设备库</button>
            <button class="btn" @click="openAuth(false)">登录</button>
            <button class="btn ghost" @click="openAuth(true)">注册</button>
          </template>
        </div>
      </div>
      <h1>智汇空间</h1>
      <p>校园科创实训资产调度平台</p>
      <div class="hero-tags">
        <span>🏛 场馆预约</span><span>🔧 设备调度</span><span>🚀 科创活动</span><span>📊 统计监管</span>
      </div>
      <div class="hero-stats">
        <div><b>{{ venues.length }}</b><span>场馆资源</span></div>
        <div><b>{{ deviceCount }}</b><span>实训设备</span></div>
        <div><b>{{ activities.length }}</b><span>科创活动</span></div>
        <div><b>4</b><span>类资源调度</span></div>
      </div>
    </header>

    <main class="grid">
      <div v-if="loading" class="tip">加载中...</div>
      <div v-else-if="error" class="tip error">{{ error }}</div>
      <div v-else-if="venues.length === 0" class="tip">暂无场馆</div>
      <article v-for="v in venues" :key="v.id" class="card" @click="openBooking(v)">
        <div class="cover" :class="'cv' + (v.id % 4)">{{ typeEmoji(v.type) }}</div>
        <div class="card-top">
          <span class="level" :class="'lv' + (v.level || 1)">{{ levelText(v.level) }}级</span>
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

    <section class="content-sec">
      <div class="sec-col">
        <h3 class="sec-title">📣 公告</h3>
        <p v-if="notices.length === 0" class="tip">暂无公告</p>
        <div v-for="n in notices" :key="n.id" class="notice-item">
          <div class="notice-title">{{ n.title }}</div>
          <div class="notice-body">{{ n.content }}</div>
        </div>
      </div>
      <div class="sec-col">
        <h3 class="sec-title">🚀 科创活动</h3>
        <p v-if="activities.length === 0" class="tip">暂无活动</p>
        <div v-for="a in activities" :key="a.id" class="notice-item">
          <div class="notice-title">{{ a.title }}</div>
          <div class="notice-body">{{ a.content }}</div>
          <div class="notice-meta">📍 {{ a.location }} · 🕐 {{ a.startTime }}</div>
          <div style="margin-top:8px;">
            <button class="btn full2" style="padding:6px 14px;font-size:13px;" @click="signupActivity(a.id)">报名参加</button>
          </div>
        </div>
      </div>
    </section>

    <!-- 登录 -->
    <div v-if="showAuth" class="mask" @click.self="showAuth = false">
      <div class="dialog">
        <h2>{{ isRegister ? '注册' : '登录' }}</h2>
        <input v-model="form.username" class="ipt" placeholder="用户名" />
        <input v-model="form.password" class="ipt" type="password" placeholder="密码" />
        <input v-if="isRegister" v-model="form.nickname" class="ipt" placeholder="昵称（可选）" />
        <p v-if="authMsg" class="msg">{{ authMsg }}</p>
        <button class="btn full" @click="submitAuth">{{ isRegister ? '注册' : '登录' }}</button>
        <p class="switch" @click="isRegister = !isRegister">{{ isRegister ? '已有账号？去登录' : '没有账号？去注册' }}</p>
      </div>
    </div>

    <!-- 预约 -->
    <div v-if="bookingVenue" class="mask" @click.self="bookingVenue = null">
      <div class="dialog wide">
        <h2>{{ bookingVenue.name }} · 预约</h2>
        <p class="label">资源等级：<b :class="'lvtxt' + (bookingVenue.level || 1)">{{ levelText(bookingVenue.level) }}级</b>
          <span class="hint">{{ (bookingVenue.level || 1) === 1 ? '（预约即通过，可签到）' : '（需管理员审批）' }}</span></p>
        <p class="label">选择日期</p>
        <input v-model="bookingDate" class="ipt" type="date" />
        <p class="label">选择时段（灰色为已被约）</p>
        <div class="slots">
          <button v-for="s in calendar" :key="s.slotId" class="slot" :class="{ booked: s.booked, active: selectedSlot === s.slotId }" :disabled="s.booked" @click="selectedSlot = s.slotId">{{ s.name }}<small v-if="s.booked">已约</small></button>
        </div>
        <p class="label">用途（可选）</p>
        <input v-model="purpose" class="ipt" placeholder="如：科创项目讨论 / 社团活动" />
        <p class="label">人数</p>
        <input v-model.number="attendees" class="ipt" type="number" min="0" placeholder="参与人数" />
        <p class="label">科创项目名称（可选）</p>
        <input v-model="projectName" class="ipt" placeholder="如：大创项目《XXX》" />
        <p v-if="bookingMsg" class="msg ok-msg">{{ bookingMsg }}</p>
        <div class="dialog-actions">
          <button class="btn ghost2" @click="bookingVenue = null">关闭</button>
          <button class="btn full2" @click="submitBooking">确认预约</button>
        </div>
      </div>
    </div>

    <!-- 我的预约 -->
    <div v-if="showMy" class="mask" @click.self="showMy = false">
      <div class="dialog wide">
        <h2>我的预约</h2>
        <p v-if="myMsg" class="msg ok-msg">{{ myMsg }}</p>
        <p v-if="myList.length === 0" class="tip">还没有预约</p>
        <ul class="mylist">
          <li v-for="r in myList" :key="r.id">
            <span class="level small" :class="'lv' + (r.venueLevel || 1)">{{ levelText(r.venueLevel) }}</span>
            <span class="mi">{{ r.venueName }}</span>
            <span class="mi">{{ r.reserveDate }} {{ r.slotName }}</span>
            <span class="badge">{{ statusText(r.status) }}</span>
            <button v-if="r.status === 'APPROVED'" class="link ok" @click="openQr(r)">签到码</button>
            <span v-if="r.purpose || r.projectName || r.attendees" style="color:#888;font-size:12px;flex-basis:100%;">
              用途：{{ r.purpose || '—' }} · 人数：{{ r.attendees || 0 }}{{ r.projectName ? ' · 项目：' + r.projectName : '' }}
            </span>
            <span v-if="r.status === 'REJECTED' && r.rejectReason" style="color:#e74c3c;font-size:12px;flex-basis:100%;">驳回理由：{{ r.rejectReason }}</span>
            <button v-if="r.status === 'PENDING' || r.status === 'APPROVED'" class="link" @click="cancelRes(r.id)">取消</button>
          </li>
        </ul>
        <div class="dialog-actions"><button class="btn ghost2" @click="showMy = false">关闭</button></div>
      </div>
    </div>

    <!-- 签到二维码 -->
    <div v-if="qrRes" class="mask" @click.self="qrRes = null">
      <div class="dialog">
        <h2>签到码</h2>
        <p class="qr-title">{{ qrRes.venueName }} · {{ qrRes.reserveDate }} {{ qrRes.slotName }}</p>
        <div class="qr-box"><img v-if="qrImg" :src="qrImg" alt="签到二维码" /></div>
        <p class="hint center">到场扫码签到（演示可点下方模拟）</p>
        <button class="btn full" @click="doCheckin">模拟扫码签到</button>
        <p class="switch" @click="qrRes = null">关闭</p>
      </div>
    </div>

    <!-- 设备库 -->
    <div v-if="showDevices" class="mask" @click.self="showDevices = false">
      <div class="dialog wide">
        <h2>实训设备库</h2>
        <p v-if="applyMsg" class="msg ok-msg">{{ applyMsg }}</p>
        <div class="devgrid">
          <div v-for="d in devices" :key="d.id" class="devcard">
            <div class="devhead"><span class="type">{{ d.type }}</span><span class="cap">{{ d.code }}</span></div>
            <h3>{{ d.name }}</h3>
            <p class="desc">{{ d.description }}</p>
            <div class="devfoot">
              <span class="stock" :class="{ low: d.available <= 2 }"><template v-if="d.available <= 2 && d.available > 0">⚠ 仅剩 </template><template v-else-if="d.available <= 0">已借完 · </template>可借 {{ d.available }} / {{ d.quantity }}</span>
              <button class="link ok" :disabled="d.available <= 0 || d.status === 2" @click="openApply(d)">申领</button>
              <button class="link" @click="reportDevice(d.id)">报修</button>
            </div>
          </div>
        </div>
        <div class="dialog-actions"><button class="btn ghost2" @click="showDevices = false">关闭</button></div>
      </div>
    </div>

    <!-- 申领弹窗 -->
    <div v-if="applyDevice" class="mask" @click.self="applyDevice = null">
      <div class="dialog">
        <h2>申领 · {{ applyDevice.name }}</h2>
        <p class="label">申领数量（可借 {{ applyDevice.available }}）</p>
        <input v-model.number="applyQty" class="ipt" type="number" min="1" :max="applyDevice.available" />
        <p class="label">用途说明</p>
        <input v-model="applyReason" class="ipt" placeholder="如：用于大创项目原型开发" />
        <p v-if="applyMsg" class="msg">{{ applyMsg }}</p>
        <button class="btn full" @click="submitApply">提交申领</button>
        <p class="switch" @click="applyDevice = null">关闭</p>
      </div>
    </div>

    <!-- 我的申领 -->
    <div v-if="showMyApply" class="mask" @click.self="showMyApply = false">
      <div class="dialog wide">
        <h2>我的申领</h2>
        <p v-if="myApplyMsg" class="msg ok-msg">{{ myApplyMsg }}</p>
        <p v-if="myApplies.length === 0" class="tip">还没有申领</p>
        <ul class="mylist">
          <li v-for="a in myApplies" :key="a.id">
            <span class="mi strong">{{ a.deviceName }}</span>
            <span class="mi">× {{ a.quantity }}</span>
            <span class="mi">{{ a.reason }}</span>
            <span class="badge">{{ statusText(a.status) }}</span>
            <button v-if="a.status === 'APPROVED'" class="link ok" @click="returnApply(a.id)">归还</button>
          </li>
        </ul>
        <div class="dialog-actions"><button class="btn ghost2" @click="showMyApply = false">关闭</button></div>
      </div>
    </div>

    <!-- 站内通知 -->
    <div v-if="showNotif" class="mask" @click.self="showNotif = false">
      <div class="dialog wide">
        <h2>消息通知</h2>
        <p v-if="notifications.length === 0" class="tip">暂无通知</p>
        <ul class="mylist">
          <li v-for="n in notifications" :key="n.id">
            <span class="mi strong">{{ n.title }}</span>
            <span class="mi" style="flex-basis:100%;">{{ n.content }}</span>
          </li>
        </ul>
        <div class="dialog-actions"><button class="btn ghost2" @click="showNotif = false">关闭</button></div>
      </div>
    </div>

    <!-- 管理后台 -->
    <div v-if="showAdmin" class="mask" @click.self="showAdmin = false">
      <div class="dialog wide">
        <h2>管理后台</h2>
        <div class="tabs">
          <span class="tab" :class="{ active: adminTab === 'reserve' }" @click="switchAdminTab('reserve')">预约审批</span>
          <span class="tab" :class="{ active: adminTab === 'venue' }" @click="switchAdminTab('venue')">场馆管理</span>
          <span class="tab" :class="{ active: adminTab === 'device' }" @click="switchAdminTab('device')">设备管理</span>
          <span class="tab" :class="{ active: adminTab === 'apply' }" @click="switchAdminTab('apply')">申领审批</span>
          <span class="tab" :class="{ active: adminTab === 'user' }" @click="switchAdminTab('user')">用户管理</span>
          <span class="tab" :class="{ active: adminTab === 'content' }" @click="switchAdminTab('content')">活动公告</span>
          <span class="tab" :class="{ active: adminTab === 'stats' }" @click="switchAdminTab('stats')">统计看板</span>
          <span class="tab" :class="{ active: adminTab === 'repairs' }" @click="switchAdminTab('repairs')">报修处理</span>
        </div>
        <p v-if="adminMsg" class="msg ok-msg">{{ adminMsg }}</p>

        <div v-if="adminTab === 'repairs'">
          <p v-if="adminRepairs.length === 0" class="tip">暂无报修</p>
          <ul class="mylist">
            <li v-for="r in adminRepairs" :key="r.id">
              <span class="mi strong">{{ r.deviceName }}</span>
              <span class="mi">{{ r.userName }} · {{ r.reason }}</span>
              <span class="badge">{{ r.status === 'FIXED' ? '已修复' : '待处理' }}</span>
              <button v-if="r.status === 'PENDING'" class="link ok" @click="fixRepair(r.id)">标记修复</button>
            </li>
          </ul>
        </div>

        <div v-if="adminTab === 'stats'">
          <div v-if="stats" class="stat-cards">
            <div class="stat-card"><div class="num">{{ stats.totals.reservations }}</div><div class="lbl">预约总数</div></div>
            <div class="stat-card"><div class="num">{{ stats.totals.venues }}</div><div class="lbl">场馆数</div></div>
            <div class="stat-card"><div class="num">{{ stats.totals.devices }}</div><div class="lbl">设备数</div></div>
            <div class="stat-card"><div class="num">{{ stats.totals.deviceApplies }}</div><div class="lbl">设备申领</div></div>
          </div>
          <template v-if="stats">
            <h4 class="stat-h">场馆预约次数</h4>
            <div class="bars">
              <div v-for="s in stats.venueStats" :key="s.name" class="bar-row">
                <span class="bar-name">{{ s.name }}</span>
                <div class="bar-track"><div class="bar-fill" :style="{ width: barWidth(s.count, stats.venueStats) }"></div></div>
                <span class="bar-num">{{ s.count }}</span>
              </div>
            </div>
            <h4 class="stat-h">设备借用次数</h4>
            <div class="bars">
              <div v-for="s in stats.deviceStats" :key="s.name" class="bar-row">
                <span class="bar-name">{{ s.name }}</span>
                <div class="bar-track"><div class="bar-fill alt" :style="{ width: barWidth(s.count, stats.deviceStats) }"></div></div>
                <span class="bar-num">{{ s.count }}</span>
              </div>
            </div>
            <h4 class="stat-h">预约状态分布</h4>
            <div class="status-tags">
              <span v-for="(v, k) in stats.statusStats" :key="k" class="status-tag">{{ statusText(k) }}：{{ v }}</span>
            </div>
            <div style="text-align:right;margin-top:14px;">
              <button class="btn full2" @click="exportStats">导出统计报表 CSV</button>
            </div>
          </template>
          <p v-else class="tip">加载统计中...</p>
        </div>

        <div v-if="adminTab === 'content'">
          <div class="formgrid">
            <input v-model="adminNoticeForm.title" class="ipt" placeholder="公告标题" />
            <input v-model="adminNoticeForm.content" class="ipt" placeholder="公告内容" />
            <button class="btn full2" @click="createNotice">发布公告</button>
          </div>
          <div class="formgrid">
            <input v-model="adminActForm.title" class="ipt" placeholder="活动标题" />
            <input v-model="adminActForm.content" class="ipt" placeholder="活动内容" />
            <input v-model="adminActForm.location" class="ipt" placeholder="活动地点" />
            <input v-model="adminActForm.startTime" class="ipt" type="datetime-local" />
            <button class="btn full2" @click="createActivity">发布活动</button>
          </div>
          <ul class="mylist">
            <li v-for="n in notices" :key="'n' + n.id">
              <span class="badge">公告</span><span class="mi strong">{{ n.title }}</span>
              <button class="link" @click="deleteNotice(n.id)">删除</button>
            </li>
            <li v-for="a in activities" :key="'a' + a.id">
              <span class="badge">活动</span><span class="mi strong">{{ a.title }}</span>
              <button class="link" @click="deleteActivity(a.id)">删除</button>
            </li>
          </ul>
        </div>

        <div v-if="adminTab === 'reserve'">
          <p v-if="adminList.length === 0" class="tip">暂无预约</p>
          <ul class="mylist">
            <li v-for="r in adminList" :key="r.id">
              <span class="level small" :class="'lv' + (r.venueLevel || 1)">{{ levelText(r.venueLevel) }}</span>
              <span class="mi strong">{{ r.userName }}</span>
              <span class="mi">{{ r.venueName }}</span>
              <span class="mi">{{ r.reserveDate }} {{ r.slotName }}</span>
              <span class="badge">{{ statusText(r.status) }}</span>
              <template v-if="r.status === 'PENDING'">
                <button class="link ok" @click="audit(r.id, 'APPROVED')">通过</button>
                <button class="link" @click="doReject(r.id)">拒绝</button>
              </template>
            </li>
          </ul>
        </div>

        <div v-if="adminTab === 'venue'">
          <div class="formgrid">
            <input v-model="venueForm.name" class="ipt" placeholder="场馆名称" />
            <select v-model="venueForm.type" class="ipt"><option>教室</option><option>报告厅</option><option>体育馆</option><option>实验室</option><option>体育场</option></select>
            <select v-model.number="venueForm.level" class="ipt"><option :value="1">普通级</option><option :value="2">重要级</option><option :value="3">核心级</option></select>
            <input v-model="venueForm.location" class="ipt" placeholder="位置" />
            <input v-model.number="venueForm.capacity" class="ipt" type="number" placeholder="容纳人数" />
            <input v-model="venueForm.description" class="ipt" placeholder="描述" />
            <button class="btn full2" @click="addVenue">新增场馆</button>
          </div>
          <ul class="mylist">
            <li v-for="v in adminVenues" :key="v.id">
              <span class="level small" :class="'lv' + (v.level || 1)">{{ levelText(v.level) }}</span>
              <span class="mi strong">{{ v.name }}</span><span class="mi">{{ v.type }}</span><span class="mi">{{ v.location }}</span>
              <button class="link" @click="deleteVenue(v.id)">删除</button>
            </li>
          </ul>
        </div>

        <div v-if="adminTab === 'device'">
          <div class="formgrid">
            <input v-model="deviceForm.name" class="ipt" placeholder="设备名称" />
            <input v-model="deviceForm.code" class="ipt" placeholder="设备编号" />
            <select v-model="deviceForm.type" class="ipt"><option>电脑</option><option>开发板</option><option>传感器</option><option>实训套件</option></select>
            <input v-model.number="deviceForm.quantity" class="ipt" type="number" placeholder="总数量" />
            <input v-model="deviceForm.description" class="ipt" placeholder="描述" />
            <button class="btn full2" @click="addDevice">新增设备</button>
          </div>
          <ul class="mylist">
            <li v-for="d in adminDevices" :key="d.id">
              <span class="mi strong">{{ d.name }}</span><span class="mi">{{ d.code }}</span><span class="mi">{{ d.type }}</span>
              <span class="badge" :class="{ off: d.available <= 2 }">可借 {{ d.available }}/{{ d.quantity }}<template v-if="d.available <= 2"> ⚠</template></span>
              <button class="link" @click="deleteDevice(d.id)">删除</button>
            </li>
          </ul>
        </div>

        <div v-if="adminTab === 'apply'">
          <p v-if="adminApplies.length === 0" class="tip">暂无申领</p>
          <ul class="mylist">
            <li v-for="a in adminApplies" :key="a.id">
              <span class="mi strong">{{ a.userName }}</span>
              <span class="mi">{{ a.deviceName }} × {{ a.quantity }}</span>
              <span class="mi">{{ a.reason }}</span>
              <span class="badge">{{ statusText(a.status) }}</span>
              <template v-if="a.status === 'PENDING'">
                <button class="link ok" @click="auditApply(a.id, 'APPROVED')">通过</button>
                <button class="link" @click="auditApply(a.id, 'REJECTED')">拒绝</button>
              </template>
            </li>
          </ul>
        </div>

        <div v-if="adminTab === 'user'">
          <ul class="mylist">
            <li v-for="u in adminUsers" :key="u.id">
              <span class="mi strong">{{ u.username }}</span><span class="mi">{{ u.nickname }}</span>
              <span class="badge">{{ u.role === 'ADMIN' ? '管理员' : '普通用户' }}</span>
              <span class="badge" :class="{ off: u.status === 0 }">{{ u.status === 0 ? '已禁用' : '正常' }}</span>
              <button class="link" @click="toggleUser(u.id, u.status)">{{ u.status === 1 ? '禁用' : '启用' }}</button>
            </li>
          </ul>
        </div>

        <div class="dialog-actions"><button class="btn ghost2" @click="showAdmin = false">关闭</button></div>
      </div>
    </div>
  </div>
</template>

<style>
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: 'Microsoft YaHei','PingFang SC','Segoe UI',sans-serif; background: radial-gradient(1200px 520px at 50% -10%, #e8f1ff 0, #f6f8fb 55%, #f6f8fb 100%) #f6f8fb; color: #1f2d3d; -webkit-font-smoothing: antialiased; }
.page { max-width: 1100px; margin: 0 auto; padding: 0 20px 60px; }
.hero { position: relative; overflow: hidden; background: linear-gradient(135deg,#5b8def 0%,#6a5cff 45%,#00c2a8 100%); margin: 0 -20px 30px; padding: 20px 24px 52px; color: #fff; border-radius: 0 0 26px 26px; box-shadow: 0 18px 44px -18px rgba(91,141,239,.6); }
.topbar { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 8px; }
.logo { font-size: 20px; font-weight: 700; letter-spacing: 1px; }
.auth-area { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.hello { font-size: 14px; opacity: .95; }
.hero h1 { text-align: center; font-size: 34px; letter-spacing: 2px; margin-top: 24px; }
.hero p { text-align: center; margin-top: 8px; opacity: .9; font-size: 15px; }
.btn { border: none; cursor: pointer; border-radius: 12px; padding: 9px 16px; font-size: 14px; background: #fff; color: #5b8def; font-weight: 600; transition: transform .15s ease, box-shadow .15s ease, opacity .15s; box-shadow: 0 4px 12px rgba(91,141,239,.18); }
.btn:hover { opacity: .85; }
.btn.ghost { background: rgba(255,255,255,.22); color: #fff; }
.btn.admin { background: #fff5e0; color: #d68b00; }
.btn.full { width: 100%; margin-top: 8px; background: #2b8ff5; color: #fff; padding: 11px; }
.btn.full2 { background: #2b8ff5; color: #fff; padding: 10px 20px; }
.btn.ghost2 { background: #eef2f7; color: #555; padding: 10px 22px; }
.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 22px; }
.tip { text-align: center; padding: 30px 0; color: #888; }
.tip.error { color: #e74c3c; }
.card { background: #fff; border-radius: 18px; padding: 22px; box-shadow: 0 6px 24px -8px rgba(31,45,61,.14); transition: transform .22s cubic-bezier(.2,.8,.2,1), box-shadow .22s; cursor: pointer; border: 1px solid rgba(31,45,61,.045); }
.card:hover { transform: translateY(-4px); box-shadow: 0 10px 28px rgba(79,172,254,.18); }
.card-top { display: flex; align-items: center; gap: 8px; margin-bottom: 12px; }
.type { background: #e8f4ff; color: #2b8ff5; font-size: 12px; padding: 3px 10px; border-radius: 8px; }
.cap { font-size: 12px; color: #999; margin-left: auto; }
.card h2 { font-size: 20px; margin-bottom: 8px; }
.loc { font-size: 14px; color: #666; margin-bottom: 8px; }
.desc { font-size: 13px; color: #888; line-height: 1.6; margin-bottom: 12px; }
.time { font-size: 13px; color: #2b8ff5; }
.book-tip { font-size: 12px; color: #2b8ff5; margin-top: 12px; text-align: right; opacity: 0; transition: opacity .18s; }
.card:hover .book-tip { opacity: 1; }
.level { font-size: 12px; padding: 3px 10px; border-radius: 8px; font-weight: 600; }
.level.small { font-size: 11px; padding: 2px 8px; }
.lv1 { background: #eef7ee; color: #43a047; } .lv2 { background: #fff4e5; color: #ef8b00; } .lv3 { background: #ffe8e8; color: #e74c3c; }
.lvtxt1 { color: #43a047; } .lvtxt2 { color: #ef8b00; } .lvtxt3 { color: #e74c3c; }
.mask { position: fixed; inset: 0; background: rgba(24,33,47,.42); backdrop-filter: blur(4px); display: flex; align-items: center; justify-content: center; z-index: 100; animation: fadeIn .18s ease; }
.dialog { background: #fff; border-radius: 20px; padding: 26px; width: 350px; box-shadow: 0 30px 80px -20px rgba(24,33,47,.55); animation: pop .22s cubic-bezier(.2,.8,.2,1); }
@keyframes fadeIn { from { opacity: 0; } to { opacity: 1; } }
@keyframes pop { from { opacity: 0; transform: scale(.96); } to { opacity: 1; transform: scale(1); } }
.dialog.wide { width: 560px; max-height: 86vh; overflow: auto; }
.dialog h2 { text-align: center; margin-bottom: 16px; }
.label { font-size: 13px; color: #888; margin: 14px 0 8px; }
.label .hint { color: #aaa; }
.ipt { width: 100%; padding: 10px 12px; margin-bottom: 10px; border: 1px solid #dfe4ea; border-radius: 8px; font-size: 14px; outline: none; }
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
.badge.off { background: #ffe8e8; color: #e74c3c; }
.link { background: none; border: none; color: #e74c3c; cursor: pointer; font-size: 13px; }
.link.ok { color: #27ae60; }
.link:disabled { color: #bbb; cursor: not-allowed; }
.qr-title { text-align: center; color: #666; font-size: 14px; margin-bottom: 12px; }
.qr-box { display: flex; justify-content: center; padding: 12px; background: #f8fafc; border-radius: 10px; }
.qr-box img { width: 220px; height: 220px; }
.hint.center { text-align: center; color: #aaa; font-size: 12px; margin: 10px 0; }
.tabs { display: flex; gap: 6px; margin-bottom: 14px; border-bottom: 1px solid #eef2f7; flex-wrap: wrap; }
.tab { padding: 8px 12px; cursor: pointer; color: #888; font-size: 14px; border-bottom: 2px solid transparent; }
.tab.active { color: #2b8ff5; border-bottom-color: #2b8ff5; font-weight: 600; }
.formgrid { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; margin-bottom: 12px; padding: 12px; background: #f8fafc; border-radius: 10px; }
.formgrid .btn { grid-column: 1 / -1; }
.devgrid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.devcard { border: 1px solid #eef2f7; border-radius: 12px; padding: 14px; }
.devhead { display: flex; justify-content: space-between; align-items: center; margin-bottom: 6px; }
.devcard h3 { font-size: 16px; margin-bottom: 6px; }
.devfoot { display: flex; justify-content: space-between; align-items: center; margin-top: 8px; }
.stock { font-size: 13px; color: #27ae60; }
.stock.low { color: #e74c3c; font-weight: 600; }
.content-sec { display: grid; grid-template-columns: 1fr 1fr; gap: 22px; margin-top: 34px; }
.sec-col { background: #fff; border-radius: 14px; padding: 20px; box-shadow: 0 4px 18px rgba(0,0,0,.06); }
.sec-title { font-size: 17px; margin-bottom: 14px; color: #2c3e50; }
.notice-item { padding: 10px 0; border-bottom: 1px solid #f0f3f7; }
.notice-title { font-weight: 600; color: #2c3e50; margin-bottom: 4px; }
.notice-body { font-size: 13px; color: #777; line-height: 1.6; }
.notice-meta { font-size: 12px; color: #2b8ff5; margin-top: 4px; }
.stat-cards { display: grid; grid-template-columns: repeat(4,1fr); gap: 10px; margin-bottom: 16px; }
.stat-card { background: #f4f8ff; border-radius: 10px; padding: 14px; text-align: center; }
.stat-card .num { font-size: 24px; font-weight: 700; color: #2b8ff5; }
.stat-card .lbl { font-size: 12px; color: #888; margin-top: 4px; }
.stat-h { font-size: 14px; color: #2c3e50; margin: 16px 0 10px; }
.bars { display: flex; flex-direction: column; gap: 8px; }
.bar-row { display: flex; align-items: center; gap: 10px; font-size: 13px; }
.bar-name { width: 140px; color: #555; flex-shrink: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.bar-track { flex: 1; height: 16px; background: #eef2f7; border-radius: 8px; overflow: hidden; }
.bar-fill { height: 100%; background: linear-gradient(90deg,#4facfe,#00f2fe); border-radius: 8px; transition: width .4s; }
.bar-fill.alt { background: linear-gradient(90deg,#43e97b,#38f9d7); }
.bar-num { width: 34px; text-align: right; color: #2c3e50; font-weight: 600; }
.status-tags { display: flex; flex-wrap: wrap; gap: 8px; }
.status-tag { background: #e8f4ff; color: #2b8ff5; padding: 4px 12px; border-radius: 8px; font-size: 13px; }
.hero-tags { display: flex; justify-content: center; flex-wrap: wrap; gap: 10px; margin-top: 16px; }
.hero-tags span { background: rgba(255,255,255,.18); padding: 5px 12px; border-radius: 20px; font-size: 13px; }
.cover { height: 86px; border-radius: 12px; margin-bottom: 14px; display: flex; align-items: center; justify-content: center; font-size: 36px; }
.cv0 { background: linear-gradient(135deg,#dbe8ff,#eef4ff); }
.cv1 { background: linear-gradient(135deg,#e3f6ee,#f0fbf6); }
.cv2 { background: linear-gradient(135deg,#fff0e0,#fff8ef); }
.cv3 { background: linear-gradient(135deg,#f3e9ff,#faf3ff); }
.hero-stats { display: flex; justify-content: center; flex-wrap: wrap; gap: 30px; margin-top: 22px; }
.hero-stats div { text-align: center; }
.hero-stats b { display: block; font-size: 26px; font-weight: 800; line-height: 1.1; }
.hero-stats span { font-size: 12px; opacity: .85; }
</style>