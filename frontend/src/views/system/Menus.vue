<template>
  <div class="card">
    <div class="card-title">
      菜单维护
      <span class="more" @click="openNew">新增菜单 ＋</span>
    </div>
    <div class="tip">菜单按角色权限动态下发，前端路由与顶栏标题由后端返回的菜单树生成。类型：1 目录 / 2 菜单 / 3 按钮。</div>
    <el-table :data="rows" v-loading="loading" row-key="id" style="width: 100%">
      <el-table-column prop="name" label="菜单名称" min-width="150" />
      <el-table-column label="类型" width="90">
        <template #default="{ row }">
          <el-tag :type="['info', 'primary', 'warning'][row.type - 1]" size="small" effect="light">
            {{ ['目录', '菜单', '按钮'][row.type - 1] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="path" label="路由" min-width="140">
        <template #default="{ row }">{{ row.path || '—' }}</template>
      </el-table-column>
      <el-table-column prop="perm" label="权限标识" min-width="140">
        <template #default="{ row }">{{ row.perm || '—' }}</template>
      </el-table-column>
      <el-table-column prop="sort" label="排序" width="80" align="right" />
      <el-table-column label="显隐" width="90">
        <template #default="{ row }">
          <el-tag :type="row.visible === 1 ? 'success' : 'info'" size="small" effect="light">
            {{ row.visible === 1 ? '显示' : '隐藏' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="edit(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dlg" :title="form.id ? '编辑菜单' : '新增菜单'" width="520px">
      <el-form label-width="80px">
        <el-form-item label="上级">
          <el-select v-model="form.parentId" style="width: 100%">
            <el-option label="顶级菜单" :value="0" />
            <el-option v-for="m in rows.filter((r) => r.type !== 3)" :key="m.id" :label="m.name" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.type" style="width: 100%">
            <el-option label="目录" :value="1" />
            <el-option label="菜单" :value="2" />
            <el-option label="按钮" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="路由"><el-input v-model="form.path" placeholder="/orders" /></el-form-item>
        <el-form-item label="权限标识"><el-input v-model="form.perm" placeholder="order:view" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sort" :min="1" /></el-form-item>
        <el-form-item label="显示">
          <el-switch v-model="form.visible" :active-value="1" :inactive-value="0" />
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
import { menuApi } from '@/api'

const rows = ref([])
const loading = ref(false)
const dlg = ref(false)
const form = reactive({ id: null, parentId: 0, name: '', type: 2, path: '', perm: '', sort: 1, visible: 1 })

async function load() {
  loading.value = true
  try {
    rows.value = await menuApi.list()
  } finally {
    loading.value = false
  }
}

function openNew() {
  Object.assign(form, { id: null, parentId: 0, name: '', type: 2, path: '', perm: '', sort: 1, visible: 1 })
  dlg.value = true
}

function edit(row) {
  Object.assign(form, { ...row })
  dlg.value = true
}

async function save() {
  if (!form.name.trim()) {
    ElMessage.warning('菜单名称不能为空')
    return
  }
  if (form.id) await menuApi.update(form.id, form)
  else await menuApi.create(form)
  ElMessage.success('已保存')
  dlg.value = false
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除菜单「${row.name}」？`, '删除确认', { type: 'warning', confirmButtonText: '删除' })
  await menuApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.tip { font-size: 12px; color: var(--c-text-3); line-height: 1.8; margin-bottom: 12px; }
</style>
