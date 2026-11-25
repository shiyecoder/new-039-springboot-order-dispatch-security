<template>
  <div>
    <!-- 英雄区 -->
    <div class="hero">
      <div class="hg"></div>
      <img class="bg" :src="'/uploads/seed/scene/01.jpg'" alt="" />
      <div class="hc">
        <h1>安全代驾 · 到家无忧</h1>
        <p>持证司机 30 秒响应，全程轨迹共享给家人</p>
        <div class="badges">
          <span><el-icon><CircleCheck /></el-icon>背景审查</span>
          <span><el-icon><CircleCheck /></el-icon>行程分享</span>
          <span><el-icon><CircleCheck /></el-icon>偏航告警</span>
        </div>
      </div>
    </div>

    <!-- 叫车表单 -->
    <div class="panel form">
      <h3><el-icon><Location /></el-icon>填写行程</h3>
      <div class="addrbox">
        <span class="pt s"></span>
        <el-select v-model="form.startAddress" placeholder="请选择上车点" filterable allow-create class="sel">
          <el-option v-for="a in places" :key="a" :label="a" :value="a" />
        </el-select>
        <span class="pt e"></span>
        <el-select v-model="form.endAddress" placeholder="请选择目的地" filterable allow-create class="sel">
          <el-option v-for="a in places" :key="a" :label="a" :value="a" />
        </el-select>
      </div>

      <div class="cars">
        <div
          v-for="c in cars"
          :key="c.name"
          class="car"
          :class="{ on: form.carType === c.name }"
          @click="form.carType = c.name"
        >
          <img :src="c.img" alt="" />
          <div class="cn">{{ c.name }}</div>
          <div class="cp">{{ money(c.base).replace('.00', '') }} 起</div>
        </div>
      </div>

      <div class="km">
        <div>
          <span class="muted">预估里程</span>
          <b class="tnum">{{ form.distance }} km</b>
        </div>
        <el-slider v-model="form.distance" :min="2" :max="30" :step="1" :show-tooltip="false" />
      </div>
      <div class="km">
        <div>
          <span class="muted">预估时长</span>
          <b class="tnum">{{ form.duration }} 分钟</b>
        </div>
        <el-slider v-model="form.duration" :min="10" :max="90" :step="5" :show-tooltip="false" />
      </div>

      <div class="est">
        <span class="muted">预估费用</span>
        <b class="tnum">{{ money(est) }}</b>
      </div>
      <button class="cta" :disabled="submitting" @click="submit">
        <el-icon><Van /></el-icon>{{ submitting ? '正在呼叫司机…' : '立即叫代驾' }}
      </button>
      <p class="muted note">费用按「起步价 + 2.8 元/公里 + 0.6 元/分钟」计算，22:00–06:00 夜间加收 20%</p>
    </div>

    <!-- 三步 -->
    <div class="panel">
      <h3>三步叫到代驾</h3>
      <div class="steps3">
        <div><i>1</i><b>选择车型</b><span class="muted">按车辆尺寸匹配起步价</span></div>
        <div><i>2</i><b>核对身份码</b><span class="muted">司机到场出示 4 位码</span></div>
        <div><i>3</i><b>行程共享</b><span class="muted">一键同步紧急联系人</span></div>
      </div>
    </div>

    <!-- 进行中的行程 -->
    <div class="panel" v-if="active">
      <h3><i class="dotp live"></i>进行中的行程</h3>
      <div class="act" @click="$router.push(`/portal/trip/${active.id}`)">
        <div class="tt">
          <b>{{ orderStatusLabel(active.status) }}</b>
          <span class="no tnum">{{ active.orderNo }}</span>
        </div>
        <div class="ln"><span class="pt s"></span>{{ active.startAddress }}</div>
        <div class="ln"><span class="pt e"></span>{{ active.endAddress }}</div>
        <div class="more">查看行程详情 <el-icon><ArrowRight /></el-icon></div>
      </div>
    </div>

    <!-- 安全承诺 -->
    <div class="panel">
      <h3><el-icon><Lock /></el-icon>安全承诺</h3>
      <ul class="promise">
        <li><b>实名持证</b>所有司机均通过驾驶证与背景双向审查，证件到期前 30 天自动提醒年审。</li>
        <li><b>全程留痕</b>行程中每 30 秒上报一次定位，偏航超过 1 公里立即推送调度台与紧急联系人。</li>
        <li><b>异常拦截</b>车辆异常停留超过 10 分钟，系统自动生成安全事件并派专员回访。</li>
        <li><b>价格透明</b>下单即锁定预估价，行程结束按实际里程与时长重新核算，多退少补。</li>
      </ul>
    </div>

    <!-- 下单结果 -->
    <el-dialog v-model="result.show" title="正在为你呼叫司机" width="420px" align-center>
      <div class="res">
        <div class="spin"><el-icon><Loading /></el-icon></div>
        <p class="muted">订单已创建，已向附近 {{ nearCount }} 位司机推送</p>
        <div class="rcode">
          <span class="muted">上车身份码</span>
          <b class="tnum">{{ result.verifyCode }}</b>
        </div>
        <div class="rline"><span>订单号</span><b class="tnum">{{ result.orderNo }}</b></div>
        <div class="rline"><span>预估费用</span><b class="tnum">{{ money(result.amount) }}</b></div>
        <div class="rcand" v-if="result.candidate">
          <img :src="result.candidate.avatar" alt="" />
          <div>
            <b>{{ result.candidate.name }}</b>
            <span class="muted">评分 {{ result.candidate.rating }} · 距你 {{ result.candidate.distanceKm }} km</span>
          </div>
        </div>
        <el-button type="primary" class="fullbtn" @click="goTrip">查看行程</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Location, Van, CircleCheck, ArrowRight, Lock, Loading } from '@element-plus/icons-vue'
import { orderApi } from '@/api'
import { money, orderStatusLabel } from '@/utils/format'

const router = useRouter()
const places = [
  '西湖文化广场', '杭州东站 P2 停车场', '湖滨银泰 in77', '钱江新城来福士',
  '滨江网易大厦', '未来科技城海创园', '拱墅大悦城', '萧山机场 T4 出发层'
]
const cars = [
  { name: '小型轿车', base: 18, img: '/uploads/seed/vehicle/01.jpg' },
  { name: '中型SUV', base: 22, img: '/uploads/seed/vehicle/02.jpg' },
  { name: '商务MPV', base: 28, img: '/uploads/seed/vehicle/03.jpg' },
  { name: '豪华轿车', base: 32, img: '/uploads/seed/vehicle/04.jpg' }
]
const form = ref({ startAddress: '', endAddress: '西湖文化广场', carType: '小型轿车', distance: 6, duration: 20 })
const submitting = ref(false)
const result = ref({ show: false, orderNo: '', verifyCode: '', amount: 0, candidate: null, id: 0 })
const nearCount = ref(0)
const active = ref(null)

const est = computed(() => {
  const c = cars.find((x) => x.name === form.value.carType) || cars[0]
  const h = new Date().getHours()
  const night = h >= 22 || h < 6 ? 1.2 : 1
  return (c.base + form.value.distance * 2.8 + form.value.duration * 0.6) * night
})

async function submit() {
  if (!form.value.startAddress) {
    ElMessage.warning('请选择上车点')
    return
  }
  if (form.value.startAddress === form.value.endAddress) {
    ElMessage.warning('起点与终点不能相同')
    return
  }
  submitting.value = true
  try {
    const r = await orderApi.create({
      startAddress: form.value.startAddress,
      endAddress: form.value.endAddress,
      carType: form.value.carType,
      distance: form.value.distance,
      duration: form.value.duration
    })
    result.value = { show: true, ...r, id: r.id }
    nearCount.value = r.candidate ? 1 : 0
    active.value = { id: r.id, orderNo: r.orderNo, status: 0, startAddress: form.value.startAddress, endAddress: form.value.endAddress }
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    submitting.value = false
  }
}

function goTrip() {
  result.value.show = false
  router.push(`/portal/trip/${result.value.id}`)
}

onMounted(async () => {
  try {
    const p = await orderApi.page({ page: 1, size: 5 })
    active.value = (p.records || []).find((o) => o.status === 0 || o.status === 1 || o.status === 2) || null
  } catch (e) {
    active.value = null
  }
})
</script>

<style scoped>
.hero { position: relative; height: 176px; border-radius: 20px; overflow: hidden; margin-bottom: 14px; }
.hero .bg { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; }
.hero .hg {
  position: absolute; inset: 0; z-index: 1;
  background: linear-gradient(120deg, rgba(19, 27, 46, 0.94) 12%, rgba(19, 27, 46, 0.62) 58%, rgba(47, 107, 255, 0.34) 100%);
}
.hc { position: relative; z-index: 2; padding: 26px 22px; }
.hc h1 { font-size: 22px; font-weight: 700; margin: 0 0 8px; letter-spacing: 0.5px; }
.hc p { font-size: 12.5px; color: rgba(255, 255, 255, 0.62); margin: 0 0 16px; }
.badges { display: flex; gap: 10px; flex-wrap: wrap; }
.badges span {
  display: inline-flex; align-items: center; gap: 4px; font-size: 11.5px;
  height: 24px; padding: 0 10px; border-radius: 12px;
  background: rgba(255, 255, 255, 0.1); color: rgba(255, 255, 255, 0.82);
}
.addrbox { position: relative; padding-left: 18px; margin-bottom: 14px; }
.addrbox .pt { position: absolute; left: 2px; }
.addrbox .pt.s { top: 15px; }
.addrbox .pt.e { top: 57px; }
.pt { display: inline-block; width: 8px; height: 8px; border-radius: 50%; }
.pt.s { background: #4ade9e; }
.pt.e { background: #f5a524; }
.sel { width: 100%; }
.sel + .sel { margin-top: 8px; }
.cars { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; margin-bottom: 14px; }
.car {
  border: 1px solid var(--c-night-line); border-radius: 12px; padding: 6px; text-align: center;
  cursor: pointer; transition: 0.15s;
}
.car.on { border-color: var(--c-primary); background: rgba(47, 107, 255, 0.14); }
.car img { width: 100%; height: 42px; object-fit: cover; border-radius: 8px; }
.car .cn { font-size: 11.5px; margin-top: 5px; color: rgba(255, 255, 255, 0.82); }
.car .cp { font-size: 11px; color: rgba(255, 255, 255, 0.45); }
.km { display: flex; align-items: center; gap: 14px; margin-bottom: 6px; }
.km > div { flex: none; display: flex; flex-direction: column; gap: 2px; width: 76px; }
.km b { font-size: 14px; }
.km .el-slider { flex: 1; }
.est {
  display: flex; align-items: center; justify-content: space-between;
  margin: 12px 0 12px; padding-top: 12px; border-top: 1px dashed rgba(255, 255, 255, 0.1);
}
.est b { font-size: 24px; font-weight: 700; color: #4ade9e; }
.note { font-size: 11.5px; line-height: 1.7; margin: 10px 0 0; text-align: center; }
.steps3 { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
.steps3 > div { display: flex; flex-direction: column; gap: 4px; }
.steps3 i {
  font-style: normal; width: 22px; height: 22px; border-radius: 11px; font-size: 12px;
  display: flex; align-items: center; justify-content: center; font-weight: 700;
  background: rgba(47, 107, 255, 0.2); color: #7cc4ff;
}
.steps3 b { font-size: 13px; font-weight: 600; }
.steps3 .muted { font-size: 11.5px; line-height: 1.6; }
.act { cursor: pointer; }
.act .tt { display: flex; align-items: center; margin-bottom: 8px; }
.act .tt b { font-size: 13.5px; }
.act .no { margin-left: auto; font-size: 12px; color: rgba(255, 255, 255, 0.4); }
.act .ln { font-size: 13px; line-height: 1.9; }
.act .more {
  margin-top: 8px; font-size: 12.5px; color: var(--c-primary);
  display: flex; align-items: center; gap: 2px;
}
.live { color: #4ade9e; box-shadow: 0 0 0 4px rgba(74, 222, 158, 0.16); }
.promise { margin: 0; padding: 0; list-style: none; }
.promise li {
  font-size: 12.5px; line-height: 1.8; color: rgba(255, 255, 255, 0.62);
  padding: 7px 0; border-bottom: 1px dashed rgba(255, 255, 255, 0.07);
}
.promise li:last-child { border-bottom: none; }
.promise b { color: #eaeef7; margin-right: 6px; }
.res { text-align: center; }
.spin { font-size: 30px; color: var(--c-primary); animation: sp 1.4s linear infinite; }
@keyframes sp { to { transform: rotate(360deg); } }
.rcode {
  margin: 14px 0; padding: 14px; border-radius: 14px; background: var(--c-primary-soft);
  display: flex; flex-direction: column; gap: 4px;
}
.rcode b { font-size: 30px; letter-spacing: 8px; color: var(--c-primary); font-weight: 700; }
.rline {
  display: flex; justify-content: space-between; font-size: 13px; padding: 8px 0;
  border-bottom: 1px dashed var(--c-border);
}
.rline span { color: var(--c-text-3); }
.rcand {
  display: flex; align-items: center; gap: 10px; margin: 14px 0 6px;
  padding: 10px; border-radius: 12px; background: var(--c-fill); text-align: left;
}
.rcand img { width: 40px; height: 40px; border-radius: 12px; object-fit: cover; }
.rcand div { display: flex; flex-direction: column; gap: 2px; }
.rcand b { font-size: 13.5px; }
.rcand .muted { font-size: 12px; }
.fullbtn { width: 100%; margin-top: 16px; }
</style>
