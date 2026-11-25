<template>
  <div class="dash">
    <div class="grid g4">
      <div class="card stat">
        <div class="lb">今日订单</div>
        <div class="vl tnum">{{ ov.todayOrders ?? 0 }}</div>
        <div class="dt" :class="{ down: delta < 0 }">较昨日 {{ delta >= 0 ? '+' : '' }}{{ delta }} 单</div>
      </div>
      <div class="card stat i">
        <div class="lb">在线司机</div>
        <div class="vl tnum">{{ ov.onlineDrivers ?? 0 }}</div>
        <div class="dt">在册 {{ ov.pendingAudit != null ? '司机 ' + (ov.pendingAudit + 0) + ' 人待审' : '—' }}</div>
      </div>
      <div class="card stat w">
        <div class="lb">待派单</div>
        <div class="vl tnum">{{ ov.pendingOrders ?? 0 }}</div>
        <div class="dt down">需在 8 分钟内派单</div>
      </div>
      <div class="card stat d">
        <div class="lb">未处理安全事件</div>
        <div class="vl tnum">{{ ov.pendingEvents ?? 0 }}</div>
        <div class="dt down">平均处理 {{ ov.efficiency?.avgMinutes ?? 0 }} 分钟</div>
      </div>
    </div>

    <div class="row-2">
      <div class="card chart-card">
        <div class="card-title">近 14 天订单与安全事件<span class="more">实时</span></div>
        <EChart :option="trendOpt" :height="196" />
      </div>
      <div class="card chart-card">
        <div class="card-title">订单状态分布</div>
        <EChart :option="statusOpt" :height="196" />
      </div>
    </div>

    <div class="row-3">
      <div class="card chart-card">
        <div class="card-title">夜间时段订单（近 7 天）</div>
        <EChart :option="hourOpt" :height="168" />
      </div>
      <div class="card chart-card">
        <div class="card-title">司机合规状态</div>
        <EChart :option="complianceOpt" :height="168" />
      </div>
      <div class="card chart-card">
        <div class="card-title">接单量 Top 5 司机</div>
        <EChart :option="topOpt" :height="168" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import EChart from '@/components/EChart.vue'
import { statApi } from '@/api'

const ov = ref({})
const trend = ref([])
const statusRows = ref([])
const eventRows = ref([])
const hourly = ref([])
const compliance = ref([])
const top = ref([])
const efficiency = ref({})

const delta = computed(() => Number(ov.value.todayOrders || 0) - Number(ov.value.yesterdayOrders || 0))

const trendOpt = computed(() => ({
  grid: { left: 38, right: 12, top: 28, bottom: 24 },
  tooltip: { trigger: 'axis' },
  legend: { right: 0, top: 0, itemWidth: 10, itemHeight: 6, textStyle: { fontSize: 11, color: '#8A94A6' } },
  xAxis: {
    type: 'category',
    data: trend.value.map((r) => r.label),
    axisLine: { lineStyle: { color: '#E3E7ED' } },
    axisLabel: { fontSize: 10, color: '#8A94A6' },
    axisTick: { show: false }
  },
  yAxis: {
    type: 'value',
    splitLine: { lineStyle: { color: '#EDF1F7' } },
    axisLabel: { fontSize: 10, color: '#8A94A6' }
  },
  series: [
    {
      name: '订单量', type: 'line', smooth: true, symbol: 'none',
      data: trend.value.map((r) => r.orders),
      lineStyle: { width: 2.4, color: '#2F6BFF' },
      areaStyle: { color: 'rgba(47,107,255,.10)' }
    },
    {
      name: '安全事件', type: 'line', smooth: true, symbol: 'none',
      data: trend.value.map((r) => r.events),
      lineStyle: { width: 2, color: '#E5484D' }
    }
  ]
}))

function donut(rows, colors, nameKey = 'name') {
  return {
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 11, color: '#8A94A6' } },
    series: [{
      type: 'pie', radius: ['46%', '68%'], center: ['50%', '44%'], avoidLabelOverlap: true,
      label: { show: false }, labelLine: { show: false },
      data: rows.map((r, i) => ({ name: r[nameKey], value: r.cnt, itemStyle: { color: colors[i % colors.length] } }))
    }]
  }
}

const statusOpt = computed(() => donut(statusRows.value, ['#F5A524', '#3AA0FF', '#2F6BFF', '#17B26A', '#8A94A6']))
const eventOpt = computed(() => donut(eventRows.value, ['#F5A524', '#2F6BFF', '#E5484D', '#8A94A6']))
const complianceOpt = computed(() => donut(
  compliance.value.map((r) => ({ name: ['待审核', '审核通过', '审核驳回'][r.bc] || '其他', cnt: r.cnt })),
  ['#F5A524', '#17B26A', '#E5484D']
))

const hourOpt = computed(() => ({
  grid: { left: 34, right: 8, top: 14, bottom: 22 },
  tooltip: { trigger: 'axis' },
  xAxis: {
    type: 'category',
    data: hourly.value.map((r) => r.hour + '时'),
    axisLabel: { fontSize: 10, color: '#8A94A6' }, axisTick: { show: false },
    axisLine: { lineStyle: { color: '#E3E7ED' } }
  },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#EDF1F7' } }, axisLabel: { fontSize: 10, color: '#8A94A6' } },
  series: [{
    type: 'bar', data: hourly.value.map((r) => r.cnt), barWidth: '52%',
    itemStyle: { borderRadius: [5, 5, 0, 0], color: '#2F6BFF' }
  }]
}))

const topOpt = computed(() => ({
  grid: { left: 52, right: 24, top: 10, bottom: 10 },
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'value', splitLine: { lineStyle: { color: '#EDF1F7' } }, axisLabel: { fontSize: 10, color: '#8A94A6' } },
  yAxis: {
    type: 'category', inverse: true,
    data: top.value.map((r) => r.name),
    axisLabel: { fontSize: 11, color: '#4A5568' }, axisTick: { show: false }, axisLine: { show: false }
  },
  series: [{
    type: 'bar', data: top.value.map((r) => r.orders), barWidth: 12,
    itemStyle: { borderRadius: [0, 6, 6, 0], color: '#5B8CFF' },
    label: { show: true, position: 'right', fontSize: 10, color: '#8A94A6' }
  }]
}))

onMounted(async () => {
  const d = await statApi.dashboard()
  ov.value = d.overview || {}
  efficiency.value = d.efficiency || {}
  ov.value.efficiency = d.efficiency
  trend.value = d.trend || []
  statusRows.value = d.orderStatus || []
  eventRows.value = d.eventType || []
  hourly.value = d.hourly || []
  compliance.value = d.compliance || []
  top.value = d.topDrivers || []
})
</script>

<style scoped>
/* 看板整页控制在一屏内：高度写死为视口减去顶栏与内边距，内部不再滚动 */
.dash { height: calc(100vh - 96px); overflow: hidden; display: flex; flex-direction: column; gap: 16px; }
.row-2 { display: grid; grid-template-columns: 2fr 1fr; gap: 16px; flex: 1; min-height: 0; }
.row-3 { display: grid; grid-template-columns: 1fr 1fr 1fr; gap: 16px; flex: 1; min-height: 0; }
.chart-card { padding: 16px 18px; display: flex; flex-direction: column; min-height: 0; }
.chart-card .card-title { margin-bottom: 8px; font-size: 14px; }
.dash .card { box-shadow: var(--sh1); }
</style>
