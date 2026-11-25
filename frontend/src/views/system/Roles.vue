<template>
  <div class="grid g21">
    <div class="card">
      <div class="card-title">角色列表<span class="more" @click="openNew">新增角色 ＋</span></div>
      <el-table :data="rows" v-loading="loading" style="width: 100%" highlight-current-row @current-change="pick">
        <el-table-column prop="code" label="角色编码" min-width="110" />
        <el-table-column prop="name" label="角色名称" width="110" />
        <el-table-column prop="userCount" label="用户数" width="90" align="right" />
        <el-table-column prop="remark" label="说明" min-width="150" show-overflow-tooltip />
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click.stop="assign(row)">分配菜单</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="card">
      <div class="card-title">菜单权限 · {{ current?.name || '未选择' }}</div>
      <div class="tip">勾选后该角色登录即拥有对应菜单与按钮权限；「菜单管理」固定保留，避免把自己锁在系统外。</div>
      <el-tree
        ref="treeRef"
        :data="tree"
        show-checkbox
        node-key="id"
        :props="{ label: 'name', children: 'children' }"
        :default-checked-keys="checked"
        class="tree"
      />
      <el-button type="primary" style="width: 100%; margin-top: 14px" :disabled="!current" @click="saveMenus">保存权限</el-button>
    </div>

    <el-dialog v-model="dlg" title="新增角色" width="480px">
      <el-form label-width="80px">
        <el-form-item label="编码"><el-input v-model="form.code" placeholder="如 auditor" /></el-form-item>
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="form.remark" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" @click="saveRole">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { roleApi } from '@/api'

const rows = ref([])
const tree = ref([])
const checked = ref([])
const current = ref(null)
const loading = ref(false)
const dlg = ref(false)
const treeRef = ref(null)
const form = reactive({ code: '', name: '', remark: '' })

async function load() {
  loading.value = true
  try {
    rows.value = await roleApi.list()
    if (!current.value && rows.value.length) await assign(rows.value[0])
  } finally {
    loading.value = false
  }
}

function pick(row) {
  if (row) assign(row)
}

async function assign(row) {
  current.value = row
  checked.value = await roleApi.menus(row.id)
  await nextTick()
  // 只勾选叶子节点，父节点由组件自动推导
  if (treeRef.value) {
    const leaves = []
    const walk = (nodes) => nodes.forEach((n) => (n.children?.length ? walk(n.children) : leaves.push(n.id)))
    walk(tree.value)
    treeRef.value.setCheckedKeys(checked.value.filter((id) => leaves.includes(id)))
  }
}

async function saveMenus() {
  const ids = treeRef.value.getCheckedKeys().concat(treeRef.value.getHalfCheckedKeys())
  await roleApi.assign(current.value.id, { menuIds: ids })
  ElMessage.success('权限已保存，该角色下次登录生效')
}

function openNew() {
  Object.assign(form, { code: '', name: '', remark: '' })
  dlg.value = true
}

async function saveRole() {
  if (!form.code.trim()) {
    ElMessage.warning('角色编码不能为空')
    return
  }
  await roleApi.create({ ...form })
  ElMessage.success('已新增')
  dlg.value = false
  load()
}

onMounted(async () => {
  tree.value = await roleApi.menuTree()
  await load()
})
</script>

<style scoped>
.tree { max-height: 420px; overflow: auto; }
.tip { font-size: 12px; color: var(--c-text-3); line-height: 1.8; margin-bottom: 10px; }
</style>
