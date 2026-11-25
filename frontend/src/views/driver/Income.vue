<template>
  <div>
    <div class="panel">
      <div class="rowhead">
        <div>
          <div class="muted">近 {{ days }} 天收入</div>
          <div class="big tnum">{{ money(rangeAmount) }}</div>
        </div>
        <div class="seg">
          <span v-for="d in [7, 14, 30]" :key="d" :class="{ on: days === d }" @click="pick(d)">{{ d }}天</span>
        </div>
      </div>
      <div class="mini3">
        <div><b class="tnum">{{ sum.totalOrders || 0 }}</b><span class="muted">累计完成单</span></div>
        <div><b class="tnum">{{ money(sum.monthAmount).replace('¥ ', '') }}</b><span class="muted">本月收入</span></div>
        <div><b class="tnum">{{ avgPerOrder }}</b><span class="muted">单均收入</span></div>
      </div>
    </div>

    <div class="panel">
      <h3>每日收入趋势</h3>
      <EChart v-if="daily.length" :option="barOption" :height="200" />
      <div v-else class="empty-tip muted">所选区间内还没有已完成的订单</div>
    </div>

    <div class="panel">
      <h3>明细</h3>
      <div v-for="d in dailyDesc" :key="d.label" class="kv">
        <span>{{ d.label }}</span>
        <span class="tnum">
          <em class="muted">{{ d.orders }} 单</em>
          {{ money(d.amount) }}
        </span>
      </div>
      <div v-if="!daily.length" class="empty-tip muted">暂无明细</div>
    </div>

    <div class="panel tips">
      <h3><el-icon><InfoFilled /></el-icon>结算说明</h3>
      <ul>
        <li>订单完成后金额计入当日收入，平台服务费按 12% 从结算额中扣除。</li>
        <li>每日 10:00 前自动结算至绑定的银行卡，遇节假日顺延。</li>
        <li>若客户对费用有异议，可在评价页发起申诉，申诉期间金额暂缓结算。</li>
      </ul>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { InfoFilled } from '@element-plus/icons-vue'
import EChart from '@/components/EChart.vue'
import { statApi } from '@/api'
import { money } from '@/utils/format'

const days = ref(7)
const sum = ref({})
const daily = ref([])

const rangeAmount = computed(() => daily.value.reduce((a, b) => a + Number(b.amount || 0), 0))
const avgPerOrder = computed(() => {
  const orders = daily.value.reduce((a, b) => a + Number(b.orders || 0), 0)
  return orders ? money(rangeAmount.value / orders).replace('¥ ', '') : '0.00'
})
const dailyDesc = computed(() => [...daily.value].reverse())

const barOption = computed(() => ({
  grid: { left: 8, right: 8, top: 18, bottom: 6, containLabel: true },
  xAxis: {
    type: 'category',
    data: daily.value.map((d) => d.label),
    axisLine: { lineStyle: { color: 'rgba(255,255,255,0.14)' } },
    axisLabel: { color: 'rgba(255,255,255,0.45)', fontSize: 11 },
    axisTick: { show: false }
  },
  yAxis: {
    type: 'value',
    splitLine: { lineStyle: { color: 'rgba(255,255,255,0.07)' } },
    axisLabel: { color: 'rgba(255,255,255,0.45)', fontSize: 11 }
  },
  tooltip: {
    trigger: 'axis',
    backgroundColor: 'rgba(28,39,64,0.96)',
    borderColor: 'rgba(255,255,255,0.12)',
    textStyle: { color: '#eaeef7', fontSize: 12 },
    valueFormatter: (v) => '¥ ' + Number(v).toFixed(2)
  },
  series: [
    {
      type: 'bar',
      barWidth: 14,
      data: daily.value.map((d) => Number(d.amount || 0)),
      itemStyle: {
        borderRadius: [7, 7, 0, 0],
        color: {
          type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [
            { offset: 0, color: '#5B8CFF' },
            { offset: 1, color: 'rgba(47,107,255,0.28)' }
          ]
        }
      }
    }
  ]
}))

async function load() {
  const r = await statApi.driverIncome(days.value)
  sum.value = r.summary || {}
  daily.value = r.daily || []
}

function pick(d) {
  days.value = d
  load()
}

onMounted(load)
</script>

<style scoped>
.rowhead { display: flex; align-items: flex-start; }
.seg { margin-left: auto; display: flex; background: rgba(255, 255, 255, 0.06); border-radius: 11px; padding: 3px; }
.seg span {
  font-size: 12px; padding: 5px 11px; border-radius: 9px; cursor: pointer;
  color: rgba(255, 255, 255, 0.5);
}
.seg span.on { background: rgba(47, 107, 255, 0.85); color: #fff; }
.mini3 { display: grid; grid-template-columns: repeat(3, 1fr); margin-top: 14px; gap: 8px; }
.mini3 > div {
  background: rgba(255, 255, 255, 0.04); border-radius: 12px; padding: 10px 12px;
  display: flex; flex-direction: column; gap: 3px;
}
.mini3 b { font-size: 16px; font-weight: 700; }
.kv em { font-style: normal; margin-right: 8px; font-size: 12px; }
.empty-tip { padding: 26px 0; text-align: center; font-size: 12.5px; }
.tips ul { margin: 0; padding-left: 18px; }
.tips li { font-size: 12.5px; line-height: 1.85; color: rgba(255, 255, 255, 0.6); }
</style>
