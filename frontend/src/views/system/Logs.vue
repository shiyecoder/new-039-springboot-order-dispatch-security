<template>
  <div class="card">
    <div class="filters">
      <el-input v-model="q.keyword" placeholder="操作 / 请求地址" clearable style="width: 220px" @keyup.enter="search" />
      <el-input v-model="q.module" placeholder="模块名" clearable style="width: 220px" @keyup.enter="search" />
      <el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD"
                      start-placeholder="开始日期" end-placeholder="结束日期" style="width: 260px" />
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <el-table :data="rows" v-loading="loading" style="width: 100%">
      <el-table-column prop="operatorName" label="操作人" width="100" />
      <el-table-column prop="module" label="模块" width="120" />
      <el-table-column prop="action" label="操作" min-width="160" />
      <el-table-column prop="requestMethod" label="方法" width="80" />
      <el-table-column prop="requestUri" label="请求地址" min-width="220" show-overflow-tooltip />
      <el-table-column label="耗时" width="90" align="right">
        <template #default="{ row }">{{ row.costMs }} ms</template>
      </el-table-column>
      <el-table-column prop="ip" label="IP" width="130" />
      <el-table-column label="时间" width="160">
        <template #default="{ row }">{{ fmtTime(row.createTime, 'full') }}</template>
      </el-table-column>
    </el-table>

    <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :page-sizes="[10, 20, 50]"
                   :total="total" layout="total, sizes, prev, pager, next"
                   @size-change="load" @current-change="load" />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { logApi } from '@/api'
import { fmtTime } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const range = ref([])
const q = reactive({ page: 1, size: 10, keyword: '', module: '' })

async function load() {
  loading.value = true
  try {
    const d = await logApi.page({
      page: q.page, size: q.size, keyword: q.keyword || undefined, module: q.module || undefined,
      startDate: range.value?.[0], endDate: range.value?.[1]
    })
    rows.value = d.records || []
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function search() { q.page = 1; load() }
function reset() { q.keyword = ''; q.module = ''; range.value = []; q.page = 1; load() }

onMounted(load)
</script>

<style scoped>
.filters { display: flex; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
</style>
