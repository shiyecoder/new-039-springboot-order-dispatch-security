<template>
  <div>
    <div v-if="pendingCount" class="alertbar">
      有 {{ pendingCount }} 起安全事件待处理，超过 4 小时未处理将上报管理员
    </div>

    <div class="card">
      <div class="filters">
        <el-select v-model="q.type" placeholder="全部类型" clearable style="width: 220px">
          <el-option v-for="t in EVENT_TYPES" :key="t.value" :label="t.label" :value="t.value" />
        </el-select>
        <el-select v-model="q.status" placeholder="全部状态" clearable style="width: 220px">
          <el-option label="待处理" :value="0" />
          <el-option label="已处理" :value="1" />
        </el-select>
        <el-input v-model="q.keyword" placeholder="事件号 / 订单号 / 司机" clearable style="width: 220px" @keyup.enter="search" />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" style="width: 100%">
        <el-table-column prop="eventNo" label="事件号" min-width="150" />
        <el-table-column prop="orderNo" label="订单号" min-width="140" />
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag :type="typeTag(row.type)" size="small" effect="light" round>{{ row.typeName || eventTypeLabel(row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" min-width="220" show-overflow-tooltip />
        <el-table-column prop="driverName" label="司机" width="90">
          <template #default="{ row }">{{ row.driverName || '—' }}</template>
        </el-table-column>
        <el-table-column label="发生时间" width="160">
          <template #default="{ row }">{{ fmtAgo(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 0 ? 'danger' : 'info'" size="small" effect="light">
              {{ row.status === 0 ? '待处理' : '已处理' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="open(row)">{{ row.status === 0 ? '处理' : '查看' }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="q.page" v-model:page-size="q.size" :page-sizes="[10, 20, 50]"
        :total="total" layout="total, sizes, prev, pager, next"
        @size-change="load" @current-change="load" />
    </div>

    <el-dialog v-model="dlg" :title="current?.status === 0 ? '处理安全事件' : '事件详情'" width="720px">
      <div v-if="current" class="detail">
        <div class="kv"><span>事件号</span><b>{{ current.eventNo }}</b></div>
        <div class="kv"><span>订单</span><b>{{ current.orderNo }}</b></div>
        <div class="kv"><span>类型</span><b>{{ current.typeName || eventTypeLabel(current.type) }}</b></div>
        <div class="kv"><span>描述</span><b>{{ current.description }}</b></div>
        <div class="kv"><span>司机</span><b>{{ current.driverName || '—' }}</b></div>
        <div class="kv" v-if="current.result"><span>处理结果</span><b>{{ current.result }}</b></div>
        <div class="kv" v-if="current.handlerName"><span>处理人</span><b>{{ current.handlerName }} · {{ fmtTime(current.handleTime) }}</b></div>

        <div class="sec">关联轨迹</div>
        <el-timeline v-if="(current.tracks || []).length">
          <el-timeline-item v-for="t in current.tracks" :key="t.id" :timestamp="fmtTime(t.recordTime)"
                            :type="t.abnormal ? 'danger' : 'primary'">
            {{ Number(t.lng).toFixed(5) }}, {{ Number(t.lat).toFixed(5) }}
            <span v-if="t.remark" class="bad"> · {{ t.remark }}</span>
          </el-timeline-item>
        </el-timeline>
        <div v-else class="muted">该订单暂无轨迹点</div>

        <div v-if="current.status === 0" class="handle">
          <div class="sec">处理结论（必填）</div>
          <el-input v-model="result" type="textarea" :rows="3" placeholder="例如：已电话联系司机确认安全，路线回归正常" />
          <el-button type="primary" style="margin-top: 12px" @click="handle">提交处理</el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { safetyApi } from '@/api'
import { EVENT_TYPES, eventTypeLabel, fmtAgo, fmtTime } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const dlg = ref(false)
const current = ref(null)
const result = ref('')
const q = reactive({ page: 1, size: 10, type: '', status: '', keyword: '' })

const pendingCount = computed(() => rows.value.filter((r) => r.status === 0).length)
const typeTag = (t) => ({ 1: 'warning', 2: 'primary', 3: 'danger', 4: 'danger' }[t] || 'info')

async function load() {
  loading.value = true
  try {
    const d = await safetyApi.page({
      page: q.page, size: q.size, keyword: q.keyword || undefined,
      type: q.type === '' ? undefined : q.type,
      status: q.status === '' ? undefined : q.status
    })
    rows.value = d.records || []
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function search() { q.page = 1; load() }
function reset() { q.type = ''; q.status = ''; q.keyword = ''; q.page = 1; load() }

async function open(row) {
  current.value = await safetyApi.detail(row.id)
  result.value = ''
  dlg.value = true
}

async function handle() {
  if (!result.value.trim()) {
    ElMessage.warning('请填写处理结论')
    return
  }
  await safetyApi.handle(current.value.id, { result: result.value })
  ElMessage.success('已处理')
  dlg.value = false
  load()
}

onMounted(load)
</script>

<style scoped>
.filters { display: flex; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
.kv { display: flex; justify-content: space-between; gap: 24px; padding: 9px 0; border-bottom: 1px dashed var(--c-border); font-size: 13.5px; }
.kv > span { color: var(--c-text-3); flex: 0 0 80px; }
.kv > b { text-align: right; }
.sec { font-size: 14px; font-weight: 600; margin: 18px 0 10px; }
.muted { color: var(--c-text-3); }
.bad { color: var(--c-danger); }
</style>
