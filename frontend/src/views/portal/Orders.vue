<template>
  <div>
    <div class="tabs">
      <span v-for="t in tabs" :key="t.value" :class="{ on: status === t.value }" @click="pick(t.value)">
        {{ t.label }}
      </span>
    </div>

    <div v-if="!rows.length" class="panel empty">
      <el-icon><Tickets /></el-icon>
      <p>还没有行程记录</p>
      <el-button type="primary" round size="small" @click="$router.push('/portal/home')">去叫代驾</el-button>
    </div>

    <div v-for="o in rows" :key="o.id" class="panel item" @click="$router.push(`/portal/trip/${o.id}`)">
      <div class="tt">
        <span class="pill" :class="pillOf(o.status)">{{ orderStatusLabel(o.status) }}</span>
        <span class="no tnum">{{ o.orderNo }}</span>
      </div>
      <div class="ln"><span class="pt s"></span>{{ o.startAddress }}</div>
      <div class="ln"><span class="pt e"></span>{{ o.endAddress }}</div>
      <div class="foot">
        <span class="muted">{{ fmtTime(o.createTime) }}</span>
        <b class="tnum">{{ money(o.amount) }}</b>
      </div>
    </div>

    <div class="more" v-if="hasMore">
      <el-button text :loading="loading" @click="more">加载更多</el-button>
    </div>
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
  { label: '进行中', value: 2 },
  { label: '已完成', value: 3 },
  { label: '已取消', value: 4 }
]
const status = ref('')
const rows = ref([])
const page = ref(1)
const total = ref(0)
const loading = ref(false)
const hasMore = ref(false)

function pillOf(s) {
  return { 0: 'p-warn', 1: 'p-info', 2: 'p-info', 3: 'p-ok', 4: 'p-bad' }[s] || 'p-info'
}

async function fetchPage(reset) {
  loading.value = true
  try {
    const p = await orderApi.page({ page: page.value, size: 10, status: status.value })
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

onMounted(() => fetchPage(true))
</script>

<style scoped>
.tabs { display: flex; gap: 8px; margin-bottom: 12px; overflow-x: auto; }
.tabs span {
  flex: none; height: 30px; padding: 0 14px; border-radius: 15px; font-size: 12.5px;
  display: inline-flex; align-items: center; cursor: pointer; color: rgba(255, 255, 255, 0.55);
  background: rgba(255, 255, 255, 0.05); border: 1px solid transparent;
}
.tabs span.on { color: #fff; background: rgba(47, 107, 255, 0.24); border-color: rgba(47, 107, 255, 0.6); }
.item { cursor: pointer; }
.item:hover { border-color: rgba(47, 107, 255, 0.45); }
.tt { display: flex; align-items: center; margin-bottom: 8px; }
.no { margin-left: auto; font-size: 12px; color: rgba(255, 255, 255, 0.4); }
.ln { font-size: 13px; line-height: 1.9; color: rgba(255, 255, 255, 0.82); }
.pt { display: inline-block; width: 7px; height: 7px; border-radius: 50%; margin-right: 6px; vertical-align: 1px; }
.pt.s { background: #4ade9e; }
.pt.e { background: #f5a524; }
.foot { display: flex; align-items: center; margin-top: 8px; }
.foot .muted { font-size: 12px; }
.foot b { margin-left: auto; font-size: 15px; color: #4ade9e; }
.empty { text-align: center; padding: 44px 0 32px; color: rgba(255, 255, 255, 0.35); }
.empty .el-icon { font-size: 26px; }
.empty p { font-size: 12.5px; margin: 8px 0 14px; }
.more { text-align: center; margin-top: 6px; }
</style>
