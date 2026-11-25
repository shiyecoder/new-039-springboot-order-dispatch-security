<template>
  <div>
    <!-- 今日概况 -->
    <div class="panel">
      <div class="rowhead">
        <div>
          <div class="muted">今日收入</div>
          <div class="big tnum">{{ money(sum.todayAmount) }}</div>
        </div>
        <div class="sw">
          <span class="muted">{{ online ? '听单中' : '已暂停' }}</span>
          <el-switch v-model="online" :loading="switching" @change="toggleOnline" />
        </div>
      </div>
      <div class="mini3">
        <div>
          <b class="tnum">{{ sum.todayOrders || 0 }}</b>
          <span class="muted">今日接单</span>
        </div>
        <div>
          <b class="tnum">{{ sum.monthAmount ? money(sum.monthAmount).replace('¥ ', '') : '0.00' }}</b>
          <span class="muted">本月收入</span>
        </div>
        <div>
          <b class="tnum">{{ driver.rating || '5.00' }}</b>
          <span class="muted">服务评分</span>
        </div>
      </div>
    </div>

    <!-- 进行中 -->
    <div v-if="active.length" class="panel">
      <h3><i class="dotp live"></i>进行中的行程</h3>
      <div v-for="o in active" :key="o.id" class="trip" @click="goTrip(o.id)">
        <div class="tt">
          <b>{{ orderStatusLabel(o.status) }}</b>
          <span class="no tnum">{{ o.orderNo }}</span>
        </div>
        <div class="addr">
          <span class="pt s"></span>{{ o.startAddress }}
          <span class="arrow">→</span>
          <span class="pt e"></span>{{ o.endAddress }}
        </div>
        <div class="foot">
          <span class="muted">{{ o.carType }} · {{ o.distance }} km</span>
          <span class="go">去处理 <el-icon><ArrowRight /></el-icon></span>
        </div>
      </div>
    </div>

    <!-- 附近新订单 -->
    <div class="panel">
      <h3>
        附近的新订单
        <span class="muted count" v-if="list.length">{{ list.length }} 单</span>
        <el-icon class="ref" @click="load"><Refresh /></el-icon>
      </h3>
      <div v-if="!list.length" class="empty">
        <el-icon><Bell /></el-icon>
        <p>{{ online ? '正在为你寻找附近的订单…' : '已暂停听单，开启后才会收到新订单' }}</p>
      </div>
      <div v-for="o in list" :key="o.id" class="order">
        <div class="tt">
          <span class="no tnum">{{ o.orderNo }}</span>
          <span class="amt tnum">{{ money(o.amount) }}</span>
        </div>
        <div class="addr">
          <span class="pt s"></span>{{ o.startAddress }}
          <span class="arrow">→</span>
          <span class="pt e"></span>{{ o.endAddress }}
        </div>
        <div class="foot">
          <span class="muted">
            {{ o.carType }} · {{ o.distance }} km · {{ o.duration }} 分钟
            <em v-if="o.customerName"> · {{ o.customerName }}</em>
          </span>
          <el-button size="small" type="primary" round :loading="accepting === o.id" @click="accept(o)">接单</el-button>
        </div>
      </div>
    </div>

    <!-- 安全提醒 -->
    <div class="panel tips">
      <h3><el-icon><Warning /></el-icon>安全作业提醒</h3>
      <ul>
        <li>接到订单后请先核对客户手机尾号，再请客户出示 4 位身份码。</li>
        <li>行程中保持每 30 秒上报一次定位，偏航超过 1 公里会自动触发安全事件。</li>
        <li>停车等候超过 10 分钟未移动，系统会向调度台推送异常停留提醒。</li>
      </ul>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowRight, Refresh, Bell, Warning } from '@element-plus/icons-vue'
import { driverApi, orderApi, statApi } from '@/api'
import { money, orderStatusLabel } from '@/utils/format'

const router = useRouter()
const driver = ref({})
const sum = ref({})
const list = ref([])
const active = ref([])
const online = ref(false)
const switching = ref(false)
const accepting = ref(0)
let timer = null

async function load() {
  try {
    const me = await driverApi.me()
    driver.value = me.driver || {}
    online.value = driver.value.online === 1
  } catch (e) {
    /* 档案异常时保持默认 */
  }
  try {
    sum.value = (await statApi.driverIncome(7)).summary || {}
  } catch (e) {
    sum.value = {}
  }
  try {
    active.value = await orderApi.driverActive()
  } catch (e) {
    active.value = []
  }
  try {
    list.value = await orderApi.pending(6)
  } catch (e) {
    list.value = []
  }
}

async function toggleOnline(v) {
  switching.value = true
  try {
    await driverApi.setOnline(driver.value.id, { online: v })
    ElMessage.success(v ? '已开启听单，新订单会实时推送' : '已暂停听单')
    if (v) load()
  } catch (e) {
    online.value = !v
  } finally {
    switching.value = false
  }
}

async function accept(o) {
  accepting.value = o.id
  try {
    await orderApi.accept(o.id)
    ElMessage.success('接单成功，请前往客户上车点')
    router.push(`/driver/trip/${o.id}`)
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    accepting.value = 0
  }
}

function goTrip(id) {
  router.push(`/driver/trip/${id}`)
}

onMounted(() => {
  load()
  timer = setInterval(load, 20000)
})
onBeforeUnmount(() => timer && clearInterval(timer))
</script>

<style scoped>
.rowhead { display: flex; align-items: flex-start; }
.sw { margin-left: auto; display: flex; align-items: center; gap: 8px; }
.mini3 { display: grid; grid-template-columns: repeat(3, 1fr); margin-top: 14px; gap: 8px; }
.mini3 > div {
  background: rgba(255, 255, 255, 0.04); border-radius: 12px; padding: 10px 12px;
  display: flex; flex-direction: column; gap: 3px;
}
.mini3 b { font-size: 17px; font-weight: 700; }
.live { color: #4ade9e; box-shadow: 0 0 0 4px rgba(74, 222, 158, 0.16); }
.count { margin-left: 6px; font-weight: 400; }
.ref { margin-left: auto; cursor: pointer; color: rgba(255, 255, 255, 0.45); font-size: 15px; }
.trip, .order {
  border: 1px solid var(--c-night-line); border-radius: 14px; padding: 12px 14px; margin-bottom: 10px;
  background: rgba(255, 255, 255, 0.03);
}
.trip { cursor: pointer; }
.trip:hover { border-color: rgba(47, 107, 255, 0.5); }
.tt { display: flex; align-items: center; margin-bottom: 8px; }
.tt b { font-size: 13.5px; }
.no { font-size: 12px; color: rgba(255, 255, 255, 0.4); margin-left: auto; }
.amt { font-size: 17px; font-weight: 700; color: #4ade9e; margin-left: auto; }
.addr { font-size: 13px; line-height: 1.9; color: rgba(255, 255, 255, 0.82); }
.pt { display: inline-block; width: 7px; height: 7px; border-radius: 50%; margin-right: 6px; vertical-align: 1px; }
.pt.s { background: #4ade9e; }
.pt.e { background: #f5a524; }
.arrow { color: rgba(255, 255, 255, 0.3); margin: 0 4px; }
.foot { display: flex; align-items: center; margin-top: 8px; }
.foot .muted { font-size: 12px; }
.foot .go { margin-left: auto; font-size: 12.5px; color: var(--c-primary); display: flex; align-items: center; gap: 2px; }
.foot .el-button { margin-left: auto; }
.empty { text-align: center; padding: 22px 0 10px; color: rgba(255, 255, 255, 0.35); }
.empty .el-icon { font-size: 26px; }
.empty p { font-size: 12.5px; margin: 8px 0 0; }
.tips ul { margin: 0; padding-left: 18px; }
.tips li { font-size: 12.5px; line-height: 1.85; color: rgba(255, 255, 255, 0.6); }
</style>
