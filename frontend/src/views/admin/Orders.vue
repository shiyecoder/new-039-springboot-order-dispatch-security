<template>
  <div>
    <div class="card">
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="订单号 / 地址 / 手机号" clearable style="width: 220px" @keyup.enter="search" />
        <el-select v-model="q.status" placeholder="全部状态" clearable style="width: 220px">
          <el-option v-for="s in ORDER_STATUS" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
        <el-select v-model="q.carType" placeholder="全部车型" clearable style="width: 220px">
          <el-option v-for="c in CAR_TYPES" :key="c" :label="c" :value="c" />
        </el-select>
        <el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD"
                        start-placeholder="开始日期" end-placeholder="结束日期" style="width: 260px" />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" row-key="id" style="width: 100%">
        <el-table-column label="车型图" width="90">
          <template #default="{ row }">
            <img class="thumb" :src="row.carImage" alt="" />
          </template>
        </el-table-column>
        <el-table-column prop="orderNo" label="订单号" min-width="150">
          <template #default="{ row }">
            <span class="link" @click="openDetail(row)">{{ row.orderNo }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="startAddress" label="起点" min-width="180" show-overflow-tooltip />
        <el-table-column prop="endAddress" label="终点" min-width="180" show-overflow-tooltip />
        <el-table-column prop="customerName" label="客户" width="90" />
        <el-table-column prop="driverName" label="司机" width="90">
          <template #default="{ row }">{{ row.driverName || '—' }}</template>
        </el-table-column>
        <el-table-column label="金额" width="100" align="right">
          <template #default="{ row }"><span class="tnum">{{ money(row.amount) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="light" round size="small">{{ orderStatusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="安全事件" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.eventCount > 0" type="danger" effect="light" size="small">{{ row.eventCount }} 起</el-tag>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="下单时间" width="150">
          <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button v-if="row.status === 0" link type="warning" @click="goDispatch(row)">派单</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="q.page"
        v-model:page-size="q.size"
        :page-sizes="[10, 20, 50]"
        :total="total"
        layout="total, sizes, prev, pager, next"
        @size-change="load"
        @current-change="load"
      />
    </div>

    <el-drawer v-model="drawer" title="订单详情" size="560px">
      <div v-if="detail" class="detail">
        <div class="kv"><span>订单号</span><b>{{ detail.orderNo }}</b></div>
        <div class="kv"><span>状态</span><el-tag :type="statusType(detail.status)" round size="small">{{ orderStatusLabel(detail.status) }}</el-tag></div>
        <div class="kv"><span>客户</span><b>{{ detail.customerName }} · {{ maskPhone(detail.customerPhone) }}</b></div>
        <div class="kv"><span>司机</span><b>{{ detail.driverName || '未指派' }}</b></div>
        <div class="kv"><span>起点</span><b>{{ detail.startAddress }}</b></div>
        <div class="kv"><span>终点</span><b>{{ detail.endAddress }}</b></div>
        <div class="kv"><span>车型</span><b>{{ detail.carType }}</b></div>
        <div class="kv"><span>里程 / 时长</span><b>{{ detail.distance ?? '—' }} km / {{ detail.duration ?? '—' }} 分钟</b></div>
        <div class="kv"><span>金额</span><b>{{ money(detail.amount) }}</b></div>
        <div class="kv"><span>上车身份码</span><b>{{ detail.verifyCode }}</b></div>
        <div class="kv"><span>下单 / 开始 / 结束</span>
          <b class="small">{{ fmtTime(detail.createTime) }} → {{ fmtTime(detail.startTime) }} → {{ fmtTime(detail.finishTime) }}</b>
        </div>

        <div class="sec">行程轨迹（{{ (detail.tracks || []).length }} 个点）</div>
        <el-timeline v-if="(detail.tracks || []).length">
          <el-timeline-item
            v-for="t in detail.tracks" :key="t.id"
            :timestamp="fmtTime(t.recordTime)"
            :type="t.abnormal === 1 ? 'warning' : t.abnormal === 2 ? 'danger' : 'primary'"
          >
            <span class="mono">{{ Number(t.lng).toFixed(5) }}, {{ Number(t.lat).toFixed(5) }}</span>
            <span v-if="t.remark" class="bad"> · {{ t.remark }}</span>
          </el-timeline-item>
        </el-timeline>
        <div v-else class="muted">暂无轨迹上报（行程开始后由司机端上报）</div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { orderApi } from '@/api'
import { CAR_TYPES, ORDER_STATUS, fmtTime, money, orderStatusLabel, maskPhone } from '@/utils/format'

const router = useRouter()
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const drawer = ref(false)
const detail = ref(null)
const range = ref([])
const q = reactive({ page: 1, size: 10, keyword: '', status: '', carType: '' })

const statusType = (s) => ({ 0: 'warning', 1: 'primary', 2: 'primary', 3: 'success', 4: 'info' }[s] || 'info')

async function load() {
  loading.value = true
  try {
    const d = await orderApi.page({
      page: q.page, size: q.size, keyword: q.keyword || undefined,
      status: q.status === '' ? undefined : q.status,
      carType: q.carType || undefined,
      startDate: range.value?.[0], endDate: range.value?.[1]
    })
    rows.value = d.records || []
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  q.page = 1
  load()
}

function reset() {
  q.keyword = ''
  q.status = ''
  q.carType = ''
  range.value = []
  q.page = 1
  load()
}

async function openDetail(row) {
  detail.value = await orderApi.detail(row.id)
  drawer.value = true
}

function goDispatch(row) {
  router.push({ path: '/dispatch', query: { orderId: row.id } })
}

onMounted(load)
</script>

<style scoped>
.filters { display: flex; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
.thumb { width: 48px; height: 36px; border-radius: 4px; object-fit: cover; display: block; background: #dce3ee; }
.link { color: var(--c-primary); cursor: pointer; font-weight: 500; }
.muted { color: var(--c-text-3); }
.detail .kv { display: flex; justify-content: space-between; padding: 9px 0; border-bottom: 1px dashed var(--c-border); font-size: 13.5px; }
.detail .kv > span { color: var(--c-text-3); }
.detail .sec { font-size: 14px; font-weight: 600; margin: 18px 0 10px; }
.detail .small { font-size: 12.5px; }
.mono { font-variant-numeric: tabular-nums; color: var(--c-text-2); }
.bad { color: var(--c-danger); }
</style>
