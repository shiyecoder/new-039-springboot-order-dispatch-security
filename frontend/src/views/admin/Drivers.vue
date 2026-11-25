<template>
  <div>
    <div class="grid g4" style="margin-bottom: 16px">
      <div class="card stat"><div class="lb">在册司机</div><div class="vl tnum">{{ total }}</div><div class="dt">含待审核与停用</div></div>
      <div class="card stat s"><div class="lb">当前在线</div><div class="vl tnum">{{ onlineCount }}</div><div class="dt">听单中</div></div>
      <div class="card stat w"><div class="lb">待审核</div><div class="vl tnum">{{ auditCount }}</div><div class="dt down">需核对驾驶证与无犯罪记录</div></div>
      <div class="card stat d"><div class="lb">30 天内年审到期</div><div class="vl tnum">{{ expiring.length }}</div><div class="dt down">需通知司机换证</div></div>
    </div>

    <div class="card">
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="姓名 / 手机号 / 驾驶证号" clearable style="width: 220px" @keyup.enter="search" />
        <el-select v-model="q.backgroundCheck" placeholder="全部审核状态" clearable style="width: 220px">
          <el-option label="未审核" :value="0" />
          <el-option label="审核通过" :value="1" />
          <el-option label="审核驳回" :value="2" />
        </el-select>
        <el-select v-model="q.online" placeholder="全部在线状态" clearable style="width: 220px">
          <el-option label="在线" :value="1" />
          <el-option label="休息" :value="0" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <el-button type="primary" plain style="margin-left: auto" @click="openCreate">新增司机</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" style="width: 100%">
        <el-table-column label="头像" width="76">
          <template #default="{ row }"><img class="ava" :src="row.avatar" alt="" /></template>
        </el-table-column>
        <el-table-column prop="name" label="姓名" width="100" />
        <el-table-column prop="phone" label="手机号" min-width="130" />
        <el-table-column prop="licenseNo" label="驾驶证号" min-width="170" />
        <el-table-column label="评分" width="90" align="right">
          <template #default="{ row }"><b class="tnum">{{ row.rating }}</b></template>
        </el-table-column>
        <el-table-column label="在线" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.online === 1 ? 'success' : 'info'" size="small" effect="light">
              {{ row.online === 1 ? '在线' : '休息' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="审核" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="['warning', 'success', 'danger'][row.backgroundCheck]" size="small" effect="light">
              {{ AUDIT_STATUS[row.backgroundCheck] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="培训" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.trainingPassed === 1 ? 'success' : 'warning'" size="small" effect="light">
              {{ row.trainingPassed === 1 ? '通过' : '未通过' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="年审到期" width="120">
          <template #default="{ row }">
            <span :class="{ warn: expiringIds.includes(row.id) }">{{ row.licenseExpire || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" @click="toggle(row)">{{ row.online === 1 ? '置休息' : '置在线' }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="q.page" v-model:page-size="q.size" :page-sizes="[10, 20, 50]"
        :total="total" layout="total, sizes, prev, pager, next"
        @size-change="load" @current-change="load" />
    </div>

    <el-dialog v-model="dlg" title="司机档案" width="720px">
      <div v-if="detail">
        <div class="head">
          <img class="ava big" :src="detail.driver.avatar" alt="" />
          <div>
            <div class="nm">{{ detail.driver.name }}</div>
            <div class="muted">{{ detail.driver.phone }} · 评分 {{ detail.driver.rating }} · 累计接单 {{ detail.driver.totalOrders }}</div>
          </div>
        </div>
        <div class="kv"><span>驾驶证号</span><b>{{ detail.driver.licenseNo }}</b></div>
        <div class="kv"><span>驾驶证有效期</span><b>{{ detail.driver.licenseExpire }}</b></div>
        <div class="kv"><span>背景审核</span><b>{{ AUDIT_STATUS[detail.driver.backgroundCheck] }} · {{ detail.driver.auditRemark || '无意见' }}</b></div>
        <div class="kv"><span>培训状态</span><b>{{ detail.driver.trainingPassed === 1 ? '已通过' : '未通过' }}</b></div>
        <div class="sec">培训记录</div>
        <el-table :data="detail.trainings" size="small">
          <el-table-column prop="course" label="课程" min-width="160" />
          <el-table-column prop="score" label="成绩" width="80" align="right" />
          <el-table-column label="结果" width="90">
            <template #default="{ row }">
              <el-tag :type="row.passed === 1 ? 'success' : 'danger'" size="small" effect="light">
                {{ row.passed === 1 ? '通过' : '未通过' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="考试时间" width="150">
            <template #default="{ row }">{{ fmtTime(row.trainDate) }}</template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>

    <el-dialog v-model="createDlg" title="新增司机" width="520px">
      <el-form label-width="96px">
        <el-form-item label="姓名"><el-input v-model="createForm.name" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="createForm.phone" maxlength="11" /></el-form-item>
        <el-form-item label="驾驶证号"><el-input v-model="createForm.licenseNo" /></el-form-item>
        <el-form-item label="驾驶证有效期">
          <el-date-picker v-model="createForm.licenseExpire" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
      </el-form>
      <div class="tip">创建后自动生成登录账号（driver+手机号后四位），初始密码 123456，需完成背景审核与培训后才能接单。</div>
      <template #footer>
        <el-button @click="createDlg = false">取消</el-button>
        <el-button type="primary" @click="submitCreate">确认新增</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { driverApi } from '@/api'
import { AUDIT_STATUS, fmtTime } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const dlg = ref(false)
const detail = ref(null)
const createDlg = ref(false)
const expiring = ref([])
const q = reactive({ page: 1, size: 10, keyword: '', backgroundCheck: '', online: '' })
const createForm = reactive({ name: '', phone: '', licenseNo: '', licenseExpire: '' })

const onlineCount = computed(() => rows.value.filter((r) => r.online === 1).length)
const auditCount = computed(() => rows.value.filter((r) => r.backgroundCheck === 0).length)
const expiringIds = computed(() => expiring.value.map((d) => d.id))

async function load() {
  loading.value = true
  try {
    const d = await driverApi.page({
      page: q.page, size: q.size, keyword: q.keyword || undefined,
      backgroundCheck: q.backgroundCheck === '' ? undefined : q.backgroundCheck,
      online: q.online === '' ? undefined : q.online
    })
    rows.value = d.records || []
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function search() { q.page = 1; load() }
function reset() { q.keyword = ''; q.backgroundCheck = ''; q.online = ''; q.page = 1; load() }

async function openDetail(row) {
  detail.value = await driverApi.detail(row.id)
  dlg.value = true
}

async function toggle(row) {
  await driverApi.setOnline(row.id, { online: row.online !== 1 })
  ElMessage.success(row.online === 1 ? '已置为休息' : '已置为在线')
  load()
}

function openCreate() {
  Object.assign(createForm, { name: '', phone: '', licenseNo: '', licenseExpire: '' })
  createDlg.value = true
}

async function submitCreate() {
  if (!createForm.name || !createForm.phone || !createForm.licenseNo) {
    ElMessage.warning('姓名、手机号、驾驶证号必填')
    return
  }
  const r = await driverApi.create({ ...createForm })
  ElMessage.success(`新增成功，登录账号 ${r.username} / 123456`)
  createDlg.value = false
  load()
}

onMounted(async () => {
  expiring.value = await driverApi.expiring()
  load()
})
</script>

<style scoped>
.filters { display: flex; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
.ava { width: 34px; height: 34px; border-radius: 50%; object-fit: cover; display: block; }
.ava.big { width: 56px; height: 56px; }
.head { display: flex; align-items: center; gap: 14px; margin-bottom: 14px; }
.nm { font-size: 16px; font-weight: 600; }
.muted { color: var(--c-text-3); font-size: 12.5px; }
.kv { display: flex; justify-content: space-between; padding: 9px 0; border-bottom: 1px dashed var(--c-border); font-size: 13.5px; }
.kv > span { color: var(--c-text-3); }
.sec { font-size: 14px; font-weight: 600; margin: 18px 0 10px; }
.warn { color: var(--c-danger); font-weight: 500; }
.tip { font-size: 12px; color: var(--c-text-3); line-height: 1.8; margin-top: 6px; }
</style>
