<template>
  <div class="dk share-page">
    <div class="wrap">
      <div class="brand">
        <div class="lg">代</div>
        <div>
          <b>安途代驾 · 行程共享</b>
          <div class="muted">你正在查看 {{ data.contactName || '家人' }} 的代驾行程</div>
        </div>
      </div>

      <template v-if="data.orderNo">
        <div class="panel">
          <div class="strow">
            <span class="pill" :class="pill">{{ data.statusName }}</span>
            <span class="no tnum">{{ data.orderNo }}</span>
          </div>
          <div class="route">
            <div class="ln"><span class="pt s"></span>{{ data.startAddress }}</div>
            <div class="bar"></div>
            <div class="ln"><span class="pt e"></span>{{ data.endAddress }}</div>
          </div>
        </div>

        <div class="panel">
          <h3><el-icon><User /></el-icon>司机信息</h3>
          <div class="kv"><span>司机</span><span>{{ data.driverName || '待接单' }}</span></div>
          <div class="kv"><span>联系电话</span><span class="tnum">{{ data.driverPhone || '—' }}</span></div>
          <div class="kv"><span>最后位置</span><span class="tnum">{{ data.lastLocation || '暂无上报' }}</span></div>
          <div class="kv"><span>链接有效期</span><span>至 {{ fmtTime(data.expireTime) }}</span></div>
        </div>

        <div class="panel">
          <h3><el-icon><Guide /></el-icon>行程轨迹</h3>
          <div class="mapbox">
            <svg viewBox="0 0 300 160" preserveAspectRatio="none">
              <g stroke="rgba(255,255,255,0.07)" stroke-width="1">
                <path v-for="n in 6" :key="'h' + n" :d="`M0 ${n * 26} H300`" />
                <path v-for="n in 8" :key="'v' + n" :d="`M${n * 37} 0 V160`" />
              </g>
              <polyline v-if="path" :points="path" fill="none" stroke="#2F6BFF" stroke-width="3" stroke-linecap="round" />
              <circle v-if="lastPt" :cx="lastPt.x" :cy="lastPt.y" r="5" fill="#4ade9e" />
            </svg>
          </div>
          <p class="muted tip">共 {{ (data.tracks || []).length }} 个轨迹点，系统每 30 秒采集一次位置，偏航超过 1 公里会自动告警。</p>
        </div>

        <div class="panel notice">
          <el-icon><Warning /></el-icon>
          <p>如发现行程异常，请立即拨打 400-812-8899 联系平台安全专员，或直接报警。</p>
        </div>
      </template>

      <div v-else class="panel err">
        <el-icon><CircleClose /></el-icon>
        <p>{{ err || '分享链接不存在或已失效' }}</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { User, Guide, Warning, CircleClose } from '@element-plus/icons-vue'
import { shareApi } from '@/api'
import { fmtTime } from '@/utils/format'

const route = useRoute()
const data = ref({})
const err = ref('')

const pill = computed(() => {
  const s = ['p-warn', 'p-info', 'p-info', 'p-ok', 'p-bad']
  return s[Number(data.value.status)] || 'p-info'
})

const projected = computed(() => {
  const list = (data.value.tracks || []).filter((t) => t.lng && t.lat)
  if (list.length < 2) return []
  const lngs = list.map((t) => Number(t.lng))
  const lats = list.map((t) => Number(t.lat))
  const minX = Math.min(...lngs), maxX = Math.max(...lngs)
  const minY = Math.min(...lats), maxY = Math.max(...lats)
  return list.map((t) => ({
    x: 18 + ((Number(t.lng) - minX) / (maxX - minX || 1)) * 264,
    y: 142 - ((Number(t.lat) - minY) / (maxY - minY || 1)) * 124
  }))
})
const path = computed(() => projected.value.map((p) => `${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(' '))
const lastPt = computed(() => (projected.value.length ? projected.value[projected.value.length - 1] : null))

onMounted(async () => {
  try {
    data.value = await shareApi.view(route.params.token)
  } catch (e) {
    err.value = e.message || ''
  }
})
</script>

<style scoped>
.share-page { min-height: 100vh; padding: 20px 0 40px; }
.wrap { max-width: 520px; margin: 0 auto; padding: 0 18px; }
.brand { display: flex; align-items: center; gap: 12px; margin-bottom: 16px; }
.brand .lg {
  width: 38px; height: 38px; border-radius: 13px; font-size: 15px; font-weight: 700;
  background: linear-gradient(135deg, #2f6bff, #5b8cff);
  display: flex; align-items: center; justify-content: center;
}
.brand b { font-size: 14.5px; display: block; margin-bottom: 3px; }
.brand .muted { font-size: 11.5px; }
.strow { display: flex; align-items: center; margin-bottom: 12px; }
.no { margin-left: auto; font-size: 12px; color: rgba(255, 255, 255, 0.4); }
.route .ln { font-size: 13.5px; line-height: 1.85; }
.pt { display: inline-block; width: 8px; height: 8px; border-radius: 50%; margin-right: 8px; vertical-align: 1px; }
.pt.s { background: #4ade9e; }
.pt.e { background: #f5a524; }
.bar { width: 1px; height: 15px; margin: 2px 0 2px 3.5px; border-left: 1px dashed rgba(255, 255, 255, 0.2); }
.mapbox { height: 170px; }
.tip { font-size: 11.5px; line-height: 1.7; margin: 10px 0 0; }
.notice { display: flex; gap: 10px; align-items: flex-start; background: rgba(245, 165, 36, 0.1); border-color: rgba(245, 165, 36, 0.3); }
.notice .el-icon { color: #fbbf5c; font-size: 17px; margin-top: 2px; flex: none; }
.notice p { margin: 0; font-size: 12.5px; line-height: 1.75; color: rgba(255, 255, 255, 0.72); }
.err { text-align: center; padding: 48px 20px; }
.err .el-icon { font-size: 34px; color: #ff8a8d; }
.err p { font-size: 13px; margin: 12px 0 0; color: rgba(255, 255, 255, 0.6); }
</style>
