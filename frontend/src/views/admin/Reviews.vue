<template>
  <div>
    <div class="grid g4" style="margin-bottom: 16px">
      <div class="card stat"><div class="lb">累计评价</div><div class="vl tnum">{{ sum.total ?? 0 }}</div><div class="dt">全部已完成订单</div></div>
      <div class="card stat s"><div class="lb">平均评分</div><div class="vl tnum">{{ sum.avg ?? '—' }}</div><div class="dt">5 分制</div></div>
      <div class="card stat w"><div class="lb">中差评（≤3 星）</div><div class="vl tnum">{{ sum.lowCount ?? 0 }}</div><div class="dt down">占比 {{ sum.lowRate }}</div></div>
      <div class="card stat d"><div class="lb">待回复差评</div><div class="vl tnum">{{ sum.noReply ?? 0 }}</div><div class="dt down">建议 24 小时内回复</div></div>
    </div>

    <div class="card">
      <div class="filters">
        <el-select v-model="q.rating" placeholder="全部评分" clearable style="width: 220px">
          <el-option label="5 星" :value="5" />
          <el-option label="4 星" :value="4" />
          <el-option label="≤3 星（中差评）" value="low" />
        </el-select>
        <el-input v-model="q.keyword" placeholder="评价内容" clearable style="width: 220px" @keyup.enter="search" />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" style="width: 100%">
        <el-table-column prop="orderNo" label="订单号" min-width="140" />
        <el-table-column prop="customerName" label="客户" width="100" />
        <el-table-column prop="driverName" label="司机" width="100" />
        <el-table-column label="评分" width="110">
          <template #default="{ row }">
            <span class="stars">{{ '★'.repeat(row.rating) }}<span class="dim">{{ '★'.repeat(5 - row.rating) }}</span></span>
          </template>
        </el-table-column>
        <el-table-column prop="content" label="评价内容" min-width="240" show-overflow-tooltip />
        <el-table-column label="平台回复" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.reply">{{ row.reply }}</span>
            <span v-else class="muted">未回复</span>
          </template>
        </el-table-column>
        <el-table-column label="时间" width="150">
          <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openReply(row)">{{ row.reply ? '查看' : '回复' }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :page-sizes="[10, 20, 50]"
                     :total="total" layout="total, sizes, prev, pager, next"
                     @size-change="load" @current-change="load" />
    </div>

    <el-dialog v-model="dlg" title="回复评价" width="520px">
      <div v-if="current">
        <div class="kv"><span>订单</span><b>{{ current.orderNo }}</b></div>
        <div class="kv"><span>客户 / 司机</span><b>{{ current.customerName }} / {{ current.driverName }}</b></div>
        <div class="kv"><span>评分</span><b>{{ current.rating }} 星</b></div>
        <div class="kv"><span>内容</span><b>{{ current.content || '（未填写）' }}</b></div>
        <div class="sec">平台回复</div>
        <el-input v-model="replyText" type="textarea" :rows="3" placeholder="回复将展示给客户" />
      </div>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" @click="submitReply">提交回复</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { reviewApi } from '@/api'
import { fmtTime } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const sum = ref({})
const loading = ref(false)
const dlg = ref(false)
const current = ref(null)
const replyText = ref('')
const q = reactive({ page: 1, size: 10, rating: '', keyword: '' })

async function load() {
  loading.value = true
  try {
    const d = await reviewApi.page({
      page: q.page, size: q.size,
      rating: q.rating === '' ? undefined : q.rating,
      keyword: q.keyword || undefined
    })
    rows.value = d.records || []
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function search() { q.page = 1; load() }
function reset() { q.rating = ''; q.keyword = ''; q.page = 1; load() }

function openReply(row) {
  current.value = row
  replyText.value = row.reply || ''
  dlg.value = true
}

async function submitReply() {
  if (!replyText.value.trim()) {
    ElMessage.warning('请填写回复内容')
    return
  }
  await reviewApi.reply(current.value.id, { reply: replyText.value })
  ElMessage.success('已回复')
  dlg.value = false
  load()
  sum.value = await reviewApi.summary()
}

onMounted(async () => {
  load()
  sum.value = await reviewApi.summary()
})
</script>

<style scoped>
.filters { display: flex; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
.stars { color: #f5a524; letter-spacing: 1px; font-size: 13px; }
.stars .dim { color: #dfe4ec; }
.muted { color: var(--c-text-3); }
.kv { display: flex; justify-content: space-between; gap: 20px; padding: 9px 0; border-bottom: 1px dashed var(--c-border); font-size: 13.5px; }
.kv > span { color: var(--c-text-3); flex: 0 0 80px; }
.kv > b { text-align: right; }
.sec { font-size: 14px; font-weight: 600; margin: 16px 0 10px; }
</style>
