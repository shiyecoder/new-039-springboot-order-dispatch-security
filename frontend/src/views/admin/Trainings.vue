<template>
  <div>
    <div class="grid g2">
      <div class="card">
        <div class="card-title">课程汇总</div>
        <el-table :data="summary" size="small" style="width: 100%">
          <el-table-column prop="course" label="课程" min-width="170" />
          <el-table-column prop="total" label="参考人数" width="100" align="right" />
          <el-table-column label="通过率" width="100" align="right">
            <template #default="{ row }"><span class="tnum">{{ row.passRate }}%</span></template>
          </el-table-column>
          <el-table-column prop="avgScore" label="平均分" width="90" align="right" />
        </el-table>
      </div>
      <div class="card">
        <div class="card-title">成绩分布<span class="more" @click="openAdd">录入成绩</span></div>
        <EChart :option="distOpt" :height="220" />
      </div>
    </div>

    <div class="card">
      <div class="filters">
        <el-select v-model="q.passed" placeholder="全部结果" clearable style="width: 220px">
          <el-option label="通过" :value="1" />
          <el-option label="未通过" :value="0" />
        </el-select>
        <el-input v-model="q.keyword" placeholder="课程名称" clearable style="width: 220px" @keyup.enter="search" />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>
      <el-table :data="rows" v-loading="loading" style="width: 100%">
        <el-table-column prop="driverName" label="司机" width="110" />
        <el-table-column prop="course" label="课程" min-width="180" />
        <el-table-column prop="score" label="成绩" width="90" align="right" />
        <el-table-column label="结果" width="100">
          <template #default="{ row }">
            <el-tag :type="row.passed === 1 ? 'success' : 'danger'" size="small" effect="light">
              {{ row.passed === 1 ? '通过' : '未通过' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="考试时间" width="160">
          <template #default="{ row }">{{ fmtTime(row.trainDate) }}</template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="120" />
      </el-table>
      <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :page-sizes="[10, 20, 50]"
                     :total="total" layout="total, sizes, prev, pager, next"
                     @size-change="load" @current-change="load" />
    </div>

    <el-dialog v-model="addDlg" title="录入考试成绩" width="520px">
      <el-form label-width="90px">
        <el-form-item label="司机">
          <el-select v-model="form.driverId" filterable placeholder="选择司机" style="width: 100%">
            <el-option v-for="d in drivers" :key="d.id" :label="`${d.name} · ${d.phone}`" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="课程">
          <el-select v-model="form.course" style="width: 100%">
            <el-option v-for="c in courses" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="成绩">
          <el-input-number v-model="form.score" :min="0" :max="100" />
          <span class="tip-inline">≥ 60 分视为通过，并自动标记司机培训合格</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addDlg = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import EChart from '@/components/EChart.vue'
import { driverApi, trainingApi } from '@/api'
import { fmtTime } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const summary = ref([])
const loading = ref(false)
const addDlg = ref(false)
const drivers = ref([])
const q = reactive({ page: 1, size: 10, passed: '', keyword: '' })
const form = reactive({ driverId: null, course: '安全驾驶与服务规范', score: 85 })
const courses = ['安全驾驶与服务规范', '夜间风险识别', '客户沟通与纠纷处理', '应急处置与急救常识']

const distOpt = computed(() => {
  const buckets = ['<60', '60-69', '70-79', '80-89', '90-100']
  const counts = [0, 0, 0, 0, 0]
  // 用课程汇总的平均分做示意区间，真实分布由列表数据统计
  summary.value.forEach((s) => {
    const i = Math.min(4, Math.max(0, Math.floor((Number(s.avgScore) - 50) / 10)))
    counts[i] += Number(s.total)
  })
  return {
    grid: { left: 34, right: 10, top: 16, bottom: 24 },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: buckets, axisLabel: { fontSize: 10, color: '#8A94A6' }, axisTick: { show: false }, axisLine: { lineStyle: { color: '#E3E7ED' } } },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#EDF1F7' } }, axisLabel: { fontSize: 10, color: '#8A94A6' } },
    series: [{ type: 'bar', data: counts, barWidth: '46%', itemStyle: { borderRadius: [6, 6, 0, 0], color: '#2F6BFF' } }]
  }
})

async function load() {
  loading.value = true
  try {
    const d = await trainingApi.page({
      page: q.page, size: q.size,
      passed: q.passed === '' ? undefined : q.passed,
      keyword: q.keyword || undefined
    })
    rows.value = d.records || []
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function search() { q.page = 1; load() }
function reset() { q.passed = ''; q.keyword = ''; q.page = 1; load() }

async function openAdd() {
  if (!drivers.value.length) drivers.value = await driverApi.options()
  addDlg.value = true
}

async function submit() {
  if (!form.driverId) {
    ElMessage.warning('请选择司机')
    return
  }
  await trainingApi.create({ ...form })
  ElMessage.success('已录入')
  addDlg.value = false
  load()
  summary.value = await trainingApi.summary()
}

onMounted(async () => {
  load()
  summary.value = await trainingApi.summary()
  drivers.value = await driverApi.options()
})
</script>

<style scoped>
.filters { display: flex; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
.tip-inline { font-size: 12px; color: var(--c-text-3); margin-left: 10px; }
</style>
