<template>
  <div class="grid g21">
    <div class="card">
      <div class="card-title">待审核队列（{{ rows.length }}）</div>
      <el-table :data="rows" v-loading="loading" highlight-current-row @current-change="pick" style="width: 100%">
        <el-table-column prop="name" label="申请人" width="90" />
        <el-table-column prop="phone" label="手机号" min-width="120" />
        <el-table-column label="提交时间" width="150">
          <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="资料" width="110">
          <template #default="{ row }">
            <el-tag :type="row.licenseNo ? 'success' : 'warning'" size="small" effect="light">
              {{ row.licenseNo ? '驾驶证已传' : '资料不全' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80">
          <template #default="{ row }">
            <el-button link type="primary" @click="current = row">审核</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="!rows.length" class="muted">暂无待审核司机</div>
    </div>

    <div class="card">
      <div class="card-title">审核详情</div>
      <div v-if="current">
        <div class="head">
          <img class="ava" :src="current.avatar" alt="" />
          <div>
            <div class="nm">{{ current.name }}</div>
            <div class="muted">提交于 {{ fmtTime(current.createTime) }}</div>
          </div>
        </div>
        <div class="kv"><span>手机号</span><b>{{ current.phone }}</b></div>
        <div class="kv"><span>驾驶证号</span><b>{{ current.licenseNo }}</b></div>
        <div class="kv"><span>驾驶证有效期</span><b>{{ current.licenseExpire }}</b></div>
        <div class="kv"><span>培训考试</span>
          <b>{{ current.trainingPassed === 1 ? '已通过' : '未通过' }}</b>
        </div>
        <div class="kv"><span>审核状态</span><b>{{ AUDIT_STATUS[current.backgroundCheck] }}</b></div>

        <div class="sec">审核意见</div>
        <el-input v-model="reason" type="textarea" :rows="3" placeholder="驳回时必须填写原因" />
        <div class="btns">
          <el-button type="primary" style="flex: 1" @click="audit(true)">审核通过</el-button>
          <el-button style="flex: 1" @click="audit(false)">驳回</el-button>
        </div>
        <div class="tip">
          背景审核或培训未通过的司机不可接单（需求 3.4 第 1 条）。审核通过后司机仍需培训合格才能上线听单。
        </div>
      </div>
      <div v-else class="muted">从左侧选择一位司机开始审核</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { driverApi } from '@/api'
import { AUDIT_STATUS, fmtTime } from '@/utils/format'

const rows = ref([])
const loading = ref(false)
const current = ref(null)
const reason = ref('')

async function load() {
  loading.value = true
  try {
    const d = await driverApi.page({ page: 1, size: 50, backgroundCheck: 0 })
    rows.value = d.records || []
    current.value = rows.value[0] || null
  } finally {
    loading.value = false
  }
}

function pick(row) {
  if (row) {
    current.value = row
    reason.value = ''
  }
}

async function audit(pass) {
  if (!pass && !reason.value.trim()) {
    ElMessage.warning('驳回必须填写原因')
    return
  }
  await ElMessageBox.confirm(
    pass ? `确认通过 ${current.value.name} 的背景审核？` : `确认驳回 ${current.value.name} 的申请？`,
    '审核确认', { confirmButtonText: '确认', cancelButtonText: '取消', type: 'warning' }
  )
  await driverApi.audit(current.value.id, { pass, reason: reason.value })
  ElMessage.success(pass ? '已通过审核' : '已驳回')
  reason.value = ''
  load()
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; align-items: center; gap: 14px; margin-bottom: 14px; }
.ava { width: 56px; height: 56px; border-radius: 50%; object-fit: cover; }
.nm { font-size: 16px; font-weight: 600; }
.muted { color: var(--c-text-3); font-size: 13px; }
.kv { display: flex; justify-content: space-between; padding: 9px 0; border-bottom: 1px dashed var(--c-border); font-size: 13.5px; }
.kv > span { color: var(--c-text-3); }
.sec { font-size: 14px; font-weight: 600; margin: 18px 0 10px; }
.btns { display: flex; gap: 10px; margin-top: 14px; }
.tip { font-size: 12px; color: var(--c-text-3); line-height: 1.8; margin-top: 14px; }
</style>
