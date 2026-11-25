<template>
  <div>
    <div class="tabs">
      <span v-for="t in tabs" :key="t.value" :class="{ on: status === t.value }" @click="pick(t.value)">
        {{ t.label }}
      </span>
    </div>

    <div v-if="!rows.length" class="panel empty">
      <el-icon><Tickets /></el-icon>
      <p>该状态下暂无订单</p>
    </div>

    <div v-for="o in rows" :key="o.id" class="panel item" @click="open(o)">
      <div class="tt">
        <span class="no tnum">{{ o.orderNo }}</span>
        <span class="pill" :class="pillOf(o.status)">{{ orderStatusLabel(o.status) }}</span>
      </div>
      <div class="addr">
        <span class="pt s"></span>{{ o.startAddress }}
        <span class="arrow">→</span>
        <span class="pt e"></span>{{ o.endAddress }}
      </div>
      <div class="foot">
        <span class="muted">{{ fmtTime(o.createTime) }} · {{ o.carType }}</span>
        <b class="tnum">{{ money(o.amount) }}</b>
      </div>
    </div>

    <div class="more" v-if="hasMore">
      <el-button text :loading="loading" @click="more">加载更多</el-button>
    </div>

    <!-- 详情抽屉 -->
    <el-drawer v-model="drawer" title="订单详情" size="420px" direction="rtl">
      <div v-if="cur.id" class="d">
        <div class="drow">
          <span>订单号</span><b class="tnum">{{ cur.orderNo }}</b>
        </div>
        <div class="drow"><span>状态</span><b>{{ orderStatusLabel(cur.status) }}</b></div>
        <div class="drow"><span>上车点</span><b>{{ cur.startAddress }}</b></div>
        <div class="drow"><span>目的地</span><b>{{ cur.endAddress }}</b></div>
        <div class="drow"><span>车型</span><b>{{ cur.carType }}</b></div>
        <div class="drow"><span>里程 / 时长</span><b>{{ cur.distance }} km / {{ cur.duration }} 分钟</b></div>
        <div class="drow"><span>客户</span><b>{{ cur.customerName || '—' }}</b></div>
        <div class="drow"><span>订单金额</span><b class="amt tnum">{{ money(cur.amount) }}</b></div>
        <div class="drow"><span>下单时间</span><b>{{ fmtTime(cur.createTime, 'full') }}</b></div>
        <div class="drow" v-if="cur.finishTime"><span>完成时间</span><b>{{ fmtTime(cur.finishTime, 'full') }}</b></div>
        <div class="drow" v-if="cur.cancelReason"><span>取消原因</span><b>{{ cur.cancelReason }}</b></div>
        <el-button
          v-if="cur.status === 1 || cur.status === 2"
          type="primary"
          class="fullbtn"
          @click="$router.push(`/driver/trip/${cur.id}`)"
        >继续处理该行程</el-button>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Tickets } from '@element-plus/icons-vue'
import { orderApi } from '@/api'
import { fmtTime, money, orderStatusLabel } from '@/utils/format'

const tabs = [
  { label: '全部', value: '' },
  { label: '待接单', value: 0 },
  { label: '已接单', value: 1 },
  { label: '行程中', value: 2 },
  { label: '已完成', value: 3 }
]
const status = ref('')
const rows = ref([])
const page = ref(1)
const size = 10
const total = ref(0)
const loading = ref(false)
const hasMore = ref(false)
const drawer = ref(false)
const cur = ref({})

function pillOf(s) {
  return { 0: 'p-warn', 1: 'p-info', 2: 'p-info', 3: 'p-ok', 4: 'p-bad' }[s] || 'p-info'
}

async function fetchPage(reset) {
  loading.value = true
  try {
    const p = await orderApi.page({ page: page.value, size, status: status.value })
    const rec = p.records || []
    rows.value = reset ? rec : rows.value.concat(rec)
    total.value = p.total || 0
    hasMore.value = rows.value.length < total.value
  } finally {
    loading.value = false
  }
}

function pick(v) {
  status.value = v
  page.value = 1
  fetchPage(true)
}

function more() {
  page.value += 1
  fetchPage(false)
}

function open(o) {
  cur.value = o
  drawer.value = true
}

onMounted(() => fetchPage(true))
</script>

<style scoped>
.tabs { display: flex; gap: 8px; margin-bottom: 12px; overflow-x: auto; padding-bottom: 2px; }
.tabs span {
  flex: none; height: 30px; padding: 0 14px; border-radius: 15px; font-size: 12.5px;
  display: inline-flex; align-items: center; cursor: pointer; color: rgba(255, 255, 255, 0.55);
  background: rgba(255, 255, 255, 0.05); border: 1px solid transparent;
}
.tabs span.on { color: #fff; background: rgba(47, 107, 255, 0.24); border-color: rgba(47, 107, 255, 0.6); }
.item { cursor: pointer; }
.item:hover { border-color: rgba(47, 107, 255, 0.45); }
.tt { display: flex; align-items: center; margin-bottom: 8px; }
.no { font-size: 12px; color: rgba(255, 255, 255, 0.45); }
.tt .pill { margin-left: auto; }
.addr { font-size: 13px; line-height: 1.9; color: rgba(255, 255, 255, 0.82); }
.pt { display: inline-block; width: 7px; height: 7px; border-radius: 50%; margin-right: 6px; vertical-align: 1px; }
.pt.s { background: #4ade9e; }
.pt.e { background: #f5a524; }
.arrow { color: rgba(255, 255, 255, 0.3); margin: 0 4px; }
.foot { display: flex; align-items: center; margin-top: 8px; }
.foot .muted { font-size: 12px; }
.foot b { margin-left: auto; font-size: 15px; color: #4ade9e; }
.empty { text-align: center; padding: 40px 0; color: rgba(255, 255, 255, 0.35); }
.empty .el-icon { font-size: 26px; }
.empty p { font-size: 12.5px; margin: 8px 0 0; }
.more { text-align: center; margin-top: 6px; }
.drow {
  display: flex; justify-content: space-between; gap: 16px; padding: 11px 0;
  border-bottom: 1px dashed var(--c-border); font-size: 13px;
}
.drow > span { color: var(--c-text-3); flex: none; }
.drow > b { text-align: right; font-weight: 500; }
.drow .amt { color: var(--c-danger); font-size: 15px; }
.fullbtn { width: 100%; margin-top: 18px; }
</style>
