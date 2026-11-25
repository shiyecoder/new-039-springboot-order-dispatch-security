<template>
  <div v-if="o.id">
    <!-- 状态 -->
    <div class="panel">
      <div class="head">
        <div>
          <div class="muted">当前状态</div>
          <div class="st">{{ orderStatusLabel(o.status) }}</div>
        </div>
        <span class="pill" :class="pill">{{ o.orderNo }}</span>
      </div>
      <el-steps :active="step" finish-status="success" simple class="steps">
        <el-step title="接单" />
        <el-step title="核对身份码" />
        <el-step title="行程中" />
        <el-step title="完成" />
      </el-steps>
    </div>

    <!-- 行程信息 -->
    <div class="panel">
      <h3><el-icon><Location /></el-icon>行程信息</h3>
      <div class="kv"><span>上车点</span><span class="addr">{{ o.startAddress }}</span></div>
      <div class="kv"><span>目的地</span><span class="addr">{{ o.endAddress }}</span></div>
      <div class="kv"><span>客户</span><span>{{ o.customerName || '—' }} {{ maskPhone(o.customerPhone) }}</span></div>
      <div class="kv"><span>车型</span><span>{{ o.carType }}</span></div>
      <div class="kv"><span>里程 / 时长</span><span class="tnum">{{ o.distance }} km · {{ o.duration }} 分钟</span></div>
      <div class="kv"><span>订单金额</span><span class="amt tnum">{{ money(o.amount) }}</span></div>
      <div class="kv" v-if="o.shareToken"><span>已分享给</span><span>{{ o.contactName || '紧急联系人' }}</span></div>
    </div>

    <!-- 核对身份码 -->
    <div class="panel" v-if="Number(o.status) === 1">
      <h3><el-icon><Key /></el-icon>核对身份码</h3>
      <p class="muted tip">请客户在手机端出示 4 位身份码，核对一致后再开始行程，避免上错车。</p>
      <div class="code">
        <input
          v-for="(d, i) in 4"
          :key="i"
          :ref="(el) => (cells[i] = el)"
          maxlength="1"
          inputmode="numeric"
          :value="code[i] || ''"
          @input="onInput(i, $event)"
          @keydown.delete="onDel(i, $event)"
        />
      </div>
      <button class="cta" :disabled="code.length < 4 || busy" @click="start">
        <el-icon><VideoPlay /></el-icon>开始行程
      </button>
      <button class="cta ghost" @click="cancel">无法联系客户，取消订单</button>
    </div>

    <!-- 行程中 -->
    <div class="panel" v-if="Number(o.status) === 2">
      <h3>
        <i class="dotp live"></i>行程进行中
        <span class="muted clock tnum">{{ elapsedText }}</span>
      </h3>
      <div class="mapbox">
        <svg viewBox="0 0 300 160" preserveAspectRatio="none">
          <defs>
            <linearGradient id="routeg" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0%" stop-color="#2F6BFF" />
              <stop offset="100%" stop-color="#4ADE9E" />
            </linearGradient>
          </defs>
          <g stroke="rgba(255,255,255,0.07)" stroke-width="1">
            <path v-for="n in 6" :key="'h' + n" :d="`M0 ${n * 26} H300`" />
            <path v-for="n in 8" :key="'v' + n" :d="`M${n * 37} 0 V160`" />
          </g>
          <polyline v-if="path" :points="path" fill="none" stroke="url(#routeg)" stroke-width="3" stroke-linecap="round" />
          <circle v-if="last" :cx="last.x" :cy="last.y" r="5" fill="#4ade9e" />
          <circle v-if="last" :cx="last.x" :cy="last.y" r="10" fill="#4ade9e" opacity="0.18" />
        </svg>
        <div class="legend">
          <span class="muted">已上报 {{ tracks.length }} 个轨迹点</span>
          <span v-if="abnormalTip" class="pill p-bad">{{ abnormalTip }}</span>
        </div>
      </div>
      <div class="two">
        <button class="cta ghost" :disabled="reporting" @click="reportOne">
          <el-icon><Position /></el-icon>{{ reporting ? '上报中…' : '上报当前位置' }}
        </button>
        <button class="cta ghost" :disabled="auto" @click="startAuto">
          <el-icon><AlarmClock /></el-icon>{{ auto ? '自动上报中' : '自动上报(5s)' }}
        </button>
      </div>

      <h3 class="sub">结束行程并计费</h3>
      <div class="form2">
        <label>
          <span class="muted">实际里程 (km)</span>
          <el-input v-model="form.distance" placeholder="如 8.6" />
        </label>
        <label>
          <span class="muted">实际时长 (分钟)</span>
          <el-input v-model="form.duration" placeholder="如 26" />
        </label>
      </div>
      <button class="cta" :disabled="busy" @click="finish">
        <el-icon><Money /></el-icon>结束行程，生成账单
      </button>
      <button class="cta ghost danger" @click="reportEvent">上报安全事件（纠纷 / 事故）</button>
    </div>

    <!-- 已完成 -->
    <div class="panel done" v-if="Number(o.status) === 3">
      <el-icon class="ok"><CircleCheckFilled /></el-icon>
      <div class="big tnum">{{ money(o.amount) }}</div>
      <p class="muted">行程已完成，费用将在次日结算至司机账户</p>
      <div class="kv"><span>完成时间</span><span>{{ fmtTime(o.finishTime, 'full') }}</span></div>
      <div class="kv"><span>实际里程</span><span class="tnum">{{ o.distance }} km</span></div>
      <div class="kv"><span>实际时长</span><span class="tnum">{{ o.duration }} 分钟</span></div>
      <button class="cta ghost" @click="$router.push('/driver/orders')">返回订单列表</button>
    </div>

    <!-- 已取消 -->
    <div class="panel done" v-if="Number(o.status) === 4">
      <el-icon class="bad"><CircleCloseFilled /></el-icon>
      <p class="muted">该订单已取消{{ o.cancelReason ? '：' + o.cancelReason : '' }}</p>
      <button class="cta ghost" @click="$router.push('/driver/work')">回到听单台</button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Location, Key, VideoPlay, Position, AlarmClock, Money,
  CircleCheckFilled, CircleCloseFilled
} from '@element-plus/icons-vue'
import { orderApi, safetyApi } from '@/api'
import { fmtTime, money, orderStatusLabel, maskPhone } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const o = ref({})
const tracks = ref([])
const cells = ref([])
const code = ref('')
const busy = ref(false)
const reporting = ref(false)
const auto = ref(false)
const form = ref({ distance: '', duration: '' })
const abnormalTip = ref('')
const now = ref(Date.now())
let autoTimer = null
let tickTimer = null

const pill = computed(() => ({ 0: 'p-warn', 1: 'p-info', 2: 'p-info', 3: 'p-ok', 4: 'p-bad' }[Number(o.value.status)] || 'p-info'))
const step = computed(() => {
  const s = Number(o.value.status)
  return s === 0 ? 0 : s === 1 ? 1 : s === 2 ? 2 : s === 3 ? 4 : 1
})
const elapsedText = computed(() => {
  if (!o.value.startTime) return ''
  const start = new Date(String(o.value.startTime).replace(/-/g, '/')).getTime()
  const min = Math.max(0, Math.floor((now.value - start) / 60000))
  return `${Math.floor(min / 60)} 小时 ${min % 60} 分`
})

/** 把经纬度线性映射到 300x160 画布 */
const projected = computed(() => {
  const list = tracks.value.filter((t) => t.lng && t.lat)
  if (list.length < 2) return []
  const lngs = list.map((t) => Number(t.lng))
  const lats = list.map((t) => Number(t.lat))
  const minX = Math.min(...lngs), maxX = Math.max(...lngs)
  const minY = Math.min(...lats), maxY = Math.max(...lats)
  const sx = (x) => 18 + ((x - minX) / (maxX - minX || 1)) * 264
  const sy = (y) => 142 - ((y - minY) / (maxY - minY || 1)) * 124
  return list.map((t) => ({ x: sx(Number(t.lng)), y: sy(Number(t.lat)), t }))
})
const path = computed(() => projected.value.map((p) => `${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(' '))
const last = computed(() => (projected.value.length ? projected.value[projected.value.length - 1] : null))

async function load() {
  o.value = await orderApi.detail(route.params.id)
  form.value.distance = o.value.distance || ''
  form.value.duration = o.value.duration || ''
  if (Number(o.value.status) === 2) {
    tracks.value = await safetyApi.tracks(o.value.id)
  }
}

function onInput(i, e) {
  const v = (e.target.value || '').replace(/\D/g, '')
  const arr = code.value.split('')
  arr[i] = v.slice(-1)
  code.value = arr.join('').slice(0, 4)
  e.target.value = arr[i] || ''
  if (arr[i] && i < 3) nextTick(() => cells.value[i + 1] && cells.value[i + 1].focus())
  if (code.value.length === 4) start()
}

function onDel(i, e) {
  if (code.value[i]) return
  if (i > 0) {
    e.preventDefault()
    const arr = code.value.split('')
    arr[i - 1] = ''
    code.value = arr.join('')
    nextTick(() => cells.value[i - 1] && cells.value[i - 1].focus())
  }
}

async function start() {
  if (code.value.length < 4) return
  busy.value = true
  try {
    await orderApi.start(o.value.id, { verifyCode: code.value })
    ElMessage.success('身份码核对通过，行程已开始')
    await load()
  } catch (e) {
    code.value = ''
    nextTick(() => cells.value[0] && cells.value[0].focus())
  } finally {
    busy.value = false
  }
}

/** 沿规划路线插值出一个"当前坐标"，模拟司机端 GPS 上报 */
function nextCoord() {
  const sLng = Number(o.value.startLng || 120.15507)
  const sLat = Number(o.value.startLat || 30.274085)
  const eLng = Number(o.value.endLng || 120.21)
  const eLat = Number(o.value.endLat || 30.208)
  const n = tracks.value.length + 1
  const r = Math.min(0.92, n / 9)
  const jitter = (Math.random() - 0.5) * 0.0016
  return {
    lng: (sLng + (eLng - sLng) * r + jitter).toFixed(6),
    lat: (sLat + (eLat - sLat) * r + jitter).toFixed(6)
  }
}

async function reportOne() {
  reporting.value = true
  try {
    const p = nextCoord()
    const r = await safetyApi.track({ orderId: o.value.id, lng: p.lng, lat: p.lat })
    tracks.value = await safetyApi.tracks(o.value.id)
    abnormalTip.value = r && r.abnormal ? r.reason || '轨迹异常已上报安全中心' : ''
    if (abnormalTip.value) ElMessage.warning(abnormalTip.value)
    else ElMessage.success('位置已上报')
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    reporting.value = false
  }
}

function startAuto() {
  if (auto.value) return
  auto.value = true
  autoTimer = setInterval(reportOne, 5000)
}

async function finish() {
  if (!form.value.distance || !form.value.duration) {
    ElMessage.warning('请填写实际里程与时长')
    return
  }
  busy.value = true
  try {
    const r = await orderApi.finish(o.value.id, {
      distance: form.value.distance,
      duration: form.value.duration
    })
    ElMessage.success(`行程结束，本单收入 ${money(r.amount)}`)
    auto.value = false
    autoTimer && clearInterval(autoTimer)
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    busy.value = false
  }
}

async function cancel() {
  try {
    const { value } = await ElMessageBox.prompt('请填写取消原因', '取消订单', {
      inputPlaceholder: '如：客户已在别处上车',
      inputValidator: (v) => (v && v.trim() ? true : '取消原因不能为空')
    })
    await orderApi.cancel(o.value.id, { reason: value })
    ElMessage.success('订单已取消')
    await load()
  } catch (e) {
    /* 用户放弃 */
  }
}

async function reportEvent() {
  try {
    const { value } = await ElMessageBox.prompt('请简要描述现场情况', '上报安全事件', {
      inputType: 'textarea',
      inputPlaceholder: '如：车辆轻微剐蹭，双方协商中',
      inputValidator: (v) => (v && v.trim() ? true : '请填写事件描述')
    })
    await safetyApi.create({ orderId: o.value.id, type: 3, description: value })
    ElMessage.success('已上报，安全专员会立即联系你')
  } catch (e) {
    /* 用户放弃 */
  }
}

onMounted(async () => {
  await load()
  tickTimer = setInterval(() => (now.value = Date.now()), 30000)
})

onBeforeUnmount(() => {
  autoTimer && clearInterval(autoTimer)
  tickTimer && clearInterval(tickTimer)
})
</script>

<style scoped>
.head { display: flex; align-items: flex-start; margin-bottom: 12px; }
.head .st { font-size: 20px; font-weight: 700; margin-top: 4px; }
.head .pill { margin-left: auto; }
.steps { margin-top: 6px; background: transparent; }
.steps :deep(.el-step__title) { font-size: 11px; white-space: nowrap; }
.steps :deep(.el-step__title.is-process),
.steps :deep(.el-step__title.is-success) { color: #7cc4ff; }
.addr { max-width: 60%; text-align: right; }
.amt { color: #4ade9e; font-weight: 700; }
.tip { margin: 0 0 14px; line-height: 1.7; }
.code { display: flex; gap: 12px; justify-content: center; margin: 6px 0 18px; }
.code input {
  width: 56px; height: 62px; border-radius: 14px; text-align: center; font-size: 24px;
  font-weight: 700; color: #fff; background: rgba(255, 255, 255, 0.05);
  border: 1px solid var(--c-night-line); outline: none; font-variant-numeric: tabular-nums;
}
.code input:focus { border-color: var(--c-primary); box-shadow: 0 0 0 3px rgba(47, 107, 255, 0.18); }
.cta { width: 100%; margin-top: 10px; }
.cta:disabled { opacity: 0.5; cursor: not-allowed; }
.cta.danger { color: #ff8a8d; }
.clock { margin-left: auto; font-weight: 400; }
.live { color: #4ade9e; box-shadow: 0 0 0 4px rgba(74, 222, 158, 0.16); }
.mapbox { margin-bottom: 12px; }
.legend {
  position: absolute; left: 12px; right: 12px; bottom: 10px;
  display: flex; align-items: center; justify-content: space-between;
}
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.two .cta { margin-top: 0; }
.sub { margin-top: 18px; }
.form2 { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-bottom: 4px; }
.form2 label { display: flex; flex-direction: column; gap: 6px; }
.form2 .muted { font-size: 12px; }
.done { text-align: center; }
.done .ok { font-size: 42px; color: #4ade9e; margin-bottom: 6px; }
.done .bad { font-size: 42px; color: #ff8a8d; margin-bottom: 6px; }
.done .muted { margin: 4px 0 14px; }
.done .kv { text-align: left; }
</style>
