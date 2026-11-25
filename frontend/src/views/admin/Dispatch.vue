<template>
  <div>
    <div v-if="pending.length" class="alertbar">
      当前有 {{ pending.length }} 单待派，最长等待 {{ maxWait }} 分钟；超过 8 分钟未派单将计入调度考核
    </div>

    <div class="grid g21">
      <div class="card">
        <div class="card-title">待派单队列
          <span class="more">规则：距离 ≤ 3km 且评分 ≥ 4.6 优先</span>
        </div>
        <el-table :data="pending" v-loading="loading" style="width: 100%">
          <el-table-column prop="orderNo" label="订单号" min-width="140" />
          <el-table-column prop="startAddress" label="起点" min-width="170" show-overflow-tooltip />
          <el-table-column prop="endAddress" label="终点" min-width="170" show-overflow-tooltip />
          <el-table-column label="等待时长" width="110">
            <template #default="{ row }">
              <el-tag :type="waitMinutes(row.createTime) > 8 ? 'danger' : 'warning'" size="small" effect="light">
                {{ waitMinutes(row.createTime) }} 分钟
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="100" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="select(row)">指派</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="card">
        <div class="card-title">可派司机（{{ drivers.length }}）<span class="more" @click="load">刷新</span></div>
        <el-radio-group v-model="driverId" class="driver-list">
          <el-radio v-for="d in drivers" :key="d.id" :value="d.id" class="driver-item">
            <div class="drv">
              <img class="ava" :src="d.avatar" alt="" />
              <div class="gr">
                <b>{{ d.name }}</b>
                <span class="sub">{{ d.phone }} · 评分 {{ d.rating }}</span>
              </div>
              <el-tag size="small" :type="d.online === 1 ? 'success' : 'info'" effect="light">
                {{ d.online === 1 ? '在线' : '休息' }}
              </el-tag>
            </div>
          </el-radio>
        </el-radio-group>
        <div v-if="!drivers.length" class="muted">暂无符合条件的司机（需背景审核 + 培训通过）</div>
      </div>
    </div>

    <div class="card">
      <div class="card-title">手动派单</div>
      <div class="form-row">
        <div class="fld">
          <label>订单号</label>
          <el-input v-model="form.orderNo" disabled />
        </div>
        <div class="fld">
          <label>目标司机</label>
          <el-select v-model="form.driverId" placeholder="请选择司机" style="width: 100%">
            <el-option v-for="d in drivers" :key="d.id" :label="`${d.name} · 评分 ${d.rating}`" :value="d.id" />
          </el-select>
        </div>
        <div class="fld">
          <label>派单说明</label>
          <el-input v-model="form.note" placeholder="选填，将写入订单与操作日志" />
        </div>
        <div class="fld btn-fld">
          <el-button type="primary" :disabled="!form.orderId" @click="submit">确认派单</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { driverApi, orderApi } from '@/api'

const route = useRoute()
const pending = ref([])
const drivers = ref([])
const loading = ref(false)
const driverId = ref(null)
const form = reactive({ orderId: null, orderNo: '', driverId: null, note: '' })

const maxWait = computed(() => Math.max(0, ...pending.value.map((r) => waitMinutes(r.createTime))))

function waitMinutes(t) {
  if (!t) return 0
  const d = new Date(String(t).replace(/-/g, '/'))
  return Math.max(0, Math.round((Date.now() - d.getTime()) / 60000))
}

async function load() {
  loading.value = true
  try {
    const [p, ds] = await Promise.all([
      orderApi.page({ page: 1, size: 50, status: 0 }),
      driverApi.options()
    ])
    pending.value = p.records || []
    drivers.value = ds || []
    if (route.query.orderId) {
      const hit = pending.value.find((r) => String(r.id) === String(route.query.orderId))
      if (hit) select(hit)
    }
  } finally {
    loading.value = false
  }
}

function select(row) {
  form.orderId = row.id
  form.orderNo = row.orderNo
  driverId.value = form.driverId
}

async function submit() {
  if (!form.driverId) {
    ElMessage.warning('请选择司机')
    return
  }
  await ElMessageBox.confirm('确认把该订单指派给所选司机？派单后司机端立即显示为已接单状态。', '确认派单', {
    confirmButtonText: '确认', cancelButtonText: '取消', type: 'warning'
  })
  await orderApi.dispatch(form.orderId, { driverId: form.driverId, note: form.note })
  ElMessage.success('派单成功')
  form.orderId = null
  form.orderNo = ''
  form.note = ''
  load()
}

onMounted(load)
</script>

<style scoped>
.driver-list { display: flex; flex-direction: column; gap: 4px; width: 100%; }
.driver-item { height: auto; padding: 8px 0; margin-right: 0; width: 100%; align-items: flex-start; }
.driver-item :deep(.el-radio__label) { width: 100%; }
.drv { display: flex; align-items: center; gap: 10px; width: 100%; }
.ava { width: 34px; height: 34px; border-radius: 50%; object-fit: cover; }
.drv .gr { flex: 1; min-width: 0; }
.drv b { font-size: 13.5px; display: block; }
.drv .sub { font-size: 11.5px; color: var(--c-text-3); }
.form-row { display: grid; grid-template-columns: 1fr 1fr 1.4fr auto; gap: 14px; align-items: end; }
.fld label { display: block; font-size: 12px; color: var(--c-text-3); margin-bottom: 6px; }
.btn-fld { padding-bottom: 1px; }
.muted { color: var(--c-text-3); font-size: 13px; }
@media (max-width: 1280px) {
  .form-row { grid-template-columns: 1fr 1fr; }
}
</style>
