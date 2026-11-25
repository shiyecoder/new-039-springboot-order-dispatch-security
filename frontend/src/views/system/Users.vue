<template>
  <div>
    <div class="card">
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="账号 / 姓名 / 手机号" clearable style="width: 220px" @keyup.enter="search" />
        <el-select v-model="q.roleCode" placeholder="全部角色" clearable style="width: 220px">
          <el-option label="管理员" value="admin" />
          <el-option label="调度" value="dispatcher" />
          <el-option label="司机" value="driver" />
          <el-option label="客户" value="customer" />
        </el-select>
        <el-select v-model="q.status" placeholder="全部状态" clearable style="width: 220px">
          <el-option label="正常" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <el-button type="primary" plain style="margin-left: auto" @click="openNew">新增用户</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" style="width: 100%">
        <el-table-column prop="username" label="账号" min-width="130" />
        <el-table-column prop="realName" label="姓名" width="110" />
        <el-table-column prop="phone" label="手机号" min-width="130" />
        <el-table-column label="角色" width="100">
          <template #default="{ row }">
            <el-tag :type="roleTag(row.roleCode)" size="small" effect="light">{{ roleLabel(row.roleCode) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small" effect="light">
              {{ row.status === 1 ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最后登录" width="150">
          <template #default="{ row }">{{ row.lastLoginAt ? fmtTime(row.lastLoginAt) : '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="edit(row)">编辑</el-button>
            <el-button link type="warning" @click="resetPwd(row)">重置密码</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :page-sizes="[10, 20, 50]"
                     :total="total" layout="total, sizes, prev, pager, next"
                     @size-change="load" @current-change="load" />
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑用户' : '新增用户'" width="520px">
      <el-form label-width="80px">
        <el-form-item label="账号">
          <el-input v-model="form.username" :disabled="!!form.id" />
        </el-form-item>
        <el-form-item label="姓名"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="form.phone" maxlength="11" /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.roleCode" style="width: 100%">
            <el-option label="管理员" value="admin" />
            <el-option label="调度" value="dispatcher" />
            <el-option label="司机" value="driver" />
            <el-option label="客户" value="customer" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="!form.id" label="初始密码">
          <el-input v-model="form.password" placeholder="默认 123456" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="正常" inactive-text="禁用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { userApi } from '@/api'
import { fmtTime } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const dlg = ref(false)
const q = reactive({ page: 1, size: 10, keyword: '', roleCode: '', status: '' })
const form = reactive({ id: null, username: '', realName: '', phone: '', roleCode: 'customer', password: '', status: 1 })

const roleLabel = (r) => ({ admin: '管理员', dispatcher: '调度', driver: '司机', customer: '客户' }[r] || r)
const roleTag = (r) => ({ admin: 'danger', dispatcher: 'primary', driver: 'warning', customer: 'success' }[r] || 'info')

async function load() {
  loading.value = true
  try {
    const d = await userApi.page({
      page: q.page, size: q.size, keyword: q.keyword || undefined,
      roleCode: q.roleCode || undefined,
      status: q.status === '' ? undefined : q.status
    })
    rows.value = d.records || []
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function search() { q.page = 1; load() }
function reset() { q.keyword = ''; q.roleCode = ''; q.status = ''; q.page = 1; load() }

function openNew() {
  Object.assign(form, { id: null, username: '', realName: '', phone: '', roleCode: 'customer', password: '', status: 1 })
  dlg.value = true
}

function edit(row) {
  Object.assign(form, { id: row.id, username: row.username, realName: row.realName, phone: row.phone, roleCode: row.roleCode, status: row.status, password: '' })
  dlg.value = true
}

async function save() {
  if (!form.username.trim()) {
    ElMessage.warning('账号不能为空')
    return
  }
  if (form.id) {
    await userApi.update(form.id, { realName: form.realName, phone: form.phone, roleCode: form.roleCode, status: form.status })
  } else {
    await userApi.create({ ...form })
  }
  ElMessage.success('已保存')
  dlg.value = false
  load()
}

async function resetPwd(row) {
  await ElMessageBox.confirm(`确认把 ${row.realName || row.username} 的密码重置为 123456？`, '重置密码', { type: 'warning' })
  await userApi.reset(row.id)
  ElMessage.success('已重置为 123456')
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除账号 ${row.username}？`, '删除确认', { type: 'warning', confirmButtonText: '删除' })
  await userApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.filters { display: flex; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
</style>
