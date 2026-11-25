<template>
  <div>
    <div class="card">
      <div class="filters">
        <el-select v-model="q.status" placeholder="全部状态" clearable style="width: 220px">
          <el-option label="草稿" :value="0" />
          <el-option label="已发布" :value="1" />
          <el-option label="已下线" :value="2" />
        </el-select>
        <el-select v-model="q.targetRole" placeholder="全部角色" clearable style="width: 220px">
          <el-option label="司机" value="driver" />
          <el-option label="客户" value="customer" />
          <el-option label="调度" value="dispatcher" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <el-button type="primary" plain style="margin-left: auto" @click="openNew">新建公告</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" style="width: 100%">
        <el-table-column prop="title" label="标题" min-width="240" show-overflow-tooltip />
        <el-table-column label="目标" width="100">
          <template #default="{ row }">
            <el-tag size="small" effect="light">{{ roleLabel(row.targetRole) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="['info', 'success', 'warning'][row.publishStatus]" size="small" effect="light">
              {{ ['草稿', '已发布', '已下线'][row.publishStatus] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" width="160">
          <template #default="{ row }">{{ row.publishAt ? fmtTime(row.publishAt) : '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="edit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :page-sizes="[10, 20, 50]"
                     :total="total" layout="total, sizes, prev, pager, next"
                     @size-change="load" @current-change="load" />
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑公告' : '新建公告'" width="640px">
      <el-form label-width="76px">
        <el-form-item label="标题"><el-input v-model="form.title" maxlength="200" /></el-form-item>
        <el-form-item label="目标角色">
          <el-select v-model="form.targetRole" style="width: 100%">
            <el-option label="全体" value="" />
            <el-option label="司机" value="driver" />
            <el-option label="客户" value="customer" />
            <el-option label="调度" value="dispatcher" />
          </el-select>
        </el-form-item>
        <el-form-item label="正文">
          <el-input v-model="form.content" type="textarea" :rows="6" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button @click="save(false)">存为草稿</el-button>
        <el-button type="primary" @click="save(true)">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { noticeApi } from '@/api'
import { fmtTime } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const dlg = ref(false)
const q = reactive({ page: 1, size: 10, status: '', targetRole: '' })
const form = reactive({ id: null, title: '', content: '', targetRole: '', publishStatus: 0 })

const roleLabel = (r) => ({ '': '全体', driver: '司机', customer: '客户', dispatcher: '调度' }[r || ''] || '全体')

async function load() {
  loading.value = true
  try {
    const d = await noticeApi.list({
      page: q.page, size: q.size,
      status: q.status === '' ? undefined : q.status,
      targetRole: q.targetRole || undefined
    })
    rows.value = d.records || []
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function search() { q.page = 1; load() }
function reset() { q.status = ''; q.targetRole = ''; q.page = 1; load() }

function openNew() {
  Object.assign(form, { id: null, title: '', content: '', targetRole: '', publishStatus: 0 })
  dlg.value = true
}

function edit(row) {
  Object.assign(form, { id: row.id, title: row.title, content: row.content, targetRole: row.targetRole || '', publishStatus: row.publishStatus })
  dlg.value = true
}

async function save(publish) {
  if (!form.title.trim() || !form.content.trim()) {
    ElMessage.warning('标题与正文不能为空')
    return
  }
  if (form.id) {
    await noticeApi.update(form.id, { title: form.title, content: form.content, targetRole: form.targetRole || null, publishStatus: publish ? 1 : 0 })
  } else {
    await noticeApi.create({ title: form.title, content: form.content, targetRole: form.targetRole || null, publish })
  }
  ElMessage.success(publish ? '已发布' : '已保存草稿')
  dlg.value = false
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除公告「${row.title}」？`, '删除确认', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
  await noticeApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.filters { display: flex; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
</style>
