<template>
  <div v-if="d.id">
    <!-- 司机名片 -->
    <div class="panel profile">
      <img class="av" :src="d.avatar" alt="" />
      <div class="info">
        <div class="nm">
          {{ d.name }}
          <span class="pill" :class="bcPill">{{ bcText }}</span>
        </div>
        <div class="muted">工号 DR{{ String(d.id).padStart(4, '0') }} · 累计 {{ d.totalOrders || 0 }} 单</div>
        <div class="rate">
          <el-icon v-for="n in 5" :key="n" :class="{ on: n <= Math.round(Number(d.rating || 0)) }"><StarFilled /></el-icon>
          <em class="tnum">{{ d.rating }}</em>
        </div>
      </div>
    </div>

    <!-- 资质卡片 -->
    <div class="panel">
      <h3><el-icon><Postcard /></el-icon>资质证件</h3>
      <div class="kv"><span>驾驶证号</span><span class="tnum">{{ d.licenseNo }}</span></div>
      <div class="kv">
        <span>驾驶证有效期</span>
        <span class="tnum">
          {{ d.licenseExpire }}
          <em class="pill" :class="expirePill" v-if="licenseDaysLeft !== null">{{ licenseText }}</em>
        </span>
      </div>
      <div class="kv"><span>背景审查</span><span>{{ bcText }}</span></div>
      <div class="kv"><span>安全培训</span><span>{{ d.trainingPassed === 1 ? '已通过' : '未通过' }}</span></div>
      <div class="kv"><span>联系电话</span><span class="tnum">{{ d.phone }}</span></div>
      <div class="kv" v-if="d.auditRemark"><span>审核备注</span><span class="warn">{{ d.auditRemark }}</span></div>
    </div>

    <!-- 培训记录 -->
    <div class="panel">
      <h3><el-icon><Reading /></el-icon>培训与考核</h3>
      <div v-if="!trainings.length" class="empty-tip muted">暂无培训记录</div>
      <div v-for="t in trainings" :key="t.id" class="train">
        <div class="tl">
          <b>{{ t.course }}</b>
          <span class="muted">{{ t.trainDate }} · 学时 {{ t.hours }}h</span>
        </div>
        <div class="tr">
          <span class="score tnum">{{ t.score }}</span>
          <span class="pill" :class="t.passed === 1 ? 'p-ok' : 'p-bad'">{{ t.passed === 1 ? '合格' : '不合格' }}</span>
        </div>
      </div>
    </div>

    <!-- 合规提示 -->
    <div class="panel tips">
      <h3><el-icon><WarningFilled /></el-icon>合规提示</h3>
      <ul>
        <li>背景审查未通过的账号无法开启听单，请联系调度台提交补充材料。</li>
        <li>驾驶证到期前 30 天会推送年审提醒，逾期未提交将自动停止派单。</li>
        <li>安全培训每季度一次，不合格需重新考核通过后才能继续接单。</li>
      </ul>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Postcard, Reading, StarFilled, WarningFilled } from '@element-plus/icons-vue'
import { driverApi } from '@/api'

const d = ref({})
const trainings = ref([])
const licenseDaysLeft = ref(null)

const bcText = computed(() => ['未审核', '审核通过', '审核驳回'][Number(d.value.backgroundCheck)] || '未审核')
const bcPill = computed(() => ({ 0: 'p-warn', 1: 'p-ok', 2: 'p-bad' }[Number(d.value.backgroundCheck)] || 'p-warn'))
const expirePill = computed(() => {
  const n = licenseDaysLeft.value
  if (n === null) return 'p-info'
  return n < 0 ? 'p-bad' : n <= 30 ? 'p-warn' : 'p-ok'
})
const licenseText = computed(() => {
  const n = licenseDaysLeft.value
  if (n === null) return '—'
  if (n < 0) return `已过期 ${-n} 天`
  if (n <= 30) return `还有 ${n} 天到期`
  return `剩余 ${n} 天`
})

onMounted(async () => {
  const r = await driverApi.me()
  d.value = r.driver || {}
  trainings.value = r.trainings || []
  licenseDaysLeft.value = r.licenseDaysLeft === undefined ? null : r.licenseDaysLeft
})
</script>

<style scoped>
.profile { display: flex; gap: 14px; align-items: center; }
.av { width: 62px; height: 62px; border-radius: 20px; object-fit: cover; border: 2px solid rgba(255, 255, 255, 0.12); }
.info { flex: 1; }
.nm { font-size: 17px; font-weight: 700; display: flex; align-items: center; gap: 8px; margin-bottom: 4px; }
.rate { display: flex; align-items: center; gap: 2px; margin-top: 6px; color: rgba(255, 255, 255, 0.22); }
.rate .on { color: #f5a524; }
.rate em { font-style: normal; margin-left: 6px; font-size: 12.5px; color: rgba(255, 255, 255, 0.6); }
.kv .pill { margin-left: 6px; }
.warn { color: #fbbf5c; }
.train {
  display: flex; align-items: center; padding: 11px 0;
  border-bottom: 1px dashed rgba(255, 255, 255, 0.08);
}
.train:last-child { border-bottom: none; }
.tl { display: flex; flex-direction: column; gap: 3px; }
.tl b { font-size: 13.5px; font-weight: 500; }
.tl .muted { font-size: 12px; }
.tr { margin-left: auto; display: flex; align-items: center; gap: 10px; }
.score { font-size: 17px; font-weight: 700; color: #7cc4ff; }
.empty-tip { padding: 20px 0; text-align: center; font-size: 12.5px; }
.tips ul { margin: 0; padding-left: 18px; }
.tips li { font-size: 12.5px; line-height: 1.85; color: rgba(255, 255, 255, 0.6); }
</style>
